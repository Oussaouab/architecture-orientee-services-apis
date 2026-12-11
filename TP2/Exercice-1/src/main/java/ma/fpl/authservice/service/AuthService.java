package ma.fpl.authservice.service;

import ma.fpl.authservice.dto.LoginRequestDto;
import ma.fpl.authservice.dto.RefreshTokenRequestDto;
import ma.fpl.authservice.dto.TokenResponseDto;
import ma.fpl.authservice.exception.InvalidTokenException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/**
 * Service applicatif orchestrant /Login et /RefreToken.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserDetailsService userDetailsService,
            JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    public TokenResponseDto login(LoginRequestDto request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        UserDetails user = (UserDetails) authentication.getPrincipal();
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        return new TokenResponseDto(accessToken, refreshToken, "Bearer");
    }

    public TokenResponseDto refreshToken(RefreshTokenRequestDto request) {
        Jwt decodedRefresh = jwtService.validateAndDecodeRefreshToken(request.getRefreshToken());
        String username = decodedRefresh.getSubject();
        UserDetails user;
        try {
            user = userDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException ex) {
            throw new InvalidTokenException("Utilisateur associé au Refresh Token introuvable.", ex);
        }
        String newAccessToken = jwtService.generateAccessToken(user);
        return new TokenResponseDto(newAccessToken, request.getRefreshToken(), "Bearer");
    }
}
