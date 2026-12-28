package niui.mac;

import java.util.List;
import niui.Cmd;

/// Resolves drawing commands to surface pixels and computes damage between presented frames.
final class Rasterizer {
    private final MacText text;
    private final Surface.Clip viewport;
    private final double scale;
    private final ImageRaster images = new ImageRaster();

    Rasterizer(MacText text, int width, int height, double scale) {
        this.text = text;
        this.viewport = new Surface.Clip(0, 0, width, height);
        this.scale = scale;
    }

    Surface.Clip viewport() { return this.viewport; }

    void draw(List<Cmd> cmds, Surface surface, Region region, int background, int tint) {
        for (var clip : region.rects()) {
            surface.fill(clip, background);
            for (var cmd : cmds) {
                var drawClip = clip.intersect(this.paintClip(cmd));
                if (drawClip.isEmpty()) continue;
                switch (unclip(cmd)) {
                    case Cmd.Box(var x, var y, var w, var h, var radius, var fill, var border, var borderWidth) -> {
                        if (w > 0 && h > 0 && (fill != 0 || border != 0)) {
                            surface.roundRect(x, y, w, h, radius, fill, border, borderWidth, drawClip);
                        }
                    }
                    case Cmd.Text(var x, _, _, _, var s, var size, var bold, var color, var baseline, _) -> {
                        if (color != 0) surface.text(this.text.line(s, size, bold), x, baseline, color, drawClip);
                    }
                    case Cmd.Glyph icon -> surface.icon(icon, drawClip);
                    case Cmd.Image image -> surface.image(image, drawClip, this.images);
                    case Cmd.Clipped _ -> throw new AssertionError("Unresolved drawing clip");
                }
            }
            if (tint != 0) surface.tint(clip, tint);
        }
    }

    /// What changed since the last frame: where each changed command was and is now.
    Region damage(List<Cmd> before, List<Cmd> now) {
        var region = new Region();
        if (before.size() != now.size()) {
            region.add(this.viewport);
            return region;
        }
        for (var i = 0; i < now.size(); i++) {
            Cmd a = before.get(i), b = now.get(i);
            if (sameForDamage(a, b)) continue;
            region.add(this.paintClip(a));
            region.add(this.paintClip(b));
        }
        if (region.isEmpty()) return region;
        for (var i = 0; i < now.size(); i++) {
            if (unclip(now.get(i)) instanceof Cmd.Text t && t.live()) {
                region.add(this.paintClip(before.get(i)));
                region.add(this.paintClip(now.get(i)));
            }
        }
        return region;
    }

    /// A live line defers content changes. Its drawing origin and style still affect damage.
    private static boolean sameForDamage(Cmd a, Cmd b) {
        if (a instanceof Cmd.Clipped ca && b instanceof Cmd.Clipped cb) {
            return ca.x() == cb.x() && ca.y() == cb.y() && ca.w() == cb.w() && ca.h() == cb.h()
                    && sameForDamage(ca.content(), cb.content());
        }
        if (a instanceof Cmd.Text ta && ta.live() && b instanceof Cmd.Text tb && tb.live()) {
            return ta.x() == tb.x() && ta.baseline() == tb.baseline()
                    && ta.size() == tb.size() && ta.bold() == tb.bold() && ta.color() == tb.color();
        }
        return a.equals(b);
    }

    private static Cmd unclip(Cmd cmd) {
        while (cmd instanceof Cmd.Clipped clipped) cmd = clipped.content();
        return cmd;
    }

    private Surface.Clip viewport(Cmd.Clipped bounds) {
        return new Surface.Clip(
                (int) Math.round(bounds.x() * this.scale),
                (int) Math.round(bounds.y() * this.scale),
                (int) Math.round((bounds.x() + bounds.w()) * this.scale),
                (int) Math.round((bounds.y() + bounds.h()) * this.scale));
    }

    /// The same physical clip limits paint and defines the region that can change.
    private Surface.Clip paintClip(Cmd c) {
        if (c instanceof Cmd.Clipped bounds) {
            return this.paintClip(bounds.content()).intersect(this.viewport(bounds));
        }
        if (c instanceof Cmd.Text text) {
            return this.text.paintBounds(text, this.scale)
                    .intersect(this.viewport);
        }
        return new Surface.Clip(
                Math.max(0, (int) Math.floor(c.x() * this.scale) - 1),
                Math.max(0, (int) Math.floor(c.y() * this.scale) - 1),
                Math.min(this.viewport.x1(), (int) Math.ceil((c.x() + c.w()) * this.scale) + 1),
                Math.min(this.viewport.y1(), (int) Math.ceil((c.y() + c.h()) * this.scale) + 1));
    }
}
