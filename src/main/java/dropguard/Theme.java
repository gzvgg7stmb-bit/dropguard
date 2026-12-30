package dropguard;

/** Die drei Designs des Menues. Farben als ARGB. */
public record Theme(String name, int panel, int tile, int hover, int accent, int text, int sub) {
    public static final Theme[] ALL = {
            new Theme("Rot", 0xE6120A0C, 0xFF241015, 0xFF3D1620, 0xFFFF3B4E, 0xFFFFFFFF, 0xFFC9A0A6),
            new Theme("Ozean", 0xE6071420, 0xFF0D2538, 0xFF143A55, 0xFF2EE6D6, 0xFFFFFFFF, 0xFF9CC7D6),
            new Theme("Galaxie", 0xE6110A22, 0xFF201340, 0xFF33205F, 0xFFD46BFF, 0xFFFFFFFF, 0xFFBBA8DC),
    };

    public static Theme current() {
        return ALL[Math.floorMod(Config.INSTANCE.theme, ALL.length)];
    }
}
