# Compliance Monitoring System

Full-stack application for tracking and managing inspection records from Excel files with automated notifications and data export.

## Key Features

- Upload and parse Excel files (XLS/XLSX)
- Dynamic parsing of non-standardized Excel formats
- Handling of merged cells and flexible layouts
- Automatic notification generation based on expiration dates
- Filtering and sorting by client, record type, and date
- Export filtered data to Excel and TXT
- CRUD operations for clients and records

## Tech Stack

- Backend: Spring Boot (Java)
- Frontend: React (Vite)
- Database: PostgreSQL
- Excel Processing: Apache POI

## How to Run

### Backend

```bash
cd backend
mvn spring-boot:run
