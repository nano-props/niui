package niui.mac;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_LONG;
import static niui.mac.Mac.NULL;
import static niui.mac.Mac.cls;
import static niui.mac.Mac.msg;
import static niui.mac.Mac.nsString;
import static niui.mac.Mac.sel;
import static niui.mac.Mac.send;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/// The shared `NSApplication`: the application menu macOS shows in the menu bar, and a delegate
/// that turns quitting into a request the window loop handles.
///
/// The menu is the default one of winit, which CPUI shows: About, Services, Hide, Hide Others,
/// Show All and Quit, named after the process.
final class MacApplication {
    private MacApplication() {}

    private static final long REGULAR_ACTIVATION = 0;
    private static final long OPTION = 1L << 19, COMMAND = 1L << 20;
    /// `NSEventTypeApplicationDefined`.
    private static final long APPLICATION_DEFINED = 15;
    /// `NSApplicationTerminateReply`.
    private static final long TERMINATE_CANCEL = 0, TERMINATE_NOW = 1;

    /// Four-character codes of the quit Apple event and its reason (`kAEQuitReason`).
    private static final int CORE_EVENT_CLASS = code("aevt"), QUIT_APPLICATION = code("quit"), QUIT_REASON = code("why?");

    /// Reasons the system quits applications as a session ends: log out, restart or shut down, with
    /// or without its confirmation dialog, and quit all.
    private static final Set<Integer> SESSION_END = Set.of(
            code("logo"), code("rlgo"), code("rrst"), code("rest"), code("rsdn"), code("shut"), code("quia"));

    static final class NativeClass {
        static final MemorySegment TYPE = register();
    }

    // AppKit calls the delegate on the main thread, where the window loop reads these.
    private static MemorySegment delegate = NULL;
    private static boolean menuInstalled, quitRequested;
    private static @Nullable Throwable failure;

    /// Prepares the shared application to show a window: a regular app in the Dock, with the
    /// delegate and the application menu. Call on the main thread.
    static MemorySegment start() {
        var app = msg(cls("NSApplication"), sel("sharedApplication"));
        send(app, sel("setActivationPolicy:"), REGULAR_ACTIVATION);
        // The application holds its delegate weakly, so this one lives for the process.
        if (delegate.equals(NULL)) delegate = msg(NativeClass.TYPE, sel("new"));
        if (msg(app, sel("delegate")).equals(NULL)) send(app, sel("setDelegate:"), delegate);
        send(app, sel("finishLaunching"));
        // AppKit may have made a main menu of its own, with an empty application menu, so the
        // menu replaces whatever is there, once.
        if (!menuInstalled) {
            installMenu(app);
            menuInstalled = true;
        }
        quitRequested = false;
        failure = null;
        return app;
    }

    /// Whether the user asked to quit, with the Quit menu item, Command + Q or the Dock, since the
    /// last call.
    static boolean takeQuitRequest() {
        if (failure != null) {
            var t = failure;
            failure = null;
            throw Mac.fail(t);
        }
        var requested = quitRequested;
        quitRequested = false;
        return requested;
    }

    private static void installMenu(MemorySegment app) {
        var processName = Mac.string(msg(msg(cls("NSProcessInfo"), sel("processInfo")), sel("processName")));
        var servicesMenu = msg(cls("NSMenu"), sel("new"));
        try {
            var menubar = menubar(processName, servicesMenu);
            try {
                send(app, sel("setServicesMenu:"), servicesMenu);
                send(app, sel("setMainMenu:"), menubar);
            } finally {
                send(menubar, sel("release"));
            }
        } finally {
            send(servicesMenu, sel("release"));
        }
    }

    /// A menu bar with the application menu of the process `processName`, whose Services item opens
    /// `servicesMenu`. Release it.
    static MemorySegment menubar(String processName, MemorySegment servicesMenu) {
        var menubar = msg(cls("NSMenu"), sel("new"));
        var appMenu = msg(cls("NSMenu"), sel("new"));
        try {
            var services = item("Services", null, "", 0);
            send(services, sel("setSubmenu:"), servicesMenu);
            add(appMenu, item("About " + processName, "orderFrontStandardAboutPanel:", "", 0));
            send(appMenu, sel("addItem:"), msg(cls("NSMenuItem"), sel("separatorItem")));
            add(appMenu, services);
            add(appMenu, item("Hide " + processName, "hide:", "h", 0));
            add(appMenu, item("Hide Others", "hideOtherApplications:", "h", OPTION | COMMAND));
            add(appMenu, item("Show All", "unhideAllApplications:", "", 0));
            send(appMenu, sel("addItem:"), msg(cls("NSMenuItem"), sel("separatorItem")));
            add(appMenu, item("Quit " + processName, "terminate:", "q", 0));

            var appItem = msg(cls("NSMenuItem"), sel("new"));
            send(appItem, sel("setSubmenu:"), appMenu);
            add(menubar, appItem);
            return menubar;
        } catch (Throwable t) {
            send(menubar, sel("release"));
            throw t;
        } finally {
            send(appMenu, sel("release"));
        }
    }

