package niui.mac;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_DOUBLE;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/// Typed wrappers over [Fn] and [Sym]: Objective-C messages and C calls.
final class Mac {
    private Mac() {}

    static final MemorySegment NULL = MemorySegment.NULL;
    private static final long NS_UTF8_STRING_ENCODING = 4;

    /// An `NSPoint`, copied out of native memory.
    record Point(double x, double y) {}

    /// An `NSRect`, copied out of native memory.
    record Rect(double x, double y, double width, double height) {}

    /// Space for struct results, reused by every call. [#msgPoint] and [#msgRect] copy the result
    /// into a record at once, so callers never see the buffer.
    private static final SegmentAllocator RESULT =
            SegmentAllocator.prefixAllocator(Arena.global().allocate(Fn.RECT));

    private static final Map<String, MemorySegment> SELECTORS = new HashMap<>();

    static RuntimeException fail(Throwable t) {
        return switch (t) {
            case RuntimeException r -> r;
            case Error e -> throw e;
            default -> new RuntimeException(t);
        };
    }

    static String string(MemorySegment nsString) {
        if (nsString.equals(NULL)) return "";
        var bytes = msg(nsString, sel("UTF8String"));
        if (bytes.equals(NULL)) return "";
        var length = msgLong(nsString, sel("lengthOfBytesUsingEncoding:"), NS_UTF8_STRING_ENCODING);
        return new String(bytes.reinterpret(length).toArray(JAVA_BYTE), StandardCharsets.UTF_8);
    }

    /// An autoreleased `NSString` with a copy of `value`.
    static MemorySegment nsString(String value) {
        try (var a = Arena.ofConfined()) {
            return msg(cls("NSString"), sel("stringWithUTF8String:"), a.allocateFrom(value));
        }
    }

