package niui.mac;

import static java.lang.foreign.ValueLayout.ADDRESS;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.util.stream.Stream;

/// Addresses of the system functions and globals that niui calls, resolved when the process starts.
final class Sym {
    private Sym() {}

    private static final String FW = "/System/Library/Frameworks/";
    private static final SymbolLookup LIBS = Stream.of(
                    "/usr/lib/libobjc.A.dylib",
                    FW + "AppKit.framework/AppKit",
                    FW + "QuartzCore.framework/QuartzCore",
                    FW + "CoreText.framework/CoreText",
                    FW + "CoreGraphics.framework/CoreGraphics",
                    FW + "CoreFoundation.framework/CoreFoundation",
                    FW + "Foundation.framework/Foundation",
                    FW + "IOSurface.framework/IOSurface",
                    "/usr/lib/libSystem.B.dylib")
            .map(path -> SymbolLookup.libraryLookup(path, Arena.global()))
            .reduce(SymbolLookup::or)
            .orElseThrow();

    static MemorySegment fn(String name) {
        return LIBS.find(name).orElseThrow(() -> new IllegalStateException("Missing symbol " + name));
    }

    /// The pointer stored in the global variable `name`.
    static MemorySegment global(String name) {
        return fn(name).reinterpret(ADDRESS.byteSize()).get(ADDRESS, 0);
    }

    static final MemorySegment objc_msgSend = fn("objc_msgSend");
    static final MemorySegment objc_getClass = fn("objc_getClass");
    static final MemorySegment sel_registerName = fn("sel_registerName");
    static final MemorySegment objc_autoreleasePoolPush = fn("objc_autoreleasePoolPush");
    static final MemorySegment objc_autoreleasePoolPop = fn("objc_autoreleasePoolPop");
    static final MemorySegment pthread_main_np = fn("pthread_main_np");

    static final MemorySegment CGColorSpaceCreateWithName = fn("CGColorSpaceCreateWithName");
    static final MemorySegment CGBitmapContextCreate = fn("CGBitmapContextCreate");
    static final MemorySegment CGContextRelease = fn("CGContextRelease");
    static final MemorySegment CGContextSaveGState = fn("CGContextSaveGState");
    static final MemorySegment CGContextRestoreGState = fn("CGContextRestoreGState");
    static final MemorySegment CGContextClipToRect = fn("CGContextClipToRect");
    static final MemorySegment CGContextDrawImage = fn("CGContextDrawImage");
    static final MemorySegment CGContextScaleCTM = fn("CGContextScaleCTM");
    static final MemorySegment CGContextSetRGBFillColor = fn("CGContextSetRGBFillColor");
    static final MemorySegment CGContextSetTextPosition = fn("CGContextSetTextPosition");
    static final MemorySegment kCGColorSpaceSRGB = global("kCGColorSpaceSRGB");
    static final MemorySegment CGDataProviderCreateWithCFData = fn("CGDataProviderCreateWithCFData");
    static final MemorySegment CGDataProviderRelease = fn("CGDataProviderRelease");
    static final MemorySegment CGImageCreateWithPNGDataProvider = fn("CGImageCreateWithPNGDataProvider");
    static final MemorySegment CGImageGetWidth = fn("CGImageGetWidth");
    static final MemorySegment CGImageGetHeight = fn("CGImageGetHeight");
    static final MemorySegment CGImageRelease = fn("CGImageRelease");

    static final MemorySegment CFRelease = fn("CFRelease");
    static final MemorySegment CFDataCreate = fn("CFDataCreate");
    static final MemorySegment CFStringCreateWithBytes = fn("CFStringCreateWithBytes");
    static final MemorySegment CFDictionaryCreate = fn("CFDictionaryCreate");
    static final MemorySegment CFNumberCreate = fn("CFNumberCreate");
    static final MemorySegment CFAttributedStringCreate = fn("CFAttributedStringCreate");
    static final MemorySegment kCFTypeDictionaryKeyCallBacks = fn("kCFTypeDictionaryKeyCallBacks");
    static final MemorySegment kCFTypeDictionaryValueCallBacks = fn("kCFTypeDictionaryValueCallBacks");
    static final MemorySegment kCFBooleanTrue = global("kCFBooleanTrue");

    static final MemorySegment CTFontCreateUIFontForLanguage = fn("CTFontCreateUIFontForLanguage");
    static final MemorySegment CTLineCreateWithAttributedString = fn("CTLineCreateWithAttributedString");
    static final MemorySegment CTLineGetTypographicBounds = fn("CTLineGetTypographicBounds");
    static final MemorySegment CTLineGetImageBounds = fn("CTLineGetImageBounds");
    static final MemorySegment CTLineGetOffsetForStringIndex = fn("CTLineGetOffsetForStringIndex");
    static final MemorySegment CTLineGetStringIndexForPosition = fn("CTLineGetStringIndexForPosition");
    static final MemorySegment CTLineDraw = fn("CTLineDraw");
    static final MemorySegment kCTFontAttributeName = global("kCTFontAttributeName");
    static final MemorySegment kCTForegroundColorFromContextAttributeName =
            global("kCTForegroundColorFromContextAttributeName");

    static final MemorySegment IOSurfaceCreate = fn("IOSurfaceCreate");
    static final MemorySegment IOSurfaceSetValue = fn("IOSurfaceSetValue");
    static final MemorySegment IOSurfaceLock = fn("IOSurfaceLock");
    static final MemorySegment IOSurfaceUnlock = fn("IOSurfaceUnlock");
    static final MemorySegment IOSurfaceGetBaseAddress = fn("IOSurfaceGetBaseAddress");
    static final MemorySegment IOSurfaceGetBytesPerRow = fn("IOSurfaceGetBytesPerRow");
    static final MemorySegment IOSurfaceIsInUse = fn("IOSurfaceIsInUse");
    static final MemorySegment IOSurfaceSetPurgeable = fn("IOSurfaceSetPurgeable");
    static final MemorySegment kIOSurfaceWidth = global("kIOSurfaceWidth");
    static final MemorySegment kIOSurfaceHeight = global("kIOSurfaceHeight");
    static final MemorySegment kIOSurfaceBytesPerElement = global("kIOSurfaceBytesPerElement");
    static final MemorySegment kIOSurfacePixelFormat = global("kIOSurfacePixelFormat");
    static final MemorySegment kIOSurfaceColorSpace = global("kIOSurfaceColorSpace");

    static final MemorySegment NSDefaultRunLoopMode = global("NSDefaultRunLoopMode");
    static final MemorySegment kCAGravityTopLeft = global("kCAGravityTopLeft");
}
