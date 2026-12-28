package niui.mac;

import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class MacStringTest {
    @ParameterizedTest
    @ValueSource(strings = {"", "alpha\0βeta🙂\0"})
    void readsTheFullNativeString(String expected) throws Throwable {
        try (var arena = Arena.ofConfined()) {
            var bytes = expected.getBytes(StandardCharsets.UTF_8);
            var value = (MemorySegment) Fn.P_PPJIB.invokeExact(Sym.CFStringCreateWithBytes, Mac.NULL,
                    arena.allocateFrom(JAVA_BYTE, bytes), (long) bytes.length, 0x08000100, (byte) 0);
            assertNotEquals(Mac.NULL, value);
            try {
                assertEquals(expected, Mac.string(value));
            } finally {
                Mac.run(Sym.CFRelease, value);
            }
        }
    }
}
