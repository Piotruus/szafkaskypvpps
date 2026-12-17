package pl.szafka;

import org.bukkit.ChatColor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Kolory (&, &#RRGGBB), czcionka małych kapitalików i formatowanie dat. */
public final class Text {

    private static final String SRC = "abcdefghijklmnopqrstuvwxyząćęłńóśźż";
    private static final String DST = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢᴀᴄᴇʟɴᴏsᴢᴢ";
    private static final Pattern HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private static boolean smallCaps = true;

    private Text() {}

    public static void setSmallCaps(boolean enabled) {
        smallCaps = enabled;
    }

    /** Zamienia tekst na ᴍᴀłᴇ ᴋᴀᴘɪᴛᴀʟɪᴋɪ, pomijając kody kolorów i {placeholdery}. */
    public static String sc(String in) {
        if (!smallCaps || in == null) return in;
        StringBuilder sb = new StringBuilder(in.length());
        for (int i = 0; i < in.length(); i++) {
            char ch = in.charAt(i);
            if ((ch == '&' || ch == '§') && i + 1 < in.length()) {
                if (in.charAt(i + 1) == '#' && i + 8 <= in.length()
                        && in.substring(i + 2, i + 8).matches("[A-Fa-f0-9]{6}")) {
                    sb.append(in, i, i + 8);
                    i += 7;
                } else {
                    sb.append(ch).append(in.charAt(i + 1));
                    i++;
                }
                continue;
            }
            if (ch == '{') {
                int end = in.indexOf('}', i);
                if (end > i) {
                    sb.append(in, i, end + 1);
                    i = end;
                    continue;
                }
            }
            int idx = SRC.indexOf(Character.toLowerCase(ch));
            sb.append(idx >= 0 ? DST.charAt(idx) : ch);
        }
        return sb.toString();
    }

    /** Tłumaczy kody kolorów (&a oraz &#rrggbb). */
    public static String c(String s) {
        if (s == null) return "";
        Matcher m = HEX.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            StringBuilder r = new StringBuilder("§x");
            for (char ch : m.group(1).toCharArray()) r.append('§').append(ch);
            m.appendReplacement(sb, Matcher.quoteReplacement(r.toString()));
        }
        m.appendTail(sb);
        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    /** Kolory + małe kapitaliki. */
    public static String t(String s) {
        return c(sc(s));
    }

    public static String date(long millis) {
        return FMT.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }

    public static String num(double d) {
        if (d == Math.floor(d)) return String.valueOf((long) d);
        return String.valueOf(d);
    }
}
