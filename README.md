
# Idempotent Transaction Processing Service

## 1. Project Overview

The Idempotent Transaction Processing Service is a Java-based application designed to process financial transactions reliably while preventing duplicate processing and maintaining transaction sequence.

The application handles transaction validation, duplicate detection, out-of-order transactions, retry mechanisms, batch processing, and transaction status tracking.

This project demonstrates backend engineering concepts including reliability, data consistency, exception handling, maintainability, and automated testing.

## 2. Business Problem

In financial systems, transactions may be received more than once due to network failures, client retries, or message delivery issues.

Transactions may also arrive out of sequence or fail temporarily during processing.

This application addresses these challenges through:

- Idempotency and duplicate detection.
- Sequence-based transaction ordering.
- Retry handling for transient failures.
- Transaction validation.
- Batch processing with failure isolation.
- Transaction status tracking.

## 3. Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Programming language |
| Maven | Build and dependency management |
| JUnit 5 | Unit testing |
| IntelliJ IDEA | Development environment |
| ConcurrentHashMap | In-memory data storage |

## 4. Project Structure

```text
idempotent-transaction-service
|
├── src
│   ├── main
│   │   └── java
│   │       └── com.fde.transaction
│   │           ├── model
│   │           │   ├── Account.java
│   │           │   ├── Transaction.java
│   │           │   ├── TransactionType.java
│   │           │   ├── TransactionStatus.java
│   │           │   └── BatchProcessingSummary.java
│   │           │
│   │           ├── processor
│   │           │   ├── TransactionProcessor.java
│   │           │   ├── DuplicateTransactionException.java
│   │           │   └── TransientProcessingException.java
│   │           │
│   │           ├── repository
│   │           │   ├── AccountRepository.java
│   │           │   └── TransactionRepository.java
│   │           │
│   │           └── service
│   │               ├── ValidationService.java
│   │               ├── IdempotencyService.java
│   │               ├── RetryService.java
│   │               ├── TransactionOrderingService.java
│   │               └── BatchProcessingService.java
│   │
│   └── test
│       └── java
│           └── com.fde.transaction
│               ├── TransactionProcessorTest.java
│               ├── IdempotencyServiceTest.java
│               ├── TransactionOrderingServiceTest.java
│               ├── BatchProcessingServiceTest.java
│               └── ValidationServiceTest.java
│
├── pom.xml
└── README.md
```

## 5. Key Features

### 5.1 Transaction Validation

Validates incoming transactions before processing.

Validation includes:

- Transaction ID must not be blank.
- Request ID must not be blank.
- Account ID must not be blank.
- Sequence number must be positive.
- Transaction type must be provided.
- Transaction amount must be greater than zero.

Invalid transactions are rejected without applying account balance changes.

### 5.2 Idempotency and Duplicate Detection

Prevents the same transaction from being processed more than once.

Duplicate detection uses:

- Transaction ID.
- Idempotency key.

If a duplicate transaction is received, it is rejected with a duplicate transaction exception.

### 5.3 Transaction Ordering

Implements sequence-based transaction ordering.

Transactions are processed according to their sequence number for each account.

Example:

| Arrival order | Sequence | Processing status |
|---|---:|---|
| First | 3 | PENDING |
| Second | 2 | PENDING |
| Third | 1 | PROCESSED |
| Next | 2 | PROCESSED |
| Next | 3 | PROCESSED |

Pending transactions are processed when the expected sequence arrives.

### 5.4 Retry Mechanism

Supports retry handling for simulated transient processing failures.

- Maximum attempts: 3.
- Transient failures trigger another attempt.
- Successful retry completes processing.
- Exhausted retries result in FAILED status.

Business validation failures are not retried.

### 5.5 Batch Processing

Supports processing multiple transactions in a single batch.

The batch processor:

- Processes transactions individually.
- Identifies duplicate transactions.
- Handles invalid transactions.
- Continues processing after an individual transaction fails.
- Generates a processing summary.

### 5.6 Transaction Status Tracking

The application supports the following statuses:

- RECEIVED
- PENDING
- PROCESSING
- PROCESSED
- DUPLICATE
- RETRY_PENDING
- FAILED

## 6. Architecture

The application follows a layered architecture.

```text
             Incoming Transactions
                      |
                      v
              ValidationService
                      |
                      v
             IdempotencyService
                      |
                      v
             TransactionProcessor
                      |
             +--------+--------+
             |                 |
             v                 v
         RetryService      AccountRepository
             |
             v
       TransactionRepository
```

Additional services:

- TransactionOrderingService manages sequence-based processing.
- BatchProcessingService handles batch execution and summary generation.

## 7. How to Run the Project

### Prerequisites

- Java JDK 17 or later.
- Apache Maven 3.9 or later.
- IntelliJ IDEA or another Java IDE.

### Verify Java

```bash
java -version
```

### Verify Maven

```bash
mvn -version
```

### Clone the repository

```bash
git clone <YOUR_GITHUB_REPOSITORY_URL>
```

### Navigate to the project

```bash
cd idempotent-transaction-service
```

### Clean and execute tests

```bash
mvn clean test
```

### Build the project

```bash
mvn clean package
```

## 8. Automated Test Coverage

The project includes 40 automated unit tests.

| Test Class | Test Cases |
|---|---:|
| TransactionProcessorTest | 15 |
| IdempotencyServiceTest | 2 |
| TransactionOrderingServiceTest | 6 |
| BatchProcessingServiceTest | 7 |
| ValidationServiceTest | 10 |
| Total | 40 |

Test scenarios include:

- Successful credit and debit processing.
- Duplicate transaction detection.
- Insufficient balance handling.
- Out-of-order transaction processing.
- Duplicate sequence detection.
- Transient failure retry.
- Retry exhaustion.
- Batch processing.
- Invalid transaction handling.
- Transaction validation.

### Current Test Execution Result

```text
Tests run: 40
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

## 9. Design Decisions and Limitations

- The application uses in-memory repositories for simplicity.
- Transaction ordering uses sequence numbers per account.
- Retry handling is configured for a maximum of three attempts.
- Transient failures are simulated to demonstrate retry behavior.
- Batch processing and sequence-based ordering are exposed as separate services.
- The current implementation is a demonstration and is not production-ready for concurrent financial transaction processing.
- Data is not persisted after application restart.

Future enhancements could include:

- Database integration.
- REST API endpoints.
- Message queue integration.
- Persistent idempotency records.
- Atomic transaction processing.
- Production-grade concurrency controls.
- Structured logging and monitoring.

## 10. Conclusion

This project demonstrates a reliable transaction processing design with duplicate detection, transaction ordering, retry handling, validation, and batch processing.

It focuses on correctness, maintainability, error handling, and automated testing.

The implementation is intended as an FDE L2 practical assessment project.
