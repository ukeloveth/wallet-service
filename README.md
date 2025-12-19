# Wallet Service - Spring Boot + PostgreSQL

A production-ready wallet service with atomic transactions, idempotency support, and ACID compliance.

## Architecture Overview

### Project Structure
```
com.example.assessment
├── controller/          # REST API endpoints
├── service/            # Business logic implementation
├── interfaces/         # Service interfaces
├── repository/         # JPA repositories
├── entity/            # Database entities
├── dtos/              # Request/Response objects
├── enums/             # Enumerations
├── exceptions/        # Custom exceptions & handlers
├── utils/             # Helper utilities & mappers
└── configurations/    # Spring configurations
```

### Key Design Decisions

**Money in Minor Units** - All amounts stored as `Long` (kobo/cents) to avoid floating-point errors  
**Database-Level Idempotency** - Unique constraint on idempotency keys prevents duplicate transactions  
**Pessimistic Locking** - `PESSIMISTIC_WRITE` locks ensure balance consistency under concurrent access  
**Atomic Transfers** - `@Transactional` boundaries ensure all-or-nothing operations  
**Deadlock Prevention** - Wallets locked in consistent order (by UUID) to prevent deadlocks  
**Clean Architecture** - Clear separation of concerns with interfaces and implementations

---

## Testing

The project includes comprehensive test coverage with both unit tests and integration tests to ensure reliability and correctness.

### Unit Tests

Unit tests are located in `src/test/java/com/example/assessment/service_unit_test/` and test individual components in isolation using mocks.

**Coverage:**
- `WalletServiceImplementation` - All service methods tested with mocked dependencies
- Wallet creation (success, validation, edge cases)
- Transaction processing (credit, debit, idempotency, error handling)
- Transfer operations (atomic transfers, deadlock prevention, error scenarios)
- Business logic validation (insufficient balance, invalid transactions)

**Run Unit Tests:**
mvn test -Dtest=WalletServiceImplementationTest**Key Test Scenarios:**
-  Create wallet with various initial balances
-  Credit and debit transactions
-  Insufficient balance handling
-  Idempotency key duplicate detection
-  Atomic transfers between wallets
-  Error handling and exception scenarios

### Integration Tests

Integration tests are located in `src/test/java/com/example/assessment/controller_integration_test/` and test the entire system working together, including HTTP endpoints, database interactions, and service layer integration.

**Coverage:**
- `WalletControllerIntegrationTest` - Full HTTP endpoint testing for wallet operations
- `TransactionControllerIntegrationTest` - Full HTTP endpoint testing for transaction operations


**Run Integration Tests:**ash
mvn test -Dtest=*IntegrationTest**Wallet Controller Tests:**
-  POST `/wallets` - Create wallet (with/without initial balance)
-  GET `/wallets/{id}` - Retrieve wallet details
-  Validation error handling
-  Edge cases (null requests, large balances, concurrent creation)

**Transaction Controller Tests:**
-  POST `/transactions` - Credit and debit operations
-  POST `/transfers` - Atomic transfers between wallets
-  GET `/idempotency-key` - Generate unique idempotency keys
-  HTTP status code validation (200, 400, 404, 409)
-  Response body validation
-  Database state verification
-  Idempotency behavior testing
-  Error scenarios (insufficient balance, wallet not found, validation errors)


Idempotency Key Generation
What is an Idempotency Key?
An idempotency key is a unique identifier that prevents duplicate transactions. If you send the same request twice with the same key, it will only process once.

###  Generate a unique idempotency key
**GET** `/idempotency-key`

```bash
curl -X 'GET' \
'http://localhost:8080/idempotency-key' \
-H 'accept: */*'
```

**Response:**
```json
{
  "idempotencyKey": "8dd28d9b-898c-4e8c-a686-a662be890054"
}
```


Important Rules
  Must be unique - Each transaction needs a different key
  Keep it consistent - Use the same key if you want to retry the same transaction
  Don't reuse - Never use the same key for different transactions
  Store it - Save the key with your transaction records for reference



