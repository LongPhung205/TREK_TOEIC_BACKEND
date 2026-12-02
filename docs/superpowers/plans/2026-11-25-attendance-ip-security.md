# Attendance IP Validation Plan

**Goal:** Prevent spoofed forwarding headers and incorrect CIDR matching from bypassing campus network restrictions.

**Architecture:** Resolve the client IP from the direct socket peer by default. Honor forwarded headers only when the peer belongs to configured trusted proxy CIDRs, then evaluate campus allowlists with numeric IPv4/IPv6 CIDR matching.

**Tech Stack:** Java, Spring Boot, Spring Security, JUnit 5, Mockito.

**Spec:** `docs/superpowers/plans/2026-11-25-remediation-spec.md` (Attendance network requirements).

## Global Constraints

- Never trust `X-Forwarded-For` or `X-Real-IP` from an untrusted socket peer.
- Do not use string-prefix checks for CIDRs.
- Keep local/dev proxy behavior explicit through configuration rather than accepting spoofed loopback values in production.

## Review Focus

- An untrusted request cannot choose an allowed IP through a forwarded header.
- A trusted proxy chain resolves to the first untrusted client address.
- IPv4 and IPv6 CIDRs match only addresses inside the configured range.
- Invalid IP/CIDR input fails closed and does not trigger DNS resolution.
- Check-in and check-out use the same documented network policy where enforcement is enabled.

---

### Task 1: Add trusted-proxy-aware IP resolution

**Files:**
- Create: `src/main/java/com/phungvanlong/trektoeic/common/util/TrustedClientIpResolver.java`
- Modify: `src/main/java/com/phungvanlong/trektoeic/attendance/controller/TeacherAttendanceAuthController.java`
- Modify: `src/main/resources/application.properties` and environment examples for trusted proxy CIDRs
- Test: `src/test/java/com/phungvanlong/trektoeic/common/util/TrustedClientIpResolverTest.java`

- [x] Add tests `ignoresForwardedHeaderFromUntrustedPeer`, `usesForwardedChainFromTrustedProxy`, and `usesRemoteAddressWhenProxyListIsEmpty`.
- [x] Implement `String resolve(String remoteAddr, String forwardedFor, List<String> trustedProxyCidrs)`; choose the first untrusted address while walking the proxy chain from right to left.
- [x] Replace direct header parsing in attendance endpoints with the resolver.
- [x] Run resolver tests with spoofed, missing, malformed, IPv4, and IPv6 addresses.

### Task 2: Replace prefix matching with CIDR matching

**Files:**
- Modify: `src/main/java/com/phungvanlong/trektoeic/attendance/service/impl/TeacherAttendanceAuthServiceImpl.java`
- Test: `src/test/java/com/phungvanlong/trektoeic/attendance/service/TeacherAttendanceAuthServiceTest.java`

- [x] Add tests `cidr24RejectsAdjacentPrefixAddress`, `cidrAcceptsNetworkAndBroadcastBoundaryAsConfigured`, `supportsIpv6Prefix`, and `rejectsInvalidCidr`.
- [x] Replace `startsWith` matching with numeric IPv4/IPv6 CIDR matching; parsing accepts numeric literals only and fails closed on malformed input.
- [x] Ensure missing/malformed `clientIp` and malformed allowlist entries fail closed.
- [x] Run focused attendance service tests and verify check-in/check-out follow the same enforced rule.
