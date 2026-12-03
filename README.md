# BizEase

BizEase is a Core Java desktop project for keeping track of products, sales, and expenses in a small business.

## Technologies

- Java and Swing for the desktop interface
- JDBC and MySQL Connector/J for database access
- MariaDB and phpMyAdmin through XAMPP

## Features

- Add, view, edit, and delete products. Search by ID or name.
- Record sales and deduct stock in the same database transaction. View sales history with the original sale amounts and costs.
- Add, view, and delete expenses.
- View low-stock products and a business summary with revenue, expenses, and estimated profit. Export the summary to `BusinessReport.txt`.

## Project folders

- `src/` contains the Java source files.
- `lib/` contains `mysql-connector-j-8.0.32.jar`.
- `out/` is created when you compile and holds the compiled classes.

## Run on Windows

1. Start **MySQL** in XAMPP. BizEase uses the existing `products`, `sales`, and `expenses` tables in `bizease_db`.
2. Open PowerShell in the BizEase project folder and run the following commands.

   ```powershell
   javac -d out src\*.java
   $env:CLASSPATH = '.\out;.\lib\mysql-connector-j-8.0.32.jar'
   java BizEase
   ```

   Set the classpath again when you open a new PowerShell window. Keep the Connector/J jar in `lib/`. If your IDE asks for a source folder, select `src`. The Java files use the default package.

After compiling, you can also open a fresh PowerShell in `out/` and run `java BizEase`. The app finds the jar in `lib/` and saves exported reports in the folder you run it from.

The default database settings are `localhost:3306`, database `bizease_db`, and user `root` with a blank password. Edit `src/DBConnection.java` if your local settings differ.
