package ma.fpl.authservice.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RSAKeyPairToFileTest {

    @TempDir
    Path tempDir;

    @Test
    void loadOrGenerateKeyPair_creeEtConserveLesClesExistantesSansEcrasement() throws Exception {
        Path pub = tempDir.resolve("publicKey.pem");
        Path priv = tempDir.resolve("privateKey.pem");

        KeyPair first = RSAKeyPairToFile.loadOrGenerateKeyPair(pub, priv);
        assertTrue(Files.exists(pub));
        assertTrue(Files.exists(priv));
        String pubPemBefore = Files.readString(pub);
        String privPemBefore = Files.readString(priv);
        assertTrue(pubPemBefore.contains("BEGIN PUBLIC KEY"));
        assertTrue(privPemBefore.contains("BEGIN PRIVATE KEY"));

        // Second appel : les fichiers ne doivent pas être régénérés ni écrasés
        KeyPair second = RSAKeyPairToFile.loadOrGenerateKeyPair(pub, priv);
        assertEquals(pubPemBefore, Files.readString(pub));
        assertEquals(privPemBefore, Files.readString(priv));
        assertEquals(
                ((RSAPublicKey) first.getPublic()).getModulus(),
                ((RSAPublicKey) second.getPublic()).getModulus()
        );
        RSAKeyPairToFile.verifyKeyPairMatch((RSAPublicKey) second.getPublic(), (RSAPrivateKey) second.getPrivate());
    }

    @Test
    void verifyKeyPairMatch_paireIncoherente_leveException() {
        KeyPair pair1 = RSAKeyPairToFile.generateRsa2048KeyPair();
        KeyPair pair2 = RSAKeyPairToFile.generateRsa2048KeyPair();

        assertThrows(IllegalStateException.class, () ->
                RSAKeyPairToFile.verifyKeyPairMatch((RSAPublicKey) pair1.getPublic(), (RSAPrivateKey) pair2.getPrivate()));
    }

    @Test
    void loadOrGenerateKeyPair_unSeulFichierExistant_refuseEcrasement() throws Exception {
        Path pub = tempDir.resolve("publicKey.pem");
        Path priv = tempDir.resolve("privateKey.pem");
        Files.writeString(pub, "partial");

        assertThrows(IllegalStateException.class, () -> RSAKeyPairToFile.loadOrGenerateKeyPair(pub, priv));
    }
}
