package dropguard;

import java.util.ArrayList;
import java.util.List;

/** Der Katalog: jedes Cosmetic hat Platz, Form, zwei Farben und eine Seltenheit. */
public final class Cosmetics {
    public static final String[] SLOTS = {"Kopf", "R\u00fccken", "Schulter", "Aura", "Tiere"};
    public static final String[] RARITIES = {"Gew\u00f6hnlich", "Selten", "Episch", "Legend\u00e4r"};
    public static final int[] RARITY_COLORS = {0xFFD0D0D0, 0xFF4FA8FF, 0xFFC46BFF, 0xFFFFC52E};

    /** color = -1 bedeutet Regenbogen. */
    public record Cosmetic(String id, String name, int slot, String shape, int color, int accent, int rarity) {
    }

    public static final List<Cosmetic> ALL = new ArrayList<>();

    private static void add(int slot, String shape, String name, int color, int accent, int rarity) {
        ALL.add(new Cosmetic(shape + ALL.size(), name, slot, shape, color, accent, rarity));
    }

    static {
        // Kopf
        add(0, "santa", "Weihnachtsm\u00fctze", 0xD40000, 0xFFFFFF, 3);
        add(0, "santa", "Elfenm\u00fctze", 0x1F8A2E, 0xFFFFFF, 1);
        add(0, "santa", "Frostm\u00fctze", 0x2563EB, 0xDFF4FF, 1);
        add(0, "witch", "Hexenhut", 0x231535, 0xA855F7, 2);
        add(0, "witch", "K\u00fcrbishexe", 0x1A1A1A, 0xFF8A1F, 2);
        add(0, "wizard", "Zaubererhut", 0x1E3A8A, 0xFFF36B, 2);
        add(0, "wizard", "Erzmagier", 0x4C1D95, 0x2EE6D6, 3);
        add(0, "crown", "Goldkrone", 0xFFC52E, 0xFF3B4E, 3);
        add(0, "crown", "Silberkrone", 0xD8DEE9, 0x3D8BFF, 1);
        add(0, "crown", "Eiskrone", 0xB5F5FF, 0xFFFFFF, 2);
        add(0, "crown", "Regenbogenkrone", -1, 0xFFFFFF, 3);
        add(0, "halo", "Heiligenschein", 0xFFF36B, 0xFFFFFF, 2);
        add(0, "halo", "Seelenring", 0x2EE6D6, 0xFFFFFF, 2);
        add(0, "halo", "Prisma-Ring", -1, 0xFFFFFF, 3);
        add(0, "horns", "Teufelsh\u00f6rner", 0xB00020, 0x3A0008, 1);
        add(0, "horns", "Schattenh\u00f6rner", 0x202028, 0xA855F7, 2);
        add(0, "tophat", "Zylinder", 0x15151A, 0xD40000, 0);
        add(0, "tophat", "Gala-Zylinder", 0xF4F4F4, 0xFFC52E, 1);
        add(0, "cap", "Rote Kappe", 0xD40000, 0xFFFFFF, 0);
        add(0, "cap", "Blaue Kappe", 0x2563EB, 0xFFFFFF, 0);
        add(0, "party", "Partyhut", 0xFF6FB5, 0xFFF36B, 0);
        add(0, "catears", "Katzenohren", 0x2A2A30, 0xFFC0DA, 0);
        add(0, "bunny", "Hasenohren", 0xF4F4F4, 0xFFC0DA, 1);
        add(0, "antlers", "Rentiergeweih", 0x8B5A2B, 0xFF3B4E, 1);
        add(0, "flowers", "Blumenkranz", 0x36B336, 0xFF6FB5, 0);
        // Ruecken
        add(1, "angel", "Engelsfl\u00fcgel", 0xFFFFFF, 0xDDE8FF, 3);
        add(1, "angel", "Gefallener Engel", 0x2A2A33, 0x55556A, 2);
        add(1, "angel", "Ph\u00f6nixfl\u00fcgel", 0xFF6A00, 0xFFE03B, 3);
        add(1, "demon", "D\u00e4monenfl\u00fcgel", 0x5A0010, 0xD40000, 2);
        add(1, "demon", "Leerenfl\u00fcgel", 0x120A22, 0xA855F7, 2);
        add(1, "dragon", "Drachenfl\u00fcgel", 0x1F6B1F, 0x8CFF66, 3);
        add(1, "dragon", "Eisdrachenfl\u00fcgel", 0x2563EB, 0xB5F5FF, 3);
        add(1, "butterfly", "Schmetterling", 0xFF8A1F, 0x222222, 1);
        add(1, "butterfly", "Blauer Falter", 0x2E9BFF, 0x0B2E7A, 1);
        add(1, "fairy", "Feenfl\u00fcgel", 0xFFC0DA, 0xFFFFFF, 2);
        add(1, "fairy", "Regenbogenfee", -1, 0xFFFFFF, 3);
        add(1, "crystal", "Kristallfl\u00fcgel", 0x2EE6D6, 0xB5F5FF, 3);
        add(1, "crystal", "Amethystfl\u00fcgel", 0xA855F7, 0xE07BFF, 2);
        add(1, "backpack", "Rucksack", 0x8B5A2B, 0xC89B6D, 0);
        add(1, "backpack", "Geschenksack", 0xB00020, 0xFFC52E, 1);
        add(1, "blade", "R\u00fcckenschwert", 0xD8DEE9, 0x8B5A2B, 1);
        add(1, "blade", "Flammenschwert", 0xFF6A00, 0x3A0008, 2);
        add(1, "jetpack", "Jetpack", 0x7F7F8A, 0xFF8A1F, 2);
        add(1, "rings", "Runenringe", 0xE07BFF, 0x2EE6D6, 3);
        // Schulter
        add(2, "orb", "Lichtkugel", 0xFFF36B, 0xFFFFFF, 1);
        add(2, "orb", "Leerenkugel", 0x3B0764, 0xE07BFF, 2);
        add(2, "shard", "Kristallsplitter", 0x2EE6D6, 0xFFFFFF, 1);
        add(2, "shard", "Rubinsplitter", 0xD40000, 0xFFC0DA, 1);
        add(2, "ghost", "Mini-Geist", 0xEAF6FF, 0x222244, 2);
        add(2, "pads", "Ritterschultern", 0xBFC4CC, 0xFFC52E, 0);
        add(2, "pads", "Netherschultern", 0x2A2226, 0xFF6A00, 2);
        add(2, "star", "Schulterstern", 0xFFC52E, 0xFFFFFF, 1);
        // Aura
        add(3, "orbit", "Sternenkreis", 0xFFF36B, 0xFFFFFF, 2);
        add(3, "orbit", "Galaxieaura", 0xA855F7, 0x3D8BFF, 3);
        add(3, "orbit", "Regenbogenaura", -1, 0xFFFFFF, 3);
        add(3, "floor", "Lavakreis", 0xFF6A00, 0xFFE03B, 2);
        add(3, "floor", "Wasserkreis", 0x2E9BFF, 0xB5F5FF, 1);
        add(3, "snow", "Schneeflocken", 0xFFFFFF, 0xB5F5FF, 1);
        // Tiere
        add(4, "dog", "Hund", 0xB87B45, 0xF1D9B5, 0);
        add(4, "cat", "Katze", 0xF0A13C, 0xFFF1DC, 0);
        add(4, "fox", "Fuchs", 0xE8691F, 0xFFFFFF, 1);
        add(4, "wolf", "Wolf", 0xC9CDD3, 0x8A8F98, 1);
        add(4, "panda", "Panda", 0xF5F5F5, 0x1C1C1F, 2);
        add(4, "bunny", "Hase", 0xE9DCC8, 0xFFC0DA, 0);
        add(4, "reindeer", "Rentier", 0x8B5A2B, 0xD9B98C, 2);
        add(4, "unicorn", "Einhorn", 0xFFFFFF, 0xFF8AD0, 3);
        add(4, "raccoon", "Waschb\u00e4r", 0x8A8A92, 0x2A2A30, 1);
        add(4, "penguin", "Pinguin", 0x22252E, 0xFFFFFF, 1);
        add(4, "owl", "Eule", 0x7A5230, 0xE8D2AA, 1);
        add(4, "parrot", "Papagei", 0xE02424, 0x2E7BFF, 1);
        add(4, "dragon", "Drache", 0x2E8B3A, 0xFFD24A, 3);
        add(4, "enderdragon", "Baby-Enderdrache", 0x1A1620, 0xC46BFF, 3);
        add(4, "axolotl", "Axolotl", 0xFFB6CF, 0xE0407B, 2);
        add(4, "bee", "Biene", 0xFFCC1F, 0x2A2118, 0);
        add(4, "turtle", "Schildkr\u00f6te", 0x5BA84C, 0x2F6B34, 0);
        add(4, "bat", "Fledermaus", 0x3A2E3F, 0x8A5A7A, 1);
        add(4, "snowman", "Schneemann", 0xFFFFFF, 0xFF8A1F, 2);
        add(4, "ghost", "Kleiner Geist", 0xEAF6FF, 0x222244, 2);
    }

    private Cosmetics() {
    }
}
