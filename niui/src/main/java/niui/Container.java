package niui;

/// Configures a layout container for the current build. Calling [#children] places it.
public final class Container {
    /// Positions children across the container's layout axis.
    public enum Alignment {
        /// The top of a row or the leading edge of a column.
        START,
        /// The center of the cross axis.
        CENTER,
        /// The bottom of a row or the trailing edge of a column.
        END
    }

    private final Ui ui;
    private ContainerStyle style;
    private float width = Float.NaN;
    private float height = Float.NaN;
    private float weight;
    private float heightWeight;
    private Alignment alignment = Alignment.START;

    Container(Ui ui, ContainerStyle style) {
        this.ui = ui;
        this.style = style;
    }

    /// Reserves a width, limited by the space available from the parent.
    /// @param width width in logical pixels
    /// @return this builder
    public Container width(float width) {
        this.width = dimension(width);
        this.weight = 0;
        return this;
    }

    /// Fills the available width in a column or shares a sized row's remaining width.
    /// @return this builder
    public Container fillWidth() { return this.growWidth(1); }

    /// Takes a weighted share of a sized row's remaining width.
    /// @param weight positive share relative to other growing children
    /// @return this builder
    public Container growWidth(float weight) {
        if (!Float.isFinite(weight) || weight <= 0) throw new IllegalArgumentException("Invalid grow weight");
        this.width = Float.NaN;
        this.weight = weight;
        return this;
    }

    /// Controls vertical alignment in a row or horizontal alignment in a column.
    /// @param alignment position on the cross axis
    /// @return this builder
    public Container alignItems(Alignment alignment) {
        this.alignment = java.util.Objects.requireNonNull(alignment);
        return this;
    }

    /// Reserves a height and clips children to the resulting bounds.
    /// @param height height in logical pixels
    /// @return this builder
    public Container height(float height) {
        this.height = dimension(height);
        this.heightWeight = 0;
        return this;
    }

    /// Fills a sized row's height or shares a sized column's remaining height.
    /// @return this builder
    public Container fillHeight() { return this.growHeight(1); }

    /// Takes a weighted share of a sized column's remaining height.
    /// @param weight positive share relative to other growing children
    /// @return this builder
    public Container growHeight(float weight) {
        if (!Float.isFinite(weight) || weight <= 0) throw new IllegalArgumentException("Invalid grow weight");
        this.height = Float.NaN;
        this.heightWeight = weight;
        return this;
    }

    /// Sets the space between adjacent children.
    /// @param gap distance in logical pixels
    /// @return this builder
    public Container gap(float gap) {
        this.style = this.style.gap(gap);
        return this;
    }

    /// Sets the inset on each edge.
    /// @param padding inset in logical pixels
    /// @return this builder
    public Container padding(float padding) {
        this.style = this.style.padding(padding);
        return this;
    }

    /// Sets the corner radius of the container's background and border.
    /// @param radius radius in logical pixels
    /// @return this builder
    public Container rounded(float radius) {
        this.style = this.style.rounded(radius);
        return this;
    }

    /// Sets the background fill.
    /// @param color color in `0xAARRGGBB`
    /// @return this builder
    public Container background(int color) {
        this.style = this.style.background(color);
        return this;
    }

    /// Sets the border color.
    /// @param color color in `0xAARRGGBB`, or zero to remove the border
    /// @return this builder
    public Container border(int color) {
        this.style = this.style.border(color);
        return this;
    }

    /// Describes children in display order.
    /// @param children controls to place in this container
    public void children(Runnable children) {
        this.ui.placeContainer(this.style, this.width, this.height, this.weight, this.heightWeight, this.alignment, children);
    }

    private static float dimension(float value) {
        if (!Float.isFinite(value) || value < 0) throw new IllegalArgumentException("Invalid container dimension");
        return value;
    }
}
