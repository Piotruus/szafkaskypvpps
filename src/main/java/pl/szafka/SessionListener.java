package pl.szafka;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class SessionListener implements Listener {

    private final SzafkaPlugin plugin;

    public SessionListener(SzafkaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        plugin.profiles().get(p);
        plugin.costumes().apply(p);
        plugin.auras().tick(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        plugin.costumes().clear(p);
        plugin.perks().forget(p.getUniqueId());
        plugin.visuals().forget(p);
        plugin.profiles().save();
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) {
                plugin.costumes().apply(p);
                plugin.auras().tick(p);
            }
        }, 2L);
    }

    /** Aura znika po śmierci. */
    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player p = e.getEntity();
        if (plugin.auras().deactivate(p, false)) {
            p.sendMessage(plugin.msg("aura-smierc"));
        }
    }

    /** PPM aurą aktywuje ją, PPM zwojem odblokowuje/przedłuża kostium. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) return;

        AuraData ad = plugin.items().readAura(hand);
        if (ad != null) {
            e.setCancelled(true);
            plugin.auras().activate(p, hand, ad);
            return;
        }

        Items.CostumeItemData ci = plugin.items().readCostumeItem(hand);
        if (ci != null) {
            e.setCancelled(true);
            CostumeType ct = CostumeType.byId(ci.id());
            if (ct == null) return;
            boolean owned = plugin.costumes().owns(plugin.profiles().get(p), ct);
            long until = plugin.costumes().grant(p, ct, ci.days());
            hand.setAmount(hand.getAmount() - 1);
            p.sendMessage(plugin.msg(owned ? "kostium-przedluzony" : "kostium-odblokowany",
                    "{kostium}", ct.displayName(), "{data}", Text.date(until)));
            plugin.costumes().equip(p, ct);
            return;
        }

        Items.ScrollData sd = plugin.items().readScroll(hand);
        if (sd == null) return;
        e.setCancelled(true);

        CostumeType t;
        if (sd.costume().equals("*")) {
            t = plugin.costumes().active(p);
            if (t == null) {
                p.sendMessage(plugin.msg("kostium-brak-aktywnego"));
                return;
            }
        } else {
            t = CostumeType.byId(sd.costume());
            if (t == null) return;
        }
        boolean had = plugin.costumes().owns(plugin.profiles().get(p), t);
        long exp = plugin.costumes().grant(p, t, sd.days());
        hand.setAmount(hand.getAmount() - 1);
        p.sendMessage(plugin.msg(had ? "kostium-przedluzony" : "kostium-odblokowany",
                "{kostium}", t.displayName(), "{data}", Text.date(exp)));
    }
}
