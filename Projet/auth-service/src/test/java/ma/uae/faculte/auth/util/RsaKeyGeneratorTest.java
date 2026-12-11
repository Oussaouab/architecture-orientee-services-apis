package ma.uae.faculte.auth.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RsaKeyGeneratorTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldGenerateKeysOnceAndReloadWithoutOverwriting() throws Exception {
        Path pub = tempDir.resolve("public.pem");
        Path priv = tempDir.resolve("private.pem");

        RsaKeyGenerator.RsaKeyHolder first = RsaKeyGenerator.loadOrCreate(pub, priv);
        assertThat(Files.exists(pub)).isTrue();
        assertThat(Files.exists(priv)).isTrue();
        assertThat(first.publicKey().getModulus().bitLength()).isEqualTo(2048);

        String pubContentBefore = Files.readString(pub);
        String privContentBefore = Files.readString(priv);

        RsaKeyGenerator.RsaKeyHolder second = RsaKeyGenerator.loadOrCreate(pub, priv);
        assertThat(Files.readString(pub)).isEqualTo(pubContentBefore);
        assertThat(Files.readString(priv)).isEqualTo(privContentBefore);
        assertThat(second.publicKey()).isEqualTo(first.publicKey());
    }

    @Test
    void shouldRejectIncompleteKeyPairWithoutOverwriting() throws Exception {
        Path pub = tempDir.resolve("only-pub.pem");
        Path priv = tempDir.resolve("missing-priv.pem");
        Files.writeString(pub, "existing-content");

        assertThatThrownBy(() -> RsaKeyGenerator.loadOrCreate(pub, priv))
                .isInstanceOf(IllegalStateException.class);
        assertThat(Files.readString(pub)).isEqualTo("existing-content");
    }
}
