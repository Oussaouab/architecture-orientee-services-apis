package ma.uae.faculte.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import ma.uae.faculte.auth.dto.LoginRequest;
import ma.uae.faculte.auth.dto.RefreshTokenRequest;
import ma.uae.faculte.auth.dto.TokenResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private RSAPrivateKey rsaPrivateKey;

    @Test
    void loginAdminShouldIssueValidAccessAndRefreshTokensWithExpectedClaims() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin", "admin123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn();

        TokenResponse tokens = objectMapper.readValue(result.getResponse().getContentAsString(), TokenResponse.class);
        assertThat(tokens.accessToken()).isNotBlank();
        assertThat(tokens.refreshToken()).isNotBlank();

        SignedJWT signedAccess = SignedJWT.parse(tokens.accessToken());
        assertThat(signedAccess.getHeader().getKeyID()).isEqualTo("faculte-key-1");
        assertThat(signedAccess.getHeader().getAlgorithm()).isEqualTo(JWSAlgorithm.RS256);

        Jwt decoded = jwtDecoder.decode(tokens.accessToken());
        assertThat(decoded.getSubject()).isEqualTo("admin");
        assertThat(decoded.getIssuer().toString()).isEqualTo("http://localhost:9001");
        assertThat(decoded.getAudience()).contains("faculte-api");
        assertThat(decoded.getClaimAsString("type")).isEqualTo("access");
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("ADMIN");
        assertThat(decoded.getId()).isNotBlank();
    }

    @Test
    void loginUserShouldIssueUserRole() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("user", "user123"))))
                .andExpect(status().isOk())
                .andReturn();

        TokenResponse tokens = objectMapper.readValue(result.getResponse().getContentAsString(), TokenResponse.class);
        Jwt decoded = jwtDecoder.decode(tokens.accessToken());
        assertThat(decoded.getSubject()).isEqualTo("user");
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("USER");
    }

    @Test
    void loginWithInvalidCredentialsShouldReturn401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin", "wrong"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("unknown", "admin123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithMissingFieldsShouldReturn400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void jwksEndpointShouldExposeOnlyPublicRsaParameters() throws Exception {
        MvcResult result = mockMvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kid").value("faculte-key-1"))
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andExpect(jsonPath("$.keys[0].alg").value("RS256"))
                .andExpect(jsonPath("$.keys[0].use").value("sig"))
                .andExpect(jsonPath("$.keys[0].n").isNotEmpty())
                .andExpect(jsonPath("$.keys[0].e").isNotEmpty())
                .andReturn();

        JsonNode jwk = objectMapper.readTree(result.getResponse().getContentAsString()).get("keys").get(0);
        assertThat(jwk.has("d")).isFalse();
        assertThat(jwk.has("p")).isFalse();
        assertThat(jwk.has("q")).isFalse();
        assertThat(jwk.has("dp")).isFalse();
        assertThat(jwk.has("dq")).isFalse();
        assertThat(jwk.has("qi")).isFalse();
    }

    @Test
    void refreshShouldIssueNewPairAndRejectAccessTokenOrTamperedToken() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin", "admin123"))))
                .andExpect(status().isOk())
                .andReturn();

        TokenResponse initial = objectMapper.readValue(loginResult.getResponse().getContentAsString(), TokenResponse.class);

        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(initial.refreshToken()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn();

        TokenResponse renewed = objectMapper.readValue(refreshResult.getResponse().getContentAsString(), TokenResponse.class);
        assertThat(renewed.accessToken()).isNotEqualTo(initial.accessToken());
        assertThat(renewed.refreshToken()).isNotEqualTo(initial.refreshToken());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(initial.accessToken()))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(initial.refreshToken() + "tampered"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokenAndExpiredAccessTokenMustBeRejectedOnProtectedResources() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin", "admin123"))))
                .andExpect(status().isOk())
                .andReturn();
        TokenResponse initial = objectMapper.readValue(loginResult.getResponse().getContentAsString(), TokenResponse.class);

        mockMvc.perform(get("/api/protected-check")
                        .header("Authorization", "Bearer " + initial.refreshToken()))
                .andExpect(status().isUnauthorized());

        Instant past = Instant.now().minusSeconds(120);
        JWTClaimsSet expiredClaims = new JWTClaimsSet.Builder()
                .issuer("http://localhost:9001")
                .subject("admin")
                .audience(List.of("faculte-api"))
                .issueTime(Date.from(past.minusSeconds(900)))
                .expirationTime(Date.from(past))
                .jwtID(UUID.randomUUID().toString())
                .claim("roles", List.of("ADMIN"))
                .claim("type", "access")
                .build();
        SignedJWT expiredJwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("faculte-key-1").build(),
                expiredClaims
        );
        expiredJwt.sign(new RSASSASigner(rsaPrivateKey));

        mockMvc.perform(get("/api/protected-check")
                        .header("Authorization", "Bearer " + expiredJwt.serialize()))
                .andExpect(status().isUnauthorized());
    }
}
