# Payment Security and Reconciliation Plan

**Goal:** Close the webhook, duplicate-settlement, and payment data exposure risks while preserving student checkout and admin reconciliation.

**Architecture:** Keep SePay and cash behind the existing payment service, but serialize all checkout and settlement decisions on the enrollment row. Separate student-facing payment views from admin reconciliation data and enforce ownership at the service boundary.

**Tech Stack:** Java, Spring Boot, Spring Security, Spring Data JPA, PostgreSQL, JUnit 5, Mockito.

**Spec:** `docs/superpowers/plans/2026-11-25-remediation-spec.md` (Security and payment requirements).

## Global Constraints

- Do not change existing payment status meanings or silently mark late funds as successful.
- Keep raw provider credentials and full personal data out of logs and student API responses.
- Use the existing transaction and repository conventions; do not add a payment framework dependency.

## Review Focus

- Missing/invalid webhook credential must not reach idempotency handling or mutate state.
- Concurrent cash/SePay initiation for one enrollment must leave no more than one active transaction.
- Concurrent settlement of different transactions for one enrollment must not record two successful payments.
- Expired/cancelled enrollment must not be reactivated by cash manual confirmation or late webhook processing.
- A student must not read another account's transaction or receipt, including reconciliation metadata.

---

### Task 1: Fail closed on webhook authentication

**Files:**
- Modify: `src/main/java/com/phungvanlong/trektoeic/payment/service/impl/PaymentServiceImpl.java`
- Test: `src/test/java/com/phungvanlong/trektoeic/payment/PaymentServiceTest.java`
- Test: `src/test/java/com/phungvanlong/trektoeic/payment/PaymentWebhookConcurrencyTest.java`

- [x] Add tests for missing and incorrect credentials and verify rejected requests do not read idempotency records or persist webhook logs.
- [x] Run the focused payment tests and confirm the new cases fail before the change.
- [x] Make webhook credential validation return an authorization error for missing, malformed, or incorrect credentials; call it before idempotency lookup and before creating a webhook log.
- [x] Compare credentials without logging or echoing them; fail startup when the required production webhook credential is absent.
- [x] Run the focused payment tests and confirm invalid requests cause no transaction, enrollment, or webhook-log writes.

### Task 2: Enforce a single active payment and one successful settlement

**Files:**
- Modify: `src/main/java/com/phungvanlong/trektoeic/payment/service/impl/PaymentServiceImpl.java`
- Modify: `src/main/java/com/phungvanlong/trektoeic/enrollment/repository/CourseEnrollmentRepository.java`
- Modify: `src/main/java/com/phungvanlong/trektoeic/payment/repository/PaymentTransactionRepository.java`
- Test: `src/test/java/com/phungvanlong/trektoeic/payment/PaymentServiceConcurrencyTest.java`
- Test: `src/test/java/com/phungvanlong/trektoeic/payment/PaymentWebhookConcurrencyTest.java`

- [ ] Add tests `cashInitReusesActiveSepayTransaction`, `sepayInitReusesActiveCashTransaction`, and `concurrentDifferentMethodsCreateOneActiveTransaction`.
- [x] Lock the enrollment before checking for an active transaction and creating either payment method; share this path between cash and SePay.
- [x] Set cash transaction expiry to the enrollment hold expiry, not an independent seven-day window.
- [ ] Add database concurrency tests proving one active transaction and one successful settlement across payment methods.
- [x] During webhook and admin settlement, lock the enrollment, route a second successful settlement to manual review, and expire sibling `PENDING` transactions after the first success.
- [x] Run the focused payment tests; full database concurrency coverage remains a follow-up.

### Task 3: Protect status and receipt endpoints

**Files:**
- Modify: `src/main/java/com/phungvanlong/trektoeic/security/config/SecurityConfig.java`
- Modify: `src/main/java/com/phungvanlong/trektoeic/payment/controller/PaymentController.java`
- Modify: `src/main/java/com/phungvanlong/trektoeic/payment/service/impl/PaymentServiceImpl.java`
- Modify: `src/main/java/com/phungvanlong/trektoeic/payment/mapper/PaymentMapper.java`
- Create: a student payment response DTO and an admin reconciliation response DTO under `payment/dto/response/`
- Test: payment service/controller tests under `src/test/java/com/phungvanlong/trektoeic/payment/`

- [x] Add tests for a non-owner transaction read and for student responses excluding PII and admin reconciliation fields.
- [x] Require authentication for transaction status, enrollment payment status, and receipt endpoints; verify ownership in the service, with an explicit admin bypass.
- [x] Return a minimal student projection; keep populated reconciliation details on the admin response path.
- [x] Status access requires an authenticated owner/admin; transaction codes are no longer public capabilities.
- [ ] Add receipt-owner and controller-level unauthenticated authorization tests.

### Task 4: Validate manual reconciliation state

**Files:**
- Modify: `src/main/java/com/phungvanlong/trektoeic/payment/service/impl/PaymentServiceImpl.java`
- Test: `src/test/java/com/phungvanlong/trektoeic/payment/PaymentServiceTest.java`

- [x] Add tests for expired and cancelled enrollment manual confirmation; existing success-idempotency behavior remains in place.
- [x] Restrict manual confirmation to eligible payment statuses and active enrollments; send late cash or expired holds to an explicit `MANUAL_REVIEW` path rather than marking them paid automatically.
- [x] Run the focused payment tests and confirm invalid settlement attempts preserve enrollment state.
