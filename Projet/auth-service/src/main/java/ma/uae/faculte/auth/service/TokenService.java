package ma.uae.faculte.auth.service;

import ma.uae.faculte.auth.dto.LoginRequest;
import ma.uae.faculte.auth.dto.RefreshTokenRequest;
import ma.uae.faculte.auth.dto.TokenResponse;
import ma.uae.faculte.auth.exception.InvalidRefreshTokenException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Service responsable de l'authentification des utilisateurs et de l'émission/renouvellement des JWT RS256.
 * Ce service étant sans état (stateless), le renouvellement émet une nouvelle paire de jetons sans liste de révocation serveur.
 */
@Service
public class TokenService {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtEncoder jwtEncoder;
    private final JwtDecoder refreshJwtDecoder;
    private final String issuer;
    private final String audience;
    private final String keyId;
    private final long accessExpirationSeconds;
    private final long refreshExpirationSeconds;

    public TokenService(
            AuthenticationManager authenticationManager,
            UserDetailsService userDetailsService,
            JwtEncoder jwtEncoder,
            @Qualifier("refreshJwtDecoder") JwtDecoder refreshJwtDecoder,
            @Value("${app.jwt.issuer:http://localhost:9001}") String issuer,
            @Value("${app.jwt.audience:faculte-api}") String audience,
            @Value("${app.jwt.key-id:faculte-key-1}") String keyId,
            @Value("${app.jwt.access-expiration-seconds:900}") long accessExpirationSeconds,
            @Value("${app.jwt.refresh-expiration-seconds:604800}") long refreshExpirationSeconds) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtEncoder = jwtEncoder;
        this.refreshJwtDecoder = refreshJwtDecoder;
        this.issuer = issuer;
        this.audience = audience;
        this.keyId = keyId;
        this.accessExpirationSeconds = accessExpirationSeconds;
        this.refreshExpirationSeconds = refreshExpirationSeconds;
    }

    public TokenResponse authenticate(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );
        List<String> roles = extractRoles(authentication.getAuthorities());
        return issueTokenPair(authentication.getName(), roles);
    }

    public TokenResponse refresh(RefreshTokenRequest request) {
        Jwt decoded;
        try {
            decoded = refreshJwtDecoder.decode(request.refreshToken());
        } catch (JwtException ex) {
            throw new InvalidRefreshTokenException("Refresh Token invalide, expiré ou de mauvais type.", ex);
        }

        String username = decoded.getSubject();
        UserDetails userDetails;
        try {
            userDetails = userDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException ex) {
            throw new InvalidRefreshTokenException("Utilisateur associé au Refresh Token introuvable.", ex);
        }

        if (!userDetails.isEnabled()) {
            throw new InvalidRefreshTokenException("Le compte utilisateur associé est désactivé.");
        }

        List<String> roles = extractRoles(userDetails.getAuthorities());
        return issueTokenPair(userDetails.getUsername(), roles);
    }

    private TokenResponse issueTokenPair(String username, List<String> roles) {
        Instant now = Instant.now();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
                .keyId(keyId)
                .build();

        JwtClaimsSet accessClaims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(username)
                .audience(List.of(audience))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(accessExpirationSeconds))
                .id(UUID.randomUUID().toString())
                .claim("roles", roles)
                .claim("type", "access")
                .build();

        JwtClaimsSet refreshClaims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(username)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(refreshExpirationSeconds))
                .id(UUID.randomUUID().toString())
                .claim("type", "refresh")
                .build();

        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, accessClaims)).getTokenValue();
        String refreshToken = jwtEncoder.encode(JwtEncoderParameters.from(header, refreshClaims)).getTokenValue();

        return new TokenResponse("Bearer", accessToken, refreshToken, accessExpirationSeconds);
    }

    private List<String> extractRoles(Collection<? extends GrantedAuthority> authorities) {
        return authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .filter(role -> role != null && role.startsWith("ROLE_"))
                .map(role -> role.substring(5))
                .toList();
    }
}
