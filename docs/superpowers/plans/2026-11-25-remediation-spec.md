# Backend Remediation Spec

## Security and payment requirements

- Reject missing or invalid SePay webhook credentials before checking idempotency or changing transaction/enrollment state. Never log the submitted credential.
- Permit at most one active payment transaction per enrollment across SePay and cash. Serialize checkout creation and settlement on the enrollment row. Once one payment succeeds, expire the other pending transactions.
- A pending cash transaction must not outlive its enrollment seat hold. Late payments for expired/cancelled holds go to manual review and must not silently recreate a seat after registration closes.
- Payment status and receipt responses must be authenticated and limited to the owning account or an admin. Student responses must not include admin reconciliation identity or fields that are only needed for admin reconciliation.

## Seat reservation and registration window

- A seat hold lasts at most 24 hours.
- Since `CourseClass.startDate` is a `LocalDate` with no time, this implementation closes registration at 00:00 Asia/Ho_Chi_Minh on the calendar day before `startDate`.
- A hold expires at the earlier of `createdAt + 24 hours` and the registration cutoff. Do not create a new hold at or after the cutoff.
- Close registration at the cutoff even when the class has spare seats. Existing holds can settle only before their hold expiry. After the cutoff, late money goes to manual review/refund; it must not reopen registration or automatically add a student.
- Registration closure is distinct from cancellation/manual class closure. On the class start date, a registration-closed class transitions to `IN_PROGRESS` without reopening enrollment.
- Releasing an expired hold must never change a registration-closed class back to `OPEN`.

## Attendance network requirements

- Resolve client IP from the socket address unless the socket peer is in the configured trusted-proxy CIDR list. Parse forwarded chains only in that case.
- Match configured IP ranges as real IPv4/IPv6 CIDRs; never use string-prefix matching.
