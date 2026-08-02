# AWS deployment — single EC2 host

The fast path. One instance, Docker Compose, nginx, optional TLS. Budget **2–3 hours** and
expect most of it to go on things unrelated to your code: security groups, memory, CORS.

> **Deploy at the start of your last work block, not the end.** A deployed 80%-complete app
> beats an undeployed 100% one, and the failure modes here are all discovered by trying.

---

## 1. Launch the instance

| Setting | Value | Why |
|---|---|---|
| AMI | Ubuntu Server 24.04 LTS | Docker packages are current |
| Type | **t3.medium** (2 vCPU / 4 GB) | `t2.micro` cannot hold seven JVMs + MySQL + Mongo. It will OOM. |
| Storage | 30 GB gp3 | Docker images alone take ~8 GB |
| Key pair | create and download the `.pem` | you need it for SSH and for the CD workflow |

**Security group inbound rules:**

| Port | Source | Purpose |
|---|---|---|
| 22 | your IP only | SSH |
| 80 | 0.0.0.0/0 | HTTP |
| 443 | 0.0.0.0/0 | HTTPS |
| 8080 | 0.0.0.0/0 | gateway, for the demo and Postman |
| 8761, 15672 | your IP only | Eureka dashboard, RabbitMQ UI — show these in the demo |

Do **not** open 3306 or 27017 to the world. The databases are reachable inside the Docker
network; nothing outside needs them.

---

## 2. Install Docker

```bash
ssh -i legacyloop.pem ubuntu@<EC2_PUBLIC_IP>

sudo apt update && sudo apt upgrade -y
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
newgrp docker                    # or log out and back in

docker --version && docker compose version
```

### Add swap — do not skip this

4 GB of RAM with seven JVMs is tight, and the first `docker compose build` is the peak. Swap
turns "the build was killed" into "the build was slow".

```bash
sudo fallocate -l 4G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
free -h
```

---

## 3. Clone and configure

```bash
git clone https://github.com/<your-org>/LegacyLoop-backend.git
cd LegacyLoop-backend

cp .env.example .env
nano .env
```

Set at minimum:

```
MYSQL_ROOT_PASSWORD, MYSQL_PASSWORD, MONGO_INITDB_ROOT_PASSWORD, MONGO_APP_PASSWORD,
REDIS_PASSWORD, RABBITMQ_PASSWORD          # real passwords, not the placeholders
JWT_SECRET=$(openssl rand -base64 64)
INTERNAL_API_KEY=$(uuidgen)
ADMIN_EMAIL / ADMIN_PASSWORD               # the bootstrapped administrator
SPRING_PROFILES_ACTIVE=prod
CORS_ALLOWED_ORIGINS=http://<EC2_PUBLIC_IP>,https://your.domain
AI_PROVIDER=STUB                           # switch to GEMINI once the key is verified
```

---

## 4. Build and start

```bash
docker compose build          # 10-15 minutes on a t3.medium, once
docker compose up -d
docker compose ps
```

Watch it come up:

```bash
docker compose logs -f api-gateway
docker compose logs -f auth-service
```

Startup order is handled by healthchecks, but the whole stack still needs about 3 minutes
before the gateway routes resolve. `503 LL-GEN-009` in the first two minutes is normal.

Verify:

```bash
curl http://localhost:8080/actuator/health           # {"status":"UP"}
curl http://<EC2_PUBLIC_IP>:8761                     # Eureka lists 5 instances
```

---

## 5. Seed the demo data

Register your demo users through the API first (the passwords must be BCrypt hashed by the
application), then:

```bash
docker exec -i ll-mysql mysql -ulegacyloop -p legacyloop_core \
  < scripts/sql/seed-demo-data.sql

docker exec -i ll-mongodb mongosh legacyloop_feed \
  -u legacyloop -p '<MONGO_APP_PASSWORD>' --authenticationDatabase legacyloop_feed \
  < scripts/mongo/03-seed-demo-posts.js
```

Check the user ids the registrations actually produced and adjust the seed file if they
differ from the assumed order.

**Never live-register users during the demo.** It is the single most common way a
presentation stalls.

---

