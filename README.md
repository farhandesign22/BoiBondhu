# BoiBondhu
*Every Book Deserves Another Story.* A book selling, donation, exchange and lending app for Sylhet.

**Tech:** Java 21, Swing, JDBC, MySQL, Maven

**Features:** register/login (hashed passwords), add/delete books, availability, search and filter, show interest, book requests.

## Setup
1. Run `database/schema.sql` in MySQL Workbench (it creates a new database; running it again will erase the data in this database).
2. Enter your own MySQL password in the `db.properties` file.
3. Open the folder in IntelliJ, reload Maven, and run `Main.java`.

## Team (SWE 8th)
- Orpita Das Jui (251-134-038)
- Shreya Kanu (251-134-017)
- Farhan Hawlader (251-134-027)

## Video Plan
**Video 1 (code):** folder structure, schema.sql, the 4 tables in Workbench, DatabaseConnection, and one DAO method.

**Video 2 (demo, in your own voice):** 2 accounts, adding a book, search, showing interest, viewing the interested reader from the other account, book request, availability, delete.
