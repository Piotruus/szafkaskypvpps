package pl.szafka;

/** Efekt mikstury w formacie TYP:POZIOM (poziom 1 = efekt I). */
public record EffectSpec(String type, int level) {

    public static EffectSpec parse(String s) {
        if (s == null || s.isBlank()) return null;
        String[] p = s.trim().split(":");
        int lvl = 1;
        if (p.length > 1) {
            try {
                lvl = Math.max(1, Integer.parseInt(p[1].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return new EffectSpec(p[0].trim().toUpperCase(), lvl);
    }

    @Override
    public String toString() {
        return type + ":" + level;
    }
}
