package app.medicamentos.support;

import org.jose4j.jwk.JsonWebKey;
import org.jose4j.jwk.JsonWebKeySet;
import org.jose4j.jwk.RsaJsonWebKey;
import org.jose4j.jws.AlgorithmIdentifiers;
import org.jose4j.jws.JsonWebSignature;
import org.jose4j.jwt.JwtClaims;
import org.jose4j.jwt.NumericDate;
import org.jose4j.lang.JoseException;

/**
 * Chaves RSA fixas, só para testes, que fazem o papel das chaves da equipe no
 * Cloudflare Access. São fixas (e não geradas a cada execução) porque o perfil
 * de teste e as classes de teste podem ser carregados em classloaders
 * diferentes do Quarkus.
 */
public final class AccessTestKeys {
    public static final String TEAM = "https://teste.cloudflareaccess.com";
    public static final String AUD = "aud-de-teste";

    private static final String KEY_JSON = "{\"kty\":\"RSA\",\"kid\":\"chave-teste\",\"n\":\"oZWK6woiNaddyStVINmrBGwE8ydFhyIDr9DGIjxh5DkWeHAOp4ndAIXPP5hNXHEaxg93vR3Zgh2FjSjqs-OosvXQ85lpwcfygxWkj0nF9fizC-LdbAoPrsNcrX_luEJmBDELZYzADKfvfjr93yHQqV6Tm3m9umRiXDOBYR8sr3NqHzlT7WsepSK2hEhLa6PrgGhs8HuYW3vR1Fw5-k2I6byhwy2OKN9PW1L-516u94eFdvvoS6sJuNQ1tqoJ1dqbL4fgSFaNOIT5tFHBbzr5nQ6WeEZsmP1ZnjctsAwY3a0gvCL2p9hpFR9tEzyIX_6_ADKFGoJM8mNK40CLdghjSQ\",\"e\":\"AQAB\",\"d\":\"Ar69Ak7045M1Mk2Wh8U25O92WpCmW1w6Mo6SDSMYOSW4omFp-FHs451CVvbeCpXf0fFRlBCJoU6h1hL1wMpbc3XeX8MRk0GTtsMjfW0wDCSWWxt2rkcR-uK2BHsNoqabH9Na-ZXNbfGc7ZiwNy4WgsgY6x1jeiMKMj2MQ0OBsXXWNLJcxegP0-HIBXFLI9PheDDzOlmcObn9lHLOERjFVsaSnv1pLHH-SgEScPIbN71jZHZ6MeYDll60FY1L7fcTxHl8KmJ9EovpCfIw_s8wsTqIhpp1hUS8muSIjN9tzhYdkljY20jPcV98W5ixkBndriBQQaSRSpzBIAYEm1l1sQ\",\"p\":\"zKtMuiU19qgWKGWdenliYvgdS0MDhcjAwlxyYBcflFAnWO1Wq8wblwNl17X1UoTW6mZp9Cr-1oOXaYfL5wMVBgbxtqakrv_LyY2je9OY03NlidXR2eIqZ8-YxvDkkr-oGgaumFZ36MFHrfpy7QpBf3bpptBgLAvu7teySkAvEbE\",\"q\":\"yhv9DDnjpi0jHFakA6WnwXs8D5Z0oow-MdQVw7i8q-byWCPddQjFvE9zars3QYYfmn7S0MaFLCKwm35sNY9fH5gaT_H2gzB6gxppppwxva1yCYcgMEBK6WKE5F5M7uBUfRp4fTajRdqgtgY8y2i5l0HHA0LYP9eVrHxrTc0DeRk\",\"dp\":\"C--Zg-mTohTfZe-3JWNa14a8vpzj4bN5elxF11DB6LZb9RWyTkaS_VWXZOMZsXxJxFXArBqtzfjSpbbjr09AtJ9HDW3egM4uJkz6UchfS0WZkFZF7L0B2BgFQuTdj6lZtlrZZ8zzJUHQWlcWyLgmZbabnbzdPvRbNNajcS0ZEaE\",\"dq\":\"AcOUxdKLhhvGvqyS6eU8PZgRwiESC4kl0dGEDx1BqE5vtw05FZhqAWbAHyJbLRs6k2Kf_Gp_Jw92cyT7VMxXjDMLp77449Q8fYBxg57BYGJvKF4hjcpB3R-bAVNBYKRcmGruukkLy8RIus37IdtcI1HTpteig4wiJks_tIIhkaE\",\"qi\":\"YCLPviVqXuU7By_TTlrUPZcKV7AeMayZQgfuwWtd3KGFRQWy2hCfqxZWFEeENhI5JAH7-nudg7EUNZBeJLbbCJDQZ3sc1QEo6aw5MiWKwJIBooGUU_f9Kq_yPshVY_i63yINah4SrdsnQd748YDmvxTzmC7EcOnyU6TF3cSLzdo\"}";
    private static final String OTHER_KEY_JSON = "{\"kty\":\"RSA\",\"kid\":\"outra-chave\",\"n\":\"x7rfIzBsRBx3BQcPU8EdOXb780yoleEHbdYIaXTv_IVAgXittOYZjv2lgaGUFFBng1e_Gk_-kGTgUzbiDISwEaLxWde-nakAuNQAOMN8BbQR6UCvQGOYBb6nS18riw7QY8NHVUGFVt8urVY7hMpBUvKd8eqZO4VOUYxV5FkJRgx6-GsQunHZXVjPtfKKKsB-Vjf4Lk3IcSc-ou8otHSFe6cipzT2g89sf96W_ram7p_0Kyc3HiWQYpQDeC9SMybK2KFHIjsMpB_HY_NikfB47VXMonOD-mho_5h7HHhvmWYxWMKLGS0EfBBKSJeHlnFgb0BM_dS8wzlpR9UMe_nDfw\",\"e\":\"AQAB\",\"d\":\"BcJffpfTTn_uSxwnOlMKygZNMuphMhvemTGJ5XJbjorCAWuF3eGEtArYznet2eD-xcyR8M6E0Ywzj08rKthabSfD5sNQEun8p8mDaea5J3gPIX5IcvgzVncR0TjLimqIRgLWMRK37nlZ7zdoA4NYom11ckKW3eXYYaGaUVX_7K4CaEIlOiKt0tluXarcQmbQDZLqhSkc9HOpvZUKfzsp6ur2Lc4AK-DhZgEZ5T-ZHdUmbLIJU0cKaq6gHTlWSOY4hbBDr4M04MEqMaEXnEaTGmMQGxKx-iKz9Nvv_RN9vUdnCF3S-dhZHBKNPmOa2EOGvquJOBGZdae9S5xeEPISAQ\",\"p\":\"5aDdQ4qkf29dJ8yrrCTBSiPx7ZIu13lAy7OfSLXGJzkCPIR4YdB4ZLC7LAgR6nhrot8PIWFbHCz5rkRYXMcMGDzLalbduzDP-cgJP47TLHp81w0onmxWEr0KBHaIStxLPnulgi0etdan7hKlgKz-gqzG906G9QrF6I5IsgMgQBE\",\"q\":\"3qr8cPjJJHB-BR0CVOGyh2kFXc4z2PmAlTRalMJuCC71L9h6JU3PF0C2GHZw8FjRPgWW6Hbms8ueKyNjIHflheMiYUepToFsqhHWGbxQ64Fs2eZQHOSeCOSl47nv4ezQq9nObvUeSIIcrq_uIISFi1b_IS16IFNhw3ZAoG9wWo8\",\"dp\":\"fTG2UQO-6ee6n19cXa9wXs64MTGZLktig2z8M_U_AtV3Ha2PwKybZzJf6gLAWdirvpHkuutMdFElE9kZYAP52SEUOnb_zvYu_d0NBcUF52Mku07mTXF9gBvm4UYKyt3OfFOHijC1ZKiSyB8MctperLoshFshA2qLOl6QzdUceTE\",\"dq\":\"D9YPUCWRgKLzg3-Vq93FabYBaLOConrUN0ha7NuLIc_dJkL6JO8MvHWgvcqmq6FVeFjDa9MRA1aG8EB7C1MbotMNneeP1gKEbPAJzxjClI1G5ZRovDVSPAWu-qw9sE68ZIyADwol1jhSu-XNRMjICqnsSTrHxcbIXDNr0z05u2c\",\"qi\":\"KZ2acmS-K1vYgzSbCe6Ved1j6BRcB6gFrnKoWdPixudttmNajoVd9R3HwfyPy1n2ta0eLBe_Yn9xImExRyexvfoRf3CQXKfv_GW29KNRpjW4tlppR-mUfGuqjVsSzD6qiBp1F3ghmKGvU6GDQwGQxk0n1BYtHqUrB6VofwXkMgI\"}";