    static MemorySegment cls(String name) {
        try (var a = Arena.ofConfined()) {
            return (MemorySegment) Fn.P_P.invokeExact(Sym.objc_getClass, a.allocateFrom(name));
        } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment sel(String name) {
        return SELECTORS.computeIfAbsent(name, n -> {
            try {
                return (MemorySegment) Fn.P_P.invokeExact(Sym.sel_registerName, Arena.global().allocateFrom(n));
            } catch (Throwable t) { throw fail(t); }
        });
    }

    /// A struct argument of doubles, allocated in `arena`.
    private static MemorySegment doubles(Arena arena, double... values) {
        return arena.allocateFrom(JAVA_DOUBLE, values);
    }

    /// A `CFDictionary` of CoreFoundation objects. Release it with `CFRelease`.
    static MemorySegment dictionary(Arena arena, MemorySegment[] keys, MemorySegment[] values) {
        try {
            return (MemorySegment) Fn.P_PPPJPP.invokeExact(Sym.CFDictionaryCreate, NULL, pointers(arena, keys),
                    pointers(arena, values), (long) keys.length, Sym.kCFTypeDictionaryKeyCallBacks,
                    Sym.kCFTypeDictionaryValueCallBacks);
        } catch (Throwable t) { throw fail(t); }
    }

    private static MemorySegment pointers(Arena arena, MemorySegment[] values) {
        var array = arena.allocate(ADDRESS, values.length);
        for (var i = 0; i < values.length; i++) array.setAtIndex(ADDRESS, i, values[i]);
        return array;
    }

    // Objective-C messages.

    static MemorySegment msg(MemorySegment self, MemorySegment sel) {
        try { return (MemorySegment) Fn.P_PP.invokeExact(Sym.objc_msgSend, self, sel); } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment msg(MemorySegment self, MemorySegment sel, MemorySegment arg) {
        try { return (MemorySegment) Fn.P_PPP.invokeExact(Sym.objc_msgSend, self, sel, arg); } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment msg(MemorySegment self, MemorySegment sel, int arg) {
        try { return (MemorySegment) Fn.P_PPI.invokeExact(Sym.objc_msgSend, self, sel, arg); } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment msg(MemorySegment self, MemorySegment sel, long arg) {
        try { return (MemorySegment) Fn.P_PPJ.invokeExact(Sym.objc_msgSend, self, sel, arg); } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment msg(MemorySegment self, MemorySegment sel, double arg) {
        try { return (MemorySegment) Fn.P_PPD.invokeExact(Sym.objc_msgSend, self, sel, arg); } catch (Throwable t) { throw fail(t); }
    }

    static void send(MemorySegment self, MemorySegment sel, Point p) {
        try (var a = Arena.ofConfined()) {
            Fn.V_PP_POINT.invokeExact(Sym.objc_msgSend, self, sel, doubles(a, p.x(), p.y()));
        } catch (Throwable t) { throw fail(t); }
    }

    static void setContentMinSize(MemorySegment window, double width, double height) {
        // NSSize and NSPoint both pass two CGFloat values.
        send(window, sel("setContentMinSize:"), new Point(width, height));
    }

    static void send(MemorySegment self, MemorySegment sel, Rect r) {
        try (var a = Arena.ofConfined()) {
            Fn.V_PP_RECT.invokeExact(Sym.objc_msgSend, self, sel, doubles(a, r.x(), r.y(), r.width(), r.height()));
        } catch (Throwable t) { throw fail(t); }
    }

    static void trackPointer(MemorySegment view) {
        // Enter/exit events for the visible rect, also during drags.
        long options = 0x01 | 0x80 | 0x200 | 0x400;
        try (var arena = Arena.ofConfined()) {
            var tracking = (MemorySegment) Fn.P_PP_RECT_JPP.invokeExact(Sym.objc_msgSend,
                    msg(cls("NSTrackingArea"), sel("alloc")), sel("initWithRect:options:owner:userInfo:"),
                    doubles(arena, 0, 0, 0, 0), options, view, NULL);
            send(view, sel("addTrackingArea:"), tracking);
            send(tracking, sel("release"));
        } catch (Throwable t) { throw fail(t); }
    }

    static void send(MemorySegment self, MemorySegment sel) {
        try { Fn.V_PP.invokeExact(Sym.objc_msgSend, self, sel); } catch (Throwable t) { throw fail(t); }
    }

    static void send(MemorySegment self, MemorySegment sel, MemorySegment arg) {
        try { Fn.V_PPP.invokeExact(Sym.objc_msgSend, self, sel, arg); } catch (Throwable t) { throw fail(t); }
    }

    static void send(MemorySegment self, MemorySegment sel, MemorySegment arg, boolean flag) {
        try { Fn.V_PPPB.invokeExact(Sym.objc_msgSend, self, sel, arg, (byte) (flag ? 1 : 0)); } catch (Throwable t) { throw fail(t); }
    }

    static void send(MemorySegment self, MemorySegment sel, boolean arg) {
        try { Fn.V_PPB.invokeExact(Sym.objc_msgSend, self, sel, (byte) (arg ? 1 : 0)); } catch (Throwable t) { throw fail(t); }
    }

    static void send(MemorySegment self, MemorySegment sel, long arg) {
        try { Fn.V_PPJ.invokeExact(Sym.objc_msgSend, self, sel, arg); } catch (Throwable t) { throw fail(t); }
    }

    static void send(MemorySegment self, MemorySegment sel, double arg) {
        try { Fn.V_PPD.invokeExact(Sym.objc_msgSend, self, sel, arg); } catch (Throwable t) { throw fail(t); }
    }

    static long msgLong(MemorySegment self, MemorySegment sel) {
        try { return (long) Fn.J_PP.invokeExact(Sym.objc_msgSend, self, sel); } catch (Throwable t) { throw fail(t); }
    }

    private static long msgLong(MemorySegment self, MemorySegment sel, long arg) {
        try { return (long) Fn.J_PPJ.invokeExact(Sym.objc_msgSend, self, sel, arg); } catch (Throwable t) { throw fail(t); }
    }

    static int msgInt(MemorySegment self, MemorySegment sel) {
        try { return (int) Fn.I_PP.invokeExact(Sym.objc_msgSend, self, sel); } catch (Throwable t) { throw fail(t); }
    }

    static int msgShort(MemorySegment self, MemorySegment sel) {
        try { return ((short) Fn.S_PP.invokeExact(Sym.objc_msgSend, self, sel)) & 0xFFFF; } catch (Throwable t) { throw fail(t); }
    }

    static boolean msgBool(MemorySegment self, MemorySegment sel) {
        try { return (byte) Fn.B_PP.invokeExact(Sym.objc_msgSend, self, sel) != 0; } catch (Throwable t) { throw fail(t); }
    }

    static boolean msgBool(MemorySegment self, MemorySegment sel, MemorySegment arg) {
        try { return (byte) Fn.B_PPP.invokeExact(Sym.objc_msgSend, self, sel, arg) != 0; } catch (Throwable t) { throw fail(t); }
    }

    static double msgDouble(MemorySegment self, MemorySegment sel) {
        try { return (double) Fn.D_PP.invokeExact(Sym.objc_msgSend, self, sel); } catch (Throwable t) { throw fail(t); }
    }

    static Point msgPoint(MemorySegment self, MemorySegment sel) {
        try {
            var p = (MemorySegment) Fn.POINT_PP.invokeExact(Sym.objc_msgSend, RESULT, self, sel);
            return new Point(p.getAtIndex(JAVA_DOUBLE, 0), p.getAtIndex(JAVA_DOUBLE, 1));
        } catch (Throwable t) { throw fail(t); }
    }

    static Rect msgRect(MemorySegment self, MemorySegment sel) {
        return callRect(Sym.objc_msgSend, self, sel);
    }

    static Rect callRect(MemorySegment function, MemorySegment first, MemorySegment second) {
        try {
            var r = (MemorySegment) Fn.RECT_PP.invokeExact(function, RESULT, first, second);
            return new Rect(r.getAtIndex(JAVA_DOUBLE, 0), r.getAtIndex(JAVA_DOUBLE, 1),
                    r.getAtIndex(JAVA_DOUBLE, 2), r.getAtIndex(JAVA_DOUBLE, 3));
        } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment initWindow(MemorySegment window, double width, double height, long style) {
        try (var a = Arena.ofConfined()) {
            return (MemorySegment) Fn.P_PP_RECT_JJB.invokeExact(Sym.objc_msgSend, window,
                    sel("initWithContentRect:styleMask:backing:defer:"), doubles(a, 0, 0, width, height), style,
                    2L /* buffered */, (byte) 0);
        } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment nextEvent(MemorySegment app, MemorySegment until) {
        try {
            return (MemorySegment) Fn.P_PPJPPB.invokeExact(Sym.objc_msgSend, app,
                    sel("nextEventMatchingMask:untilDate:inMode:dequeue:"), -1L, until, Sym.NSDefaultRunLoopMode, (byte) 1);
        } catch (Throwable t) { throw fail(t); }
    }

    /// An event of `type` with no location, window or data, such as one that only wakes the event loop.
    static MemorySegment applicationEvent(long type) {
        try (var a = Arena.ofConfined()) {
            return (MemorySegment) Fn.P_PPJ_POINT_JDJPSJJ.invokeExact(Sym.objc_msgSend, cls("NSEvent"),
                    sel("otherEventWithType:location:modifierFlags:timestamp:windowNumber:context:subtype:data1:data2:"),
                    type, doubles(a, 0, 0), 0L, 0.0, 0L, NULL, (short) 0, 0L, 0L);
        } catch (Throwable t) { throw fail(t); }
    }

    // C functions.

    static MemorySegment call(MemorySegment fn) {
        try { return (MemorySegment) Fn.P.invokeExact(fn); } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment call(MemorySegment fn, MemorySegment a) {
        try { return (MemorySegment) Fn.P_P.invokeExact(fn, a); } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment call(MemorySegment fn, MemorySegment a, MemorySegment b, MemorySegment c) {
        try { return (MemorySegment) Fn.P_PPP.invokeExact(fn, a, b, c); } catch (Throwable t) { throw fail(t); }
    }

    static MemorySegment call(MemorySegment fn, MemorySegment a, long b, MemorySegment c) {
        try { return (MemorySegment) Fn.P_PJP.invokeExact(fn, a, b, c); } catch (Throwable t) { throw fail(t); }
    }

    static int callInt(MemorySegment fn, MemorySegment a, int b, MemorySegment c) {
        try { return (int) Fn.I_PIP.invokeExact(fn, a, b, c); } catch (Throwable t) { throw fail(t); }
    }

    static long callLong(MemorySegment fn, MemorySegment a) {
        try { return (long) Fn.J_P.invokeExact(fn, a); } catch (Throwable t) { throw fail(t); }
    }

    static boolean callBool(MemorySegment fn, MemorySegment a) {
        try { return (byte) Fn.B_P.invokeExact(fn, a) != 0; } catch (Throwable t) { throw fail(t); }
    }

    static void run(MemorySegment fn, MemorySegment a, MemorySegment b, MemorySegment c) {
        try { Fn.V_PPP.invokeExact(fn, a, b, c); } catch (Throwable t) { throw fail(t); }
    }

    static void run(MemorySegment fn, MemorySegment a) {
        try { Fn.V_P.invokeExact(fn, a); } catch (Throwable t) { throw fail(t); }
    }

    static void run(MemorySegment fn, MemorySegment a, MemorySegment b) {
        try { Fn.V_PP.invokeExact(fn, a, b); } catch (Throwable t) { throw fail(t); }
    }

    static void run(MemorySegment fn, MemorySegment a, double x, double y) {
        try { Fn.V_PDD.invokeExact(fn, a, x, y); } catch (Throwable t) { throw fail(t); }
    }

    static void run(MemorySegment fn, MemorySegment a, double x, double y, double z, double w) {
        try { Fn.V_PDDDD.invokeExact(fn, a, x, y, z, w); } catch (Throwable t) { throw fail(t); }
    }

    static void drawImage(MemorySegment ctx, double width, double height, MemorySegment image) {
        try (var a = Arena.ofConfined()) {
            Fn.V_P_RECT_P.invokeExact(Sym.CGContextDrawImage, ctx, doubles(a, 0, 0, width, height), image);
        } catch (Throwable t) { throw fail(t); }
    }

    static void clipToRect(MemorySegment ctx, double x, double y, double w, double h) {
        try (var a = Arena.ofConfined()) {
            Fn.V_P_RECT.invokeExact(Sym.CGContextClipToRect, ctx, doubles(a, x, y, w, h));
        } catch (Throwable t) { throw fail(t); }
    }

    static boolean onMainThread() {
        try { return (int) Fn.I.invokeExact(Sym.pthread_main_np) != 0; } catch (Throwable t) { throw fail(t); }
    }
}
