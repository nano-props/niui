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
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.HashMap;
import java.util.Map;

/// Receives AppKit resize notifications even inside Cocoa's modal event tracking loop.
final class WindowResize implements AutoCloseable {
    // AppKit calls and detaches delegates on the main thread.
    private static final Map<Long, WindowResize> ATTACHED = new HashMap<>();

    private static final class NativeClass {
        static final MemorySegment TYPE = register();
    }

    private final MemorySegment window;
    private final MemorySegment delegate;
    private final Runnable render;
    private Throwable failure;

    WindowResize(MemorySegment window, Runnable render) {
        this.window = window;
        this.render = render;
        this.delegate = msg(NativeClass.TYPE, sel("new"));
        if (this.delegate.equals(NULL)) throw new IllegalStateException("Could not create the resize delegate");
        ATTACHED.put(this.delegate.address(), this);
        send(this.window, sel("setDelegate:"), this.delegate);
    }

    /// AppKit may hold an autoreleased delegate after detachment. Its class and IMP
    /// live for the process, while each window owns only its delegate and callback state.
    private static MemorySegment register() {
        var allocated = NULL;
        try (var arena = Arena.ofConfined()) {
            allocated = (MemorySegment) Fn.P_PPJ.invokeExact(Sym.fn("objc_allocateClassPair"),
                    cls("NSObject"), arena.allocateFrom("NiuiWindowResizeDelegate"), 0L);
            if (allocated.equals(NULL)) throw new IllegalStateException("Could not allocate the resize delegate");
            var method = MethodHandles.lookup().findStatic(WindowResize.class, "resized",
                    MethodType.methodType(void.class, MemorySegment.class, MemorySegment.class, MemorySegment.class));
            var callback = Linker.nativeLinker().upcallStub(method,
                    FunctionDescriptor.ofVoid(ADDRESS, ADDRESS, ADDRESS), Arena.global());
            var installed = (byte) Fn.B_PPPP.invokeExact(Sym.fn("class_addMethod"), allocated,
                    sel("windowDidResize:"), callback, arena.allocateFrom("v@:@"));
            if (installed == 0) throw new IllegalStateException("Could not install the resize callback");
            Mac.run(Sym.fn("objc_registerClassPair"), allocated);
            return allocated;
        } catch (Throwable t) {
            if (!allocated.equals(NULL)) Mac.run(Sym.fn("objc_disposeClassPair"), allocated);
            throw Mac.fail(t);
        }
    }

    private static void resized(MemorySegment self, MemorySegment selector, MemorySegment notification) {
        var resize = ATTACHED.get(self.address());
        if (resize == null || resize.failure != null) return;
        try {
            resize.render.run();
        } catch (Throwable t) {
            // An exception must not unwind across the native callback.
            resize.failure = t;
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
