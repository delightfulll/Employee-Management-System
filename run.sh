
#!/bin/bash

set -e

# Move to the project directory
cd "$(dirname "$0")"

# Database configuration
export DB_URL="jdbc:mysql://mysql-softdev-brea50428-8ad3.a.aivencloud.com:14659/employeeData?sslMode=REQUIRED"
export DB_USER="avnadmin"

# Request database password
read -s -p "Enter Aiven database password: " DB_PASSWORD
echo
export DB_PASSWORD

# Compile project and generate classpath
echo "Compiling project..."
mvn clean compile dependency:build-classpath -Dmdep.outputFile=target/classpath.txt

# Test database connection
echo "Testing database connection..."
java -cp "target/classes:$(cat target/classpath.txt)" DatabaseTest
