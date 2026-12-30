package niui.mac;

import java.util.ArrayList;
import java.util.List;

/// The damaged area of a frame: at most [#MAX] disjoint rectangles in physical pixels.
///
/// Overlaps are split so that no pixel is drawn twice. Nearby changes share one of a few paint
/// passes, unless joining them would paint a large area that did not change. Sparse changes,
/// such as the edges of a selection, may use the extra rectangles.
final class Region {
    /// The usual number of paint passes for nearby changes.
    private static final int TARGET = 3;
    /// The most extra pixels worth filling to save one pass over the scene. Only a full region
    /// may exceed it.
    private static final long MERGE_PIXELS = 32 * 1024;
    static final int MAX = 16;

    private final List<Surface.Clip> rects = new ArrayList<>(MAX);

    static Region of(Surface.Clip clip) {
        var region = new Region();
        region.add(clip);
        return region;
    }

    void add(Surface.Clip rect) {
        if (rect.isEmpty()) return;
        for (var i = 0; i < this.rects.size(); i++) {
            var old = this.rects.get(i);
            var cut = rect.intersect(old);
            // Strict gaps only: touching rectangles may share a full edge.
            if (cut.x0() > cut.x1() || cut.y0() > cut.y1()) continue;
            if (cut.equals(rect)) return;
            // A shared edge costs nothing. For dense overlaps, keep one pass if the bounds spend
            // no more pixels on gaps than the two rectangles share.
            var bounds = old.union(rect);
            var gaps = bounds.area() - old.area() - rect.area() + cut.area();
            if (gaps <= Math.min(cut.area(), MERGE_PIXELS)) {
                this.rects.remove(i);
                this.add(bounds);
                return;
            }
            if (!cut.isEmpty()) {
                this.addExcept(rect, cut);
                return;
            }
        }
        if (this.rects.size() >= TARGET && this.compact(rect)) return;
        this.rects.add(rect);
    }

    void addAll(Region other) {
        // The other region is already disjoint.
        if (this.rects.isEmpty()) this.rects.addAll(other.rects);
        else other.rects.forEach(this::add);
    }

    List<Surface.Clip> rects() { return this.rects; }

    boolean isEmpty() { return this.rects.isEmpty(); }

    long area() {
        return this.rects.stream().mapToLong(Surface.Clip::area).sum();
    }

    /// Adds the parts of `rect` outside `cut`, a nonempty rectangle inside it.
    private void addExcept(Surface.Clip rect, Surface.Clip cut) {
        // The sides lie between the top and bottom strips. Each strip is checked against the
        // region again, since adding the one before may have merged pieces.
        this.add(new Surface.Clip(rect.x0(), rect.y0(), rect.x1(), cut.y0()));
        this.add(new Surface.Clip(rect.x0(), cut.y1(), rect.x1(), rect.y1()));
        this.add(new Surface.Clip(rect.x0(), cut.y0(), cut.x0(), cut.y1()));
        this.add(new Surface.Clip(cut.x1(), cut.y0(), rect.x1(), cut.y1()));
    }

    /// Merges the pair of rectangles, `extra` included, that adds the fewest pixels, counting the
    /// other rectangles its bounds take in as they grow. Returns false if every merge costs more
    /// than [#MERGE_PIXELS] while the region still has room.
    private boolean compact(Surface.Clip extra) {
        var pieces = new ArrayList<>(this.rects);
        pieces.add(extra);
        var total = this.area() + extra.area();
        var limit = this.rects.size() == MAX ? Long.MAX_VALUE : MERGE_PIXELS;
        Surface.Clip best = null;
        for (var i = 0; i < pieces.size(); i++) {
            for (var j = 0; j < i; j++) {
                var bounds = pieces.get(i).union(pieces.get(j));
                // Even taking in every piece leaves at least the bounds minus the total to paint.
                while (bounds.area() - total < limit) {
                    var before = bounds;
                    var covered = 0L;
                    for (var r : pieces) {
                        if (r.intersect(bounds).isEmpty()) continue;
                        bounds = bounds.union(r);
                        covered += r.area();
                    }
                    if (bounds.equals(before)) {
                        var cost = bounds.area() - covered;
                        if (cost < limit) {
                            limit = cost;
                            best = bounds;
                        }
                        break;
                    }
                }
            }
        }
        if (best == null) return false;
        this.rects.clear();
        for (var r : pieces) {
            if (r.intersect(best).isEmpty()) this.rects.add(r);
        }
        this.add(best);
        return true;
    }
}
