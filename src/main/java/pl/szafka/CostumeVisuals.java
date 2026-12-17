package pl.szafka;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.components.EquippableComponent;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Widoczny kostium: gracze (i opcjonalnie sam właściciel) widzą na postaci 4 części
 * (głowa, klata, spodnie, buty) z paczki zasobów. Prawdziwy pancerz zostaje nietknięty,
 * bo to tylko pakiety wyposażenia (tak samo robi oryginalna szafka).
 */
public final class CostumeVisuals {

    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final SzafkaPlugin plugin;
    private final Set<UUID> shown = new HashSet<>();
    private final Map<String, ItemStack> cache = new HashMap<>();

    public CostumeVisuals(SzafkaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        long interval = Math.max(2L, cfg().getLong("kostiumy-widocznosc.odswiezanie-ticki", 5));
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 20L, interval);
    }

    public void shutdown() {
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (shown.contains(p.getUniqueId())) restore(p);
        }
        shown.clear();
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    private void tick() {
        for (Player wearer : plugin.getServer().getOnlinePlayers()) {
            CostumeType c = plugin.costumes().active(wearer);
            if (c == null) {
                if (shown.remove(wearer.getUniqueId())) restore(wearer);
                continue;
            }
            shown.add(wearer.getUniqueId());
            broadcast(wearer, c);
        }
    }

    /** Natychmiastowe odświeżenie (np. po założeniu). */
    public void refresh(Player wearer) {
        CostumeType c = plugin.costumes().active(wearer);
        if (c == null) return;
        shown.add(wearer.getUniqueId());
        broadcast(wearer, c);
    }

    /** Pokazuje wszystkim z powrotem prawdziwy pancerz. */
    public void restore(Player wearer) {
        shown.remove(wearer.getUniqueId());
        EntityEquipment eq = wearer.getEquipment();
        if (eq == null) return;
        for (Player viewer : viewers(wearer)) {
            for (EquipmentSlot slot : SLOTS) {
                ItemStack real = eq.getItem(slot);
                viewer.sendEquipmentChange(wearer, slot, real == null ? new ItemStack(Material.AIR) : real);
            }
        }
    }

    public void forget(Player p) {
        shown.remove(p.getUniqueId());
    }

    // ------------------------------------------------------------------

    private void broadcast(Player wearer, CostumeType c) {
        Map<EquipmentSlot, ItemStack> map = visual(wearer, c);
        if (map.isEmpty()) return;
        for (Player viewer : viewers(wearer)) {
            for (Map.Entry<EquipmentSlot, ItemStack> e : map.entrySet()) {
                viewer.sendEquipmentChange(wearer, e.getKey(), e.getValue());
            }
        }
    }

    private Set<Player> viewers(Player wearer) {
        Set<Player> out = new HashSet<>();
        double range = cfg().getDouble("kostiumy-widocznosc.zasieg", 64);
        double r2 = range * range;
        boolean self = cfg().getBoolean("kostiumy-widocznosc.widoczny-dla-siebie", true);
        for (Player v : wearer.getWorld().getPlayers()) {
            if (v.equals(wearer)) {
                if (self) out.add(v);
                continue;
            }
            if (!v.canSee(wearer)) continue;
            if (v.getLocation().distanceSquared(wearer.getLocation()) > r2) continue;
            out.add(v);
        }
        return out;
    }

    private Map<EquipmentSlot, ItemStack> visual(Player wearer, CostumeType c) {
        Map<EquipmentSlot, ItemStack> map = new EnumMap<>(EquipmentSlot.class);
        EntityEquipment eq = wearer.getEquipment();
        boolean hideReal = cfg().getBoolean("kostiumy-widocznosc.ukryj-prawdziwy-pancerz", true);
        for (EquipmentSlot slot : SLOTS) {
            ItemStack real = eq == null ? null : eq.getItem(slot);
            if (slot == EquipmentSlot.CHEST && real != null && real.getType() == Material.ELYTRA) continue;
            if (!hideReal && real != null && !real.getType().isAir()) continue;
            map.put(slot, piece(c, slot));
        }
        return map;
    }

    private ItemStack piece(CostumeType t, EquipmentSlot slot) {
        return cache.computeIfAbsent(t.id + ":" + slot.name(), k -> build(t, slot)).clone();
    }

    private ItemStack build(CostumeType t, EquipmentSlot slot) {
        Material base;
        switch (slot) {
            case HEAD -> base = Material.LEATHER_HELMET;
            case CHEST -> base = Material.LEATHER_CHESTPLATE;
            case LEGS -> base = Material.LEATHER_LEGGINGS;
            default -> base = Material.LEATHER_BOOTS;
        }
        ItemStack it = new ItemStack(base);
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        try {
            EquippableComponent eq = m.getEquippable();
            eq.setSlot(slot);
            eq.setModel(NamespacedKey.fromString("szafka:" + t.id));
            m.setEquippable(eq);
        } catch (Throwable ignored) {
            // starszy serwer bez "equippable": zostaje zafarbowana skórzana zbroja
        }
        if (m instanceof LeatherArmorMeta lm) lm.setColor(Color.fromRGB(t.rgb));
        it.setItemMeta(m);
        return it;
    }
}
