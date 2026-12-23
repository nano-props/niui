package niui.mac;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.IntUnaryOperator;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

/// Writes pixels as an RGBA PNG, for `NIUI_SNAPSHOT`. Needs no screen recording permission.
final class Png {
    private Png() {}

    /// `pixel` maps a pixel index to its premultiplied `0xAARRGGBB` value.
    static void write(Path path, int width, int height, IntUnaryOperator pixel) throws IOException {
        var raw = new ByteArrayOutputStream();
        try (var z = new DeflaterOutputStream(raw)) {
            var row = new byte[1 + width * 4];
            for (var y = 0; y < height; y++) {
                for (var x = 0; x < width; x++) {
                    int c = pixel.applyAsInt(y * width + x), a = c >>> 24, o = 1 + x * 4;
                    // Stored premultiplied; PNG wants straight alpha.
                    row[o] = unpremultiply(c >> 16 & 255, a);
                    row[o + 1] = unpremultiply(c >> 8 & 255, a);
                    row[o + 2] = unpremultiply(c & 255, a);
                    row[o + 3] = (byte) a;
                }
                z.write(row);
            }
        }
        var header = new ByteArrayOutputStream();
        try (var h = new DataOutputStream(header)) {
            h.writeInt(width);
            h.writeInt(height);
            h.write(new byte[] {8, 6, 0, 0, 0});
        }
        var png = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(png)) {
            out.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
            chunk(out, "IHDR", header.toByteArray());
            chunk(out, "IDAT", raw.toByteArray());
            chunk(out, "IEND", new byte[0]);
        }
        Files.write(path, png.toByteArray());
    }

    private static byte unpremultiply(int channel, int alpha) {
        return (byte) (alpha == 0 ? 0 : channel * 255 / alpha);
    }

    private static void chunk(DataOutputStream out, String type, byte[] data) throws IOException {
        var t = type.getBytes(StandardCharsets.US_ASCII);
        var crc = new CRC32();
        crc.update(t);
        crc.update(data);
        out.writeInt(data.length);
        out.write(t);
        out.write(data);
        out.writeInt((int) crc.getValue());
    }
}
