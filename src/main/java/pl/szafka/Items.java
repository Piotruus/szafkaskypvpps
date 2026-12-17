package pl.szafka;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

/** Tworzenie i odczyt przedmiotów (aury, zwoje, ikony GUI). */
public final class Items {

    private final SzafkaPlugin plugin;
    private final NamespacedKey kAuraId, kAuraExp, kAuraOwner, kAuraRerolls, kAuraFx, kScrollCostume, kScrollDays,
            kCostumeItem, kCostumeDays;

    public record ScrollData(String costume, int days) {
    }

    public record CostumeItemData(String id, int days) {
    }

    public Items(SzafkaPlugin plugin) {
        this.plugin = plugin;
        kAuraId = new NamespacedKey(plugin, "aura_id");
        kAuraExp = new NamespacedKey(plugin, "aura_exp");
        kAuraOwner = new NamespacedKey(plugin, "aura_owner");
        kAuraRerolls = new NamespacedKey(plugin, "aura_rerolls");
        kAuraFx = new NamespacedKey(plugin, "aura_fx");
        kScrollCostume = new NamespacedKey(plugin, "scroll_costume");
        kScrollDays = new NamespacedKey(plugin, "scroll_days");
        kCostumeItem = new NamespacedKey(plugin, "costume_item");
        kCostumeDays = new NamespacedKey(plugin, "costume_days");
    }

    // ------------------------------------------------------------------ podstawy

    /** Wersja bez modelu (ikony vanilla). */
    public ItemStack simple(Material mat, String name, int ignored, List<String> lore, boolean glow) {
        return simple(mat, name, (String) null, lore, glow);
    }

    /** model = nazwa modelu z paczki zasobów (szafka:<model>) lub null. */
    public ItemStack simple(Material mat, String name, String model, List<String> lore, boolean glow) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        m.setDisplayName(Text.c("&r" + name));
        if (lore != null && !lore.isEmpty()) {
            List<String> l = new ArrayList<>();
            for (String s : lore) l.add(Text.c("&r" + s));
            m.setLore(l);
        }
        if (model != null) {
            try {
                NamespacedKey key = NamespacedKey.fromString("szafka:" + model);
                if (key != null) m.setItemModel(key);
            } catch (Throwable ignored) {
                // starszy serwer - zostaje wygląd materiału
            }
        }
        if (glow) {
            m.addEnchant(Enchantment.UNBREAKING, 1, true);
            m.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        it.setItemMeta(m);
        return it;
    }

