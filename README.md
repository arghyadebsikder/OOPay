# OOPay

An academic digital wallet built with Java 21, Spring Boot 4.1.2, Thymeleaf, Spring Security, Spring Data JPA and Flyway. All funds are simulated. No real payment gateway, bank, SMS service or card information is used.

## Run

Install Java 21 and Maven 3.9 or later. On Windows:

```powershell
./scripts/bootstrap.ps1  # only if Maven is not installed
./run.ps1
```

Open http://localhost:8080. The default `demo` profile uses a persistent H2 database in `.data/oopay`. Fonts, icons, charts and the camera QR library are served locally. The Windows script uses a local socket directory to avoid a Windows Java temporary-path issue.

The launcher checks `JAVA_HOME` and automatically finds a compatible installed JDK if it points to Java 17 or another unsupported version. It checks your `.jdks` folder and common installation directories, preferring Java 21. It does not change permanent Windows environment settings. Run `./run.ps1 -Check` to show the selected Java and Maven versions, or supply `-JavaHome 'C:\path\to\jdk-21'` explicitly.

On other systems:

```sh
mvn spring-boot:run
```

| Role | Mobile | Password | Payment PIN |
|---|---|---|---|
| Customer | 01700000001 | PIN only | 12345 |
| Customer | 01700000002 | PIN only | 12345 |
| Customer with active loan | 01700000003 | PIN only | 12345 |
| Customer | 01700000004 | PIN only | 12345 |
| Admin | 01700000005 | DemoPass123! | 12345 |
| Customer | 01700000006 | PIN only | 12345 |
| Merchant | 01700000007 | PIN only | 12345 |

Customers and merchants sign in with their mobile number and 5-digit PIN. Only admins use passwords. Migration V4 converts the old auditor demo into the fifth customer and links the merchant login to North End Coffee. Existing transaction records are preserved.

Registration uses an on-screen demo OTP (`123456`, configurable by the admin). These credentials are deliberately public classroom fixtures.

## PostgreSQL and Supabase

For local PostgreSQL, run `docker compose up -d`, then `./run.ps1 -Profile local`. The local profile uses `localhost:5432/oopay`, user `oopay`, and the development password configured in `compose.yaml`.

For Supabase, use the session pooler JDBC connection and supply:

```powershell
$env:DB_URL = 'jdbc:postgresql://YOUR-SESSION-POOLER:5432/postgres?sslmode=require'
$env:DB_USER = 'postgres.YOUR_PROJECT_REFERENCE'
$env:DB_PASSWORD = 'YOUR_DATABASE_PASSWORD'
$env:APP_BASE_URL = 'https://YOUR_APPLICATION_HOST'
./run.ps1 -Profile supabase
```

The Supabase profile requires HTTPS because its session cookie is secure. Spring handles authentication; Supabase Auth is not used. Flyway creates the schema, sample data and PostgreSQL row-level-security rules with no public policies. Use the database owner connection. The connection pool is limited to five connections. No Supabase credentials were provided during implementation, so a live Supabase connection has not been verified.

Build an executable JAR with `mvn package`; run it with `java -jar target/oopay-1.0.0.jar`. A multi-stage Dockerfile is included. Set `SPRING_PROFILES_ACTIVE=supabase` and the environment variables above when deploying. Sites hosting cannot execute this JVM application.

## Features

- Registration, demo verification, BCrypt passwords and PINs, role-based login, password/PIN changes, login history, lockouts and idle-session warning.
- Dashboard with hidden balance, service shortcuts, recent activity, charts and limits.
- Shared details → review → PIN → success flows for sending money, adding funds, recharge, merchant payments, bills, education and loan repayment.
- Double-entry ledger, deterministic row-lock order, idempotency keys, fee strategies and transaction limits. Failed payment attempts remain visible without moving funds.
- HTML/PDF receipts with immutable snapshots, demo seals, QR verification and a public verification page that omits names.
- Server-side transaction filtering, sorting, paging, CSV export and PDF statements.
- Static/dynamic merchant QR, personal receive QR, checksum validation, camera scanning, image upload and text fallback. Camera access requires localhost or HTTPS.
- Loan applications, EMI calculation, amortization schedules, admin approval/disbursement, installments, early settlement and daily overdue fees.
- Admin users/accounts, audited adjustments and reversals, partner catalogs, fee rules, loan products, settings, reports, ledger check and audit exports. Only admins have administrative access.

## Architecture and OOP walkthrough

Controllers call services; services use repositories. `Account` encapsulates its balance behind `debit` and `credit`. Immutable `Money`, `MobileNumber` and `AccountNumber` validate their values. No Lombok is used.

