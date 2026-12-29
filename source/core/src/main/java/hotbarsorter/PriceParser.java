package hotbarsorter;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Liest Preise wie "$ 17.3M", "$1,250,000" oder "$2.5K" aus Text. Ohne Minecraft-Klassen, damit testbar. */
public final class PriceParser {
    private static final Pattern PRICE = Pattern.compile("\\$\\s*([0-9][0-9.,]*)\\s*([KkMmBbTt]?)");
    private static final Pattern THOUSANDS = Pattern.compile("\\d{1,3}(,\\d{3})+(\\.\\d+)?");

    private PriceParser() {
    }

    /** Gibt den Preis zurueck oder -1, wenn kein Preis im Text steht. */
    public static double parse(String line) {
        if (line == null) {
            return -1;
        }
        Matcher m = PRICE.matcher(line);
        if (!m.find()) {
            return -1;
        }
        String num = m.group(1);
        while (num.endsWith(".") || num.endsWith(",")) {
            num = num.substring(0, num.length() - 1);
        }
        if (THOUSANDS.matcher(num).matches()) {
            num = num.replace(",", "");
        } else if (num.indexOf(',') >= 0 && num.indexOf('.') < 0) {
            // "17,3" -> Komma als Dezimaltrenner; "1,250" ohne Suffix waere Tausender (oben schon behandelt)
            num = num.replace(',', '.');
        } else {
            num = num.replace(",", "");
        }
        double v;
        try {
            v = Double.parseDouble(num);
        } catch (NumberFormatException e) {
            return -1;
        }
        switch (m.group(2).toUpperCase(Locale.ROOT)) {
            case "K": v *= 1e3; break;
            case "M": v *= 1e6; break;
            case "B": v *= 1e9; break;
            case "T": v *= 1e12; break;
            default: break;
        }
        return v;
    }

    /** Lesbare Summe auf Deutsch, z. B. "12 Mio." oder "17,3 Mio.". */
    public static String format(double v) {
        if (v >= 1e9) {
            return trim(v / 1e9) + " Mrd.";
        }
        if (v >= 1e6) {
            return trim(v / 1e6) + " Mio.";
        }
        if (v >= 1e3) {
            return trim(v / 1e3) + " Tsd.";
        }
        return trim(v);
    }

    private static String trim(double x) {
        String s = String.format(Locale.GERMANY, "%.2f", x);
        if (s.contains(",")) {
            s = s.replaceAll("0+$", "");
            if (s.endsWith(",")) {
                s = s.substring(0, s.length() - 1);
            }
        }
        return s;
    }
}
