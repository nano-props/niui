package niui.mac;

import static java.lang.foreign.ValueLayout.JAVA_INT;
import static niui.mac.Mac.NULL;
import static niui.mac.Mac.cls;
import static niui.mac.Mac.msg;
import static niui.mac.Mac.send;
import static niui.mac.Mac.sel;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/// Shows frames through `IOSurface`s set as the contents of a `CALayer`: the CPU draws straight
/// into memory the compositor reads, with no copy.
///
/// The compositor may still read the shown surface and the one before it, so a frame draws into
/// a free one, up to [#MAX_SURFACES]. That surface may be a few frames old, so the frame repaints
/// its own damage plus the damage of the frames since. Surfaces that are not shown become
/// purgeable once the compositor lets go of them, so they stop counting as process memory.
final class Presenter {
    private static final int MAX_SURFACES = 3;
    private static final int BGRA = 'B' << 24 | 'G' << 16 | 'R' << 8 | 'A';
    private static final int NUMBER_SINT32 = 3;
    private static final int NON_VOLATILE = 0, VOLATILE = 1, EMPTY = 2;
    /// How long to wait for the compositor to free a surface before drawing into the oldest.
    private static final long WAIT_NANOS = 16_000_000;

    private static final class Buffer {
        final MemorySegment ref;
        final int stride;
        /// The frame serial last drawn into it; 0 if never.
        long drawn;
        boolean purgeable;

        Buffer(MemorySegment ref) {
            this.ref = ref;
            this.stride = (int) (Mac.callLong(Sym.IOSurfaceGetBytesPerRow, ref) / 4);
        }

        boolean inUse() { return Mac.callBool(Sym.IOSurfaceIsInUse, this.ref); }

        /// Returns true if the system reclaimed the content while it was purgeable.
        boolean purgeable(boolean purgeable) {
            if (purgeable == this.purgeable) return false;
            this.purgeable = purgeable;
            try (var a = Arena.ofConfined()) {
                var old = a.allocate(JAVA_INT);
                Mac.callInt(Sym.IOSurfaceSetPurgeable, this.ref, purgeable ? VOLATILE : NON_VOLATILE, old);
                return !purgeable && old.get(JAVA_INT, 0) == EMPTY;
            }
        }
    }

    private final MemorySegment layer;
    private final List<Buffer> buffers = new ArrayList<>();
    /// The damage of recent frames, newest first.
    private final ArrayDeque<Region> history = new ArrayDeque<>();
    private Buffer shown;
    private int width, height;
    private double scale;
    private long serial;

    /// Adds a layer for the frames to `view`'s layer.
    Presenter(MemorySegment view) {
        var root = msg(view, sel("layer"));
        this.layer = msg(cls("CALayer"), sel("layer"));
        send(this.layer, sel("setAnchorPoint:"), new Mac.Point(0, 0));
        // macOS layers start at the bottom left; frames start at the top.
        send(this.layer, sel("setGeometryFlipped:"), true);
        send(this.layer, sel("setContentsGravity:"), Sym.kCAGravityTopLeft);
        send(this.layer, sel("setOpaque:"), true);
        send(root, sel("addSublayer:"), this.layer);
    }

    /// Matches the layer to `bounds`; a new pixel size drops the surfaces.
    void resize(Mac.Rect bounds, int width, int height, double scale) {
        transaction(() -> {
            send(this.layer, sel("setFrame:"), new Mac.Rect(0, 0, bounds.width(), bounds.height()));
            send(this.layer, sel("setContentsScale:"), scale);
        });
        this.scale = scale;
        if (width == this.width && height == this.height) return;
        this.width = width;
        this.height = height;
        this.buffers.forEach(b -> Mac.run(Sym.CFRelease, b.ref));
        this.buffers.clear();
        this.history.clear();
        this.shown = null;
    }

