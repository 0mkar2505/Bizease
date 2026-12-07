# BizEase

BizEase is a Java desktop app for tracking stock, sales, and expenses in a small business.

## Tech Stack

- Java and Swing for the desktop interface
- JDBC and MySQL Connector/J for database access
- MariaDB and phpMyAdmin through XAMPP

## How It Works

The Swing menu opens forms for products, sales, and expenses. BizEase checks the input and uses JDBC to read or save information in the `bizease_db` database.

When a sale is recorded, BizEase checks the available stock and saves the sale and the stock update in one database transaction. It keeps the cost and selling amounts from the time of the sale so later price changes do not affect past sales.

The Reports menu reads the saved records to show low stock, revenue, expenses, and estimated profit. Users can also export the business summary to `BusinessReport.txt`.

## Java features

- Encapsulation with private fields and getters in `Product`.
- Interfaces with `CRUDOperations`, implemented by `Product`.
- Abstraction, inheritance, and polymorphism with `Transaction`, `Sale`, and `Expense`. Each subclass has its own `displayDetails()` method.
- Method overloading for product searches by ID or name.
- Exception handling for invalid input, low stock during a sale, and database errors. Try-with-resources closes JDBC resources.
- Swing and button event listeners for the interface.
- JDBC prepared statements and a transaction to save each sale and update stock together.
- A background thread and `FileWriter` for report export.
- `BigDecimal` for money calculations.

## Features

- Add, view, edit, and delete products. Search by ID or name.
- Record sales and deduct stock in the same database transaction. View sales history with the original sale amounts and costs.
- Add, view, and delete expenses.
- View low-stock products and a business summary with revenue, expenses, and estimated profit. Export the summary to `BusinessReport.txt`.

## Project folders

- `src/` contains the Java source files and the MySQL Connector/J jar.
  - `BizEase.java` handles the main window, menus, and reports.
  - `Product.java` handles product management.
  - `Sale.java` handles sales and stock updates.
  - `Expense.java` handles expenses.
  - `DBConnection.java` connects to the database.
- `out/` is created when you compile and holds the compiled classes.
