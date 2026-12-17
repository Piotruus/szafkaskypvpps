package pl.szafka;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;

import java.util.ArrayList;

/** Atrybuty odporne na zmiany nazw między wersjami (generic.armor -> armor itd.). */
public final class Attrs {

    public static Attribute armor() {
        return find("armor", "generic.armor");
    }

    public static Attribute maxHealth() {
        return find("max_health", "generic.max_health");
    }

    public static Attribute scale() {
        return find("scale", "generic.scale");
    }

    private static Attribute find(String... keys) {
        for (String k : keys) {
            Attribute a = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(k));
            if (a != null) return a;
        }
        return null;
    }

    public static void set(Player p, Attribute attr, NamespacedKey key, double amount,
                           AttributeModifier.Operation op) {
        if (attr == null) return;
        AttributeInstance in = p.getAttribute(attr);
        if (in == null) return;
        removeFrom(in, key);
        in.addTransientModifier(new AttributeModifier(key, amount, op, EquipmentSlotGroup.ANY));
    }

    public static void remove(Player p, Attribute attr, NamespacedKey key) {
        if (attr == null) return;
        AttributeInstance in = p.getAttribute(attr);
        if (in != null) removeFrom(in, key);
    }

    private static void removeFrom(AttributeInstance in, NamespacedKey key) {
        for (AttributeModifier m : new ArrayList<>(in.getModifiers())) {
            if (key.equals(m.getKey())) in.removeModifier(m);
        }
    }
}
