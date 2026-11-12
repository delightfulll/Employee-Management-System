# Employee Management System

A simple Java application for managing employee information. This project is currently under development.

## Get Started

Clone the repository and enter the project folder:

```bash
git clone https://github.com/delightfulll/Employee-Management-System.git
cd Employee-Management-System
```

Compile and run the application in IDE:


## Team Workflow

Create a separate branch for each task. Start from the latest `main` branch:

```bash
git switch main
git pull origin main
git switch -c feature/your-task
```

Commit your changes and push your branch to share your work:

```bash
git add .
git commit -m "Describe your change"
git push -u origin feature/your-task
```

Open a pull request to merge your branch into `main`. Never merge directly into the main branch without opening a pull request.

## Development Setup

### Requirements

- JDK 17 or later
- Apache Maven
- Git
- An IDE such as VS Code or IntelliJ IDEA

### Maven Dependencies

This project uses Maven to manage Java dependencies and build the application.

Required libraries, including MySQL Connector/J, are declared in `pom.xml` and downloaded automatically by Maven.

After cloning the repository, compile the project using:

```bash
mvn clean compile

### Database Configuration

This project uses a MySQL database hosted through Aiven.

### Environment Variables

The application uses environment variables to securely access the database. Configure the following variables before running the application:

- `DB_URL`: JDBC connection URL
- `DB_USER`: Database username
- `DB_PASSWORD`: Database password

### Setting Up Environment Variables

On macOS/Linux, configure the variables in your terminal:

```bash
export DB_URL="your-jdbc-connection-url"
export DB_USER="your-database-username"
read -s DB_PASSWORD
export DB_PASSWORD

On Windows(Powershell):

$env:DB_URL="your-jdbc-connection-url"
$env:DB_USER="your-database-username"
$env:DB_PASSWORD="your-database-password"


### Starting the Application and Testing the Database Connection

The project includes a startup script (`run.sh`) that configures the database connection and verifies database accessibility.

On macOS/Linux, run:

```bash
chmod +x run.sh
./run.sh

The script will:
1. Configure the database URL and username.
2. Prompt the user to enter their database password securely.
3. Compile the project using Maven.
4. Generate the required dependency classpath automatically.
5. Test the connection to the Aiven MySQL database.
6. Display a confirmation message if the connection is successful.
The script currently tests the database connection only. It does not launch the main application.