# deploy

Production stack for the API on a single VPS (Hetzner Cloud). The admin runs on Vercel and the customer web app on GitHub Pages; see the [production guide](../docs/production.md).

| File | Purpose |
| --- | --- |
| [`cloud-init.yml`](./cloud-init.yml) | User data for a fresh Ubuntu server: Docker, `deploy` user, SSH keys only, firewall (22, 80, 443), fail2ban, automatic security updates, 2 GB swap and the daily backup cron |
| [`compose.yml`](./compose.yml) | PostgreSQL 18, the API image and Caddy |
| [`Caddyfile`](./Caddyfile) | HTTPS with automatic Let's Encrypt certificates for `API_HOST`, proxying to the API |
| [`backup.sh`](./backup.sh) | `pg_dump` into `backups/`, keeping 14 days (`BACKUP_RETENTION_DAYS`) |
| [`.env.example`](./.env.example) | Template of the server's `.env` (secrets never leave the server) |

On the server everything lives in `/opt/keepcard`. Deploys copy `compose.yml`, `Caddyfile` and `backup.sh` there and run `docker compose up -d`.

PostgreSQL is not published to the internet; only Caddy listens on ports 80 and 443.

## Restore a backup

```bash
cd /opt/keepcard
gunzip -c backups/keepcard-<timestamp>.sql.gz | docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U keepcard keepcard
```

The dump drops and recreates every object, so the database ends up exactly as it was at backup time.
