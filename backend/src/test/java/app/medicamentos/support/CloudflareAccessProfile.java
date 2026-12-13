package app.medicamentos.support;

import io.quarkus.test.junit.QuarkusTestProfile;
import java.util.Map;

/** Configuração igual à de produção: sem modo de teste, exigindo o token do Access. */
public class CloudflareAccessProfile implements QuarkusTestProfile {
    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
                "app.auth.test-mode", "false",
                "%test.app.auth.test-mode", "false",
                "app.cf-access.team-domain", AccessTestKeys.TEAM,
                "app.cf-access.aud", AccessTestKeys.AUD,
                "app.cf-access.jwks", AccessTestKeys.publicJwks());
    }
}