```mermaid
classDiagram
    TransactionHandler <|.. AbstractTransactionHandler
    AbstractTransactionHandler <|-- SendMoneyHandler
    AbstractTransactionHandler <|-- RechargeHandler
    AbstractTransactionHandler <|-- BillPaymentHandler
    AbstractTransactionHandler <|-- EducationPaymentHandler
    AbstractTransactionHandler <|-- MerchantPaymentHandler
    AbstractTransactionHandler <|-- LoanRepaymentHandler
    HandlerRegistry --> TransactionHandler
    AbstractTransactionHandler --> PaymentEngine
    PaymentEngine --> FeeService
    FeeService --> FeePolicy
    FeePolicy <|.. FlatFee
    FeePolicy <|.. PercentFee
    FeePolicy <|.. SlabFee
    PaymentEngine --> ReceiptService
    PaymentEngine --> TransactionCompletedEvent
    TransactionCompletedEvent --> PaymentEventListener
```

For a two-minute viva, open `SendMoneyHandler`, then `AbstractTransactionHandler.process`. The template method locks accounts, reuses an earlier idempotent result, validates, checks limits, computes the fee, moves money, writes a receipt and publishes an event. The handler registry demonstrates polymorphism; fee policies demonstrate Strategy; the event listener demonstrates Observer. Receipt snapshots use a Builder. BillProvider and OperatorDetector demonstrate replaceable interfaces.

```mermaid
erDiagram
    users ||--o| accounts : owns
    accounts ||--o{ transactions : sends_or_receives
    transactions ||--|{ ledger_entries : records
    accounts ||--o{ ledger_entries : balances
    transactions ||--o| receipts : snapshots
    users ||--o{ contacts : saves
    users ||--o{ notifications : receives
    users ||--o{ login_history : authenticates
    users ||--o{ audit_logs : acts
    users ||--o{ loans : applies
    loan_products ||--o{ loans : defines
    loans ||--o{ loan_installments : schedules
    operators ||--o{ recharge_packages : offers
    institutions ||--o{ fee_types : defines
    billers ||--o{ bill_payments : receives
    institutions ||--o{ education_payments : receives
```

## Verification

```powershell
./run.ps1 -Test
```

Tests cover money precision, fee strategies, CRC vectors, EMI rounding, transfers, duplicate submissions, concurrent payments, insufficient balances, PIN blocking, reversals, loans, ledger conservation, public/customer/admin page rendering, CSRF and role/receipt access controls. Tests use a separate in-memory database.

Logs rotate daily and are retained for 14 days: `logs/app.log`, `logs/transactions.log`, `logs/error.log`. Error pages include a request reference.

## Showcase

1. Sign in as customer 1; reveal the balance.
2. Send to `01700000002`; enter PIN `12345`; open and download the receipt.
3. Recharge, fetch a bill, pay an institution, and try a merchant QR.
4. Apply for a loan from an eligible wallet.
5. Sign in as admin in a separate browser session; inspect transactions and ledger entries, decide a loan, and filter audit events.
6. Run the ledger check. Sign in as the merchant to inspect the merchant wallet and receive QR.

## Scope notes

The optional Bangla toggle, request-money feature and tamper-evident audit hash chain are not implemented. Loan transaction reversals are deliberately unavailable: correcting them requires changing the corresponding loan schedule as well as the ledger. Seed receipt numbers use the unique transaction ID suffix rather than a sequential six-digit counter. The seed institutions can be edited to add your own university. Live Supabase, physical-phone camera scanning and production hosting require the relevant environment and have not been exercised here.


## Interface and document preferences

The profile button opens a menu with a red logout action, profile/security link, receive QR and Light/Dark/Auto appearance. Appearance is remembered on the current device. Desktop pointers use a sky-blue arrow; touch devices retain normal touch interaction. Lists show up to ten real page numbers, previous/next, first/last and a page jump. Tables and loan-card lists that previously displayed all rows are paged in the browser; transaction/audit pages remain paged on the server.

Payment confirmations show a blurred full-page overlay for at least 1.2 seconds. The request starts immediately and the result is shown only after the server responds; slow connections can take longer. Do not retry a payment after a network failure without checking history.

Receive QR codes can include an amount up to BDT 50,000. The sender's server-side review uses the encoded amount. A QR is a payment request, not proof that funds were received.

PDF receipts/statements and financial CSV exports use the downloading user's **full account number** as the password. CSVs are delivered in AES-encrypted ZIPs (use a current compatible archive reader such as 7-Zip if the operating system's built-in ZIP viewer cannot open AES archives). Account numbers are discoverable identifiers, so this is the requested convenience protection, not a strong secret. QR images stay unencrypted so recipients can scan them. Download names include date/time in Asia/Dhaka.

Admin reason/remark suggestions are kept in that browser's local storage, scoped to the admin's account number and field, with up to twelve remembered values. Explanations are remembered when you finish editing a field or submit its form. They are not synchronized across devices. No passwords or PINs are included in suggestions.

Google sign-in is optional. Create a wallet with a PIN first, then link Google from Profile & settings after confirming that PIN. Later use Continue with Google. Google accounts are matched by their verified provider subject, never automatically by an editable email address. Admins continue to use passwords. See the Google setup section in [host.md](host.md).
