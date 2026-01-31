# Spring Batch CSV Import Demo Application

## Overview

This is a **Spring Boot 3.2.3** application demonstrating the implementation of **Spring Batch** for processing CSV files. The application reads person data from a CSV file and imports it into an **H2 in-memory database** using batch processing. It provides RESTful endpoints to trigger the batch job and retrieve the imported data.

### Key Features
- 🚀 **Spring Boot 3.2.3** with Java 17
- 📊 **Spring Batch** for efficient CSV data processing
- 🗄️ **H2 In-Memory Database** for data storage
- 🌐 **RESTful API** endpoints for batch job management
- 🔍 **H2 Console** for database inspection
- 📝 **Chunk-based Processing** (10 records per chunk)

## Architecture Overview

The application follows a layered architecture:

```
┌─────────────────────────────────────────────────────┐
│              REST Controllers                        │
│  (HelloController, BatchJobController,              │
│   PersonController)                                  │
└────────────────┬────────────────────────────────────┘
                 │
┌────────────────▼────────────────────────────────────┐
│           Service Layer                              │
│         (BatchJobRunner)                             │
└────────────────┬────────────────────────────────────┘
                 │
┌────────────────▼────────────────────────────────────┐
│        Spring Batch Components                       │
│  (Job, Step, Reader, Writer)                        │
└────────────────┬────────────────────────────────────┘
                 │
┌────────────────▼────────────────────────────────────┐
│         H2 In-Memory Database                        │
│  (person table, batch metadata tables)              │
└─────────────────────────────────────────────────────┘
```

## Application Flow

### 1. Application Startup Flow

```mermaid
flowchart TD
    A[Start Application] --> B[DemoApplication.main]
    B --> C[Spring Boot Initializes]
    C --> D[H2 In-Memory DB Created]
    D --> E[schema-h2.sql Executed]
    E --> F1[Create person table]
    E --> F2[Create Spring Batch metadata tables]
    F1 --> G[Application Ready]
    F2 --> G
    G --> H[Listening on port 8080]
```

**Startup Steps:**
1. **Spring Boot starts** and scans for components
2. **H2 database initializes** in memory (`jdbc:h2:mem:testdb`)
3. **Schema files execute** to create:
   - `person` table (first_name, last_name)
   - Spring Batch metadata tables (BATCH_JOB_INSTANCE, BATCH_JOB_EXECUTION, etc.)
4. **Batch configuration loads** (BatchConfig bean initialization)
5. **REST controllers register** and application is ready

### 2. Batch Job Execution Flow

```mermaid
flowchart TD
    A[Client sends POST /batch/run] --> B[BatchJobController receives request]
    B --> C[BatchJobRunner.runJob called]
    C --> D[JobLauncher.run with JobParameters]
    D --> E[importUserJob starts]
    E --> F[Step1 begins]
    F --> G[FlatFileItemReader opens input.csv]
    G --> H[Read chunk of 10 Person records]
    H --> I{More records?}
    I -->|Yes| J[JdbcBatchItemWriter writes chunk]
    J --> K[Commit transaction]
    K --> H
    I -->|No| L[Job Completion]
    L --> M[Update BATCH_JOB_EXECUTION status]
    M --> N[Return success response to client]
```

**Detailed Batch Processing Steps:**

1. **Job Trigger Phase**
   - Client sends POST request to `/batch/run`
   - `BatchJobController` receives the request
   - Controller delegates to `BatchJobRunner` service

2. **Job Initialization Phase**
   - `JobLauncher` initializes the `importUserJob`
   - Creates new `BATCH_JOB_INSTANCE` record
   - Creates `BATCH_JOB_EXECUTION` record with start time
   - Starts Step1 execution

3. **Data Reading Phase**
   - `FlatFileItemReader` opens `input.csv` from classpath
   - Parses CSV header: `firstName,lastName`
   - Reads records line by line
   - Maps to `Person` objects using `BeanWrapperFieldSetMapper`

4. **Chunk Processing Phase**
   - Accumulates up to 10 Person objects (chunk size = 10)
   - Passes chunk to `JdbcBatchItemWriter`
   - Writer executes batch INSERT statement:
     ```sql
     INSERT INTO person (first_name, last_name) VALUES (:firstName, :lastName)
     ```
   - Transaction commits after each chunk

5. **Job Completion Phase**
   - All chunks processed
   - Updates `BATCH_JOB_EXECUTION` with end time and status (COMPLETED/FAILED)
   - Updates `BATCH_STEP_EXECUTION` with metrics (read count, write count)
   - Returns response to client

### 3. Data Retrieval Flow

```mermaid
flowchart TD
    A[Client sends GET /people] --> B[PersonController receives request]
    B --> C[JdbcTemplate.query executes]
    C --> D[SQL: SELECT first_name, last_name FROM person]
    D --> E[BeanPropertyRowMapper maps results]
    E --> F[Return List of Person objects]
    F --> G[Spring converts to JSON]
    G --> H[Return JSON array to client]
```

## Project Structure

### Core Components

#### 1. **DemoApplication.java**
- Main entry point of the Spring Boot application
- Enables component scanning for controllers and batch configuration
- Initializes Spring context

