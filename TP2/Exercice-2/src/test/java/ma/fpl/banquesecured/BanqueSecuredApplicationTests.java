package ma.fpl.banquesecured;

import ma.fpl.banquesecured.support.TestRsaKeys;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.file.Path;
import java.security.KeyPair;

@SpringBootTest
class BanqueSecuredApplicationTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerTestKey(DynamicPropertyRegistry registry) {
        KeyPair kp = TestRsaKeys.generateTemporaryKeyPair();
        Path pub = TestRsaKeys.writePublicKeyPem(tempDir.resolve("publicKey.pem"), kp);
        registry.add("rsa.public-key-path", () -> pub.toAbsolutePath().toString());
    }

    @Test
    void contextLoads() {
    }
}
