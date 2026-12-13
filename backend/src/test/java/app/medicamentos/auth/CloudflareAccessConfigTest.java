package app.medicamentos.auth;

import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class CloudflareAccessConfigTest {
    private CloudflareAccess config(String team, String aud) {
        CloudflareAccess access = new CloudflareAccess();
        access.teamDomain = Optional.ofNullable(team);
        access.audience = Optional.ofNullable(aud);
        access.jwks = Optional.empty();
        return access;
    }

    @Test void validConfiguration() {
        assertTrue(config("https://sprj.cloudflareaccess.com", "abc").problems().isEmpty());
        assertTrue(config("https://sprj.cloudflareaccess.com/", "abc").problems().isEmpty());
    }

    @Test void missingValues() {
        assertEquals(2, config(null, null).problems().size());
        assertEquals(2, config("  ", " ").problems().size());
        assertTrue(config(null, null).verifier().isEmpty());
    }

    @Test void teamDomainMustBeCloudflareAccess() {
        assertEquals(1, config("https://exemplo.com", "abc").problems().size());
        assertEquals(1, config("http://sprj.cloudflareaccess.com", "abc").problems().size());
    }
}
