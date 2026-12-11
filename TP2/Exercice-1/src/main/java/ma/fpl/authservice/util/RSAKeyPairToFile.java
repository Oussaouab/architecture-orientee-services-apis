package ma.fpl.authservice.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;

/**
 * Utilitaire de génération, lecture et validation d'une paire de clés RSA 2048 bits au format PEM
 * (clé publique X.509 et clé privée PKCS#8).
 */
public final class RSAKeyPairToFile {

    private static final int KEY_SIZE = 2048;
    private static final String PUBLIC_HEADER = "-----BEGIN PUBLIC KEY-----";
    private static final String PUBLIC_FOOTER = "-----END PUBLIC KEY-----";
    private static final String PRIVATE_HEADER = "-----BEGIN PRIVATE KEY-----";
    private static final String PRIVATE_FOOTER = "-----END PRIVATE KEY-----";

    private RSAKeyPairToFile() {
    }

    /**
     * Génère la paire de clés PEM uniquement si aucun des deux fichiers n'existe encore.
     * Si l'un des deux fichiers seulement existe, ou si la paire existante est invalide,
     * lève une exception afin de ne jamais écraser silencieusement des clés existantes.
     */
    public static KeyPair loadOrGenerateKeyPair(Path publicKeyPath, Path privateKeyPath) {
        boolean publicExists = Files.exists(publicKeyPath);
        boolean privateExists = Files.exists(privateKeyPath);

        if (publicExists && privateExists) {
            RSAPublicKey publicKey = loadPublicKey(publicKeyPath);
            RSAPrivateKey privateKey = loadPrivateKey(privateKeyPath);
            verifyKeyPairMatch(publicKey, privateKey);
            return new KeyPair(publicKey, privateKey);
        }

        if (publicExists || privateExists) {
            throw new IllegalStateException(
                    "État incohérent du répertoire des clés RSA : un seul des deux fichiers PEM existe.");
        }

        KeyPair generated = generateRsa2048KeyPair();
        writePemFile(publicKeyPath, PUBLIC_HEADER, PUBLIC_FOOTER, generated.getPublic().getEncoded());
        writePemFile(privateKeyPath, PRIVATE_HEADER, PRIVATE_FOOTER, generated.getPrivate().getEncoded());
        verifyKeyPairMatch((RSAPublicKey) generated.getPublic(), (RSAPrivateKey) generated.getPrivate());
        return generated;
    }

    public static KeyPair generateRsa2048KeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(KEY_SIZE);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Impossible de générer la paire de clés RSA 2048 bits.", ex);
        }
    }

    public static RSAPublicKey loadPublicKey(Path path) {
        try {
            String pem = Files.readString(path, StandardCharsets.UTF_8);
            byte[] der = decodePem(pem, PUBLIC_HEADER, PUBLIC_FOOTER);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(der));
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("Impossible de charger la clé publique RSA depuis : " + path, ex);
        }
    }

    public static RSAPrivateKey loadPrivateKey(Path path) {
        try {
            String pem = Files.readString(path, StandardCharsets.UTF_8);
            byte[] der = decodePem(pem, PRIVATE_HEADER, PRIVATE_FOOTER);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            return (RSAPrivateKey) keyFactory.generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("Impossible de charger la clé privée RSA depuis : " + path, ex);
        }
    }

    public static void verifyKeyPairMatch(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
        if (!publicKey.getModulus().equals(privateKey.getModulus())) {
            throw new IllegalStateException("La clé publique et la clé privée RSA ne partagent pas le même module.");
        }
        if (privateKey instanceof RSAPrivateCrtKey crtKey
                && !publicKey.getPublicExponent().equals(crtKey.getPublicExponent())) {
            throw new IllegalStateException("L'exposant public ne correspond pas à la clé privée RSA.");
        }
        try {
            byte[] probe = "rsa-keypair-verification".getBytes(StandardCharsets.UTF_8);
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(privateKey);
            signer.update(probe);
            byte[] signature = signer.sign();

            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(publicKey);
            verifier.update(probe);
            if (!verifier.verify(signature)) {
                throw new IllegalStateException("La vérification cryptographique de la paire RSA a échoué.");
            }
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Erreur lors de la vérification cryptographique de la paire RSA.", ex);
        }
    }

    private static void writePemFile(Path path, String header, String footer, byte[] encoded) {
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String base64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.UTF_8)).encodeToString(encoded);
            String pem = header + "\n" + base64 + "\n" + footer + "\n";
            Files.writeString(path, pem, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        } catch (IOException ex) {
            throw new IllegalStateException("Impossible d'écrire le fichier PEM : " + path, ex);
        }
    }

    private static byte[] decodePem(String pem, String header, String footer) {
        if (!pem.contains(header) || !pem.contains(footer)) {
            throw new IllegalArgumentException("Format PEM invalide.");
        }
        String sanitized = pem
                .replace(header, "")
                .replace(footer, "")
                .replaceAll("\\s+", "");
        byte[] decoded = Base64.getDecoder().decode(sanitized);
        if (decoded.length == 0) {
            throw new IllegalArgumentException("Contenu PEM vide.");
        }
        return Arrays.copyOf(decoded, decoded.length);
    }
}
