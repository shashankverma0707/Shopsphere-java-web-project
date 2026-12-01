# ShopSphere hardening patch

This overlay targets your existing repository and Java package `com.ecommerce`:
https://github.com/shashankverma0707/Shopsphere-java-web-project

## Apply the patch
1. Download this ZIP.
2. Extract it directly over the root of your cloned repository, preserving folder paths and allowing file replacement.
3. Review `git diff`; the default `main` branch is not changed by this archive.
4. Back up your existing MySQL database.
5. For a fresh database, execute the replacement `database/schema.sql`.
6. For an existing database, execute `database/hardening-migration.sql` once instead.
7. Build with `mvn clean test package`.

## Added hardening
- CSRF synchronizer-token filter on every unsafe HTTP method; all POST forms now include `_csrf`.
- URL authorization filter for checkout, order history, and admin routes.
- Security response headers and HttpOnly session cookies; HSTS is set only when the request is HTTPS. Set `SHOPSPHERE_COOKIE_SECURE=true` in HTTPS deployment (leave false for localhost HTTP).
- Product validation for required fields, price precision/range, stock range, and safe image URL schemes.
- Customer input validation and password length limits compatible with BCrypt.
- Complete admin product edit/create/archive UI and server-side update path; products are archived instead of physically deleted so historical order foreign keys remain valid.
- HikariCP pool with bounded pool size, validation/timeout settings, and application-shutdown cleanup.
- Checkout re-reads prices and stock under `SELECT ... FOR UPDATE`, locks product IDs in stable order, and commits order, items, stock deduction, payment record, and event in one transaction.
- Order status state machine and audit events; administrator can advance/cancel valid states.
- Checkout dispatches a meaningful asynchronous PLACED → PROCESSING operation and does not block on `Future.get()`.
- JUnit unit tests and opt-in MySQL JDBC integration tests for checkout, stock conflicts, and access policy.

## Database integration tests
Use a **disposable test database**, not your regular development data. Execute `database/schema-test.sql` to create and seed the separate `shopsphere_test` schema, then set:

**PowerShell**
```powershell
$env:ECOM_TEST_DB_URL="jdbc:mysql://localhost:3306/shopsphere_test?useSSL=false&serverTimezone=UTC"
$env:ECOM_TEST_DB_USER="root"
$env:ECOM_TEST_DB_PASSWORD="your-test-password"
mvn test
```

The integration tests are skipped when `ECOM_TEST_DB_URL` is absent. Unit tests still run. The tests truncate the tables they own, so never point this variable at your normal database.

## Payment boundary
The project now records payment method/status and supports Cash on Delivery. It deliberately does **not** pretend to charge a card. The `PaymentGateway` interface is the provider boundary for a future Razorpay/Stripe adapter. Live online payment requires a merchant account, server-side signature/webhook verification, HTTPS, idempotency keys, and provider credentials configured as secrets. Never store raw card numbers or CVVs.

## Notes before deployment
This is still an academic project. Before exposing it publicly, configure HTTPS, secure cookies (`Secure` flag at the reverse proxy / deployment), SMTP/notification delivery, login rate limiting, CSRF testing on all form routes, secrets management, database least-privilege credentials, backups, and a real payment provider. Review CSP if you add scripts or image hosts.
