# Production deployment through GitHub Actions and AWS Systems Manager

Deploy in order: merge Backend to `main` and wait for Backend CI/CD to finish;
then merge Frontend to `main` and wait for Frontend CI/CD. Frontend CD checks
that the Backend container is healthy before replacing the current Frontend.
Both workflows publish the short commit SHA and `latest` to GHCR, then deploy
the exact SHA image through SSM and the production Compose file. Deployments
are serialized per repository and reject a commit that is no longer the head
of `main`. A failed health check restores the previous image tag and waits for
the restored container to become healthy.

## GitHub repository variables

Configure these variables in both the Backend and Frontend repositories unless
the documented default applies:

- `AWS_REGION`: AWS region; defaults to `ap-southeast-1`.
- `AWS_ROLE_TO_ASSUME`: ARN of `TrekToeicDeployRole`; its trust policy must
  allow GitHub Actions OIDC from the matching repository and `main` branch.
- `AWS_EC2_INSTANCE_ID`: production SSM instance ID; defaults to
  `i-023fa1ed531c6d2cc`.
- `GHCR_PULL_SECRET_ARN`: Secrets Manager ARN for a JSON secret containing
  `{"username":"...","token":"..."}`. The token should have read-only
  access to the two GHCR packages.

Set `BACKEND_ENV_FILE` in both repositories only to override its default
`/opt/trektoeic/backend.env`; the Compose file must be beside that env file.

The GitHub OIDC role needs permission to send and inspect SSM commands for the
configured instance. The EC2 instance must be an online SSM managed node, have
Docker Compose v2, AWS CLI and `jq`, and have an instance profile that permits
reading the GHCR pull secret. Do not put the pull token or production env file
in GitHub Actions variables, command output, or the repository.

## Production readiness gate

Create `/opt/trektoeic/backend.env` on EC2 from `backend.env.example` and replace
all sample values before deploying. This is the single production Backend
environment file: Compose uses it with `env_file` to pass application settings
into the container. The image tags are supplied separately by the deployment
workflow. Compose overrides only `SPRING_PROFILES_ACTIVE=prod`; database, Redis,
SMTP, MinIO, CORS, LiveKit, SePay and other application settings stay in
`backend.env`. The existing production profile targets external DB, Redis and
MinIO endpoints, so the production Compose file does not replace those hosts
with local service names.

Install [docker-compose.prod.yml](docker-compose.prod.yml) beside the env file
at `/opt/trektoeic/docker-compose.prod.yml` as part of the first EC2 setup. Both
CD workflows fail closed if either file is missing.

Backend CD validates the production settings before replacing the current
container. It rejects sample hosts, local URLs and sandbox payment URLs. Keep
the file readable by SSM and Docker, and restrict its permissions on EC2.

PostgreSQL, Redis and MinIO must be reachable from EC2. The Spring Actuator
health check runs inside the Backend container, so port 8080 is not published
on the EC2 host. It includes configured DB/Redis health indicators; Backend CD
also checks MinIO's live endpoint from inside the Backend container.
`CORS_ALLOWED_ORIGINS`, `WEBAUTHN_RP_*`, public MinIO, LiveKit and payment
callback URLs must point to the production host.

The production Compose file is [docker-compose.prod.yml](docker-compose.prod.yml).
It connects both applications to the shared external `trektoeic-net` bridge
network; Backend has the `trektoeic-backend` network alias for Nginx. Backend CD
creates this network if needed. Nginx forwards `/api/` to the alias and forwards
WebSocket upgrade headers. The Frontend is published on host port 80; port 8080
is only reachable inside Docker. Terminate HTTPS at the production load balancer
or another configured TLS proxy.

## AWS EC2 demo deployment

Use the staging workflows as the demo pipeline while production setup is out of
scope. Backend and Frontend demo workflows run automatically on pushes to
`develop`; each runs its own verification/build before deploying. Deploy
Backend first, then Frontend; Frontend CD checks that the demo Backend is
healthy. Both workflows also support manual dispatch from `develop`.

The demo uses separate containers and a separate `trektoeic-staging-net`
network. Frontend listens on host port 8081 and proxies `/api/` to the demo
Backend; Backend port 8080 is not published on the host. Allow inbound TCP 8081
in the EC2 Security Group, then browse to
`http://<EC2-public-IPv4>:8081`.

Both workflows use `/opt/trektoeic/backend.env` by default; set
`BACKEND_STAGING_ENV_FILE` in both repositories only if the file is elsewhere.
The file must already exist on EC2. Demo configuration requires
`SPRING_PROFILES_ACTIVE=prod`, `SEPAY_ENV=sandbox`, reachable DB/Redis/MinIO
services, and a JWT secret of at least 32 characters. The demo uses whichever
DB and object storage endpoints this env file names, so use demo data if you
need to keep it separate from other environments.

To enable MoMo Sandbox, add `MOMO_ENV=sandbox`, `MOMO_PARTNER_CODE`,
`MOMO_ACCESS_KEY`, and `MOMO_SECRET_KEY` to that EC2 env file. Keep the default
Sandbox API URLs unless MoMo instructs otherwise. Set `MOMO_REDIRECT_URL` to
the public demo Frontend `/payment/result` route and `MOMO_IPN_URL` to
`https://<public-host>/api/v1/payment/momo/ipn`. MoMo IPN must reach the Backend
over public HTTPS; the demo HTTP IPv4 URL alone is not sufficient. Use a domain
with TLS or a stable HTTPS tunnel that forwards the IPN path to the staging
Frontend's `/api/` proxy. Never put MoMo credentials in GitHub repository
variables or the Angular app.

PayOS currently has no separate sandbox, so enabling it uses PayOS's production
API and can create real payment links. To enable it, set `PAYOS_CLIENT_ID`,
`PAYOS_API_KEY`, and `PAYOS_CHECKSUM_KEY` in the EC2 backend env file. Set
`PAYOS_RETURN_URL` and `PAYOS_CANCEL_URL` to the public Frontend routes, and
configure the PayOS channel webhook as `https://<public-host>/api/v1/payment/payos/webhook`.
The Backend verifies the webhook signature and matches the order code, payment
link, and exact amount before marking the enrollment paid. Keep the credentials
only in the server environment.

Both repositories need these variables: `AWS_REGION`, `AWS_ROLE_TO_ASSUME`,
`EC2_INSTANCE_ID`, and `GHCR_PULL_SECRET_ARN`. Keep the existing variable name
`EC2_INSTANCE_ID`; the demo workflows read it directly. The OIDC role trust
policy must allow the `develop` ref in each repository. The EC2 instance must
be an online SSM managed node with Docker Compose v2, AWS CLI, `jq`, and an
instance profile that can read the GHCR pull secret.

This demo pipeline does not deploy from `main`; the production workflows remain
manual and retain their production configuration checks.

## Production deployment

Production CD is intentionally manual while staging is being prepared. Once
production env values and domain/TLS routing are ready, set
`ENABLE_PRODUCTION_DEPLOY=true` in each repository and run its production CD
workflow from `main`. Backend CD verifies production settings and health before
Frontend CD. Database migrations are not automatically rolled back with a
container image; keep schema changes backward-compatible across releases.
