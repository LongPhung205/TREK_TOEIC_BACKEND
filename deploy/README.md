# EC2 image deployment

The Backend and Frontend CD workflows start only after the matching CI workflow
passes. They build images, push both `latest` and a short commit SHA to GHCR,
then deploy the exact SHA tag to EC2. A failed image health check restores the
container image that was running before deployment.

## GitHub configuration

Add these Actions repository secrets to **both** Backend and Frontend repos:

- `SSH_HOST`: EC2 public DNS name or IP
- `SSH_USER`: SSH account with permission to run Docker
- `SSH_PRIVATE_KEY`: private key for that account
- `SSH_PORT`: optional; defaults to 22

The workflow uses its short-lived `GITHUB_TOKEN` to push/pull GHCR images. Keep
the GHCR packages private or public consistently; the EC2 deploy step logs in
before pulling and logs out immediately afterward.

The Backend workflow expects a production env file on EC2 at
`/opt/trektoeic/backend.env`. Set the optional Actions variable
`BACKEND_ENV_FILE` to use another path. Create the file from
[`backend.env.example`](backend.env.example), then enter real production values
on the EC2 instance. Do not upload the env file to the repository.

## EC2 prerequisites

1. Install Docker Engine and make sure the SSH account can run `docker` without
   an interactive password prompt.
2. Create `/opt/trektoeic/backend.env` and configure its database, Redis, JWT,
   SMTP and provider credentials. `DB_HOST` and `REDIS_HOST` must be reachable
   from EC2; do not use `localhost` for RDS or a separate Redis host.
3. Set `CORS_ALLOWED_ORIGINS` to the exact public Frontend origin. Set the
   WebAuthn and public storage/LiveKit URLs to the production host names.
4. Allow inbound TCP 4200 for the Frontend. Restrict Backend TCP 8080 to trusted
   sources; Frontend API requests go through Nginx on the shared Docker network.
5. Ensure PostgreSQL schema migrations are compatible with the current release.

Each workflow creates the shared Docker network `trektoeic-net`. The Backend
container joins it with the network alias `backend`; the Frontend Nginx image
proxies `/api/` to that alias. Frontend is published on host port 4200.

The Backend image uses the 7-character short SHA from the Backend repository;
the Frontend image uses the short SHA from the Frontend repository. These tags
are independent. Both workflows also update `latest`, but EC2 deploys the SHA
tag so a release is traceable and can be rolled back to an earlier image.