    public ItemStack pane(Material mat) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        if (m != null) {
            m.setDisplayName(" ");
            it.setItemMeta(m);
        }
        return it;
    }

    // ------------------------------------------------------------------ aury

    public List<String> auraLore(AuraData d, String lastLine) {
        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add(Text.sc("&e&lEfekty po założeniu:"));
        for (EffectSpec fx : d.effects()) {
            PotionEffectType t = Fx.type(fx.type());
            if (t == null) continue;
            lore.add("&8↪ &fStały efekt " + Fx.hex(t) + Fx.plName(t) + " &f" + fx.level());
        }
        lore.add("");
        lore.add("&8✕ " + Text.sc("&7Pierwszy właściciel: ") + "&6" + d.owner());
        lore.add("&8✕ " + Text.sc("&7Przelosowano: ") + "&e" + d.rerolls() + " " + Text.sc("&7razy"));
        lore.add("&8✕ " + Text.sc("&7Aura wygasa: ") + "&c" + Text.date(d.expires()));
        lore.add("");
        lore.add(Text.sc("&4&lUwaga! &cAura znika po śmierci"));
        lore.add("");
        lore.add(Text.sc(lastLine));
        return lore;
    }

    public String auraName(AuraDef def) {
        return Text.sc("&fAura ") + Text.c(def.color()) + Text.sc(def.name().toUpperCase());
    }

    /** Przedmiot aury. gui=true -> do slotu w garderobie (bez możliwości użycia). */
    public ItemStack aura(AuraDef def, AuraData d, boolean gui) {
        String last = gui ? "&eKliknij, aby zdjąć aurę!" : "&aKliknij &fPPM &aaby aktywować!";
        ItemStack it = simple(def.material(), auraName(def), def.model(), auraLore(d, last), false);
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        m.setMaxStackSize(1);
        PersistentDataContainer pdc = m.getPersistentDataContainer();
        pdc.set(kAuraId, PersistentDataType.STRING, d.id());
        pdc.set(kAuraExp, PersistentDataType.LONG, d.expires());
        pdc.set(kAuraOwner, PersistentDataType.STRING, d.owner());
        pdc.set(kAuraRerolls, PersistentDataType.INTEGER, d.rerolls());
        StringBuilder sb = new StringBuilder();
        for (EffectSpec e : d.effects()) {
            if (sb.length() > 0) sb.append(',');
            sb.append(e);
        }
        pdc.set(kAuraFx, PersistentDataType.STRING, sb.toString());
        it.setItemMeta(m);
        return it;
    }

    public AuraData readAura(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        PersistentDataContainer pdc = it.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(kAuraId, PersistentDataType.STRING);
        if (id == null) return null;
        Long exp = pdc.get(kAuraExp, PersistentDataType.LONG);
        String owner = pdc.get(kAuraOwner, PersistentDataType.STRING);
        Integer rr = pdc.get(kAuraRerolls, PersistentDataType.INTEGER);
        String fx = pdc.get(kAuraFx, PersistentDataType.STRING);
        List<EffectSpec> list = new ArrayList<>();
        if (fx != null && !fx.isEmpty()) {
            for (String s : fx.split(",")) {
                EffectSpec e = EffectSpec.parse(s);
                if (e != null) list.add(e);
            }
        }
        return new AuraData(id, exp == null ? 0 : exp, owner == null ? "?" : owner, rr == null ? 0 : rr, list);
    }

    // ------------------------------------------------------------------ zwoje

    public ItemStack scroll(String costumeId, int days, int amount) {
        FileConfiguration c = plugin.getConfig();
        Material mat = Material.matchMaterial(c.getString("zwoj.material", "PAPER"));
        if (mat == null) mat = Material.PAPER;
        CostumeType t = CostumeType.byId(costumeId);
        String target = t == null ? "&7dowolny kostium" : t.color + t.label;
        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add(Text.sc("&7Kostium: ") + Text.c(target));
        lore.add(Text.sc("&7Czas: ") + "&a+" + days + " " + Text.sc("&7dni"));
        lore.add("");
        lore.add(Text.sc("&eKliknij &fPPM&e, aby odblokować"));
        lore.add(Text.sc("&elub przedłużyć kostium!"));
        lore.add(Text.sc("&8Możesz też użyć w garderobie (zegar)."));
        ItemStack it = simple(mat, Text.sc("&6&lZwój kostiumu"), "zwoj", lore, true);
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        m.getPersistentDataContainer().set(kScrollCostume, PersistentDataType.STRING, costumeId.toLowerCase());
        m.getPersistentDataContainer().set(kScrollDays, PersistentDataType.INTEGER, days);
        it.setItemMeta(m);
        it.setAmount(Math.max(1, amount));
        return it;
    }

    public ScrollData readScroll(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        PersistentDataContainer pdc = it.getItemMeta().getPersistentDataContainer();
        String c = pdc.get(kScrollCostume, PersistentDataType.STRING);
        Integer d = pdc.get(kScrollDays, PersistentDataType.INTEGER);
        if (c == null || d == null) return null;
        return new ScrollData(c, d);
    }

    // ------------------------------------------------------------------ kostiumy

    public ItemStack costumeIcon(CostumeType t, List<String> extraLore, boolean glow) {
        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add("&7≡ " + Text.sc("&7Właściwości:"));
        for (String line : t.properties(plugin)) lore.add("&8↪ " + line);
        lore.add("");
        lore.addAll(extraLore);
        ItemStack it = simple(Material.LEATHER_CHESTPLATE, t.displayName(), t.model(), lore, glow);
        ItemMeta m = it.getItemMeta();
        if (m instanceof LeatherArmorMeta lm) {
            lm.setColor(Color.fromRGB(t.rgb));
            lm.addItemFlags(ItemFlag.HIDE_DYE);
            Attribute armor = Attrs.armor();
            if (armor != null) {
                lm.addAttributeModifier(armor, new AttributeModifier(
                        new NamespacedKey(plugin, "ikona_" + t.id), 3.0,
                        AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.CHEST));
                lm.removeItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            }
            it.setItemMeta(lm);
        }
        return it;
    }

    /** Kostium jako przedmiot w ekwipunku: PPM = odblokowanie/przedłużenie i założenie. */
    public ItemStack costumeItem(CostumeType t, int days, int amount) {
        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add("&7≡ " + Text.sc("&7Właściwości:"));
        for (String line : t.properties(plugin)) lore.add("&8↪ " + line);
        lore.add("");
        lore.add("&8✕ " + Text.sc("&7Czas kostiumu: ") + "&e" + days + " " + Text.sc("&7dni"));
        lore.add("");
        lore.add(Text.sc("&aKliknij &fPPM&a, aby założyć kostium!"));
        ItemStack it = simple(Material.LEATHER_CHESTPLATE,
                t.displayName() + Text.sc(" &7na czas &e" + days + "d"), t.model(), lore, true);
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        if (m instanceof LeatherArmorMeta lm) lm.setColor(Color.fromRGB(t.rgb));
        m.setMaxStackSize(16);
        m.getPersistentDataContainer().set(kCostumeItem, PersistentDataType.STRING, t.id);
        m.getPersistentDataContainer().set(kCostumeDays, PersistentDataType.INTEGER, days);
        it.setItemMeta(m);
        it.setAmount(Math.max(1, amount));
        return it;
    }

    public CostumeItemData readCostumeItem(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        PersistentDataContainer pdc = it.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(kCostumeItem, PersistentDataType.STRING);
        Integer d = pdc.get(kCostumeDays, PersistentDataType.INTEGER);
        if (id == null || d == null) return null;
        return new CostumeItemData(id, d);
    }
}
