package pl.szafka;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AuraService {

    private final SzafkaPlugin plugin;
    private final Map<String, AuraDef> defs = new LinkedHashMap<>();

    public AuraService(SzafkaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        defs.clear();
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("aury");
        if (s == null) return;
        for (String key : s.getKeys(false)) {
            ConfigurationSection a = s.getConfigurationSection(key);
            if (a == null) continue;
            Material mat = Material.matchMaterial(a.getString("material", "AMETHYST_SHARD"));
            if (mat == null) mat = Material.AMETHYST_SHARD;
            defs.put(key.toLowerCase(), new AuraDef(
                    key.toLowerCase(),
                    a.getString("nazwa", key),
                    a.getString("kolor", "&f"),
                    mat,
                    "aura_" + key.toLowerCase(),
                    Math.max(1, a.getInt("ilosc-efektow", 2)),
                    parse(a.getStringList("domyslne")),
                    parse(a.getStringList("pula"))));
        }
    }

    private static List<EffectSpec> parse(List<String> raw) {
        List<EffectSpec> out = new ArrayList<>();
        for (String r : raw) {
            EffectSpec e = EffectSpec.parse(r);
            if (e != null) out.add(e);
        }
        return out;
    }

    public AuraDef get(String id) {
        return id == null ? null : defs.get(id.toLowerCase());
    }

    public Collection<AuraDef> all() {
        return defs.values();
    }

    /** Losuje nowy zestaw efektów (unikalne typy) z puli aury. */
    public List<EffectSpec> roll(AuraDef d) {
        List<EffectSpec> pool = new ArrayList<>(d.pool());
        Collections.shuffle(pool);
        List<EffectSpec> out = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (EffectSpec e : pool) {
            if (out.size() >= d.count()) break;
            if (used.add(e.type())) out.add(e);
        }
        return out;
    }

    public AuraData create(AuraDef d, String owner, int days) {
        long exp = System.currentTimeMillis() + days * 86_400_000L;
        return new AuraData(d.id(), exp, owner, 0, new ArrayList<>(d.defaults()));
    }

    // ------------------------------------------------------------------ akcje

    public boolean activate(Player p, ItemStack hand, AuraData data) {
        Profile pr = plugin.profiles().get(p);
        if (pr.aura != null) {
            p.sendMessage(plugin.msg("aura-ma-aktywna"));
            return false;
        }
        AuraDef def = get(data.id());
        if (def == null) return false;
        if (data.expires() <= System.currentTimeMillis()) {
            hand.setAmount(0);
            p.sendMessage(plugin.msg("aura-wygasla"));
            return false;
        }
        pr.aura = data;
        hand.setAmount(hand.getAmount() - 1);
        applyEffects(p, data);
        p.sendMessage(plugin.msg("aura-aktywowana", "{aura}", Text.c(def.color()) + def.name()));
        plugin.showTitle(p, "aura-aktywowana", Text.c(plugin.items().auraName(def)));
        return true;
    }

    public boolean deactivate(Player p, boolean giveBack) {
        Profile pr = plugin.profiles().get(p);
        AuraData d = pr.aura;
        if (d == null) return false;
        pr.aura = null;
        removeEffects(p, d);
        AuraDef def = get(d.id());
        if (giveBack && def != null) {
            giveItem(p, plugin.items().aura(def, d, false));
        }
        return true;
    }

    public boolean reroll(Player p) {
        Profile pr = plugin.profiles().get(p);
        AuraData d = pr.aura;
        if (d == null) {
            p.sendMessage(plugin.msg("aura-brak"));
            return false;
        }
        AuraDef def = get(d.id());
        if (def == null) return false;
        int cost = plugin.getConfig().getInt("aury-ustawienia.koszt-przelosowania-lvl", 5);
        boolean free = p.getGameMode() == GameMode.CREATIVE;
        if (!free && p.getLevel() < cost) {
            p.sendMessage(plugin.msg("brak-lvl", "{lvl}", String.valueOf(cost)));
            return false;
        }
        if (!free) p.setLevel(p.getLevel() - cost);
        removeEffects(p, d);
        pr.aura = new AuraData(d.id(), d.expires(), d.owner(), d.rerolls() + 1, roll(def));
        applyEffects(p, pr.aura);
        p.sendMessage(plugin.msg("aura-przelosowana"));
        return true;
    }

    public void applyEffects(Player p, AuraData d) {
        for (EffectSpec fx : d.effects()) {
            PotionEffectType t = Fx.type(fx.type());
            if (t == null) continue;
            p.addPotionEffect(new PotionEffect(t, 260, fx.level() - 1, true, false, true));
        }
    }

    public void removeEffects(Player p, AuraData d) {
        for (EffectSpec fx : d.effects()) {
            PotionEffectType t = Fx.type(fx.type());
            if (t != null) p.removePotionEffect(t);
        }
    }

    /** Wywoływane co sekundę: odświeża efekty i sprawdza wygaśnięcie. */
    public void tick(Player p) {
        Profile pr = plugin.profiles().get(p);
        AuraData d = pr.aura;
        if (d == null) return;
        if (System.currentTimeMillis() > d.expires()) {
            deactivate(p, false);
            p.sendMessage(plugin.msg("aura-wygasla"));
            return;
        }
        applyEffects(p, d);
    }

    public static void giveItem(Player p, ItemStack it) {
        for (ItemStack rest : p.getInventory().addItem(it).values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), rest);
        }
    }
}
