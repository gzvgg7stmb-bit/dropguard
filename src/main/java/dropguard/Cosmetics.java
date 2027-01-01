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
        // Erweiterung
        add(3, "helix", "Feuerspirale", 0xFF6A00, 0xFFE03B, 2);
        add(3, "helix", "Eisspirale", 0x2E9BFF, 0xDFF4FF, 2);
        add(3, "helix", "Giftspirale", 0x39D353, 0xB6FF3B, 1);
        add(3, "helix", "Regenbogenspirale", -1, 0xFFFFFF, 3);
        add(3, "vortex", "Sturmwirbel", 0xB9C4D6, 0x7F8CA3, 2);
        add(3, "vortex", "Schattenwirbel", 0x3B0764, 0xA855F7, 3);
        add(3, "vortex", "Sandsturm", 0xD9B36C, 0xA67C3D, 1);
        add(3, "shield", "Energieschild", 0x2EE6D6, 0xFFFFFF, 3);
        add(3, "shield", "Rubinschild", 0xE0243A, 0xFF8A9A, 2);
        add(3, "shield", "Prismaschild", -1, 0xFFFFFF, 3);
        add(3, "bolts", "Gewitteraura", 0xFFF36B, 0xFFFFFF, 3);
        add(3, "bolts", "Plasmablitze", 0xC46BFF, 0xF4D9FF, 2);
        add(3, "bolts", "Frostblitze", 0x7FD8FF, 0xFFFFFF, 2);
        add(3, "blades", "Klingentanz", 0xD8DEE9, 0x8B5A2B, 2);
        add(3, "blades", "Flammenklingen", 0xFF6A00, 0x3A0008, 3);
        add(3, "blades", "Seelenklingen", 0x2EE6D6, 0x0B4F4A, 3);
        add(3, "fireflies", "Gl\u00fchw\u00fcrmchen", 0xD7FF4F, 0xFFF36B, 1);
        add(3, "fireflies", "Irrlichter", 0x7FD8FF, 0x2EE6D6, 2);
        add(3, "bubbles", "Seifenblasen", 0xBDEBFF, 0xFFFFFF, 0);
        add(3, "bubbles", "Lavablasen", 0xFF6A00, 0xD40000, 1);
        add(3, "hearts", "Herzensaura", 0xFF3B6E, 0xFF9EC0, 1);
        add(3, "hearts", "Schwarze Herzen", 0x26202E, 0x6B5B7B, 2);
        add(3, "notes", "Musikaura", 0x3D8BFF, 0xE07BFF, 1);
        add(3, "notes", "Discoaura", -1, 0xFFFFFF, 2);
        add(3, "magic", "Zauberkreis", 0xA855F7, 0xF4D9FF, 3);
        add(3, "magic", "Sonnenzeichen", 0xFFC52E, 0xFFF36B, 2);
        add(3, "magic", "Seelenzeichen", 0x2EE6D6, 0xFFFFFF, 2);
        add(3, "pulse", "Schockringe", 0x3D8BFF, 0xB5F5FF, 2);
        add(3, "pulse", "Herzschlag", 0xD40000, 0xFF6B6B, 1);
        add(3, "pulse", "Regenbogenpuls", -1, 0xFFFFFF, 3);
        add(3, "planets", "Sonnensystem", 0xFFC52E, 0x3D8BFF, 3);
        add(3, "planets", "Dunkle Monde", 0x55556A, 0xA855F7, 2);
        add(3, "petals", "Kirschbl\u00fctenregen", 0xFFB6CF, 0xFF7BA9, 2);
        add(3, "petals", "Herbstlaub", 0xFF8A1F, 0xB3441E, 1);
        add(3, "embers", "Glutaura", 0xFF6A00, 0xFFE03B, 2);
        add(3, "embers", "Seelenfeuer", 0x2EE6D6, 0x0E7C86, 3);
        add(3, "embers", "Leerenfeuer", 0xA855F7, 0x2A0A45, 3);
        add(3, "comets", "Kometen", 0xB5F5FF, 0xFFFFFF, 2);
        add(3, "comets", "Meteore", 0xFF6A00, 0xFFE03B, 2);
        add(3, "comets", "Sternschnuppen", -1, 0xFFFFFF, 3);
        add(3, "gifts", "Geschenkewirbel", 0xD40000, 0xFFC52E, 2);
        add(3, "lights", "Lichterkette", 0x1F6B2E, 0xFFF36B, 2);
        add(1, "garland", "Lichterkettenfl\u00fcgel", 0x6B4423, 0xFFF36B, 3);
        add(1, "garland", "Frostlichtfl\u00fcgel", 0xDFF4FF, 0x2E9BFF, 3);
        add(1, "garland", "Partyfl\u00fcgel", 0x26202E, 0xFF6FB5, 2);
        add(1, "flame", "Feuerfl\u00fcgel", 0xFF6A00, 0xFFE03B, 3);
        add(1, "flame", "Seelenflammenfl\u00fcgel", 0x2EE6D6, 0xDFFFFF, 3);
        add(1, "flame", "Leerenflammen", 0x6D28D9, 0xE07BFF, 3);
        add(1, "plasma", "Plasmafl\u00fcgel", 0x3D8BFF, 0xB5F5FF, 2);
        add(1, "plasma", "Neonfl\u00fcgel", 0x39FF88, 0xFF4FD8, 2);
        add(1, "plasma", "Regenbogenb\u00e4nder", -1, 0xFFFFFF, 3);
        add(1, "mech", "Mechfl\u00fcgel", 0x8A909C, 0xFF3B4E, 2);
        add(1, "mech", "Goldmechfl\u00fcgel", 0xFFC52E, 0x2EE6D6, 3);
        add(1, "mech", "Stealthfl\u00fcgel", 0x22252E, 0x39FF88, 2);
        add(1, "leaf", "Waldfl\u00fcgel", 0x36A336, 0x8CFF66, 1);
        add(1, "leaf", "Herbstfl\u00fcgel", 0xFF8A1F, 0xFFC52E, 1);
        add(1, "swordfan", "Schwerterkranz", 0xD8DEE9, 0x8B5A2B, 3);
        add(1, "swordfan", "Lichtschwerter", 0xFFF36B, 0xFFFFFF, 3);
        add(0, "floatcrown", "Schwebekrone", 0xFFC52E, 0xFF3B4E, 3);
        add(0, "floatcrown", "Geisterkrone", 0x7FD8FF, 0xFFFFFF, 2);
        add(0, "flamecrown", "Flammenkrone", 0xFF6A00, 0xFFE03B, 3);
        add(0, "flamecrown", "Eisfeuerkrone", 0x3D8BFF, 0xB5F5FF, 2);
        add(0, "saturn", "Saturnring", 0xD9B36C, 0xFFF1C9, 2);
        add(0, "saturn", "Neonring", 0x39FF88, 0xFF4FD8, 2);
        add(0, "cloud", "Regenwolke", 0xC7CFDB, 0x3D8BFF, 1);
        add(0, "cloud", "Gewitterwolke", 0x55556A, 0xFFF36B, 2);
        add(0, "propeller", "Propellerkappe", 0xD40000, 0xFFC52E, 1);
        add(0, "propeller", "Turbokappe", 0x2563EB, 0x39FF88, 1);
        add(0, "dizzy", "Sternchen", 0xFFF36B, 0xFFFFFF, 1);
        add(0, "dizzy", "Kreisende Herzen", 0xFF3B6E, 0xFF9EC0, 1);
        add(0, "antenna", "Alienf\u00fchler", 0x39D353, 0xD7FF4F, 0);
        add(0, "antenna", "Roboterantennen", 0x8A909C, 0xFF3B4E, 0);
        add(2, "flutter", "Falterschwarm", 0xFF8A1F, 0xFFE03B, 1);
        add(2, "flutter", "Mondfalter", 0xB5C8FF, 0xFFFFFF, 2);
        add(2, "flame", "Schulterflammen", 0xFF6A00, 0xFFE03B, 2);
        add(2, "flame", "Seelenflammen", 0x2EE6D6, 0xDFFFFF, 2);
        add(2, "minimoon", "Mini-Planet", 0x3D8BFF, 0x36B336, 2);
        add(2, "minimoon", "Mini-Mond", 0xD8DEE9, 0x8A909C, 1);
        add(2, "cubes", "Zauberw\u00fcrfel", -1, 0xFFFFFF, 3);
        add(2, "cubes", "Leerenw\u00fcrfel", 0x3B0764, 0xE07BFF, 2);
    }

    private Cosmetics() {
    }
}
