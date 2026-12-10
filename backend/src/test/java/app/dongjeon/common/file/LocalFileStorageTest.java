package app.dongjeon.common.file;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void save_thenDelete() throws Exception {
        LocalFileStorage storage = new LocalFileStorage(tempDir.toString());

        storage.save("leaflets/1/a.jpg", new byte[]{1, 2, 3});

        Path saved = tempDir.resolve("leaflets/1/a.jpg");
        assertThat(Files.readAllBytes(saved)).containsExactly(1, 2, 3);

        storage.delete("leaflets/1/a.jpg");
        assertThat(saved).doesNotExist();
    }

    @Test
    void save_pathOutsideStorage_rejected() {
        LocalFileStorage storage = new LocalFileStorage(tempDir.toString());

        assertThatThrownBy(() -> storage.save("../x.jpg", new byte[]{1}))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(tempDir.resolveSibling("x.jpg")).doesNotExist();
    }

    @Test
    void delete_missingFile_noError() {
        LocalFileStorage storage = new LocalFileStorage(tempDir.toString());

        assertThatCode(() -> storage.delete("none.jpg")).doesNotThrowAnyException();
    }
}
