package ma.uae.faculte.auth.configuration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import ma.uae.faculte.auth.util.RsaKeyGenerator;
import ma.uae.faculte.auth.util.RsaKeyGenerator.RsaKeyHolder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

/**
 * Charge ou initialise la paire de clés RSA et prépare le JWK public publié par JWKS.
 */
@Configuration
public class JwtKeyConfig {

    @Bean
    public RsaKeyHolder rsaKeyHolder(
            @Value("${app.jwt.keys.public-path:keys/public.pem}") String publicPath,
            @Value("${app.jwt.keys.private-path:keys/private.pem}") String privatePath) {
        Path pub = Paths.get(publicPath).toAbsolutePath().normalize();
        Path priv = Paths.get(privatePath).toAbsolutePath().normalize();
        return RsaKeyGenerator.loadOrCreate(pub, priv);
    }

    @Bean
    public RSAPublicKey rsaPublicKey(RsaKeyHolder holder) {
        return holder.publicKey();
    }

    @Bean
    public RSAPrivateKey rsaPrivateKey(RsaKeyHolder holder) {
        return holder.privateKey();
    }

    @Bean
    public RSAKey signingRsaJwk(
            RSAPublicKey publicKey,
            RSAPrivateKey privateKey,
            @Value("${app.jwt.key-id:faculte-key-1}") String keyId) {
        return new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(keyId)
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .build();
    }

    @Bean
    public JWKSet publicJwkSet(
            RSAPublicKey publicKey,
            @Value("${app.jwt.key-id:faculte-key-1}") String keyId) {
        RSAKey publicOnly = new RSAKey.Builder(publicKey)
                .keyID(keyId)
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .build();
        return new JWKSet(publicOnly);
    }
}
