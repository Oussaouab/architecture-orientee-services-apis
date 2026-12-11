package ma.uae.faculte.auth.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Objects;

/**
 * Utilitaire de génération et de chargement de paires de clés RSA 2048 bits au format PEM.
 * Ne remplace jamais une paire valide existante sur disque.
 */
public final class RsaKeyGenerator {

    private static final String BEGIN_PUBLIC = "-----BEGIN PUBLIC KEY-----";
    private static final String END_PUBLIC = "-----END PUBLIC KEY-----";
    private static final String BEGIN_PRIVATE = "-----BEGIN PRIVATE KEY-----";
    private static final String END_PRIVATE = "-----END PRIVATE KEY-----";

    private RsaKeyGenerator() {
    }

    public record RsaKeyHolder(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
    }

    /**
     * Charge la paire RSA depuis les fichiers PEM donnés ou la génère si aucun des deux fichiers n'existe.
     * Lève une exception si un seul des deux fichiers est présent ou si la paire est corrompue.
     */
    public static RsaKeyHolder loadOrCreate(Path publicKeyPath, Path privateKeyPath) {
        Objects.requireNonNull(publicKeyPath, "publicKeyPath ne doit pas être nul");
        Objects.requireNonNull(privateKeyPath, "privateKeyPath ne doit pas être nul");

        boolean pubExists = Files.exists(publicKeyPath);
        boolean privExists = Files.exists(privateKeyPath);

        if (pubExists && privExists) {
            RSAPublicKey publicKey = readPublicKey(publicKeyPath);
            RSAPrivateKey privateKey = readPrivateKey(privateKeyPath);
            verifyKeyPairMatch(publicKey, privateKey);
            return new RsaKeyHolder(publicKey, privateKey);
        }

        if (pubExists != privExists) {
            throw new IllegalStateException(
                    "Paire de clés RSA incomplète : publicExists=" + pubExists + ", privateExists=" + privExists
                            + ". Aucune clé existante n'a été écrasée.");
        }

        KeyPair keyPair = generateRsa2048KeyPair();
        writePemFile(publicKeyPath, BEGIN_PUBLIC, END_PUBLIC, keyPair.getPublic().getEncoded());
        writePemFile(privateKeyPath, BEGIN_PRIVATE, END_PRIVATE, keyPair.getPrivate().getEncoded());

        return new RsaKeyHolder((RSAPublicKey) keyPair.getPublic(), (RSAPrivateKey) keyPair.getPrivate());
    }

    public static KeyPair generateRsa2048KeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algorithme RSA indisponible dans la JVM", ex);
        }
    }

    public static RSAPublicKey readPublicKey(Path path) {
        try {
            String pem = Files.readString(path, StandardCharsets.UTF_8);
            byte[] encoded = decodePem(pem, BEGIN_PUBLIC, END_PUBLIC);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PublicKey key = keyFactory.generatePublic(new X509EncodedKeySpec(encoded));
            return (RSAPublicKey) key;
        } catch (IOException | NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("Impossible de charger la clé publique RSA : " + path, ex);
        }
    }

    public static RSAPrivateKey readPrivateKey(Path path) {
        try {
            String pem = Files.readString(path, StandardCharsets.UTF_8);
            byte[] encoded = decodePem(pem, BEGIN_PRIVATE, END_PRIVATE);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PrivateKey key = keyFactory.generatePrivate(new PKCS8EncodedKeySpec(encoded));
            return (RSAPrivateKey) key;
        } catch (IOException | NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("Impossible de charger la clé privée RSA : " + path, ex);
        }
    }

    public static void verifyKeyPairMatch(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
        try {
            byte[] challenge = "faculte-rsa-pair-check".getBytes(StandardCharsets.UTF_8);
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(privateKey);
            signer.update(challenge);
            byte[] sig = signer.sign();

            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(publicKey);
            verifier.update(challenge);
            if (!verifier.verify(sig)) {
                throw new IllegalStateException("La clé publique et la clé privée RSA ne correspondent pas");
            }
        } catch (Exception ex) {
            if (ex instanceof IllegalStateException ise) {
                throw ise;
            }
            throw new IllegalStateException("Échec de vérification cryptographique de la paire RSA", ex);
        }
    }

    private static void writePemFile(Path path, String header, String footer, byte[] encoded) {
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String base64 = Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(encoded);
            String pem = header + "\n" + base64 + "\n" + footer + "\n";
            Files.writeString(path, pem, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Impossible d'écrire la clé PEM : " + path, ex);
        }
    }

    private static byte[] decodePem(String pem, String header, String footer) {
        String normalized = pem
                .replace(header, "")
                .replace(footer, "")
                .replaceAll("\\s+", "");
        return Base64.getDecoder().decode(normalized);
    }
}
