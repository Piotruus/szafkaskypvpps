package pl.szafka;

import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Pomocnicze funkcje do efektów mikstur. */
public final class Fx {

    private static final Map<String, String> PL = new HashMap<>();

    static {
        PL.put("weakness", "osłabienia");
        PL.put("slowness", "spowolnienia");
        PL.put("mining_fatigue", "zmęczenia kopania");
        PL.put("hunger", "głodu");
        PL.put("strength", "siły");
        PL.put("resistance", "odporności");
        PL.put("speed", "szybkości");
        PL.put("regeneration", "regeneracji");
        PL.put("fire_resistance", "ognioodporności");
        PL.put("jump_boost", "skoku");
        PL.put("night_vision", "widzenia w ciemności");
        PL.put("dolphins_grace", "gracji delfina");
        PL.put("haste", "pośpiechu");
        PL.put("water_breathing", "oddychania pod wodą");
        PL.put("saturation", "nasycenia");
        PL.put("absorption", "absorpcji");
        PL.put("health_boost", "dodatkowego zdrowia");
        PL.put("luck", "szczęścia");
        PL.put("poison", "trucizny");
        PL.put("nausea", "nudności");
    }

    private Fx() {}

    public static PotionEffectType type(String name) {
        if (name == null) return null;
        return Registry.EFFECT.get(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT)));
    }

    public static String plName(PotionEffectType t) {
        String key = t.getKey().getKey();
        return PL.getOrDefault(key, key.replace('_', ' '));
    }

    public static String hex(PotionEffectType t) {
        Color c = t.getColor();
        return String.format("&#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }
}