## Database Schema

### Wallets Table
```sql
CREATE TABLE wallets (
    id UUID PRIMARY KEY,
    balance BIGINT NOT NULL DEFAULT 0,
    version BIGINT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);
```

### Transactions Table
```sql
CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    wallet_id UUID NOT NULL,
    amount BIGINT NOT NULL,
    type VARCHAR(50) NOT NULL,
    idempotency_key VARCHAR(255) UNIQUE NOT NULL,
    reference_wallet_id UUID,
    description VARCHAR(500),
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_wallet_id ON transactions(wallet_id);
CREATE INDEX idx_idempotency_key ON transactions(idempotency_key);
```

---

## Getting Started

### Prerequisites
- Java 17+
- Maven 3.8+
- PostgreSQL 14+

### Database Setup
```bash
# Create database
psql -U postgres
CREATE DATABASE wallet_db;
\q
```

### Run the Application
```bash
# Clone and navigate to project
cd wallet-service

# Build
mvn clean install

# Run
mvn spring-boot:run
```

Application will start on `http://localhost:8080`

### Access Swagger UI
```
http://localhost:8080/swagger-ui/index.html
```

---


Key Test Scenarios:
 Create wallet with various initial balances
 Credit and debit transactions
 Insufficient balance handling
 Idempotency key duplicate detection
 Atomic transfers between wallets
 Error handling and exception scenarios
Integration Tests
Integration tests are located in src/test/java/com/example/assessment/controller_integration_test/ and test the entire system working together, including HTTP endpoints, database interactions, and service layer integration.
Coverage:
WalletControllerIntegrationTest - Full HTTP endpoint testing for wallet operations
TransactionControllerIntegrationTest - Full HTTP endpoint testing for transaction operations



## API Endpoints

### 1. Create Wallet
**POST** `/wallets`

```bash
curl -X POST http://localhost:8080/wallets \
  -H "Content-Type: application/json" \
  -d '{
    "initialBalance": 0
  }'
```

**Response:**
```json
{
  "walletId": "7bdea023-8eb2-4fb6-bd1e-9892804963d3",
  "balance": 0,
  "createdAt": "2025-12-19T16:45:46.464572Z",
  "updatedAt": "2025-12-19T16:45:46.464575Z"
}
```

---

### 2. Get Wallet Details
**GET** `/wallets/{id}`

```bash
curl http://localhost:8080/wallets/7bdea023-8eb2-4fb6-bd1e-9892804963d3
```

**Response:**
```json
{
  "walletId": "7bdea023-8eb2-4fb6-bd1e-9892804963d3",
  "balance": 0,
  "createdAt": "2025-12-19T16:45:46.464572Z",
  "updatedAt": "2025-12-19T16:45:46.464575Z"
}
```

---

### 3. Credit or Debit Wallet
**POST** `/transactions`

```bash
# Credit example (add money)
curl -X 'POST' \
  'http://localhost:8080/transactions' \
  -H 'accept: */*' \
  -H 'Content-Type: application/json' \
  -d '{
  "walletId": "7bdea023-8eb2-4fb6-bd1e-9892804963d3",
  "amount": 5000,
  "type": "CREDIT",
  "idempotencyKey": "e9dfb67f-241d-4f02-8b0b-945bbf4adfa1",
  "description": "Initial deposit"
}

**Response:**
```json
{
  "transactionId": "f1e2d3c4-b5a6-7890-cdef-123456789abc",
  "walletId": "7bdea023-8eb2-4fb6-bd1e-9892804963d3",
  "amount": 5000,
  "type": "CREDIT",
  "idempotencyKey": "e9dfb67f-241d-4f02-8b0b-945bbf4adfa1",
  "createdAt": "2025-12-19T10:35:00Z",
  "message": "Transaction processed successfully"
}
```

# Debit example (remove money)
curl -X 'POST' \
  'http://localhost:8080/transactions' \
  -H 'accept: */*' \
  -H 'Content-Type: application/json' \
  -d '{
  "walletId": "7bdea023-8eb2-4fb6-bd1e-9892804963d3",
  "amount": 2000,
  "type": "DEBIT",
  "idempotencyKey": "8e34898b-3684-4d5c-9255-45814017b5db",
  "description": "ATM withdrawal"
}'
```

