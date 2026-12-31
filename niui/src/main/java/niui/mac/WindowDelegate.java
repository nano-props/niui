package niui.mac;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static niui.mac.Mac.NULL;
import static niui.mac.Mac.cls;
import static niui.mac.Mac.msg;
import static niui.mac.Mac.sel;
import static niui.mac.Mac.send;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/// Receives AppKit window notifications: resizes, even inside Cocoa's modal event tracking loop,
/// and changes of whether the window can be seen.
final class WindowDelegate implements AutoCloseable {
    /// `NSWindowOcclusionStateVisible`.
    private static final long OCCLUSION_VISIBLE = 1L << 1;

    // AppKit calls and detaches delegates on the main thread.
    private static final Map<Long, WindowDelegate> ATTACHED = new HashMap<>();

    private static final class NativeClass {
        static final MemorySegment TYPE = register();
    }

    private final MemorySegment window;
    private final MemorySegment delegate;
    private final Runnable render;
    private final @Nullable WindowButtons buttons;
    private @Nullable Throwable failure;

    WindowDelegate(MemorySegment window, Runnable render, @Nullable WindowButtons buttons) {
        this.window = window;
        this.render = render;
        this.buttons = buttons;
        this.delegate = msg(NativeClass.TYPE, sel("new"));
        if (this.delegate.equals(NULL)) throw new IllegalStateException("Could not create the window delegate");
        ATTACHED.put(this.delegate.address(), this);
        send(this.window, sel("setDelegate:"), this.delegate);
    }

    /// AppKit may hold an autoreleased delegate after detachment. Its class and IMP
    /// live for the process, while each window owns only its delegate and callback state.
    private static MemorySegment register() {
        var allocated = NULL;
        try (var arena = Arena.ofConfined()) {
            allocated = (MemorySegment) Fn.P_PPJ.invokeExact(Sym.fn("objc_allocateClassPair"),
                    cls("NSObject"), arena.allocateFrom("NiuiWindowDelegate"), 0L);
            if (allocated.equals(NULL)) throw new IllegalStateException("Could not allocate the window delegate");
            // The native image resolves these lookups while it is built only from constant arguments.
            var lookup = MethodHandles.lookup();
            addMethod(arena, allocated, "windowDidResize:", lookup.findStatic(WindowDelegate.class, "resized",
                    MethodType.methodType(void.class, MemorySegment.class, MemorySegment.class, MemorySegment.class)));
            addMethod(arena, allocated, "windowDidChangeOcclusionState:", lookup.findStatic(WindowDelegate.class,
                    "occlusionChanged",
                    MethodType.methodType(void.class, MemorySegment.class, MemorySegment.class, MemorySegment.class)));
            var callbackType = MethodType.methodType(void.class, MemorySegment.class, MemorySegment.class, MemorySegment.class);
            addMethod(arena, allocated, "windowWillEnterFullScreen:",
                    lookup.findStatic(WindowDelegate.class, "willEnterFullScreen", callbackType));
            var resume = lookup.findStatic(WindowDelegate.class, "resumeWindowed", callbackType);
            addMethod(arena, allocated, "windowDidExitFullScreen:", resume);
            addMethod(arena, allocated, "windowDidFailToEnterFullScreen:", resume);
            Mac.run(Sym.fn("objc_registerClassPair"), allocated);
            return allocated;
        } catch (Throwable t) {
            if (!allocated.equals(NULL)) Mac.run(Sym.fn("objc_disposeClassPair"), allocated);
            throw Mac.fail(t);
        }
    }

    /// Adds `selector`, a notification method, which calls `method`.
    private static void addMethod(Arena arena, MemorySegment cls, String selector, MethodHandle method) throws Throwable {
        var callback = Linker.nativeLinker().upcallStub(method,
                FunctionDescriptor.ofVoid(ADDRESS, ADDRESS, ADDRESS), Arena.global());
        var installed = (byte) Fn.B_PPPP.invokeExact(Sym.fn("class_addMethod"), cls,
                sel(selector), callback, arena.allocateFrom("v@:@"));
        if (installed == 0) throw new IllegalStateException("Could not install " + selector);
    }

    /// Whether any part of `window` can be seen: not covered by other windows, minimized, hidden
    /// or on another desktop.
    static boolean visible(MemorySegment window) {
        return (Mac.msgLong(window, sel("occlusionState")) & OCCLUSION_VISIBLE) != 0;
    }

    private static void resized(MemorySegment self, MemorySegment selector, MemorySegment notification) {
        var attached = ATTACHED.get(self.address());
        if (attached == null || attached.failure != null) return;
        try {
            attached.render.run();
        } catch (Throwable t) {
            // An exception must not unwind across the native callback.
            attached.failure = t;
        }
    }

    private static void willEnterFullScreen(MemorySegment self, MemorySegment selector, MemorySegment notification) {
        var attached = ATTACHED.get(self.address());
        if (attached == null || attached.failure != null || attached.buttons == null) return;
        try {
            attached.buttons.willEnterFullScreen();
        } catch (Throwable t) {
            attached.failure = t;
        }
    }

    private static void resumeWindowed(MemorySegment self, MemorySegment selector, MemorySegment notification) {
        var attached = ATTACHED.get(self.address());
        if (attached == null || attached.failure != null || attached.buttons == null) return;
        try {
            attached.buttons.fullScreenTransitionEnded();
        } catch (Throwable t) {
            attached.failure = t;
        }
    }

    /// The window loop waits for no deadline while the window cannot be seen, so give it an event
    /// to draw again once it can.
    private static void occlusionChanged(MemorySegment self, MemorySegment selector, MemorySegment notification) {
        var attached = ATTACHED.get(self.address());
        if (attached == null || attached.failure != null) return;
        try {
            if (visible(attached.window)) MacApplication.wake();
        } catch (Throwable t) {
            // An exception must not unwind across the native callback.
            attached.failure = t;
        }
    }

    void checkFailure() {
        if (this.failure != null) throw Mac.fail(this.failure);
    }

    @Override
    public void close() {
        ATTACHED.remove(this.delegate.address());
        send(this.window, sel("setDelegate:"), NULL);
        send(this.delegate, sel("release"));
    }
}