    private AccessTestKeys() {}

    /** JWKS público com a chave da "equipe" (o que a Cloudflare publica em cdn-cgi/access/certs). */
    public static String publicJwks() {
        return new JsonWebKeySet(key(KEY_JSON)).toJson(JsonWebKey.OutputControlLevel.PUBLIC_ONLY);
    }

    /** Token válido para o e-mail informado. */
    public static String token(String email) {
        return sign(KEY_JSON, TEAM, AUD, email, 300);
    }

    /** Token assinado pela chave da equipe, com emissor, audiência e validade à escolha. */
    public static String token(String issuer, String audience, String email, int secondsToExpire) {
        return sign(KEY_JSON, issuer, audience, email, secondsToExpire);
    }

    /** Token com emissor e audiência certos, mas assinado por outra chave. */
    public static String tokenFromOtherKey(String email) {
        return sign(OTHER_KEY_JSON, TEAM, AUD, email, 300);
    }

    private static String sign(String keyJson, String issuer, String audience, String email, int secondsToExpire) {
        try {
            RsaJsonWebKey key = key(keyJson);
            JwtClaims claims = new JwtClaims();
            claims.setIssuer(issuer);
            claims.setAudience(audience);
            claims.setSubject("sub-" + email);
            if (email != null) claims.setClaim("email", email);
            NumericDate issuedAt = NumericDate.now();
            issuedAt.addSeconds(Math.min(0, secondsToExpire) - 60);
            claims.setIssuedAt(issuedAt);
            NumericDate expiration = NumericDate.now();
            expiration.addSeconds(secondsToExpire);
            claims.setExpirationTime(expiration);
            JsonWebSignature jws = new JsonWebSignature();
            jws.setPayload(claims.toJson());
            jws.setKey(key.getPrivateKey());
            jws.setKeyIdHeaderValue(key.getKeyId());
            jws.setAlgorithmHeaderValue(AlgorithmIdentifiers.RSA_USING_SHA256);
            return jws.getCompactSerialization();
        } catch (JoseException e) {
            throw new IllegalStateException(e);
        }
    }

    private static RsaJsonWebKey key(String json) {
        try {
            return (RsaJsonWebKey) JsonWebKey.Factory.newJwk(json);
        } catch (JoseException e) {
            throw new IllegalStateException(e);
        }
    }
}