**Response:**
```json
{
  "transactionId": "d5ad9105-e7e8-4b72-957e-7659ef7d1ab1",
  "walletId": "7bdea023-8eb2-4fb6-bd1e-9892804963d3",
  "amount": 2000,
  "type": "DEBIT",
  "idempotencyKey": "8e34898b-3684-4d5c-9255-45814017b5db",
  "createdAt": "2025-12-19T16:54:26.924486Z",
  "message": "Transaction processed successfully"
}
```

**Rules:**
- Debits cannot make balance negative (throws `InsufficientBalanceException`)
- Duplicate `idempotencyKey` returns existing transaction without re-applying

---

### 4. Transfer Between Wallets
**POST** `/transfers`

```bash
curl -X 'POST' \
  'http://localhost:8080/transfers' \
  -H 'accept: */*' \
  -H 'Content-Type: application/json' \
  -d '{
  "fromWalletId": "a1807598-ec6a-4efd-8aed-3ab69bc04ab0",
  "toWalletId": "66807bbe-e07f-465b-bd3e-aaf14fd6c67b",
  "amount": 500,
  "idempotencyKey": "8dd28d9b-898c-4e8c-a686-a662be890054",
  "description": "Payment for services"
}'
```

**Response:**
```json
{
  "transactionId": "b5f117ff-1398-4b49-815a-f3e65046dc64",
  "walletId": "a1807598-ec6a-4efd-8aed-3ab69bc04ab0",
  "amount": 500,
  "type": "TRANSFER",
  "idempotencyKey": "8dd28d9b-898c-4e8c-a686-a662be890054",
  "createdAt": "2025-12-19T13:09:19.527242Z",
  "message": "Transfer successful"
}
```

**Features:**
- Atomic operation - both debit and credit succeed or both fail
- Pessimistic locking prevents race conditions
- Deadlock prevention via ordered locking
- Idempotency support

---

## Testing Examples

### Test Scenario 1: Insufficient Balance
```bash
curl -X POST http://localhost:8080/wallets \
  -H "Content-Type: application/json" \
  -d '{"initialBalance": 3000}'

# Try to debit ₦50 (should fail)
curl -X 'POST' \
  'http://localhost:8080/transactions' \
  -H 'accept: */*' \
  -H 'Content-Type: application/json' \
  -d '{
  "walletId": "7bdea023-8eb2-4fb6-bd1e-9892804963d3",
  "amount": 5000,
  "type": "DEBIT",
  "idempotencyKey": "8013a55d-eb28-4a24-bdda-b7c60813c10c",
  "description": "test-insufficient-001"
}'
```

**Expected:** `400 Bad Request` with message about insufficient balance

---

**Response:**
```json
{
  "status": 400,
  "message": "Insufficient balance in wallet 7bdea023-8eb2-4fb6-bd1e-9892804963d3. Required: 5000, Available: 3000",
  "timestamp": "2025-12-19T17:01:41.670710Z"
}
```

