package niui.mac;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_DOUBLE;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static java.lang.foreign.ValueLayout.JAVA_SHORT;

import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.StructLayout;
import java.lang.invoke.MethodHandle;
import org.jspecify.annotations.Nullable;

/// Downcall handles without a target address, one per C signature. The target is the first
/// argument of every call.
///
/// The native image initializes this class at build time, so each handle is a constant and a
/// call compiles to a direct native call. If it were initialized at run time, a call would cost
/// microseconds. Symbol addresses differ in every process, so they live in [Sym], which is
/// initialized at run time.
///
/// Names read `RETURN_ARGS`: P pointer, J long, I int, S short, B byte, D double, V void.
/// Every descriptor here is listed in `META-INF/native-image/niui/reachability-metadata.json`, and
/// `native-image.properties` beside it initializes this class at build time.
final class Fn {
    private Fn() {}

    static final StructLayout POINT = MemoryLayout.structLayout(JAVA_DOUBLE, JAVA_DOUBLE);
    static final StructLayout RECT = MemoryLayout.structLayout(JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE);

    private static final Linker LINKER = Linker.nativeLinker();

    private static MethodHandle of(@Nullable MemoryLayout ret, MemoryLayout... args) {
        return LINKER.downcallHandle(ret == null ? FunctionDescriptor.ofVoid(args) : FunctionDescriptor.of(ret, args));
    }

    static final MethodHandle P = of(ADDRESS);
    static final MethodHandle I = of(JAVA_INT);
    static final MethodHandle P_P = of(ADDRESS, ADDRESS);
    static final MethodHandle V_P = of(null, ADDRESS);
    static final MethodHandle J_P = of(JAVA_LONG, ADDRESS);
    static final MethodHandle B_P = of(JAVA_BYTE, ADDRESS);
    /// `CFNumberCreate`.
    static final MethodHandle P_PJP = of(ADDRESS, ADDRESS, JAVA_LONG, ADDRESS);
    /// `IOSurfaceLock`, `IOSurfaceUnlock`, `IOSurfaceSetPurgeable`.
    static final MethodHandle I_PIP = of(JAVA_INT, ADDRESS, JAVA_INT, ADDRESS);

