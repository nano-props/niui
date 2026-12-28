package niui.mac;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import niui.Bitmap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class PngDecoderTest {
    @Test
    void decodesTopDownPixelsAndAlpha(@TempDir Path directory) throws IOException {
        var path = directory.resolve("test.png");
        var pixels = new int[] {0xFFFF0000, 0x80000080, 0xFF00FF00, 0};
        Png.write(path, 2, 2, i -> pixels[i]);
        try (var input = Files.newInputStream(path)) {
            var bitmap = Bitmap.fromPng(input);
            assertEquals(2, bitmap.width());
            assertEquals(2, bitmap.height());
            for (var i = 0; i < pixels.length; i++) {
                assertEquals(pixels[i], bitmap.premultipliedArgb(i % 2, i / 2));
            }
        }
    }

    @Test
    void rejectsInvalidPng() {
        assertThrows(IOException.class, () -> Bitmap.fromPng(new ByteArrayInputStream(new byte[32])));
    }

    @Test
    void rejectsTruncatedOrDamagedPngWithAValidHeader(@TempDir Path directory) throws IOException {
        var path = directory.resolve("test.png");
        Png.write(path, 2, 2, _ -> 0xFFFF0000);
        var bytes = Files.readAllBytes(path);
        var truncated = Arrays.copyOf(bytes, bytes.length - 1);
        assertThrows(IOException.class, () -> Bitmap.fromPng(new ByteArrayInputStream(truncated)));
        bytes[41] ^= 0x01; // The first byte of IDAT after the signature and IHDR.
        assertThrows(IOException.class, () -> Bitmap.fromPng(new ByteArrayInputStream(bytes)));
    }
}