### Test Scenario 2: Idempotency
```bash
# Send same transaction twice
curl -X 'POST' \
  'http://localhost:8080/transactions' \
  -H 'accept: */*' \
  -H 'Content-Type: application/json' \
  -d '{
  "walletId": "7bdea023-8eb2-4fb6-bd1e-9892804963d3",
  "amount": 5000,
  "type": "CREDIT",
  "idempotencyKey": "4e79f5f5-e6bd-45e3-8a80-b5663a8436f6",
  "description": "duplicate-test-001"
}'


**Expected:** Second request returns existing transaction, balance only increases once

**Response:**
```json
{
  "transactionId": "a72e2d85-0e27-44ad-8766-97d4eec0582d",
  "walletId": "7bdea023-8eb2-4fb6-bd1e-9892804963d3",
  "amount": 5000,
  "type": "CREDIT",
  "idempotencyKey": "4e79f5f5-e6bd-45e3-8a80-b5663a8436f6",
  "createdAt": "2025-12-19T17:06:32.992786Z",
  "message": "Transaction already processed (idempotent)"
}
```

---

### Test Scenario 3: Atomic Transfer
```bash
# Create two wallets
WALLET_A:
curl -X 'POST' \
  'http://localhost:8080/wallets' \
  -H 'accept: */*' \
  -H 'Content-Type: application/json' \
  -d '{
  "initialBalance":10000
}'

WALLET_B:

curl -X 'POST' \
  'http://localhost:8080/wallets' \
  -H 'accept: */*' \
  -H 'Content-Type: application/json' \
  -d '{
  "initialBalance":0
}'

# Transfer ₦50 from A to B
curl -X POST http://localhost:8080/transfers \
  -H "Content-Type: application/json" \
  -d "{
    \"fromWalletId\": \"$WALLET_A\",
    \"toWalletId\": \"$WALLET_B\",
    \"amount\": 5000,
    \"idempotencyKey\": \"atomic-test-001\"
  }"

# Verify balances
curl http://localhost:8080/wallets/$WALLET_A  # Should show 5000
curl http://localhost:8080/wallets/$WALLET_B  # Should show 5000
```

---

## Error Handling

All errors return structured JSON responses:

```json
{
  "status": 400,
  "message": "Insufficient balance in wallet abc-123. Required: 5000, Available: 2000",
  "timestamp": "2025-12-19T10:45:00Z"
}
```

### Error Codes
- `400` - Bad Request (validation errors, insufficient balance)
- `404` - Not Found (wallet doesn't exist)
- `409` - Conflict (duplicate idempotency key)
- `500` - Internal Server Error

---

## Configuration

### Change Database Credentials
Edit `src/main/resources/application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/wallet_db
    username: your_username
    password: your_password
```

### Change Server Port
```yaml
server:
  port: 8081
```

---

### Docker (Optional)
### Prerequisites

1. Docker and Docker Compose installed
2. .env file configured
3. Dockerfile present

### Step-by-step build and run

Step 1: Create/verify .env file
Create a .env file in the project root:

Step 2: 
Build images and start containers
docker compose up -d --build

### View all logs
docker compose logs -f

### View only server logs
docker compose logs -f server

### View only database logs
docker compose logs -f postgres

Troubleshooting

##If containers don't start:

### Check logs for errors
docker compose logs

### Rebuild from scratch
docker compose down -v
docker compose up -d --build
---


## Technical Highlights

### Pessimistic Locking
```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT w FROM Wallet w WHERE w.id = :id")
Optional<Wallet> findByIdForUpdate(UUID id);
```
Prevents concurrent modifications during critical operations.

### Optimistic Locking
```java
@Version
private Long version;
```
Detects concurrent updates and triggers retry logic.

### Deadlock Prevention
```java
// Lock wallets in consistent order
UUID firstId = fromId.compareTo(toId) < 0 ? fromId : toId;
UUID secondId = fromId.equals(firstId) ? toId : fromId;
```

### Idempotency
```java
@Column(unique = true)
private String idempotencyKey;
```
Database enforces uniqueness; duplicate requests are gracefully handled.

---

## Author

**Loveth Ifunanya Ukeachusim**  
Senior Backend Engineer  
[GitHub](https://github.com/ukeloveth) | [LinkedIn](https://www.linkedin.com/in/loveth-ifunanya-622845223/)

---

**Note:** This implementation follows production-ready patterns and is suitable for real-world applications. All transactions are atomic, idempotent, and safe under concurrent access.