package app.medicamentos.auth;

import org.jose4j.jwa.AlgorithmConstraints;
import org.jose4j.jwk.HttpsJwks;
import org.jose4j.jwk.JsonWebKeySet;
import org.jose4j.jws.AlgorithmIdentifiers;
import org.jose4j.jwt.JwtClaims;
import org.jose4j.jwt.MalformedClaimException;
import org.jose4j.jwt.consumer.InvalidJwtException;
import org.jose4j.jwt.consumer.JwtConsumer;
import org.jose4j.jwt.consumer.JwtConsumerBuilder;
import org.jose4j.keys.resolvers.HttpsJwksVerificationKeyResolver;
import org.jose4j.keys.resolvers.JwksVerificationKeyResolver;
import org.jose4j.keys.resolvers.VerificationKeyResolver;
import org.jose4j.lang.JoseException;

/**
 * Confere um token emitido pelo Cloudflare Access: assinatura RS256 com as
 * chaves públicas da equipe, emissor (domínio da equipe), audiência (AUD da
 * aplicação) e validade. Lança InvalidJwtException se algo não bater.
 */
public class CloudflareAccessVerifier {
    public record Identity(String email, String subject) {}

    private final JwtConsumer consumer;

    CloudflareAccessVerifier(String teamDomain, String audience, VerificationKeyResolver keys) {
        this.consumer = new JwtConsumerBuilder()
                .setRequireExpirationTime()
                .setAllowedClockSkewInSeconds(30)
                .setExpectedIssuer(teamDomain)
                .setExpectedAudience(audience)
                .setVerificationKeyResolver(keys)
                .setJwsAlgorithmConstraints(AlgorithmConstraints.ConstraintType.PERMIT,
                        AlgorithmIdentifiers.RSA_USING_SHA256)
                .build();
    }

    /** Chaves buscadas (e guardadas em cache) em {@code <equipe>/cdn-cgi/access/certs}. */
    static CloudflareAccessVerifier remote(String teamDomain, String audience) {
        HttpsJwks jwks = new HttpsJwks(teamDomain + "/cdn-cgi/access/certs");
        return new CloudflareAccessVerifier(teamDomain, audience, new HttpsJwksVerificationKeyResolver(jwks));
    }

    /** Chaves fixas, informadas como JWKS em JSON (usado nos testes). */
    static CloudflareAccessVerifier fixed(String teamDomain, String audience, String jwksJson) {
        try {
            return new CloudflareAccessVerifier(teamDomain, audience,
                    new JwksVerificationKeyResolver(new JsonWebKeySet(jwksJson).getJsonWebKeys()));
        } catch (JoseException e) {
            throw new IllegalStateException("app.cf-access.jwks não é um JWKS válido", e);
        }
    }

    public Identity verify(String token) throws InvalidJwtException {
        JwtClaims claims = consumer.processToClaims(token);
        Object email = claims.getClaimValue("email");
        String subject;
        try {
            subject = claims.getSubject();
        } catch (MalformedClaimException e) {
            subject = null;
        }
        return new Identity(email instanceof String value ? value : null, subject);
    }
}
