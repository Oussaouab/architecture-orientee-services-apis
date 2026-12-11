package ma.fpl.banquesecured.configuration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import ma.fpl.banquesecured.support.TestRsaKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests cryptographiques réels du JwtDecoder avec des paires de clés RSA temporaires de test.
 */
class JwtDecoderCryptoTest {

    private static final String ISSUER = "http://localhost:9001";
    private static final String AUDIENCE = "tp2-banque-api";

    private JwtDecoder jwtDecoder;
    private JwtEncoder validEncoder;
    private JwtEncoder otherKeyEncoder;

    @BeforeEach
    void setUp() {
        KeyPair primaryPair = TestRsaKeys.generateTemporaryKeyPair();
        KeyPair otherPair = TestRsaKeys.generateTemporaryKeyPair();

        jwtDecoder = new SecurityConfig().jwtDecoder((RSAPublicKey) primaryPair.getPublic(), ISSUER, AUDIENCE);
        validEncoder = buildEncoder(primaryPair);
        otherKeyEncoder = buildEncoder(otherPair);
    }

    @Test
    void jwtValideRs256_accepteEtExposeClaims() {
        String token = signToken(validEncoder, ISSUER, AUDIENCE, "access", "admin",
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900), null);
        Jwt decoded = jwtDecoder.decode(token);

        assertEquals("admin", decoded.getSubject());
        assertEquals("access", decoded.getClaimAsString("token_type"));
        assertEquals(List.of("ADMIN"), decoded.getClaimAsStringList("roles"));
    }

    @Test
    void jwtInvalideOuFalsifie_rejete() {
        String valid = signToken(validEncoder, ISSUER, AUDIENCE, "access", "admin",
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900), null);
        String tampered = valid.substring(0, valid.length() - 4) + "ZZZZ";

        assertThrows(JwtException.class, () -> jwtDecoder.decode("not.a.jwt"));
        assertThrows(JwtException.class, () -> jwtDecoder.decode(tampered));
    }

    @Test
    void jwtExpireOuNbfFutur_rejete() {
        String expired = signToken(validEncoder, ISSUER, AUDIENCE, "access", "admin",
                Instant.now().minusSeconds(600), Instant.now().minusSeconds(60), null);
        assertThrows(JwtException.class, () -> jwtDecoder.decode(expired));

        String notBeforeFuture = signToken(validEncoder, ISSUER, AUDIENCE, "access", "admin",
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900), Instant.now().plusSeconds(300));
        assertThrows(JwtException.class, () -> jwtDecoder.decode(notBeforeFuture));
    }

    @Test
    void jwtMauvaiseSignatureOuMauvaisAlgorithme_rejete() throws Exception {
        String wrongKeyToken = signToken(otherKeyEncoder, ISSUER, AUDIENCE, "access", "admin",
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900), null);
        assertThrows(JwtException.class, () -> jwtDecoder.decode(wrongKeyToken));

        // Jeton signé en HS256 (algorithme symétrique non autorisé)
        byte[] secret = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("admin")
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .issueTime(new Date())
                .expirationTime(Date.from(Instant.now().plusSeconds(600)))
                .claim("token_type", "access")
                .claim("roles", List.of("ADMIN"))
                .build();
        SignedJWT hs256Jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        hs256Jwt.sign(new MACSigner(secret));
        assertThrows(JwtException.class, () -> jwtDecoder.decode(hs256Jwt.serialize()));
    }

    @Test
    void jwtMauvaisEmetteurAudienceOuTypeRefresh_rejete() {
        String wrongIssuer = signToken(validEncoder, "http://autre-emetteur", AUDIENCE, "access", "admin",
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900), null);
        assertThrows(JwtException.class, () -> jwtDecoder.decode(wrongIssuer));

        String wrongAudience = signToken(validEncoder, ISSUER, "autre-service", "access", "admin",
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(900), null);
        assertThrows(JwtException.class, () -> jwtDecoder.decode(wrongAudience));

        String refreshToken = signToken(validEncoder, ISSUER, null, "refresh", "admin",
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(3600), null);
        assertThrows(JwtException.class, () -> jwtDecoder.decode(refreshToken));

        String wrongTypeWithAudience = signToken(validEncoder, ISSUER, AUDIENCE, "refresh", "admin",
                Instant.now().minusSeconds(5), Instant.now().plusSeconds(3600), null);
        assertThrows(JwtException.class, () -> jwtDecoder.decode(wrongTypeWithAudience));
    }

    private static JwtEncoder buildEncoder(KeyPair keyPair) {
        JWK jwk = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                .privateKey((RSAPrivateKey) keyPair.getPrivate())
                .build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
    }

    private static String signToken(
            JwtEncoder encoder,
            String issuer,
            String audience,
            String tokenType,
            String subject,
            Instant iat,
            Instant exp,
            Instant nbf) {
        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .subject(subject)
                .issuedAt(iat)
                .expiresAt(exp)
                .claim("token_type", tokenType)
                .claim("roles", List.of("ADMIN"));
        if (audience != null) {
            builder.audience(List.of(audience));
        }
        if (nbf != null) {
            builder.notBefore(nbf);
        }
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), builder.build()))
                .getTokenValue();
    }
}
