package dropguard;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Liest aus einer Server-Meldung, wer wie viel bezahlt hat. */
public final class PayParser {
    public record Payment(String name, double amount) {
    }

    private static final String NAME = "(?<name>\\.?[A-Za-z0-9_]{3,16})";
    private static final String SUM = "[$\u20ac]?\\s?(?<sum>\\d(?:[\\d.,]*\\d)?\\s?[kKmM]?(?![A-Za-z]))\\s?[$\u20ac]?";
    private static final String COIN = "(?:\\s?(?:coins?|taler|m\u00fcnzen|dollars?|euro|gold|money|geld|cr|credits?))?";
    private static final String RANK = "(?:\\[[A-Za-z0-9+ ]{1,16}\\]\\s*)?";
    // Nur vom Anfang der Zeile, damit Spieler-Chat keine Zahlung vortaeuschen kann
    private static final String START = "(?i)^\\s*(?:\\[[A-Za-z0-9+ ]{1,16}\\]\\s*)?"
            + "(?:(?:money|economy|geld|eco|bank|system|server)\\s*[\u00bb>|:]\\s*)?";

    private static final Pattern[] PATTERNS = {
            // Max hat dir 500 Coins bezahlt
            Pattern.compile(START + RANK + NAME + " hat dir " + SUM + COIN
                    + " (?:gezahlt|bezahlt|gesendet|\u00fcberwiesen|gegeben|geschickt)\\b.*"),
            // Max paid you $500 / Max sent you 500
            Pattern.compile(START + RANK + NAME + " (?:has )?(?:paid|sent) (?:you )?" + SUM + COIN + "(?: to you)?[.!]?\\s*"),
            // Du hast 500$ von Max erhalten
            Pattern.compile(START + "du hast " + SUM + COIN + " von " + RANK + NAME + " (?:erhalten|bekommen)\\b.*"),
            // Du hast von Max 500$ erhalten
            Pattern.compile(START + "du hast von " + RANK + NAME + " " + SUM + COIN + " (?:erhalten|bekommen)\\b.*"),
            // You received $500 from Max
            Pattern.compile(START + "(?:you )?(?:have )?received " + SUM + COIN + " from " + RANK + NAME + "[.!]?\\s*"),
            // $500 has been received from Max
            Pattern.compile(START + SUM + COIN + " (?:has been )?received from " + RANK + NAME + "[.!]?\\s*")};

    private PayParser() {
    }

    public static Payment read(String line) {
        for (Pattern pattern : PATTERNS) {
            Matcher m = pattern.matcher(line.replaceAll("\u00a7.", ""));
            if (m.matches()) {
                double amount = amount(m.group("sum"));
                return amount > 0 ? new Payment(m.group("name"), amount) : null;
            }
        }
        return null;
    }

    static double amount(String text) {
        String s = text.toLowerCase().replace(" ", "");
        double factor = s.endsWith("k") ? 1_000 : s.endsWith("m") ? 1_000_000 : 1;
        if (factor > 1) s = s.substring(0, s.length() - 1);
        // Ein Punkt/Komma mit 1-2 Ziffern dahinter sind Nachkommastellen, sonst Tausendertrenner
        Matcher m = Pattern.compile("^(.*?)(?:[.,](\\d{1,2}))?$").matcher(s);
        if (!m.matches()) return 0;
        String whole = m.group(1).replace(".", "").replace(",", "");
        try {
            return Double.parseDouble(whole + (m.group(2) == null ? "" : "." + m.group(2))) * factor;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
