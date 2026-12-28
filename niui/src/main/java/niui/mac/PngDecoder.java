package niui.mac;

import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static niui.mac.Mac.NULL;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;

/// Decodes PNGs with CoreGraphics, without loading a desktop toolkit.
public final class PngDecoder {
    private static final int MAX_BYTES = 64 * 1024 * 1024, MAX_PIXELS = 64 * 1024 * 1024;
    private static final long SIGNATURE = 0x89504E470D0A1A0AL;
    private static final int IHDR = 0x49484452;
    private static final int IDAT = 0x49444154, IEND = 0x49454E44;

    /// Premultiplied sRGB pixels in top-to-bottom row order.
    /// @param width width in pixels
    /// @param height height in pixels
    /// @param pixels colors in top-to-bottom row order
    public record Decoded(int width, int height, int[] pixels) {}

    private PngDecoder() {}

    /// Reads the image and checks its dimensions before calling CoreGraphics.
    /// @param input PNG data
    /// @return the decoded pixels
    /// @throws IOException if the PNG is invalid, too large, or cannot be read
    public static Decoded decode(InputStream input) throws IOException {
        var bytes = input.readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) throw new IOException("PNG file is too large");
        var header = ByteBuffer.wrap(bytes);
        if (bytes.length < 33 || header.getLong() != SIGNATURE || header.getInt() != 13 || header.getInt() != IHDR) {
            throw new IOException("Invalid PNG header");
        }
        var width = header.getInt();
        var height = header.getInt();
        if (width <= 0 || height <= 0 || (long) width * height > MAX_PIXELS) {
            throw new IOException("Invalid or oversized PNG dimensions");
        }
        verifyChunks(bytes, header.position(Long.BYTES));

        try (var arena = Arena.ofConfined()) {
            var contents = arena.allocateFrom(JAVA_BYTE, bytes);
            var data = (MemorySegment) Fn.P_PPJ.invokeExact(Sym.CFDataCreate, NULL, contents, (long) bytes.length);
            if (data.equals(NULL)) throw new IOException("Could not allocate PNG data");
            try {
                return decode(arena, data, width, height);
            } finally {
                Mac.run(Sym.CFRelease, data);
            }
        } catch (IOException e) {
            throw e;
        } catch (Throwable t) {
            throw Mac.fail(t);
        }
    }

    /// CoreGraphics can draw a corrupted PNG as transparent pixels without reporting an error.
    private static void verifyChunks(byte[] bytes, ByteBuffer chunks) throws IOException {
        var crc = new CRC32();
        var hasData = false;
        while (chunks.remaining() >= 12) {
            var length = chunks.getInt();
            if (length < 0 || length > chunks.remaining() - 8) break;
            var start = chunks.position();
            var type = chunks.getInt();
            chunks.position(chunks.position() + length);
            crc.reset();
            crc.update(bytes, start, 4 + length);
            if ((int) crc.getValue() != chunks.getInt()) throw new IOException("Invalid PNG checksum");
            if (type == IDAT) hasData = true;
            if (type == IEND) {
                if (hasData && length == 0 && !chunks.hasRemaining()) return;
                break;
            }
        }
        throw new IOException("Incomplete PNG");
    }

    private static Decoded decode(Arena arena, MemorySegment data, int width, int height) throws Throwable {
        var provider = Mac.call(Sym.CGDataProviderCreateWithCFData, data);
        if (provider.equals(NULL)) throw new IOException("Could not create PNG data provider");
        try {
            var image = (MemorySegment) Fn.P_PPBI.invokeExact(Sym.CGImageCreateWithPNGDataProvider,
                    provider, NULL, (byte) 0, 0);
            if (image.equals(NULL)) throw new IOException("Could not decode PNG");
            try {
                if (Mac.callLong(Sym.CGImageGetWidth, image) != width
                        || Mac.callLong(Sym.CGImageGetHeight, image) != height) {
                    throw new IOException("PNG dimensions do not match its header");
                }
                var pixels = arena.allocate(JAVA_INT, (long) width * height);
                var context = Surface.createContext(pixels, width, height, width);
                try {
                    Mac.drawImage(context, width, height, image);
                    return new Decoded(width, height, pixels.toArray(JAVA_INT));
                } finally {
                    Mac.run(Sym.CGContextRelease, context);
                }
            } finally {
                Mac.run(Sym.CGImageRelease, image);
            }
        } finally {
            Mac.run(Sym.CGDataProviderRelease, provider);
        }
    }
}
