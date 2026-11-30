# Production

keep-card runs in production for about US$ 7 per month (the Hetzner server; Vercel and GitHub Pages are free), without a custom domain yet.

| Piece | Where | URL |
| --- | --- | --- |
| API + PostgreSQL | Hetzner Cloud CX23 VPS (Falkenstein), [`deploy/`](../deploy/README.md) | https://api.178-105-109-207.sslip.io |
| Admin | Vercel (Hobby, free) | https://keepcard-admin.vercel.app |
| Customer web app | GitHub Pages (free) | https://sidnei-junior.github.io/keep-card/ |

[sslip.io](https://sslip.io) resolves `api.203-0-113-10.sslip.io` to `203.0.113.10`, so Caddy gets a real Let's Encrypt certificate without buying a domain. When a domain is bought, point a DNS record at the server and change `API_HOST`.

## How deploys work

Every merge to `main` deploys what changed, only after that app's gates pass:

| Change | Workflow | Result |
| --- | --- | --- |
| `apps/api/**` | [`api.yml`](../.github/workflows/api.yml) | Image `ghcr.io/sidnei-junior/keep-card-api:<sha>` (and `latest`), copied stack, `release.sh` on the server, public health check |
| `deploy/**` | [`api.yml`](../.github/workflows/api.yml) | Same deploy, reusing the `latest` image |
| `apps/customer/**` | [`customer.yml`](../.github/workflows/customer.yml) | Release web build published to GitHub Pages |
| `apps/admin/**` | Vercel Git integration | Production deploy (pull requests get preview deploys) |

The API deploy and the Pages deploy are skipped while the `DEPLOY_HOST` / `API_HOST` repository variables are missing, so `main` stays green before the server exists.

## First-time setup

### 1. Deploy SSH key

GitHub Actions logs in to the server as `deploy` with its own key. Create it locally, without a passphrase:

```bash
ssh-keygen -t ed25519 -C keepcard-deploy -N "" -f ~/.ssh/keepcard_deploy
```

### 2. Server

1. Create a [Hetzner Cloud](https://console.hetzner.cloud/) account and a project `keep-card`.
2. Add your personal SSH public key under **Security → SSH keys** (used to log in as `root`).
3. **Add server**: type **Cost-Optimized x86 CX23** (2 vCPU, 4 GB RAM, about US$ 7.09/month with IPv4), location **Falkenstein**, image **Ubuntu 24.04**, IPv4 on, your SSH key selected. The US locations only offer the newer CPX types, about three times the price.
4. In **Cloud config**, paste [`deploy/cloud-init.yml`](../deploy/cloud-init.yml) with `DEPLOY_PUBLIC_KEY` replaced by the content of `~/.ssh/keepcard_deploy.pub`.
5. Optional, about 20% of the server price: enable **Backups** for daily server snapshots kept off the machine, on top of the daily `pg_dump`.
6. Wait a few minutes for cloud-init, then check: `ssh root@<ip> cloud-init status --wait` should print `status: done`.

### 3. Server environment

Create `/opt/keepcard/.env` from [`deploy/.env.example`](../deploy/.env.example):

```bash
ssh deploy@<ip>
cd /opt/keepcard
nano .env
chmod 600 .env
```

| Variable | Value |
| --- | --- |
| `API_HOST` | `api.<ip with dots replaced by dashes>.sslip.io` |
| `POSTGRES_PASSWORD` | `openssl rand -base64 32` |
| `JWT_SECRET` | `openssl rand -base64 48` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | The first admin account |
| `GOOGLE_CLIENT_IDS` | The Google web client id |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | `https://sidnei-junior.github.io` (the admin calls the API from its server, so it needs no CORS) |

Secrets only live in this file; GitHub never sees them.

### 4. GitHub

**Settings → Secrets and variables → Actions**:

| Kind | Name | Value |
| --- | --- | --- |
| Variable | `DEPLOY_HOST` | Server IPv4 |
| Variable | `API_HOST` | Same value as on the server |
| Variable | `GOOGLE_WEB_CLIENT_ID` | The Google web client id |
| Secret (environment `production`) | `DEPLOY_SSH_KEY` | Content of `~/.ssh/keepcard_deploy` |
| Secret (environment `production`) | `DEPLOY_KNOWN_HOSTS` | Output of `ssh-keyscan -t ed25519 <ip>` |

**Settings → Pages**: source **GitHub Actions**.

Then run the first deploys from **Actions**, re-running the latest `api` and `customer` runs on `main`, or merge any change to those apps.

### 5. Admin on Vercel

1. Sign in to [Vercel](https://vercel.com/) with GitHub and import `keep-card`.
2. **Root Directory**: `apps/admin` (the framework is detected as Next.js).
3. Environment variable `API_BASE_URL` = `https://<API_HOST>`.
4. Deploy. [`apps/admin/vercel.json`](../apps/admin/vercel.json) skips builds when a commit does not touch the admin.

### 6. Google sign-in

Add `https://sidnei-junior.github.io` to the web client's **Authorized JavaScript origins** and publish the OAuth app (see [Google sign-in](./google-sign-in.md)).

## Operations

| Task | How |
| --- | --- |
| Logs | `ssh deploy@<ip>`, `cd /opt/keepcard`, `docker compose logs -f api` |
| Roll back the API | Re-run the `api` workflow of an older commit on `main`, or on the server: `echo ghcr.io/sidnei-junior/keep-card-api:<sha> \| bash release.sh` |
| Backups | Daily at 03:30 (BRT) into `/opt/keepcard/backups`, 14 days kept; log in `backups/backup.log` |
| Restore | See [deploy/README.md](../deploy/README.md#restore-a-backup) |
| Copy a backup to your machine | `scp deploy@<ip>:/opt/keepcard/backups/<file> .` |
| Server updates | Security updates install automatically; reboot from the Hetzner console when Ubuntu asks for it |

The API uses about 300 MB of its 768 MB limit; PostgreSQL, Caddy and the OS use well under 1 GB of the 4 GB, with 2 GB of swap as a safety net. Requests from Brazil add about 200 ms of latency to Germany.
