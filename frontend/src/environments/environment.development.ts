export const environment = {
  production: false,
  // ng serve (4200) + quarkus dev (8080)
  apiBaseUrl: 'http://localhost:8080/api/v1',
  // Desenvolvimento: tela de login de teste, que envia X-Test-User-Email.
  useTestAuth: true
};
