# Staging database and cache on EC2

The staging Compose stack runs PostgreSQL with pgvector and Redis next to the Backend. Both services are reachable only on the Compose network; their ports are not published on the EC2 host.

Before the first Backend staging deployment, create `/opt/trektoeic/postgres.env` on EC2:

```env
POSTGRES_DB=trek_toeic_db
POSTGRES_USER=postgres
POSTGRES_PASSWORD=<same value as DB_PASSWORD in backend.env>
```

Protect the file with `sudo chown root:root /opt/trektoeic/postgres.env` and `sudo chmod 600 /opt/trektoeic/postgres.env`. In `/opt/trektoeic/backend.env`, set `DB_HOST=postgres` and `REDIS_HOST=redis`; the deployment verifies both hostnames and that the database name, username, and password match without printing credential values. The staging Redis service has no password because it is isolated on the private Compose network; keep its port unpublished.

PostgreSQL data lives in the named volume `trektoeic-staging-pgdata`, so replacing containers does not delete the database. The PostgreSQL image applies `POSTGRES_*` initialization variables only when that volume is first created. Back up the volume before destructive maintenance, and do not remove it to troubleshoot a container restart.

Redis append-only data lives in the named volume `trektoeic-staging-redisdata`. Backend CD starts PostgreSQL and Redis, waits for both health checks, then updates the Backend container.

## MinIO

Create `/opt/trektoeic/minio.env` on EC2 with root credentials matching `MINIO_ACCESS_KEY` and `MINIO_SECRET_KEY` in `backend.env`:

```env
MINIO_ROOT_USER=<same value as MINIO_ACCESS_KEY>
MINIO_ROOT_PASSWORD=<same value as MINIO_SECRET_KEY>
```

Protect the file with `sudo chown root:root /opt/trektoeic/minio.env` and `sudo chmod 600 /opt/trektoeic/minio.env`. Set `MINIO_ENDPOINT=http://minio:9000` for Backend-to-object-storage traffic. The Compose service uses PGSTY Silo, a maintained MinIO fork, because anonymous pulls of the upstream MinIO Quay image now return 401. It preserves the S3 API, `MINIO_*` settings, and on-disk data format. Data stays in `trektoeic-staging-miniodata`; only S3 API port 9000 is published, and Console port 9001 stays private.

For public object links, set `MINIO_PUBLIC_URL=http://54.251.167.234:9000/trek-toeic` and allow inbound TCP 9000 in the EC2 security group. On startup, the Backend attempts to create the configured bucket and apply its public-read policy. MinIO is not migrated from the old `172.31.16.195:9000` endpoint; copy existing objects separately if they need to be retained.

## LiveKit

LiveKit runs in the staging Compose stack. No separate LiveKit env file is needed: Backend CD generates `/opt/trektoeic/livekit.yaml` from the LiveKit values in `backend.env` and protects it with mode `600`. Keep these values in `backend.env`:

```env
LIVEKIT_URL=ws://54.251.167.234:7880
LIVEKIT_API_KEY=<your-livekit-api-key>
LIVEKIT_API_SECRET=<your-livekit-api-secret>
LIVEKIT_WEBHOOK_SECRET=<your-livekit-webhook-secret>
```

`LIVEKIT_URL` is the public WebSocket URL sent to browsers. Backend API calls use `http://livekit:7880` inside Compose. Allow inbound TCP 7880 and 7881, plus UDP 7882, in the EC2 security group. The API key and API secret sign client tokens and validate webhook events; `LIVEKIT_WEBHOOK_SECRET` remains in the existing app env for compatibility and is not the credential LiveKit server uses for webhook signing.

SMTP, Muse, Cohere, and SePay are external services/APIs and do not need Compose containers.
