package app.medicamentos.auth;

import io.quarkus.logging.Log;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Configuração do Cloudflare Access: domínio da equipe
 * (https://<equipe>.cloudflareaccess.com) e AUD da aplicação. Obrigatórios em
 * produção, onde o backend também se recusa a subir com o modo de teste
 * ligado. Em desenvolvimento e testes, o modo de teste (X-Test-User-Email)
 * substitui o token do Access.
 */
@ApplicationScoped
public class CloudflareAccess {
    private static final Pattern TEAM_DOMAIN = Pattern.compile("^https://[a-z0-9-]+\\.cloudflareaccess\\.com/?$");

    @ConfigProperty(name = "app.auth.test-mode", defaultValue = "false") boolean testMode;
    @ConfigProperty(name = "app.cf-access.team-domain") Optional<String> teamDomain;
    @ConfigProperty(name = "app.cf-access.aud") Optional<String> audience;
    /** JWKS fixo em JSON, no lugar de buscar as chaves na Cloudflare (testes). */
    @ConfigProperty(name = "app.cf-access.jwks") Optional<String> jwks;

    private volatile CloudflareAccessVerifier verifier;

    void check(@Observes StartupEvent event) {
        List<String> problems = problems();
        if (LaunchMode.current() == LaunchMode.NORMAL) {
            if (testMode) problems.add(0, "APP_AUTH_TEST_MODE=true não é permitido em produção");
            if (!problems.isEmpty()) {
                throw new IllegalStateException("Configuração de autenticação inválida: " + String.join("; ", problems));
            }
        } else if (!testMode && !problems.isEmpty()) {
            Log.warnf("Cloudflare Access sem configuração válida (%s): a API recusará todas as requisições.",
                    String.join("; ", problems));
        }
    }

    public List<String> problems() {
        List<String> problems = new ArrayList<>();
        String team = value(teamDomain);
        if (team == null) problems.add("CF_ACCESS_TEAM_DOMAIN é obrigatória");
        else if (!TEAM_DOMAIN.matcher(team).matches())
            problems.add("CF_ACCESS_TEAM_DOMAIN deve ser https://<equipe>.cloudflareaccess.com");
        if (value(audience) == null) problems.add("CF_ACCESS_AUD é obrigatória");
        return problems;
    }

    /** Verificador pronto para uso, ou vazio se a configuração estiver incompleta. */
    public Optional<CloudflareAccessVerifier> verifier() {
        if (verifier == null) {
            synchronized (this) {
                if (verifier == null && problems().isEmpty()) {
                    String team = value(teamDomain).replaceAll("/$", "");
                    String aud = value(audience);
                    String fixedKeys = value(jwks);
                    verifier = fixedKeys == null
                            ? CloudflareAccessVerifier.remote(team, aud)
                            : CloudflareAccessVerifier.fixed(team, aud, fixedKeys);
                }
            }
        }
        return Optional.ofNullable(verifier);
    }

    private static String value(Optional<String> property) {
        return property.map(String::trim).filter(v -> !v.isEmpty()).orElse(null);
    }
}
