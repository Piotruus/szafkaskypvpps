package pl.szafka;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Cała mechanika kostiumów i perków (walka, 3x SHIFT, dropy, głód, elytra). */
public final class CostumeListener implements Listener {

    private final SzafkaPlugin plugin;
    private final Map<UUID, List<Long>> presses = new HashMap<>();

    public CostumeListener(SzafkaPlugin plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    // ================================================================== 3x SHIFT

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent e) {
        if (!e.isSneaking()) return;
        Player p = e.getPlayer();
        CostumeType c = plugin.costumes().active(p);
        if (c == null || !c.hasShift()) return;

        long now = System.currentTimeMillis();
        long window = cfg().getLong("ustawienia.shift-okno-ms", 1500);
        List<Long> list = presses.computeIfAbsent(p.getUniqueId(), k -> new ArrayList<>());
        list.add(now);
        list.removeIf(t -> now - t > window);
        if (list.size() < 3) return;
        list.clear();

        long cd = cfg().getLong("ustawienia.shift-cooldown-sekundy", 20) * 1000L;
        if (!plugin.perks().tryUse(p.getUniqueId(), "shift", cd)) {
            long sec = (plugin.perks().remaining(p.getUniqueId(), "shift") + 999) / 1000;
            plugin.actionBar(p, plugin.msg("shift-cooldown", "{sek}", String.valueOf(sec)));
            return;
        }
        trigger(p, c);
    }

