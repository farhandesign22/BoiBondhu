# BoiBondhu 📚
> *Every Book Deserves Another Story.*

BoiBondhu is a desktop application that helps book lovers in Sylhet sell, donate, exchange and lend books.

## Features
- **Secure authentication:** user registration and login with hashed passwords
- **Book management:** add and delete listings, and set availability
- **Discovery:** search and filter books
- **Interaction:** show interest in a listed book
- **Book requests:** request books you are looking for

## Tech Stack
| Component | Technology |
|---|---|
| Language | Java 21 |
| User Interface | Swing |
| Database | MySQL |
| Database Access | JDBC |
| Build Tool | Maven |

## Getting Started

### Prerequisites
- JDK 21
- MySQL Server and MySQL Workbench
- IntelliJ IDEA (with Maven support)

### Installation
1. **Set up the database:** run `database/schema.sql` in MySQL Workbench.
   > ⚠️ **Warning:** Running this script again will erase all existing data in the BoiBondhu database.
2. **Configure the connection:** enter your MySQL password in `db.properties`.
3. **Run the application:** open the project folder in IntelliJ IDEA, reload Maven, and run `Main.java`.

## Team
**SWE 8th**

| Name | Student ID |
|---|---|
| Orpita Das Jui | 251-134-038 |
| Shreya Kanu | 251-134-017 |
| Farhan Hawlader | 251-134-027 |