    // objc_msgSend(id, SEL, ...)
    static final MethodHandle P_PP = of(ADDRESS, ADDRESS, ADDRESS);
    static final MethodHandle P_PPJ = of(ADDRESS, ADDRESS, ADDRESS, JAVA_LONG);
    static final MethodHandle P_PPP = of(ADDRESS, ADDRESS, ADDRESS, ADDRESS);
    static final MethodHandle V_PP = of(null, ADDRESS, ADDRESS);
    static final MethodHandle V_PPP = of(null, ADDRESS, ADDRESS, ADDRESS);
    /// `-[NSApplication postEvent:atStart:]`.
    static final MethodHandle V_PPPB = of(null, ADDRESS, ADDRESS, ADDRESS, JAVA_BYTE);
    static final MethodHandle V_PPB = of(null, ADDRESS, ADDRESS, JAVA_BYTE);
    static final MethodHandle V_PPJ = of(null, ADDRESS, ADDRESS, JAVA_LONG);
    static final MethodHandle V_PPD = of(null, ADDRESS, ADDRESS, JAVA_DOUBLE);
    static final MethodHandle V_PP_POINT = of(null, ADDRESS, ADDRESS, POINT);
    static final MethodHandle V_PP_RECT = of(null, ADDRESS, ADDRESS, RECT);
    static final MethodHandle P_PPD = of(ADDRESS, ADDRESS, ADDRESS, JAVA_DOUBLE);
    static final MethodHandle J_PP = of(JAVA_LONG, ADDRESS, ADDRESS);
    static final MethodHandle J_PPJ = of(JAVA_LONG, ADDRESS, ADDRESS, JAVA_LONG);
    static final MethodHandle S_PP = of(JAVA_SHORT, ADDRESS, ADDRESS);
    /// Methods that return a four-character code, such as `-[NSAppleEventDescriptor eventClass]`.
    static final MethodHandle I_PP = of(JAVA_INT, ADDRESS, ADDRESS);
    /// `-[NSAppleEventDescriptor attributeDescriptorForKeyword:]`.
    static final MethodHandle P_PPI = of(ADDRESS, ADDRESS, ADDRESS, JAVA_INT);
    /// `-[NSMenu performKeyEquivalent:]`.
    static final MethodHandle B_PPP = of(JAVA_BYTE, ADDRESS, ADDRESS, ADDRESS);
    static final MethodHandle B_PPPP = of(JAVA_BYTE, ADDRESS, ADDRESS, ADDRESS, ADDRESS);
    static final MethodHandle B_PP = of(JAVA_BYTE, ADDRESS, ADDRESS);
    static final MethodHandle D_PP = of(JAVA_DOUBLE, ADDRESS, ADDRESS);
    static final MethodHandle POINT_PP = of(POINT, ADDRESS, ADDRESS);
    static final MethodHandle RECT_PP = of(RECT, ADDRESS, ADDRESS);
    /// `-[NSWindow initWithContentRect:styleMask:backing:defer:]`.
    static final MethodHandle P_PP_RECT_JJB = of(ADDRESS, ADDRESS, ADDRESS, RECT, JAVA_LONG, JAVA_LONG, JAVA_BYTE);
    static final MethodHandle P_PP_RECT_JPP = of(ADDRESS, ADDRESS, ADDRESS, RECT, JAVA_LONG, ADDRESS, ADDRESS);
    /// `-[NSApplication nextEventMatchingMask:untilDate:inMode:dequeue:]`.
    static final MethodHandle P_PPJPPB = of(ADDRESS, ADDRESS, ADDRESS, JAVA_LONG, ADDRESS, ADDRESS, JAVA_BYTE);
    /// `+[NSEvent otherEventWithType:location:modifierFlags:timestamp:windowNumber:context:subtype:data1:data2:]`.
    static final MethodHandle P_PPJ_POINT_JDJPSJJ = of(ADDRESS, ADDRESS, ADDRESS, JAVA_LONG, POINT, JAVA_LONG,
            JAVA_DOUBLE, JAVA_LONG, ADDRESS, JAVA_SHORT, JAVA_LONG, JAVA_LONG);

    // CoreGraphics, CoreText, CoreFoundation
    /// `CGImageCreateWithPNGDataProvider`.
    static final MethodHandle P_PPBI = of(ADDRESS, ADDRESS, ADDRESS, JAVA_BYTE, JAVA_INT);
    /// `CGBitmapContextCreate`.
    static final MethodHandle P_PJJJJPI = of(ADDRESS, ADDRESS, JAVA_LONG, JAVA_LONG, JAVA_LONG, JAVA_LONG, ADDRESS, JAVA_INT);
    static final MethodHandle V_P_RECT = of(null, ADDRESS, RECT);
    static final MethodHandle V_P_RECT_P = of(null, ADDRESS, RECT, ADDRESS);
    static final MethodHandle V_PDD = of(null, ADDRESS, JAVA_DOUBLE, JAVA_DOUBLE);
    static final MethodHandle V_PDDDD = of(null, ADDRESS, JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE);
    /// `CFStringCreateWithBytes`.
    static final MethodHandle P_PPJIB = of(ADDRESS, ADDRESS, ADDRESS, JAVA_LONG, JAVA_INT, JAVA_BYTE);
    /// `CTFontCreateUIFontForLanguage`.
    static final MethodHandle P_IDP = of(ADDRESS, JAVA_INT, JAVA_DOUBLE, ADDRESS);
    /// `CFDictionaryCreate`.
    static final MethodHandle P_PPPJPP = of(ADDRESS, ADDRESS, ADDRESS, ADDRESS, JAVA_LONG, ADDRESS, ADDRESS);
    /// `CTLineGetTypographicBounds`.
    static final MethodHandle D_PPPP = of(JAVA_DOUBLE, ADDRESS, ADDRESS, ADDRESS, ADDRESS);
    /// `CTLineGetOffsetForStringIndex`.
    static final MethodHandle D_PJP = of(JAVA_DOUBLE, ADDRESS, JAVA_LONG, ADDRESS);
    /// `CTLineGetStringIndexForPosition`.
    static final MethodHandle J_P_POINT = of(JAVA_LONG, ADDRESS, POINT);
}
