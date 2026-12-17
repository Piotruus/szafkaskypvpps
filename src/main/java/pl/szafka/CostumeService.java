package pl.szafka;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

public final class CostumeService {

    private final SzafkaPlugin plugin;
    private final NamespacedKey armorKey;
    private final NamespacedKey healthKey;
    private final NamespacedKey shrinkKey;

    public CostumeService(SzafkaPlugin plugin) {
        this.plugin = plugin;
        this.armorKey = new NamespacedKey(plugin, "kostium_armor");
        this.healthKey = new NamespacedKey(plugin, "perk_zycie");
        this.shrinkKey = new NamespacedKey(plugin, "kostium_pomniejszenie");
    }

    public NamespacedKey shrinkKey() {
        return shrinkKey;
    }

    public boolean owns(Profile pr, CostumeType t) {
        Long exp = pr.costumes.get(t.id);
        return exp != null && exp > System.currentTimeMillis();
    }

    /** Aktywny (i nieprzeterminowany) kostium gracza lub null. */
    public CostumeType active(Player p) {
        Profile pr = plugin.profiles().get(p);
        if (pr.costume == null) return null;
        CostumeType t = CostumeType.byId(pr.costume);
        if (t == null || !owns(pr, t)) return null;
        return t;
    }

    public long expiry(Profile pr, CostumeType t) {
        return pr.costumes.getOrDefault(t.id, 0L);
    }

    /** Nadaje kostium lub przedłuża go o podaną liczbę dni. Zwraca nową datę wygaśnięcia. */
    public long grant(Player p, CostumeType t, int days) {
        Profile pr = plugin.profiles().get(p);
        long now = System.currentTimeMillis();
        long base = Math.max(now, pr.costumes.getOrDefault(t.id, 0L));
        long exp = base + days * 86_400_000L;
        pr.costumes.put(t.id, exp);
        return exp;
    }

    public void take(Player p, CostumeType t) {
        Profile pr = plugin.profiles().get(p);
        pr.costumes.remove(t.id);
        if (t.id.equals(pr.costume)) {
            pr.costume = null;
            apply(p);
            plugin.visuals().restore(p);
        }
    }

    public boolean equip(Player p, CostumeType t) {
        Profile pr = plugin.profiles().get(p);
        if (!owns(pr, t)) return false;
        pr.costume = t.id;
        apply(p);
        plugin.visuals().refresh(p);
        plugin.showTitle(p, "kostium-zalozony", t.displayName());
        return true;
    }

    public void unequip(Player p) {
        Profile pr = plugin.profiles().get(p);
        CostumeType old = CostumeType.byId(pr.costume);
        pr.costume = null;
        apply(p);
        plugin.visuals().restore(p);
        if (old != null) plugin.showTitle(p, "kostium-zdjety", old.displayName());
    }

    /** Nakłada atrybuty kostiumu (pancerz +3, bonus perku życia). */
    public void apply(Player p) {
        Attribute armor = Attrs.armor();
        Attribute hp = Attrs.maxHealth();
        Attrs.remove(p, armor, armorKey);
        Attrs.remove(p, hp, healthKey);
        Attrs.remove(p, Attrs.scale(), shrinkKey);

        CostumeType c = active(p);
        if (c != null) {
            Attrs.set(p, armor, armorKey, 3.0, AttributeModifier.Operation.ADD_NUMBER);
        }
        double life = plugin.perks().getBonus(p, Perk.ZYCIE);
        if (life > 0) {
            Attrs.set(p, hp, healthKey, life / 100.0, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        }
    }

    public void clear(Player p) {
        Attrs.remove(p, Attrs.armor(), armorKey);
        Attrs.remove(p, Attrs.maxHealth(), healthKey);
        Attrs.remove(p, Attrs.scale(), shrinkKey);
    }

    /** Sprawdza wygaśnięcie kostiumu (wywoływane co sekundę). */
    public void tick(Player p) {
        Profile pr = plugin.profiles().get(p);
        if (pr.costume == null) return;
        CostumeType t = CostumeType.byId(pr.costume);
        if (t == null || !owns(pr, t)) {
            pr.costume = null;
            apply(p);
            plugin.visuals().restore(p);
            if (t != null) {
                pr.costumes.remove(t.id);
                p.sendMessage(plugin.msg("kostium-wygasl", "{kostium}", t.displayName()));
                plugin.showTitle(p, "kostium-wygasl", t.displayName());
            }
        }
    }
}
