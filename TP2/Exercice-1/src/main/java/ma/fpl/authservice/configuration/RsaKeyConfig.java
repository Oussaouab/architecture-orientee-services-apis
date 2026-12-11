package ma.fpl.authservice.configuration;

import ma.fpl.authservice.util.RSAKeyPairToFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

/**
 * Configuration Spring chargeant (ou initialisant si absente) la paire de clés RSA 2048 bits.
 */
@Configuration
public class RsaKeyConfig {

    @Bean
    public KeyPair rsaKeyPair(
            @Value("${rsa.public-key-path:keys/publicKey.pem}") String publicKeyPath,
            @Value("${rsa.private-key-path:keys/privateKey.pem}") String privateKeyPath) {
        return RSAKeyPairToFile.loadOrGenerateKeyPair(Path.of(publicKeyPath), Path.of(privateKeyPath));
    }

    @Bean
    public RSAPublicKey rsaPublicKey(KeyPair rsaKeyPair) {
        return (RSAPublicKey) rsaKeyPair.getPublic();
    }

    @Bean
    public RSAPrivateKey rsaPrivateKey(KeyPair rsaKeyPair) {
        return (RSAPrivateKey) rsaKeyPair.getPrivate();
    }
}
