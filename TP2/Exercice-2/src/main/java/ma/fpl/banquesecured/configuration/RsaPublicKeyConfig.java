package ma.fpl.banquesecured.configuration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Charge exclusivement la clé publique RSA (format X.509 PEM) émise par auth-service.
 * Ne charge ni ne stocke jamais la clé privée.
 */
@Configuration
public class RsaPublicKeyConfig {

    private static final Logger log = LoggerFactory.getLogger(RsaPublicKeyConfig.class);
    private static final String DEFAULT_RELATIVE_PATH = "../Exercice-1/keys/publicKey.pem";
    private static final String MONOREPO_RELATIVE_PATH = "TP2/Exercice-1/keys/publicKey.pem";
    private static final String PUBLIC_HEADER = "-----BEGIN PUBLIC KEY-----";
    private static final String PUBLIC_FOOTER = "-----END PUBLIC KEY-----";

    @Bean
    public RSAPublicKey rsaPublicKey(
            @Value("${rsa.public-key-path:../Exercice-1/keys/publicKey.pem}") String configuredPath) {
        Path resolved = resolvePublicKeyPath(configuredPath);
        RSAPublicKey publicKey = loadPublicKey(resolved);
        String sha256 = computeFileSha256(resolved);
        log.info("Clé publique RSA chargée depuis '{}' (SHA-256={})", resolved.toAbsolutePath().normalize(), sha256);
        return publicKey;
    }

    public static Path resolvePublicKeyPath(String configuredPath) {
        Path primary = Path.of(configuredPath);
        if (Files.isRegularFile(primary)) {
            return primary;
        }
        if (DEFAULT_RELATIVE_PATH.equals(configuredPath)) {
            Path fromMonorepoRoot = Path.of(MONOREPO_RELATIVE_PATH);
            if (Files.isRegularFile(fromMonorepoRoot)) {
                return fromMonorepoRoot;
            }
        }
        throw new IllegalStateException("Clé publique RSA introuvable au chemin configuré : " + configuredPath);
    }

    public static RSAPublicKey loadPublicKey(Path path) {
        try {
            String pem = Files.readString(path, StandardCharsets.UTF_8);
            if (!pem.contains(PUBLIC_HEADER) || !pem.contains(PUBLIC_FOOTER)) {
                throw new IllegalArgumentException("Format PEM public X.509 invalide.");
            }
            String sanitized = pem
                    .replace(PUBLIC_HEADER, "")
                    .replace(PUBLIC_FOOTER, "")
                    .replaceAll("\\s+", "");
            byte[] der = Base64.getDecoder().decode(sanitized);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(der));
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("Impossible de charger la clé publique RSA : " + path, ex);
        }
    }

    private static String computeFileSha256(Path path) {
        try {
            byte[] content = Files.readAllBytes(path);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
            return HexFormat.of().withUpperCase().formatHex(digest);
        } catch (IOException | GeneralSecurityException ex) {
            return "INDISPONIBLE";
        }
    }
}
