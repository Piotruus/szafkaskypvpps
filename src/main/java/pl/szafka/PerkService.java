package pl.szafka;

import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Perki wbudowane w plugin + bonusy z kostiumów.
 * Jeśli masz własny plugin z perkami, użyj getBonus(player, Perk) i dodaj to do swojej szansy.
 */
public final class PerkService {

    private final SzafkaPlugin plugin;
    private final Map<UUID, Long> immuneUntil = new HashMap<>();
    private final Map<UUID, Long> blockedUntil = new HashMap<>();
    private final Map<String, Long> cooldowns = new HashMap<>();

    public PerkService(SzafkaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Całkowity bonus % do perku (permisja bazowa + kostium). */
    public double getBonus(Player p, Perk perk) {
        double v = 0;
        String prefix = "szafka.perk." + perk.id + ".";
        for (PermissionAttachmentInfo i : p.getEffectivePermissions()) {
            if (!i.getValue()) continue;
            String n = i.getPermission();
            if (n.startsWith(prefix)) {
                try {
                    v = Math.max(v, Double.parseDouble(n.substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        CostumeType c = plugin.costumes().active(p);
        if (c != null) v += c.perkBonus(plugin, perk);
        return v;
    }

    /** Losuje szansę perku (uwzględnia blokadę perków). */
    public boolean roll(Player p, Perk perk) {
        if (isBlocked(p)) return false;
        double chance = getBonus(p, perk);
        return chance > 0 && ThreadLocalRandom.current().nextDouble() * 100.0 < chance;
    }

    public static boolean chance(double percent) {
        return ThreadLocalRandom.current().nextDouble() * 100.0 < percent;
    }

    public void setImmune(Player p, long millis) {
        immuneUntil.put(p.getUniqueId(), System.currentTimeMillis() + millis);
    }

    public boolean isImmune(Player p) {
        Long u = immuneUntil.get(p.getUniqueId());
        return u != null && u > System.currentTimeMillis();
    }

    public void blockPerks(Player p, long millis) {
        blockedUntil.put(p.getUniqueId(), System.currentTimeMillis() + millis);
    }

    public boolean isBlocked(Player p) {
        Long u = blockedUntil.get(p.getUniqueId());
        return u != null && u > System.currentTimeMillis();
    }

    /** true jeśli wolno użyć (i od razu ustawia cooldown). */
    public boolean tryUse(UUID id, String key, long cooldownMillis) {
        String k = id + ":" + key;
        long now = System.currentTimeMillis();
        Long until = cooldowns.get(k);
        if (until != null && until > now) return false;
        cooldowns.put(k, now + cooldownMillis);
        return true;
    }

    public long remaining(UUID id, String key) {
        Long until = cooldowns.get(id + ":" + key);
        if (until == null) return 0;
        return Math.max(0, until - System.currentTimeMillis());
    }

    public void forget(UUID id) {
        immuneUntil.remove(id);
        blockedUntil.remove(id);
        cooldowns.keySet().removeIf(k -> k.startsWith(id.toString()));
    }
}
