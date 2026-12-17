package pl.szafka;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

/** Kostiumy. Liczby pobierane są z config.yml (sekcja kostiumy.<id>). */
public enum CostumeType {
    OG("og", "OG", "&#ffaa00", 0xFFAA00, 3001),
    STIVKA("stivka", "STIVKA", "&#55ff55", 0x55FF55, 3002),
    PROFESORKA("profesorka", "PROFESORKA", "&#7dff3a", 0x1A1A2E, 3003),
    WILKOLACZKA("wilkolaczka", "WILKOŁACZKA", "&#55ffff", 0xC8C8D2, 3004),
    PLAZOWICZA("plazowicza", "PLAŻOWICZA", "&#ffff55", 0x2EE6E6, 3005),
    KOSTKA("kostka", "KOSTKA", "&#ffffff", 0xE6E6E6, 3006);

    public final String id;
    public final String label;
    public final String color;
    public final int rgb;
    public final int cmd;

    CostumeType(String id, String label, String color, int rgb, int cmd) {
        this.id = id;
        this.label = label;
        this.color = color;
        this.rgb = rgb;
        this.cmd = cmd;
    }

    public static CostumeType byId(String id) {
        if (id == null) return null;
        for (CostumeType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return null;
    }

    /** Nazwa wyświetlana: "ᴋᴏsᴛɪᴜᴍ ᴏɢ" */
    public String displayName() {
        return Text.t("&fKostium " + color + label);
    }

    /** Czy kostium ma umiejętność 3x SHIFT. */
    public boolean hasShift() {
        return this != OG && this != STIVKA;
    }

    /** Bonus (w %) do danego perku dawany przez kostium. */
    public double perkBonus(SzafkaPlugin pl, Perk perk) {
        FileConfiguration c = pl.getConfig();
        double v = c.getDouble("kostiumy." + id + ".perk-bonus", 0);
        switch (this) {
            case STIVKA:
                return v;
            case PROFESORKA:
                return perk == Perk.SZCZESCIARZ ? v : 0;
            case WILKOLACZKA:
                return perk == Perk.DRUGIE_ZYCIE ? v : 0;
            case PLAZOWICZA:
                return perk == Perk.ZWIEKSZONE_OBRAZENIA ? v : 0;
            case KOSTKA:
                return perk == Perk.ZYCIE ? v : 0;
            default:
                return 0;
        }
    }

    /** Linie opisu właściwości (surowe, z kodami kolorów). */
    public List<String> properties(SzafkaPlugin pl) {
        FileConfiguration c = pl.getConfig();
        String p = "kostiumy." + id + ".";
        String shift = "&f3x &c&lSHIFT ";
        switch (this) {
            case OG:
                return List.of("&f+" + Text.num(c.getDouble(p + "drop-procent", 25)) + "% &b&lDropu z generatorów");
            case STIVKA:
                return List.of("&fOtrzymujesz &a+" + Text.num(c.getDouble(p + "perk-bonus", 5)) + "% &fdo każdego perku");
            case PROFESORKA:
                return List.of(
                        "&f+" + Text.num(c.getDouble(p + "perk-bonus", 5)) + "% do perku &aszczęściarza",
                        "&a" + Text.num(c.getDouble(p + "blokada-szansa", 15)) + "% &fszans na &bblokadę hita &fponiżej 2 serc",
                        shift + "&fstajemy się odporni na &cobrażenia &fna " + Text.num(c.getDouble(p + "shift-sekundy", 2)) + " sekundy");
            case WILKOLACZKA:
                return List.of(
                        "&f+" + Text.num(c.getDouble(p + "perk-bonus", 5)) + "% do perku &ddrugiego życia",
                        "&fSzansa na &azarażenie wścieklizną",
                        shift + "&fotrzymujemy &befekt szybkości " + roman(c.getInt(p + "shift-poziom", 4))
                                + " &fna " + Text.num(c.getDouble(p + "shift-sekundy", 10)) + " sekund");
            case PLAZOWICZA:
                return List.of(
                        "&fSzansa na &czablokowanie perka &fprzeciwnika",
                        "&f+" + Text.num(c.getDouble(p + "perk-bonus", 5)) + "% do perku &czwiększonych obrażeń",
                        "&fNigdy nie stajesz się &9głodny",
                        shift + "&fzostajemy &apomniejszeni &fo &a" + Text.num(c.getDouble(p + "pomniejszenie-procent", 20))
                                + "% &fna kilka sekund");
            case KOSTKA:
                return List.of(
                        "&f+" + Text.num(c.getDouble(p + "perk-bonus", 5)) + "% do perku &bżycia",
                        "&f" + Text.num(c.getDouble(p + "elytra-oszczednosc", 50)) + "% wolniejsze zużywanie &eelytry",
                        "&fSzansa na &aprezent urodzinowy &fgdy jesteśmy atakowani",
                        shift + "&fjesteś chroniony &cefektem karuzeli &fprzez " + Text.num(c.getDouble(p + "shift-sekundy", 6)) + " sekund");
            default:
                return List.of();
        }
    }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 1 && n < r.length ? r[n] : String.valueOf(n);
    }
}
