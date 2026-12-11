package ma.fpl.banquesecured.support;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

/**
 * Génère uniquement une paire de clés RSA temporaire isolée pour les tests automatisés,
 * sans jamais toucher aux clés réelles d'auth-service.
 */
public final class TestRsaKeys {

    private TestRsaKeys() {
    }

    public static KeyPair generateTemporaryKeyPair() {
        try {
            KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
            gen.initialize(2048);
            return gen.generateKeyPair();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static Path writePublicKeyPem(Path target, KeyPair keyPair) {
        try {
            Files.createDirectories(target.getParent());
            String b64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.UTF_8))
                    .encodeToString(keyPair.getPublic().getEncoded());
            String pem = "-----BEGIN PUBLIC KEY-----\n" + b64 + "\n-----END PUBLIC KEY-----\n";
            return Files.writeString(target, pem, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