    /// Draws and shows a frame with `damage`. `paint` gets the surface and the region to repaint
    /// on it, which may be larger than `damage`.
    void present(Region damage, BiConsumer<Surface, Region> paint) {
        var buffer = this.acquire();
        var lost = buffer.purgeable(false);
        var repaint = this.repaint(buffer, damage, lost);
        Mac.callInt(Sym.IOSurfaceLock, buffer.ref, 0, NULL);
        try {
            var base = Mac.call(Sym.IOSurfaceGetBaseAddress, buffer.ref).reinterpret((long) buffer.stride * this.height * 4);
            var surface = new Surface(base, this.width, this.height, buffer.stride, this.scale);
            try {
                paint.accept(surface, repaint);
            } finally {
                surface.release();
            }
        } finally {
            Mac.callInt(Sym.IOSurfaceUnlock, buffer.ref, 0, NULL);
        }
        // Setting the same contents object again does not refresh the layer, so clear it first.
        transaction(() -> {
            send(this.layer, sel("setContents:"), NULL);
            send(this.layer, sel("setContents:"), buffer.ref);
        });
        buffer.drawn = ++this.serial;
        this.shown = buffer;
        this.history.addFirst(damage);
        while (this.history.size() > MAX_SURFACES) this.history.removeLast();
    }

    /// Makes surfaces that are not shown purgeable. Returns true if the compositor still holds
    /// some, so this should be called again shortly.
    boolean releaseIdle() {
        var pending = false;
        for (var b : this.buffers) {
            if (b == this.shown || b.purgeable) continue;
            if (b.inUse()) pending = true;
            else b.purgeable(true);
        }
        return pending;
    }

    /// What to repaint on `buffer`: everything if it is new, lost or too old, otherwise this
    /// frame's damage and the damage of each frame since it was drawn.
    private Region repaint(Buffer buffer, Region damage, boolean lost) {
        var age = this.serial - buffer.drawn;
        if (buffer.drawn == 0 || lost || age > this.history.size()) {
            return Region.of(new Surface.Clip(0, 0, this.width, this.height));
        }
        var region = new Region();
        region.addAll(damage);
        this.history.stream().limit(age).forEach(region::addAll);
        return region;
    }

    /// A surface the compositor does not hold: a free one, a new one, or after a short wait the
    /// least recently drawn.
    private Buffer acquire() {
        var deadline = System.nanoTime() + WAIT_NANOS;
        while (true) {
            Buffer free = null;
            for (var b : this.buffers) {
                if (b != this.shown && !b.inUse() && (free == null || b.drawn > free.drawn)) free = b;
            }
            if (free != null) return free;
            if (this.buffers.size() < MAX_SURFACES) {
                var created = new Buffer(this.create());
                this.buffers.add(created);
                return created;
            }
            if (System.nanoTime() > deadline) {
                return this.buffers.stream()
                        .filter(b -> b != this.shown)
                        .min((p, q) -> Long.compare(p.drawn, q.drawn))
                        .orElseThrow();
            }
            Thread.onSpinWait();
        }
    }

    private MemorySegment create() {
        try (var a = Arena.ofConfined()) {
            var keys = new MemorySegment[] {Sym.kIOSurfaceWidth, Sym.kIOSurfaceHeight, Sym.kIOSurfaceBytesPerElement,
                Sym.kIOSurfacePixelFormat};
            var values = new MemorySegment[4];
            var ints = new int[] {this.width, this.height, 4, BGRA};
            for (var i = 0; i < 4; i++) {
                values[i] = Mac.call(Sym.CFNumberCreate, NULL, NUMBER_SINT32, a.allocateFrom(JAVA_INT, ints[i]));
            }
            var properties = Mac.dictionary(a, keys, values);
            var surface = Mac.call(Sym.IOSurfaceCreate, properties);
            Mac.run(Sym.CFRelease, properties);
            for (var v : values) Mac.run(Sym.CFRelease, v);
            if (surface.equals(NULL)) {
                throw new IllegalStateException("IOSurfaceCreate failed for " + this.width + "x" + this.height);
            }
            // Tag as sRGB, or wide-gamut displays oversaturate it.
            Mac.run(Sym.IOSurfaceSetValue, surface, Sym.kIOSurfaceColorSpace, Sym.kCGColorSpaceSRGB);
            return surface;
        }
    }

    /// Runs `body` in a Core Animation transaction without implicit animations.
    private static void transaction(Runnable body) {
        var transaction = cls("CATransaction");
        send(transaction, sel("begin"));
        send(transaction, sel("setDisableActions:"), true);
        body.run();
        send(transaction, sel("commit"));
    }
}
