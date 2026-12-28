package niui;

/// Shared widget colors. Values use `0xAARRGGBB`.
/// @param background window background
/// @param surface card and control surface
/// @param border outline color
/// @param text primary text
/// @param muted secondary text
/// @param accent primary action fill
/// @param accentHover hovered primary fill
/// @param accentPressed pressed primary fill
/// @param onAccent text on the accent fill
/// @param focus keyboard focus ring
/// @param hover hovered surface
/// @param pressed pressed surface
/// @param selection selection highlight
public record Theme(int background, int surface, int border, int text, int muted,
        int accent, int accentHover, int accentPressed, int onAccent, int focus,
        int hover, int pressed, int selection) {

    public static final Theme LIGHT = new Theme(
            0xFFF0F2F6, 0xFFFFFFFF, 0xFFD6DCE6, 0xFF182338, 0xFF526078,
            0xFF2956CF, 0xFF234BB7, 0xFF1E409F, 0xFFFFFFFF, 0xFF2956CF,
            0xFFF2F5FA, 0xFFE4EAF5, 0xFFDFE8FF);

    public static final Theme DARK = new Theme(
            0xFF151B26, 0xFF202938, 0xFF48566C, 0xFFF2F5FC, 0xFFB0BDD0,
            0xFF7597FF, 0xFF8BA8FF, 0xFF6488F6, 0xFF0E1834, 0xFF9AB6FF,
            0xFF2A3548, 0xFF37445B, 0xFF32466D);
}