#### 2. **BatchConfig.java** (Batch Configuration)
- Defines Spring Batch job configuration
- **Reader**: `FlatFileItemReader<Person>` - reads CSV file
  - Resource: `input.csv`
  - Delimiter: comma
  - Field names: firstName, lastName
- **Writer**: `JdbcBatchItemWriter<Person>` - writes to database
  - SQL: `INSERT INTO person (first_name, last_name) VALUES (:firstName, :lastName)`
- **Step**: Chunk-oriented processing (chunk size = 10)
- **Job**: `importUserJob` - orchestrates the batch process

#### 3. **BatchJobRunner.java** (Service Layer)
- Service component to execute batch jobs
- Injects `JobLauncher` and `Job` instances
- Provides `runJob()` method to start batch processing

#### 4. **BatchJobController.java** (REST Controller)
- Exposes `/batch/run` endpoint (POST)
- Triggers the batch job execution
- Returns success/failure response

#### 5. **PersonController.java** (REST Controller)
- Exposes `/people` endpoint (GET)
- Queries all imported person records from database
- Returns JSON array of Person objects

#### 6. **HelloController.java** (REST Controller)
- Simple health check endpoint
- Returns "Hello, World!" message

#### 7. **Person.java** (Model/POJO)
- Data transfer object representing a person
- Fields: `firstName`, `lastName`
- Standard getters and setters

### Resources

#### 1. **input.csv**
Sample CSV file with person data:
```csv
firstName,lastName
John,Doe
Jane,Smith
```

#### 2. **schema-h2.sql**
- Creates `person` table
- Creates Spring Batch metadata tables:
  - BATCH_JOB_INSTANCE
  - BATCH_JOB_EXECUTION
  - BATCH_JOB_EXECUTION_PARAMS
  - BATCH_STEP_EXECUTION
  - BATCH_JOB_EXECUTION_CONTEXT
  - BATCH_STEP_EXECUTION_CONTEXT

#### 3. **application.properties**
- H2 console configuration
- Database connection settings
- Spring Batch job configuration

## API Endpoints

### 1. Health Check
```http
GET http://localhost:8080/
```
**Response**: `Hello, World!`

**Purpose**: Verify application is running

---

### 2. Trigger Batch Job
```http
POST http://localhost:8080/batch/run
```
**Response**: 
```json
"Batch job started successfully."
```
**Status Code**: 200 OK (success) or 500 Internal Server Error (failure)

**Purpose**: Start the CSV import batch job

---

### 3. Retrieve Imported Data
```http
GET http://localhost:8080/people
```
**Response**:
```json
[
  {
    "firstName": "John",
    "lastName": "Doe"
  },
  {
    "firstName": "Jane",
    "lastName": "Smith"
  }
]
```
**Purpose**: View all imported person records

---

### 4. H2 Database Console
```http
GET http://localhost:8080/h2-console
```
**Configuration**:
- **JDBC URL**: `jdbc:h2:mem:testdb`
- **Username**: `sa`
- **Password**: _(leave blank)_

**Purpose**: Direct database access for inspection and querying

## Getting Started

### Prerequisites

- **Java 17** or higher
- **Maven 3.6+**
- **Git** (for version control)

### Installation and Setup

#### Step 1: Clone or navigate to the project directory
```powershell
cd c:\Users\devel\Downloads\spring-test\demo
```

#### Step 2: Build the project
```powershell
mvn clean install
```
This will:
- Download all dependencies
- Compile the source code
- Run tests
- Package the application

#### Step 3: Run the application
```powershell
mvn spring-boot:run
```

The application will start on **port 8080** by default.

**Alternative - Run on different port:**
```powershell
$env:SPRING_APPLICATION_JSON='{"server":{"port":8082}}'
mvn spring-boot:run
```

#### Step 4: Verify application is running
```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/"
```
Expected output: `Hello, World!`

## Usage Guide

### Running the Batch Job

#### PowerShell
```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/batch/run"
```

#### cURL (if available)
```bash
curl -X POST http://localhost:8080/batch/run
```

**Expected Response:**
```
Batch job started successfully.
```

### Verifying Imported Data

#### Option 1: REST API
```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/people"
```

**Sample Output:**
```json
[
  {
    "firstName": "John",
    "lastName": "Doe"
  },
  {
    "firstName": "Jane",
    "lastName": "Smith"
  }
]
```

#### Option 2: H2 Console (Web UI)

1. Open browser and navigate to: `http://localhost:8080/h2-console`
2. Enter connection details:
   - **JDBC URL**: `jdbc:h2:mem:testdb`
   - **Username**: `sa`
   - **Password**: _(blank)_
3. Click "Connect"
4. Execute SQL queries:

**Query all persons:**
```sql
SELECT * FROM person;
```

**Query batch job execution history:**
```sql
SELECT * FROM BATCH_JOB_EXECUTION;
```

**Check batch step execution details:**
```sql
SELECT job_execution_id, step_name, status, read_count, write_count, commit_count
FROM BATCH_STEP_EXECUTION;
```

## Testing Scenarios