    /// A menu item sent to the first responder. A key with no `modifiers` takes Command.
    private static MemorySegment item(String title, @Nullable String action, String key, long modifiers) {
        var item = msg(cls("NSMenuItem"), sel("new"));
        send(item, sel("setTitle:"), nsString(title));
        if (action != null) send(item, sel("setAction:"), sel(action));
        send(item, sel("setKeyEquivalent:"), nsString(key));
        if (modifiers != 0) send(item, sel("setKeyEquivalentModifierMask:"), modifiers);
        return item;
    }

    /// Adds `item` to `menu`, which retains it, and releases it.
    private static void add(MemorySegment menu, MemorySegment item) {
        try {
            send(menu, sel("addItem:"), item);
        } finally {
            send(item, sel("release"));
        }
    }

    private static MemorySegment register() {
        var allocated = NULL;
        try (var arena = Arena.ofConfined()) {
            allocated = (MemorySegment) Fn.P_PPJ.invokeExact(Sym.fn("objc_allocateClassPair"),
                    cls("NSObject"), arena.allocateFrom("NiuiApplicationDelegate"), 0L);
            if (allocated.equals(NULL)) throw new IllegalStateException("Could not allocate the application delegate");
            var method = MethodHandles.lookup().findStatic(MacApplication.class, "shouldTerminate",
                    MethodType.methodType(long.class, MemorySegment.class, MemorySegment.class, MemorySegment.class));
            var callback = Linker.nativeLinker().upcallStub(method,
                    FunctionDescriptor.of(JAVA_LONG, ADDRESS, ADDRESS, ADDRESS), Arena.global());
            var installed = (byte) Fn.B_PPPP.invokeExact(Sym.fn("class_addMethod"), allocated,
                    sel("applicationShouldTerminate:"), callback, arena.allocateFrom("Q@:@"));
            if (installed == 0) throw new IllegalStateException("Could not install the quit callback");
            Mac.run(Sym.fn("objc_registerClassPair"), allocated);
            return allocated;
        } catch (Throwable t) {
            if (!allocated.equals(NULL)) Mac.run(Sym.fn("objc_disposeClassPair"), allocated);
            throw Mac.fail(t);
        }
    }

    /// The reply to a quit cannot wait for the window loop, so the quit is cancelled and the loop
    /// ends instead, as when the window closes. A logout, restart or shutdown terminates at once,
    /// since cancelling it would stop the system's quit, with a message that the application
    /// interrupted it.
    private static long shouldTerminate(MemorySegment self, MemorySegment selector, MemorySegment sender) {
        // An exception must not unwind across the native callback.
        try {
            if (SESSION_END.contains(quitReason())) return TERMINATE_NOW;
        } catch (Throwable t) {
            failure = t;
        }
        quitRequested = true;
        try {
            // A quit from the Dock arrives while the loop waits for an event, so give it one.
            wake();
        } catch (Throwable t) {
            if (failure == null) failure = t;
        }
        return TERMINATE_CANCEL;
    }

    /// Posts an event that only wakes the window loop.
    static void wake() {
        send(msg(cls("NSApplication"), sel("sharedApplication")), sel("postEvent:atStart:"),
                Mac.applicationEvent(APPLICATION_DEFINED), false);
    }

    /// The reason of the quit Apple event being handled, or 0. There is none for Command + Q and the
    /// Quit menu item, which send no event, and for the Dock, whose event gives no reason.
    ///
    /// Applications read the reason as an attribute of type `typeType`, though the headers call it a
    /// parameter: both are read, and an enumerated value is accepted too.
    private static int quitReason() {
        var manager = msg(cls("NSAppleEventManager"), sel("sharedAppleEventManager"));
        if (manager.equals(NULL)) return 0;
        var event = msg(manager, sel("currentAppleEvent"));
        if (event.equals(NULL)
                || Mac.msgInt(event, sel("eventClass")) != CORE_EVENT_CLASS
                || Mac.msgInt(event, sel("eventID")) != QUIT_APPLICATION) return 0;
        var reason = msg(event, sel("attributeDescriptorForKeyword:"), QUIT_REASON);
        if (reason.equals(NULL)) reason = msg(event, sel("paramDescriptorForKeyword:"), QUIT_REASON);
        if (reason.equals(NULL)) return 0;
        var code = Mac.msgInt(reason, sel("typeCodeValue"));
        return code != 0 ? code : Mac.msgInt(reason, sel("enumCodeValue"));
    }

    /// A four-character code, as `'abcd'` in C.
    static int code(String chars) {
        var bytes = chars.getBytes(StandardCharsets.US_ASCII);
        if (bytes.length != 4) throw new IllegalArgumentException("Not a four-character code: " + chars);
        return (bytes[0] & 0xFF) << 24 | (bytes[1] & 0xFF) << 16 | (bytes[2] & 0xFF) << 8 | bytes[3] & 0xFF;
    }
}