    private void trigger(Player p, CostumeType c) {
        String path = "kostiumy." + c.id + ".";
        Location loc = p.getLocation().add(0, 1, 0);
        switch (c) {
            case PROFESORKA -> {
                double sec = cfg().getDouble(path + "shift-sekundy", 2);
                plugin.perks().setImmune(p, (long) (sec * 1000));
                p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc, 30, 0.4, 0.6, 0.4, 0.2);
            }
            case WILKOLACZKA -> {
                int sec = (int) (cfg().getDouble(path + "shift-sekundy", 10) * 20);
                int lvl = Math.max(1, cfg().getInt(path + "shift-poziom", 4));
                PotionEffectType speed = Fx.type("speed");
                if (speed != null) p.addPotionEffect(new PotionEffect(speed, sec, lvl - 1, false, true, true));
                p.getWorld().spawnParticle(Particle.CLOUD, loc, 25, 0.4, 0.5, 0.4, 0.05);
            }
            case PLAZOWICZA -> {
                double sec = cfg().getDouble(path + "shift-sekundy", 6);
                double pct = cfg().getDouble(path + "pomniejszenie-procent", 20);
                if (Attrs.scale() != null) {
                    Attrs.set(p, Attrs.scale(), plugin.costumes().shrinkKey(), -pct / 100.0,
                            AttributeModifier.Operation.ADD_SCALAR);
                }
                UUID id = p.getUniqueId();
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    Player pl = plugin.getServer().getPlayer(id);
                    if (pl != null) Attrs.remove(pl, Attrs.scale(), plugin.costumes().shrinkKey());
                }, (long) (sec * 20));
                p.getWorld().spawnParticle(Particle.NOTE, loc, 20, 0.4, 0.6, 0.4, 1);
            }
            case KOSTKA -> {
                double sec = cfg().getDouble(path + "shift-sekundy", 6);
                int ticks = (int) (sec * 20);
                plugin.perks().setImmune(p, (long) (sec * 1000));
                new BukkitRunnable() {
                    int t = 0;

                    @Override
                    public void run() {
                        if (!p.isOnline() || p.isDead() || t++ >= ticks) {
                            cancel();
                            return;
                        }
                        Location l = p.getLocation();
                        l.setYaw(l.getYaw() + 24f);
                        p.teleport(l);
                        double a = t * 0.5;
                        Location ring = l.clone().add(Math.cos(a) * 1.0, 1.0 + Math.sin(t * 0.2) * 0.6, Math.sin(a) * 1.0);
                        p.getWorld().spawnParticle(Particle.FLAME, ring, 2, 0, 0, 0, 0);
                        p.getWorld().spawnParticle(Particle.END_ROD, ring, 1, 0, 0, 0, 0);
                    }
                }.runTaskTimer(plugin, 0L, 1L);
            }
            default -> {
            }
        }
    }

    // ================================================================== obrażenia

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (plugin.perks().isImmune(p)) {
            e.setCancelled(true);
            return;
        }
        // perk: drugie życie
        if (e.getFinalDamage() >= p.getHealth() && plugin.perks().roll(p, Perk.DRUGIE_ZYCIE)) {
            long cd = cfg().getLong("perki.drugie-zycie-cooldown-sekundy", 60) * 1000L;
            if (plugin.perks().tryUse(p.getUniqueId(), "drugie_zycie", cd)) {
                e.setCancelled(true);
                double hp = cfg().getDouble("perki.drugie-zycie-hp", 6.0);
                Double max = p.getAttribute(Attrs.maxHealth()) == null ? Double.valueOf(20)
                        : p.getAttribute(Attrs.maxHealth()).getValue();
                p.setHealth(Math.max(1.0, Math.min(max, hp)));
                p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, p.getLocation().add(0, 1, 0), 40, 0.4, 0.7, 0.4, 0.3);
                p.sendMessage(plugin.msg("drugie-zycie"));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        Player attacker = resolve(e.getDamager());

        if (e.getEntity() instanceof Player victim) {
            if (plugin.perks().isImmune(victim)) {
                e.setCancelled(true);
                return;
            }
            CostumeType vc = plugin.costumes().active(victim);
            if (vc == CostumeType.PROFESORKA) {
                double below = cfg().getDouble("kostiumy.profesorka.blokada-ponizej-hp", 4.0);
                double chance = cfg().getDouble("kostiumy.profesorka.blokada-szansa", 15);
                if (victim.getHealth() < below && PerkService.chance(chance)) {
                    e.setCancelled(true);
                    plugin.actionBar(victim, plugin.msg("blokada-hita"));
                    victim.getWorld().spawnParticle(Particle.CRIT, victim.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.2);
                    return;
                }
            } else if (vc == CostumeType.KOSTKA && attacker != victim) {
                double chance = cfg().getDouble("kostiumy.kostka.prezent-szansa", 10);
                long cd = cfg().getLong("kostiumy.kostka.prezent-cooldown-sekundy", 30) * 1000L;
                if (PerkService.chance(chance) && plugin.perks().tryUse(victim.getUniqueId(), "prezent", cd)) {
                    giveGift(victim);
                }
            }
        }

        if (attacker == null || attacker.equals(e.getEntity())) return;
        CostumeType ac = plugin.costumes().active(attacker);

        if (ac == CostumeType.WILKOLACZKA && e.getEntity() instanceof LivingEntity target) {
            double chance = cfg().getDouble("kostiumy.wilkolaczka.wscieklizna-szansa", 10);
            if (!plugin.perks().isBlocked(attacker) && PerkService.chance(chance)) {
                int ticks = (int) (cfg().getDouble("kostiumy.wilkolaczka.wscieklizna-sekundy", 8) * 20);
                addEffect(target, "poison", ticks, 0);
                addEffect(target, "nausea", ticks, 0);
                addEffect(target, "hunger", ticks, 1);
                target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 12, 0.3, 0.5, 0.3, 0.1);
            }
        }

        if (ac == CostumeType.PLAZOWICZA && e.getEntity() instanceof Player victim2) {
            double chance = cfg().getDouble("kostiumy.plazowicza.blokada-perka-szansa", 10);
            if (!plugin.perks().isBlocked(attacker) && PerkService.chance(chance)) {
                double sec = cfg().getDouble("kostiumy.plazowicza.blokada-perka-sekundy", 5);
                plugin.perks().blockPerks(victim2, (long) (sec * 1000));
                victim2.sendMessage(plugin.msg("perk-zablokowany", "{sek}", Text.num(sec)));
                plugin.actionBar(attacker, plugin.msg("perk-zablokowales"));
            }
        }

        // perk: zwiększone obrażenia
        if (plugin.perks().roll(attacker, Perk.ZWIEKSZONE_OBRAZENIA)) {
            double mult = cfg().getDouble("perki.zwiekszone-obrazenia-mnoznik", 1.5);
            e.setDamage(e.getDamage() * mult);
            e.getEntity().getWorld().spawnParticle(Particle.CRIT, e.getEntity().getLocation().add(0, 1, 0), 10, 0.3, 0.5, 0.3, 0.2);
        }
    }

    private Player resolve(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile pr && pr.getShooter() instanceof Player p) return p;
        return null;
    }

    private void addEffect(LivingEntity target, String name, int ticks, int amp) {
        PotionEffectType t = Fx.type(name);
        if (t != null) target.addPotionEffect(new PotionEffect(t, ticks, amp));
    }

    private void giveGift(Player p) {
        List<String> gifts = cfg().getStringList("kostiumy.kostka.prezenty");
        if (gifts.isEmpty()) return;
        String raw = gifts.get(ThreadLocalRandom.current().nextInt(gifts.size()));
        String[] parts = raw.split(":");
        Material m = Material.matchMaterial(parts[0]);
        if (m == null) return;
        int amount = 1;
        if (parts.length > 1) {
            try {
                amount = Math.max(1, Integer.parseInt(parts[1]));
            } catch (NumberFormatException ignored) {
            }
        }
        AuraService.giveItem(p, new ItemStack(m, amount));
        p.sendMessage(plugin.msg("prezent"));
        p.getWorld().spawnParticle(Particle.HEART, p.getLocation().add(0, 2, 0), 8, 0.4, 0.3, 0.4, 0);
    }

    // ================================================================== dropy

    @EventHandler(ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent e) {
        Player p = e.getPlayer();
        CostumeType c = plugin.costumes().active(p);
        Material type = e.getBlockState().getType();
        Location where = e.getBlockState().getLocation().add(0.5, 0.5, 0.5);

        // OG: +X% dropu z generatorów
        if (c == CostumeType.OG && cfg().getStringList("kostiumy.og.generatory").contains(type.name())) {
            double pct = cfg().getDouble("kostiumy.og.drop-procent", 25);
            for (org.bukkit.entity.Item item : new ArrayList<>(e.getItems())) {
                ItemStack st = item.getItemStack();
                double extra = st.getAmount() * pct / 100.0;
                int whole = (int) Math.floor(extra);
                if (ThreadLocalRandom.current().nextDouble() < extra - whole) whole++;
                if (whole > 0) {
                    ItemStack copy = st.clone();
                    copy.setAmount(whole);
                    p.getWorld().dropItemNaturally(where, copy);
                }
            }
        }

        // perk szczęściarza: dodatkowy drop z rud
        String n = type.name();
        if ((n.endsWith("_ORE") || n.equals("ANCIENT_DEBRIS")) && plugin.perks().roll(p, Perk.SZCZESCIARZ)) {
            for (org.bukkit.entity.Item item : new ArrayList<>(e.getItems())) {
                p.getWorld().dropItemNaturally(where, item.getItemStack().clone());
            }
            p.getWorld().spawnParticle(Particle.CRIT, where, 8, 0.3, 0.3, 0.3, 0.1);
        }
    }

    // ================================================================== głód / elytra

    @EventHandler(ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (plugin.costumes().active(p) != CostumeType.PLAZOWICZA) return;
        if (e.getFoodLevel() < p.getFoodLevel()) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent e) {
        if (e.getItem().getType() != Material.ELYTRA) return;
        if (plugin.costumes().active(e.getPlayer()) != CostumeType.KOSTKA) return;
        if (PerkService.chance(cfg().getDouble("kostiumy.kostka.elytra-oszczednosc", 50))) e.setCancelled(true);
    }
}
