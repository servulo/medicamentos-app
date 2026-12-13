package app.medicamentos.auth;

import io.quarkus.logging.Log;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.*;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jose4j.jwt.consumer.InvalidJwtException;
import java.util.Map;
import java.util.Optional;

/**
 * Identifica o usuário de cada requisição.
 *
 * <p>Produção: exige o token que o Cloudflare Access envia no cabeçalho
 * Cf-Access-Jwt-Assertion e usa o e-mail contido nele. O cabeçalho
 * Cf-Access-Authenticated-User-Email não é assinado e é ignorado.
 *
 * <p>Desenvolvimento e testes (app.auth.test-mode=true): usa o cabeçalho
 * X-Test-User-Email.
 *
 * <p>As rotas q/ (health) ficam livres: o healthcheck do Docker chama o
 * backend de dentro do servidor, sem passar pelo Access.
 */
@Provider
@PreMatching
@Priority(Priorities.AUTHENTICATION)
public class AccessControlFilter implements ContainerRequestFilter {
    static final String ACCESS_TOKEN_HEADER = "Cf-Access-Jwt-Assertion";

    @Inject CurrentUser currentUser;
    @Inject AdminEmailConfig admin;
    @Inject CloudflareAccess access;
    @ConfigProperty(name = "app.auth.test-mode", defaultValue = "false") boolean testMode;

    @Override
    public void filter(ContainerRequestContext request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return;
        }
        String path = request.getUriInfo().getPath();
        if (path.startsWith("q/") || path.startsWith("/q/")) return;

        String email;
        String sub;
        if (testMode) {
            email = request.getHeaderString("X-Test-User-Email");
            sub = request.getHeaderString("X-Test-User-Sub");
            if (email == null || email.isBlank()) {
                abort(request, 401, "Authentication required", "UNAUTHORIZED");
                return;
            }
        } else {
            Optional<CloudflareAccessVerifier> verifier = access.verifier();
            if (verifier.isEmpty()) {
                deny(request, "Cloudflare Access não configurado");
                return;
            }
            String token = request.getHeaderString(ACCESS_TOKEN_HEADER);
            if (token == null || token.isBlank()) {
                deny(request, "sem token");
                return;
            }
            CloudflareAccessVerifier.Identity identity;
            try {
                identity = verifier.get().verify(token);
            } catch (InvalidJwtException e) {
                deny(request, e.hasExpired() ? "token vencido" : "token inválido");
                return;
            }
            if (identity.email() == null || identity.email().isBlank()) {
                deny(request, "token sem e-mail");
                return;
            }
            email = identity.email();
            sub = identity.subject();
        }
        email = email.trim().toLowerCase();
        boolean isAdmin = email.equals(admin.email());
        currentUser.initialize(email, sub, null, isAdmin);
    }

    private static void deny(ContainerRequestContext request, String reason) {
        Log.warnf("Requisição recusada: token do Cloudflare Access ausente ou inválido (%s) %s %s",
                reason, request.getMethod(), request.getUriInfo().getPath());
        abort(request, 403, "Access denied", "ACCESS_DENIED");
    }

    private static void abort(ContainerRequestContext request, int status, String message, String code) {
        request.abortWith(Response.status(status).entity(Map.of("message", message, "code", code)).build());
    }
}
