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

- `src/` contains the Java source files and the MySQL Connector/J jar.
- `out/` is created when you compile and holds the compiled classes.

## Run on Windows

1. Start **MySQL** in XAMPP. BizEase uses the existing `products`, `sales`, and `expenses` tables in `bizease_db`.
2. Open PowerShell in the BizEase project folder and run the following commands.

   ```powershell
   javac -d out src\*.java
   Push-Location .\out
   java BizEase
   Pop-Location
   ```

   If your IDE asks for a source folder, select `src`. The Java files use the default package. Exported reports appear in the folder you run BizEase from, which is `out/` with these commands.

The default database settings are `localhost:3306`, database `bizease_db`, and user `root` with a blank password. Edit `src/DBConnection.java` if your local settings differ.
