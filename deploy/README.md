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

Este compose é o de produção: sem o Cloudflare Access na frente, a API responde
`403 ACCESS_DENIED`. Para desenvolver, veja "Desenvolvimento local" abaixo.

## Autenticação (Cloudflare Access)

O app não tem login próprio em produção. O **Cloudflare Access** pede o e-mail
antes de qualquer requisição chegar ao tunnel, e o backend **não confia só no
Access**: em toda rota, exceto `/api/v1/q/health`, ele confere o token assinado
que o Access envia no cabeçalho `Cf-Access-Jwt-Assertion`. A conferência cobre
a assinatura (chaves públicas da equipe em `<equipe>/cdn-cgi/access/certs`), o
emissor, a audiência e a validade. Sem token válido, a resposta é `403` com o
código `ACCESS_DENIED`, e a recusa vai para o log do backend (sem o token).
Assim, se a política do Access for removida ou um hostname novo do tunnel
ficar sem política, a API continua fechada.

O e-mail do usuário vem **só** do token. O cabeçalho
`Cf-Access-Authenticated-User-Email` não é assinado e é ignorado.

Depois do Access, o e-mail ainda precisa estar na whitelist do app (ou ser o
`ADMIN_EMAIL`). Quem for liberado no Access tem de ser incluído também em
**Admin → Whitelist**.

Variáveis obrigatórias no `deploy/.env` (o compose e o backend não sobem sem elas):

| Variável | Valor |
| --- | --- |
| `CF_ACCESS_TEAM_DOMAIN` | `https://<equipe>.cloudflareaccess.com` (o endereço da tela de login do Access) |
| `CF_ACCESS_AUD` | Zero Trust → Access controls → Applications → Medicamentos → Additional settings → Application Audience (AUD) Tag |

Validação depois do deploy:

```bash
# No servidor, sem passar pelo Access: a API recusa, o health responde
curl -s http://127.0.0.1:8088/api/v1/me                    # 403 ACCESS_DENIED
curl -s -H 'X-Test-User-Email: <admin>' http://127.0.0.1:8088/api/v1/me   # 403 ACCESS_DENIED
curl -s http://127.0.0.1:8088/api/v1/q/health/ready        # 200 UP
```

No navegador, pelo domínio público, o login do Access aparece e o app abre
normalmente. "Sair" chama `/cdn-cgi/access/logout`.

### Desenvolvimento local

O modo de teste (`X-Test-User-Email`, tela de login com e-mail livre) só
existe nos perfis `dev` e `test` do Quarkus e no build `development` do
Angular. Em produção, o backend se recusa a subir com `APP_AUTH_TEST_MODE=true`.

```bash
cd backend && ./mvnw quarkus:dev     # API em http://localhost:8080/api/v1 (Postgres via Dev Services)
cd frontend && npm start             # http://localhost:4200, login de teste
```

### Problemas frequentes

| Sintoma | Causa | Solução |
| --- | --- | --- |
| Toda a API responde `403 ACCESS_DENIED` no navegador | `CF_ACCESS_AUD` ou `CF_ACCESS_TEAM_DOMAIN` errados, ou a aplicação do Access foi recriada (AUD nova) | Conferir os valores e recriar o backend; o log registra cada recusa |
| `docker compose` falha com `defina CF_ACCESS_... no .env` | Variáveis ausentes no `.env` | Acrescentar no `deploy/.env` |
| Backend não sobe: `Configuração de autenticação inválida` | `APP_AUTH_TEST_MODE=true` no ambiente ou variáveis do Access inválidas | Remover `APP_AUTH_TEST_MODE` e conferir as variáveis |
| Tela "Acesso bloqueado" | E-mail liberado no Access, mas fora da whitelist do app | Incluir em Admin → Whitelist |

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
