# Google sign-in setup

## Google Cloud configuration

1. In Google Cloud Console, create an OAuth client with application type **Web application**.
2. Add the exact browser origins that serve TREK TOEIC to **Authorized JavaScript origins**. For local development, this is commonly `http://localhost:4200`; add staging and production origins separately.
3. Copy the web client ID. Configure it as `GOOGLE_CLIENT_ID` for the backend and keep it the same across frontend and backend. The frontend reads the public ID from `GET /auth/google/config`; never place a client secret in Angular or commit credentials.

## Backend and browser requirements

- Set `GOOGLE_CLIENT_ID` in the backend environment. The application property defaults to an empty value, which disables Google authentication until configured.
- The backend must be able to fetch Google's public signing keys from `https://www.googleapis.com/oauth2/v3/certs`. The verifier caches keys according to Google's `Cache-Control` header and validates the RS256 signature, issuer, audience, expiration, issue time, optional not-before time, subject, and verified email. It does not call Google's `tokeninfo` endpoint.
- Keep Redis and the existing SMTP email configuration available. If a verified Google email already belongs to a different TREK TOEIC account, the backend sends a six-digit OTP to that account's existing email. The OTP is stored hashed in Redis for five minutes and has a five-attempt limit.
- Run database migrations `V44__add_google_account_identity.sql` and `V45__case_insensitive_account_email_uniqueness.sql` before deploying the new backend. V44 permits null phone/password for Google-only accounts and creates unique provider-subject and account-provider constraints. V45 adds case-insensitive email uniqueness; resolve any existing email collisions that differ only by letter case before applying it.
- The browser calls `GET /auth/csrf` before `POST /auth/google` or `POST /auth/google/link/verify`. Successful sign-in reuses the existing HttpOnly access and refresh cookies.

## Local verification

Set `GOOGLE_CLIENT_ID` in the backend process environment, then run:

```powershell
cd Backend
./mvnw.cmd -Dfile.encoding=UTF-8 "-Dtest=GoogleCredentialVerifierTest,AuthServiceGoogleLoginTest,GoogleAccountLinkServiceTest,AuthControllerTest,AuthServiceTest" test

cd ../Frontend/trektoeic
npm test -- --watch=false --include='**/google-identity.service.spec.ts' --include='**/google-link.component.spec.ts' --include='**/login.component.spec.ts'
npm run build
```

The Google sign-in button loads Google's official Identity Services script from `https://accounts.google.com/gsi/client`. Test the real sign-in and email-link flow with an OAuth client authorized for the origin you are using.
