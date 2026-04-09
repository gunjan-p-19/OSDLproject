# Hotel Management System (JavaFX + MySQL)

A modular desktop application for academic evaluation with JavaFX, FXML, Maven, MySQL, and JDBC.

## Features
- Room Management: Add, update, delete, search rooms
- Customer Management: Add, update, delete, search customers
- Booking System: Customer + room + date range booking with overlap prevention
- Billing Management: Auto bill amount, payment status, receipt generation
- Dashboard: Live module counts and pending payment indicator

## Project Structure
```text
hotel-management-system/
  pom.xml
  README.md
  src/main/java/
    module-info.java
    com/hms/
      App.java
      controller/
      dao/
      db/
      model/
      util/
  src/main/resources/
    db.properties
    com/hms/view/
    com/hms/css/style.css
    sql/schema.sql
```

## Setup Steps
1. Install Java 17+, Maven, and MySQL Server.
2. Update `src/main/resources/db.properties` with your MySQL username/password.
3. Create database manually if needed (or let app auto-create): `hotel_management`.
4. Build project:
   ```bash
   mvn clean compile
   ```
5. Run app:
   ```bash
   mvn javafx:run
   ```

## Default Schema
- `rooms(id, type, price, status)`
- `customers(id, name, phone, email)`
- `bookings(id, room_id, customer_id, check_in, check_out)`
- `payments(id, booking_id, amount, status)`

Schema SQL: `src/main/resources/sql/schema.sql`

## Notes for Evaluation
- Uses MVC package separation
- Uses JavaFX `TableView` + `ObservableList`
- Uses input validation and user-friendly alerts
- Includes dynamic center content loading in main dashboard layout
- Implements double booking prevention via SQL overlap logic
