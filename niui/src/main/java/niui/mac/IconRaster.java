package niui.mac;

import niui.icons.Icon;

/// Distance from a point to the centerline of an icon stroke, in grid units.
final class IconRaster {
    private IconRaster() {}

    static double distance(Icon.Stroke stroke, double x, double y) {
        return switch (stroke) {
            case Icon.Line(var x1, var y1, var x2, var y2) -> {
                double dx = x2 - x1, dy = y2 - y1;
                double length = dx * dx + dy * dy;
                double along = length == 0 ? 0 : Math.clamp(((x - x1) * dx + (y - y1) * dy) / length, 0, 1);
                yield Math.hypot(x - x1 - dx * along, y - y1 - dy * along);
            }
            case Icon.Circle(var cx, var cy, var radius) ->
                Math.abs(Math.hypot(x - cx, y - cy) - radius);
            case Icon.Arc(var cx, var cy, var radius, var start, var sweep) ->
                arc(x - cx, y - cy, radius, start, sweep);
        };
    }

    private static double arc(double x, double y, double radius, double start, double sweep) {
        double degrees = Math.toDegrees(Math.atan2(y, x)) - start;
        if (degrees - Math.floor(degrees / 360) * 360 <= sweep) {
            return Math.abs(Math.hypot(x, y) - radius);
        }
        double a = Math.toRadians(start), b = Math.toRadians(start + sweep);
        return Math.min(Math.hypot(x - radius * Math.cos(a), y - radius * Math.sin(a)),
                Math.hypot(x - radius * Math.cos(b), y - radius * Math.sin(b)));
    }
}