### Scenario 1: First-time Execution
1. Start the application
2. Trigger batch job
3. Verify 2 records imported
4. Check batch metadata tables for execution history

### Scenario 2: Re-running the Job
Spring Batch prevents duplicate job executions with same parameters. To re-run:
- Restart the application (clears in-memory H2)
- Or modify `BatchJobRunner` to pass unique `JobParameters` each time

### Scenario 3: Adding More Data
1. Edit `src/main/resources/input.csv`
2. Add more person records
3. Restart application
4. Run batch job
5. Verify all records imported

### Scenario 4: Error Handling
Test with invalid CSV:
1. Add malformed data to `input.csv`
2. Run batch job
3. Check error response and logs
4. Verify `BATCH_JOB_EXECUTION.STATUS` = 'FAILED'

## Configuration Details

### Database Configuration
- **Type**: H2 In-Memory Database
- **URL**: `jdbc:h2:mem:testdb`
- **Driver**: `org.h2.Driver`
- **Mode**: In-memory (data lost on restart)

### Batch Configuration
- **Chunk Size**: 10 records per transaction
- **Reader**: FlatFileItemReader (CSV)
- **Writer**: JdbcBatchItemWriter (JDBC batch insert)
- **Job Name**: `importUserJob`
- **Step Name**: `step1`

### Application Properties
Key configurations in `application.properties`:
- Server port
- H2 console enabled
- Database initialization
- Batch job auto-start disabled

## Troubleshooting

### Port Already in Use
**Error**: `Address already in use: bind`

**Solution**: Use a different port
```powershell
$env:SPRING_APPLICATION_JSON='{"server":{"port":8082}}'
mvn spring-boot:run
```

### Job Already Executed
**Error**: "A job instance already exists..."

**Solution**: Restart the application or pass unique JobParameters

### CSV File Not Found
**Error**: "class path resource [input.csv] cannot be opened"

**Solution**: Ensure `input.csv` exists in `src/main/resources/`

### Database Connection Issues
**Solution**: Check H2 console settings and ensure JDBC URL is correct

## Key Files Reference

| File | Purpose |
|------|---------|
| [DemoApplication.java](src/main/java/com/batchtest/demo/DemoApplication.java) | Application entry point |
| [BatchConfig.java](src/main/java/com/batchtest/demo/batch/BatchConfig.java) | Spring Batch configuration |
| [BatchJobController.java](src/main/java/com/batchtest/demo/BatchJobController.java) | REST endpoint to trigger batch |
| [BatchJobRunner.java](src/main/java/com/batchtest/demo/BatchJobRunner.java) | Service to execute jobs |
| [PersonController.java](src/main/java/com/batchtest/demo/controller/PersonController.java) | REST endpoint to query data |
| [HelloController.java](src/main/java/com/batchtest/demo/controller/HelloController.java) | Health check endpoint |
| [Person.java](src/main/java/com/batchtest/demo/model/Person.java) | Domain model |
| [input.csv](src/main/resources/input.csv) | Sample CSV data |
| [schema-h2.sql](src/main/resources/schema-h2.sql) | Database schema |
| [application.properties](src/main/resources/application.properties) | Application configuration |
| [pom.xml](pom.xml) | Maven dependencies |

## Technology Stack

- **Spring Boot**: 3.2.3
- **Spring Batch**: Included with Spring Boot starter
- **Spring Web**: RESTful services
- **H2 Database**: In-memory database
- **Java**: 17
- **Maven**: Build tool
- **JDBC**: Database connectivity

## Notes and Best Practices

1. **Batch Metadata Tables**: Spring Batch automatically tracks job executions in metadata tables. The `START_TIME` column in `BATCH_STEP_EXECUTION` is nullable to match Spring Batch's insert behavior.

2. **Transaction Management**: Each chunk (10 records) is processed in a separate transaction. If a chunk fails, previously committed chunks remain in the database.

3. **Job Parameters**: To prevent duplicate executions, Spring Batch checks job parameters. Use unique parameters (e.g., timestamp) to allow multiple runs with same data.

4. **In-Memory Database**: H2 data is lost when application stops. For persistence, switch to MySQL, PostgreSQL, or other persistent databases.

5. **Error Handling**: The application includes basic error handling. Production applications should implement retry logic, skip policies, and detailed error logging.

6. **Scaling**: For large CSV files (millions of records), consider:
   - Adjusting chunk size
   - Partitioning the step
   - Using multiple threads
   - Processing files in parallel

7. **Monitoring**: Check batch metadata tables to monitor job health, performance, and history.

## Future Enhancements

- [ ] Add file upload endpoint for dynamic CSV processing
- [ ] Implement job scheduling with Spring Scheduler
- [ ] Add data validation and transformation logic
- [ ] Support multiple file formats (Excel, JSON, XML)
- [ ] Implement job restart capability for failed jobs
- [ ] Add comprehensive error reporting
- [ ] Create admin UI for job monitoring
- [ ] Add unit and integration tests
- [ ] Implement persistent database configuration
- [ ] Add Spring Security for authentication

## License

This is a demo project for educational purposes.

## Author

Batch CSV Import Demo Application

---

**Last Updated**: January 31, 2026
