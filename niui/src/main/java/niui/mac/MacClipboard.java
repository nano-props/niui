package niui.mac;

import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static niui.mac.Mac.NULL;
import static niui.mac.Mac.cls;
import static niui.mac.Mac.msg;
import static niui.mac.Mac.sel;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;
import niui.Clipboard;
import org.jspecify.annotations.Nullable;

/// Plain text on the macOS general pasteboard.
final class MacClipboard implements Clipboard {
    private static final int UTF8 = 0x08000100;

    @Override
    public @Nullable String readText() {
        return read(msg(cls("NSPasteboard"), sel("generalPasteboard")));
    }

    static String read(MemorySegment pasteboard) {
        try (var arena = Arena.ofConfined()) {
            var type = msg(cls("NSString"), sel("stringWithUTF8String:"), arena.allocateFrom("public.utf8-plain-text"));
            var text = msg(pasteboard, sel("stringForType:"), type);
            return text.equals(NULL) ? null : Mac.string(text);
        }
    }

    @Override
    public boolean writeText(String text) {
        return write(msg(cls("NSPasteboard"), sel("generalPasteboard")), text);
    }

    static boolean write(MemorySegment pasteboard, String text) {
        try (var arena = Arena.ofConfined()) {
            var type = msg(cls("NSString"), sel("stringWithUTF8String:"), arena.allocateFrom("public.utf8-plain-text"));
            var encoded = text.getBytes(StandardCharsets.UTF_8);
            var value = (MemorySegment) Fn.P_PPJIB.invokeExact(Sym.CFStringCreateWithBytes, NULL,
                    arena.allocateFrom(JAVA_BYTE, encoded), (long) encoded.length, UTF8, (byte) 0);
            if (value.equals(NULL)) return false;
            try {
                Mac.msgLong(pasteboard, sel("clearContents"));
                return (byte) Fn.B_PPPP.invokeExact(Sym.objc_msgSend, pasteboard,
                        sel("setString:forType:"), value, type) != 0;
            } finally {
                Mac.run(Sym.CFRelease, value);
            }
        } catch (Throwable t) { throw Mac.fail(t); }
    }
}
