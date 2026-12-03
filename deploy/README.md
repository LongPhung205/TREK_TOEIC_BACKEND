# AWS EC2 demo deployment

The demo workflows deploy automatically on pushes to `main`. Backend CD runs
Maven verification, publishes a short-SHA image to GHCR, and deploys it through
SSM. Frontend CD runs Angular lint/build, publishes its image, verifies that the
Backend is healthy, and then deploys the Frontend. The demo runs in separate
containers and a separate Docker network; it does not replace the production
containers.

## Website

The Frontend listens on EC2 port `8081` and proxies `/api/` to the demo Backend.
Allow inbound TCP `8081` in the EC2 Security Group, then open
`http://<EC2-public-IPv4>:8081`.

The Frontend reads runtime settings from
`/opt/trektoeic/runtime-config.json`, mounted into the container and served
without caching. The Frontend workflow creates a demo default on first deploy;
later deploys preserve manual edits. For the current public-IP demo, use:

```json
{
  "apiBaseUrl": "/api",
  "minioPublicUrl": "http://54.251.167.234:9000",
  "minioBucket": "trek-toeic"
}
```

The Frontend appends `/v1` to `apiBaseUrl`. Use the local defaults from
`src/assets/config/runtime-config.json` for local development. Update the EC2
JSON and reload the page to change runtime URLs without rebuilding the image.

## GitHub repository variables

Configure these variables in both repositories:

- `AWS_REGION`, for example `ap-southeast-1`.
- `AWS_ROLE_TO_ASSUME`, the ARN of `TrekToeicDeployRole`.
- `EC2_INSTANCE_ID`, the EC2 instance ID.
- `GHCR_PULL_SECRET_ARN`, a Secrets Manager ARN for a JSON secret with a
  read-only GHCR username and token.

The workflows keep the variable name `EC2_INSTANCE_ID`. They use
`/opt/trektoeic/backend.env` by default; set `BACKEND_STAGING_ENV_FILE` in both
repositories only if the demo env file is elsewhere. The env file must exist on
EC2 before the first Backend demo deploy.

## AWS and EC2 prerequisites

The GitHub OIDC role trust policy must allow audience `sts.amazonaws.com` and
the subject `repo:LongPhung205/TREK_TOEIC_BACKEND:ref:refs/heads/main` plus
`repo:LongPhung205/TREK_TOEIC_FRONTEND:ref:refs/heads/main`. The role needs
permission to send and inspect SSM commands for the configured instance. The
EC2 instance must be an online SSM managed node with Docker Compose v2, AWS CLI
and `jq`; its instance profile must be able to read the GHCR pull secret.

The demo env file requires `SPRING_PROFILES_ACTIVE=prod`,
`SEPAY_ENV=sandbox`, a reachable DB, Redis and MinIO, and a JWT secret of at
least 32 characters. The demo uses the DB and storage endpoints in that file,
so use demo data if they must be isolated from another environment.

## Production workflows

The existing production CD workflows remain manual and skip unless
`ENABLE_PRODUCTION_DEPLOY=true`. This keeps a push to `main` from starting the
production deployment while the demo pipeline runs automatically.
