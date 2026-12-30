package dropguard;

/** Die drei Designs: Hintergrund-Verlauf, Kacheln und Schriftfarben (ARGB). */
public record Theme(String name, int top, int bottom, int tile, int hover, int accent, int text, int sub) {
    public static final Theme[] ALL = {
            new Theme("Galaxie", 0xF00B0620, 0xF02A0F4A, 0xD01C1040, 0xE0392070, 0xFFE07BFF, 0xFFFFFFFF, 0xFFC9B6EC),
            new Theme("Wasser", 0xF00A4A7A, 0xF0031A33, 0xC0083158, 0xD0125A8C, 0xFF4FE3FF, 0xFFFFFFFF, 0xFFB5E2F5),
            new Theme("Lava", 0xF0160605, 0xF04A1204, 0xD0260A08, 0xE0551808, 0xFFFF8A1F, 0xFFFFFFFF, 0xFFFFC9A3),
    };

    public static Theme current() {
        return ALL[Math.floorMod(Config.INSTANCE.theme, ALL.length)];
    }
}
