package niui.mac;

import java.util.ArrayList;
import java.util.List;

/// The damaged area of a frame: at most [#MAX] disjoint rectangles in physical pixels.
///
/// Rectangles that overlap or share a full edge merge. When a fourth one would be needed, the
/// new rectangle merges into the one whose area grows least. Nothing is lost, but the region may
/// cover more than what changed.
final class Region {
    static final int MAX = 3;

    private final List<Surface.Clip> rects = new ArrayList<>(MAX + 1);

    static Region of(Surface.Clip clip) {
        var region = new Region();
        region.add(clip);
        return region;
    }

    void add(Surface.Clip clip) {
        if (clip.isEmpty()) return;
        var merged = clip;
        for (var i = 0; i < this.rects.size(); i++) {
            if (joins(this.rects.get(i), merged)) {
                merged = merged.union(this.rects.remove(i));
                i = -1;
            }
        }
        if (this.rects.size() < MAX) {
            this.rects.add(merged);
            return;
        }
        var best = this.rects.getFirst();
        for (var r : this.rects) {
            if (growth(r, merged) < growth(best, merged)) best = r;
        }
        this.rects.remove(best);
        this.add(best.union(merged));
    }

    void addAll(Region other) {
        other.rects.forEach(this::add);
    }

    List<Surface.Clip> rects() { return this.rects; }

    boolean isEmpty() { return this.rects.isEmpty(); }

    long area() {
        return this.rects.stream().mapToLong(Surface.Clip::area).sum();
    }

    private static long growth(Surface.Clip r, Surface.Clip added) {
        return r.union(added).area() - r.area();
    }

    /// Whether `a` and `b` overlap, or share a full edge so that their union is a rectangle.
    private static boolean joins(Surface.Clip a, Surface.Clip b) {
        if (!a.intersect(b).isEmpty()) return true;
        return a.x0() == b.x0() && a.x1() == b.x1() && (a.y0() == b.y1() || a.y1() == b.y0())
                || a.y0() == b.y0() && a.y1() == b.y1() && (a.x0() == b.x1() || a.x1() == b.x0());
    }
}
