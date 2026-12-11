package ma.fpl.authservice.service;

import ma.fpl.authservice.configuration.SecurityConfig;
import ma.fpl.authservice.exception.InvalidTokenException;
import ma.fpl.authservice.util.RSAKeyPairToFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;

import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String ISSUER = "http://localhost:9001";
    private static final String AUDIENCE = "tp2-banque-api";

    private JwtEncoder jwtEncoder;
    private JwtDecoder accessJwtDecoder;
    private JwtDecoder refreshJwtDecoder;
    private JwtService jwtService;
    private UserDetails adminUser;

    @BeforeEach
    void setUp() {
        KeyPair kp = RSAKeyPairToFile.generateRsa2048KeyPair();
        SecurityConfig config = new SecurityConfig();
        jwtEncoder = config.jwtEncoder((RSAPublicKey) kp.getPublic(), (RSAPrivateKey) kp.getPrivate());
        accessJwtDecoder = config.jwtDecoder((RSAPublicKey) kp.getPublic(), ISSUER, AUDIENCE);
        refreshJwtDecoder = config.refreshJwtDecoder((RSAPublicKey) kp.getPublic(), ISSUER);
        jwtService = new JwtService(jwtEncoder, refreshJwtDecoder, ISSUER, AUDIENCE, 15, 7);
        adminUser = User.withUsername("admin").password("encoded").roles("ADMIN").build();
    }

    @Test
    void generateAccessToken_contientClaimsAttendusEtSignatureValide() {
        String token = jwtService.generateAccessToken(adminUser);
        Jwt decoded = accessJwtDecoder.decode(token);

        assertEquals("admin", decoded.getSubject());
        assertEquals(ISSUER, decoded.getIssuer().toString());
        assertTrue(decoded.getAudience().contains(AUDIENCE));
        assertEquals("access", decoded.getClaimAsString("token_type"));
        assertEquals(List.of("ADMIN"), decoded.getClaimAsStringList("roles"));
        assertNotNull(decoded.getId());
        assertNotNull(decoded.getIssuedAt());
        assertNotNull(decoded.getExpiresAt());
    }

    @Test
    void generateRefreshToken_refuseParAccessDecoderEtValideParRefreshDecoder() {
        String refreshToken = jwtService.generateRefreshToken(adminUser);

        Jwt decodedRefresh = jwtService.validateAndDecodeRefreshToken(refreshToken);
        assertEquals("admin", decodedRefresh.getSubject());
        assertEquals("refresh", decodedRefresh.getClaimAsString("token_type"));

        // Un Refresh Token ne doit jamais passer comme Access Token
        assertThrows(JwtException.class, () -> accessJwtDecoder.decode(refreshToken));
    }

    @Test
    void accessToken_refuseSurValidationRefresh() {
        String accessToken = jwtService.generateAccessToken(adminUser);
        assertThrows(InvalidTokenException.class, () -> jwtService.validateAndDecodeRefreshToken(accessToken));
    }

    @Test
    void tokenFalsifie_rejete() {
        String token = jwtService.generateAccessToken(adminUser);
        String tampered = token.substring(0, token.length() - 4) + "AAAA";
        assertThrows(JwtException.class, () -> accessJwtDecoder.decode(tampered));
    }

    @Test
    void tokensExpires_rejetes() {
        Instant pastIssued = Instant.now().minusSeconds(600);
        Instant pastExpired = Instant.now().minusSeconds(120);

        JwtClaimsSet expiredAccessClaims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .subject("admin")
                .audience(List.of(AUDIENCE))
                .issuedAt(pastIssued)
                .expiresAt(pastExpired)
                .claim("roles", List.of("ADMIN"))
                .claim("token_type", "access")
                .build();
        String expiredAccess = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), expiredAccessClaims)
        ).getTokenValue();
        assertThrows(JwtException.class, () -> accessJwtDecoder.decode(expiredAccess));

        JwtClaimsSet expiredRefreshClaims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .subject("admin")
                .issuedAt(pastIssued)
                .expiresAt(pastExpired)
                .claim("token_type", "refresh")
                .build();
        String expiredRefresh = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), expiredRefreshClaims)
        ).getTokenValue();
        assertThrows(InvalidTokenException.class, () -> jwtService.validateAndDecodeRefreshToken(expiredRefresh));
    }
}
