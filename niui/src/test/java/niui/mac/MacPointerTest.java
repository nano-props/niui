package niui.mac;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_DOUBLE;
import static java.lang.foreign.ValueLayout.JAVA_FLOAT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static niui.mac.Mac.NULL;
import static niui.mac.Mac.sel;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import niui.App;
import niui.Clipboard;
import niui.Input;
import niui.TextFieldState;
import niui.Ui;
import org.junit.jupiter.api.Test;

final class MacPointerTest {
    private static final long LEFT_DOWN = 1, LEFT_UP = 2, SHIFT = 1L << 17;

    @Test
    void shiftClickExtendsTheSelectionThroughNativePointerInput() throws Throwable {
        var pool = Mac.call(Sym.objc_autoreleasePoolPush);
        try (var arena = Arena.ofConfined(); var fonts = new MacText()) {
            var input = new Input();
            var clipboard = new String[1];
            input.clipboard = new Clipboard() {
                public String readText() { return clipboard[0]; }
                public boolean writeText(String text) {
                    clipboard[0] = text;
                    return true;
                }
            };
            var ui = new Ui(fonts);
            var state = new TextFieldState("abcdef");
            App field = view -> view.textInput(state, "");
            assertTrue(ui.build(field, input, 200, 240));

            var mouseEvent = Linker.nativeLinker().downcallHandle(Sym.objc_msgSend, FunctionDescriptor.of(ADDRESS,
                    ADDRESS, ADDRESS, JAVA_LONG, Fn.POINT, JAVA_LONG, JAVA_DOUBLE,
                    JAVA_LONG, ADDRESS, JAVA_LONG, JAVA_LONG, JAVA_FLOAT));
            var eventClass = Mac.cls("NSEvent");
            var eventFactory = sel("mouseEventWithType:location:modifierFlags:timestamp:windowNumber:"
                    + "context:eventNumber:clickCount:pressure:");
            for (var flags : new long[] {0, SHIFT}) {
                var point = arena.allocateFrom(JAVA_DOUBLE, flags == 0 ? 8 : 160, 225);
                for (var type : new long[] {LEFT_DOWN, LEFT_UP}) {
                    var event = (MemorySegment) mouseEvent.invokeExact(eventClass,
                            eventFactory, type, point, flags, 0.0, 0L, NULL, 0L, 1L, 1.0f);
                    var eventType = (int) Mac.msgLong(event, sel("type"));
                    // A different window must ignore the event before changing any input state.
                    var target = Mac.msg(event, sel("window"));
                    var other = new Input();
                    assertFalse(MacWindow.readPointer(other, MemorySegment.ofAddress(1), event, eventType, 240));
                    assertEquals(-1f, other.mouseX);
                    assertFalse(other.pressed || other.released || other.shift);
                    assertTrue(MacWindow.readPointer(input, target, event, eventType, 240));
                    assertTrue(ui.build(field, input, 200, 240));
                }
            }

            input.key = Input.Key.COPY;
            assertTrue(ui.build(field, input, 200, 240));
            assertEquals("abcdef", clipboard[0]);
        } finally {
            Mac.run(Sym.objc_autoreleasePoolPop, pool);
        }
    }
}
