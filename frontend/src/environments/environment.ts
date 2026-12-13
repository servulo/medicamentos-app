export const environment = {
  production: true,
  // Relativo: funciona via Cloudflare Tunnel + nginx (/api → backend)
  apiBaseUrl: '/api/v1',
  // Produção: quem autentica é o Cloudflare Access, antes de o app carregar.
  useTestAuth: false
};
