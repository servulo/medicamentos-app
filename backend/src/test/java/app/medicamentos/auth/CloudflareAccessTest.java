package app.medicamentos.auth;

import app.medicamentos.support.AccessTestKeys;
import app.medicamentos.support.CloudflareAccessProfile;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestProfile(CloudflareAccessProfile.class)
class CloudflareAccessTest {
    private static final String ADMIN = "admin@example.com";
    private static final String HEADER = "Cf-Access-Jwt-Assertion";

    private RequestSpecification withToken(String token) {
        return given().header(HEADER, token);
    }

    private void denied(RequestSpecification request) {
        request.get("/me").then().statusCode(403).body("code", equalTo("ACCESS_DENIED"));
    }

    @Test void validTokenIdentifiesTheUser() {
        withToken(AccessTestKeys.token(ADMIN)).get("/me").then().statusCode(200)
                .body("email", equalTo(ADMIN))
                .body("admin", equalTo(true));
    }

    @Test void emailFromTokenIsNormalized() {
        withToken(AccessTestKeys.token("  Admin@Example.com ")).get("/me").then().statusCode(200)
                .body("email", equalTo(ADMIN));
    }

    @Test void missingTokenIsDenied() {
        denied(given());
    }

    @Test void testHeaderIsIgnored() {
        denied(given().header("X-Test-User-Email", ADMIN));
    }

    @Test void unsignedCloudflareEmailHeaderIsIgnored() {
        denied(given().header("Cf-Access-Authenticated-User-Email", ADMIN));
    }

    @Test void malformedTokenIsDenied() {
        denied(withToken("nao-e-um-jwt"));
    }

    @Test void tokenForAnotherApplicationIsDenied() {
        denied(withToken(AccessTestKeys.token(AccessTestKeys.TEAM, "outra-aplicacao", ADMIN, 300)));
    }

    @Test void tokenFromAnotherTeamIsDenied() {
        denied(withToken(AccessTestKeys.token("https://outra-equipe.cloudflareaccess.com", AccessTestKeys.AUD, ADMIN, 300)));
    }

    @Test void expiredTokenIsDenied() {
        denied(withToken(AccessTestKeys.token(AccessTestKeys.TEAM, AccessTestKeys.AUD, ADMIN, -300)));
    }

    @Test void tokenSignedByAnotherKeyIsDenied() {
        denied(withToken(AccessTestKeys.tokenFromOtherKey(ADMIN)));
    }

    @Test void tokenWithoutEmailIsDenied() {
        denied(withToken(AccessTestKeys.token(AccessTestKeys.TEAM, AccessTestKeys.AUD, null, 300)));
    }

    @Test void validTokenStillNeedsTheWhitelist() {
        withToken(AccessTestKeys.token("fora-da-lista@example.com")).get("/me").then().statusCode(403)
                .body("code", equalTo("NOT_WHITELISTED"));
    }

    @Test void healthIsPublic() {
        given().get("/q/health/ready").then().statusCode(200);
    }
}
