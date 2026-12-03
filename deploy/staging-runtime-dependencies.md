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