## 6. nginx and TLS

```bash
sudo apt install -y nginx
sudo cp deploy/nginx/legacyloop.conf /etc/nginx/sites-available/legacyloop
sudo ln -sf /etc/nginx/sites-available/legacyloop /etc/nginx/sites-enabled/legacyloop
sudo rm -f /etc/nginx/sites-enabled/default
sudo nginx -t && sudo systemctl reload nginx
```

For TLS you need a hostname. A free one works fine:

- **nip.io** — no signup at all: `http://<EC2-IP-with-dashes>.nip.io`
- **DuckDNS** — a nicer name, 2 minutes to set up

```bash
sudo apt install -y certbot python3-nginx
sudo certbot --nginx -d your.hostname
```

Certbot rewrites the config for 443 and adds the redirect. If the clock is red, **skip TLS** —
plain HTTP demos fine. Just remember that a Vercel-hosted (HTTPS) frontend cannot call an
HTTP backend: browsers block mixed content. Either both are HTTPS, or host the frontend on
the same box.

---

## 7. Frontend

Two options:

**On the same box** — build the React app into `deploy/frontend-dist` and let nginx serve it,
or run the `frontend` compose profile once that repo exists:

```bash
docker compose --profile frontend up -d
```

**On Vercel** — faster and removes a failure mode. Set `VITE_API_BASE_URL` to your backend
and add that origin to `CORS_ALLOWED_ORIGINS` in `.env`, then `docker compose up -d api-gateway`
to pick it up. Requires TLS on the backend (see mixed content above).

---

## 8. Razorpay webhooks

The webhook needs a public URL, which is exactly what you now have:

```
https://your.hostname/api/v1/payments/webhook
```

Add it in the Razorpay dashboard, subscribe to `payment.captured` and `payment.failed`, and
put the signing secret in `RAZORPAY_WEBHOOK_SECRET`. Without that secret the service refuses
every webhook by design — an unsigned webhook is an open door to free premium.

For local development use `ngrok http 8080` instead.

---

## 9. Operations

```bash
docker compose ps                          # what is running
docker compose logs -f --tail=100 <svc>    # follow one service
docker compose restart <svc>               # restart one
docker compose down                        # stop everything (volumes survive)
docker compose down -v                     # DESTROYS the databases
docker stats                               # memory, when things feel slow
```

Logs also land on the host in `./logs/<service>/`.

---

## 10. When it breaks

**A service restarts in a loop** → `docker compose logs <svc>`. Nearly always a missing `.env`
value or the database not being ready. The healthcheck dependencies handle ordering, but a
wrong password looks identical to "not ready yet".

**`Killed` during build, or a container dies silently** → out of memory. Confirm with
`free -h` and `docker stats`. Add the swap file. Failing that, drop `-Xmx` in the Dockerfiles
or run fewer services.

**Gateway returns 503 for everything** → the target service has not registered with Eureka
yet. Check `http://<IP>:8761`. Registration takes up to 30 seconds after a service starts.

**CORS errors in the browser** → `CORS_ALLOWED_ORIGINS` must contain the exact origin,
including scheme and port. Restart `api-gateway` after changing it. CORS is set in exactly
one place — the gateway. If you also add it in a service you get duplicate headers and the
browser rejects the response.

**WebSocket will not connect through nginx** → the `Upgrade` and `Connection` headers in the
`/ws` block are what make it work. Confirm you copied that block.

**Flyway "Detected applied migration not resolved locally"** → someone edited a migration
that already ran. Never edit a migration after it has been applied; add a new one.

---

## 11. Before the demo

- [ ] `docker compose ps` — every service `Up`
- [ ] Log in as each of the four roles and click through
- [ ] Upload a resume, apply, confirm the ATS score arrives
- [ ] Open two browsers, confirm a live notification
- [ ] Eureka and RabbitMQ tabs open and ready to show
- [ ] `AI_PROVIDER` set to whichever you verified working **today**
- [ ] A 3-minute screen recording of the full flow, saved locally

That last one is not pessimism. Conference wifi, an expired API quota and a cold JVM have all
ended demos that worked perfectly an hour earlier.
