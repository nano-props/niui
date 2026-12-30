package niui.mac;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static niui.mac.Mac.NULL;
import static niui.mac.Mac.cls;
import static niui.mac.Mac.msg;
import static niui.mac.Mac.sel;
import static niui.mac.Mac.send;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class MacApplicationTest {
    private static final long OPTION = 1L << 19, COMMAND = 1L << 20;

    private record Item(String title, String action, String key, long modifiers, boolean separator) {}

    @Test
    void readsFourCharacterCodesAsC() {
        assertEquals(0x61657674, MacApplication.code("aevt"));
        assertEquals(0x7768793F, MacApplication.code("why?"));
    }

    @Test
    void buildsTheDefaultApplicationMenu() {
        var pool = Mac.call(Sym.objc_autoreleasePoolPush);
        var services = msg(cls("NSMenu"), sel("new"));
        var menubar = MacApplication.menubar("Demo", services);
        try {
            assertEquals(1, Mac.msgLong(menubar, sel("numberOfItems")));
            var appMenu = msg(item(menubar, 0), sel("submenu"));
            assertEquals(List.of(
                    new Item("About Demo", "orderFrontStandardAboutPanel:", "", COMMAND, false),
                    new Item("", "", "", COMMAND, true),
                    new Item("Services", "submenuAction:", "", COMMAND, false),
                    new Item("Hide Demo", "hide:", "h", COMMAND, false),
                    new Item("Hide Others", "hideOtherApplications:", "h", OPTION | COMMAND, false),
                    new Item("Show All", "unhideAllApplications:", "", COMMAND, false),
                    new Item("", "", "", COMMAND, true),
                    new Item("Quit Demo", "terminate:", "q", COMMAND, false)), items(appMenu));
            assertEquals(services.address(), msg(item(appMenu, 2), sel("submenu")).address());
        } finally {
            send(menubar, sel("release"));
            send(services, sel("release"));
            Mac.run(Sym.objc_autoreleasePoolPop, pool);
        }
    }

    @Test
    void cancelsAQuitAndAsksTheWindowLoopToEnd() throws Throwable {
        var pool = Mac.call(Sym.objc_autoreleasePoolPush);
        var delegate = msg(MacApplication.NativeClass.TYPE, sel("new"));
        try {
            var shouldTerminate = Linker.nativeLinker().downcallHandle(Sym.objc_msgSend,
                    FunctionDescriptor.of(JAVA_LONG, ADDRESS, ADDRESS, ADDRESS));
            MacApplication.takeQuitRequest();
            var reply = (long) shouldTerminate.invokeExact(delegate, sel("applicationShouldTerminate:"), NULL);
            assertEquals(0, reply, "NSTerminateCancel");
            assertTrue(MacApplication.takeQuitRequest());
            assertFalse(MacApplication.takeQuitRequest());
        } finally {
            send(delegate, sel("release"));
            Mac.run(Sym.objc_autoreleasePoolPop, pool);
        }
    }

    private static MemorySegment item(MemorySegment menu, long index) {
        try {
            return (MemorySegment) Fn.P_PPJ.invokeExact(Sym.objc_msgSend, menu, sel("itemAtIndex:"), index);
        } catch (Throwable t) { throw Mac.fail(t); }
    }

    private static List<Item> items(MemorySegment menu) {
        var items = new ArrayList<Item>();
        for (long i = 0, count = Mac.msgLong(menu, sel("numberOfItems")); i < count; i++) {
            var item = item(menu, i);
            var action = msg(item, sel("action"));
            items.add(new Item(Mac.string(msg(item, sel("title"))),
                    action.equals(NULL) ? "" : Mac.string(Mac.call(Sym.fn("NSStringFromSelector"), action)),
                    Mac.string(msg(item, sel("keyEquivalent"))),
                    Mac.msgLong(item, sel("keyEquivalentModifierMask")),
                    Mac.msgBool(item, sel("isSeparatorItem"))));
        }
        return items;
    }
}
