# Deploy — Medicamentos App

Publicação no **Ubuntu Server** com acesso externo via Cloudflare Tunnel:
[ubuntu-cloudflare-tunnel.md](./ubuntu-cloudflare-tunnel.md).

## Compose (Ubuntu + Cloudflare)

Na raiz do repositório **no Ubuntu**:

```bash
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up --build -d
docker compose -f deploy/docker-compose.yml ps
```

O serviço **`proxy`** escuta em `127.0.0.1:8088` (entrada do Tunnel).
Não é mais necessário `--profile tls`.

Teste local no servidor:

```bash
curl -sI http://127.0.0.1:8088
curl -sI http://127.0.0.1:8088/api/v1/me
```

### 502 Bad Gateway (Cloudflare)

Quase sempre: proxy parado ou Tunnel apontando para URL errada.

```bash
docker compose -f deploy/docker-compose.yml ps
curl -sI http://127.0.0.1:8088
sudo systemctl status cloudflared
```

No painel Cloudflare, o Public Hostname deve ser **HTTP** → `http://127.0.0.1:8088`
(não `8443`, não `4200`, não `https://...`).

Detalhes: [ubuntu-cloudflare-tunnel.md](./ubuntu-cloudflare-tunnel.md).

## Compose (dev Windows)

Para debug local no Windows, publique portas no `docker-compose.yml` ou use:

- Frontend direto: ajuste temporário de ports `4200:80`
- API: `8080:8080`

No Ubuntu + Tunnel, a UI usa `apiBaseUrl: '/api/v1'` (relativo).

## Auth modes

- **Test mode** (`APP_AUTH_TEST_MODE=true`): frontend sends `X-Test-User-Email`. Useful for local/demo without Google.
- **Production**: set `APP_AUTH_TEST_MODE=false` and configure Google OIDC env vars.

## Web Push (iOS)

iOS Safari requires the PWA added to the Home Screen (Safari ≥ 16.4) for Web Push.
Generate VAPID keys and set `VAPID_PUBLIC_KEY` / `VAPID_PRIVATE_KEY`.

## SC-002 check

After ≥10 successful dose pushes in a controlled run:

```sql
SELECT
  COUNT(*) FILTER (WHERE success AND sent_at <= scheduled_at + interval '1 minute') * 100.0
  / NULLIF(COUNT(*) FILTER (WHERE success), 0) AS pct_within_1min
FROM notification_log
WHERE sent_at > now() - interval '1 day';
```

See also `specs/001-medication-control/quickstart.md`.
