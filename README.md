# Employee Management System

A simple Java application for managing employee information. This project is currently under development.

## Get Started

Clone the repository and enter the project folder:

```bash
git clone https://github.com/delightfulll/Employee-Management-System.git
cd Employee-Management-System
```

Import the folder containing `pom.xml` as a Maven project for development.
The main application opens a Swing window. Complete the account setup below
before signing in.

From a terminal at the repository root, with the database variables set, run:

```bash
mvn compile exec:java -Dexec.mainClass=Main
```

## Sign In

1. Run `sql/create_app_accounts.sql` in the same MySQL database as the employee
   tables. The account foreign key assumes `employees.empID` is a signed `INT`.
   If the actual type differs, match it in the script before running it.
2. From an interactive terminal with the database environment variables set,
   create the initial HR account using a database account permitted to insert
   into `app_accounts`:

   ```bash
   mvn compile exec:java -Dexec.mainClass=auth.CreateAccount '-Dexec.args=hr.admin HR_ADMIN'
   ```

   To create a general employee account, supply their existing employee ID
   (replace `123` with the actual ID):

   ```bash
   mvn compile exec:java -Dexec.mainClass=auth.CreateAccount '-Dexec.args=jane.doe EMPLOYEE 123'
   ```

3. Launch `Main`, choose your role in the Swing window, and select **Log in**.
   HR can add employees and run HR reports. Employees can run the new-hire
   report and see their own pay history.

## Create Accounts from the Main Menu for Testing

Run `sql/create_app_accounts.sql` against your test database first. Set the
database environment variables to point to that database and use a MySQL user
with read and insert access to `app_accounts`.

```bash
EMS_ENABLE_TEST_REGISTRATION=true mvn compile exec:java -Dexec.mainClass=Main
```

At the welcome screen, choose **HR administrator** or **Employee**, then
**Create account**. Enter a username and confirm a password of 15–128 characters.
Employee accounts also require an existing employee ID. The app saves the
account in `app_accounts` and opens the login form for the selected role.

Enable this setting only against a test database because it lets anyone at the
main menu create an HR account or register with an existing employee ID.

## Create Accounts in the GUI

After creating your first HR account, launch the Swing account management window
from the repository root with the same database environment variables:

```bash
mvn compile exec:java -Dexec.mainClass=ui.AccountWindow
```

Sign in with your HR account and select **Create account**. Choose the role,
enter a username, and confirm the password. For an employee account, enter the
ID of an existing employee. The GUI needs a database user with read and insert
access to `app_accounts`.

For the regular sign-in and employee workflows, the runtime database user needs
read access to `app_accounts` and the permissions required by those workflows.
Keep database credentials on a trusted host, since direct MySQL access bypasses
the application's role checks.

## Add an Employee

Sign in as HR, choose **Add an employee**, and enter the employee's name, email, hire date, salary, date of birth,
and SSN. Choose a job title from the dropdown and select **Save employee**.
The database must have at least one row in `job_titles`.

The application saves the employee, date of birth, and job title assignment in
one transaction. After the transaction commits, the window displays the generated
employee ID. Use that ID with `EmployeeDAO.getEmployeeByID` to retrieve the record.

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

- JDK 25 or later (Java 25 is the current LTS release)
- Apache Maven
- Git
- An IDE such as VS Code or IntelliJ IDEA

### Maven Dependencies

This project uses Maven to manage Java dependencies and build the application.

Required libraries, including MySQL Connector/J, are declared in `pom.xml` and downloaded automatically by Maven.

After cloning the repository, compile the project using:

```bash
mvn clean compile
```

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
```

On Windows (PowerShell):

```powershell
$env:DB_URL="your-jdbc-connection-url"
$env:DB_USER="your-database-username"
$env:DB_PASSWORD="your-database-password"
```
