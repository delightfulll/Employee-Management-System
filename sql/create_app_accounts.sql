CREATE TABLE IF NOT EXISTS app_accounts (
    username VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    password_salt BINARY(16) NOT NULL,
    password_hash BINARY(32) NOT NULL,
    account_role ENUM('HR_ADMIN', 'EMPLOYEE') NOT NULL,
    employee_id INT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (employee_id),
    CONSTRAINT app_accounts_employee_fk
        FOREIGN KEY (employee_id) REFERENCES employees (empID) ON DELETE CASCADE
) ENGINE=InnoDB;
