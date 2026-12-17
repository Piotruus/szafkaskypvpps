package pl.szafka;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class GuiListener implements Listener {

    private final SzafkaPlugin plugin;

    public GuiListener(SzafkaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Guis.Holder) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof Guis.Holder holder)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || !e.getClickedInventory().equals(top)) return;
        int slot = e.getRawSlot();

        switch (holder.kind) {
            case MAIN -> main(p, top, slot);
            case COSTUMES -> costumes(p, top, slot);
            case CONFIRM -> confirm(p, slot);
        }
    }

    private void main(Player p, Inventory top, int slot) {
        Guis g = plugin.guis();
        switch (slot) {
            case Guis.S_AURA -> {
                if (plugin.auras().deactivate(p, true)) p.sendMessage(plugin.msg("aura-zdjeta"));
                g.refreshMain(top, p);
            }
            case Guis.S_COSTUME -> {
                if (plugin.costumes().active(p) != null) {
                    plugin.costumes().unequip(p);
                    p.sendMessage(plugin.msg("kostium-zdjety"));
                }
                g.refreshMain(top, p);
            }
            case Guis.S_REROLL -> g.openConfirmReroll(p);
            case Guis.S_LIST -> g.openCostumes(p);
            case Guis.S_EXTEND -> {
                extend(p);
                g.refreshMain(top, p);
            }
            default -> {
            }
        }
    }

    private void costumes(Player p, Inventory top, int slot) {
        Guis g = plugin.guis();
        if (slot == Guis.S_BACK) {
            g.openMain(p);
            return;
        }
        int idx = slot - Guis.S_FIRST_COSTUME;
        CostumeType[] all = CostumeType.values();
        if (idx < 0 || idx >= all.length) return;
        CostumeType t = all[idx];
        Profile pr = plugin.profiles().get(p);
        if (!plugin.costumes().owns(pr, t)) {
            p.sendMessage(plugin.msg("kostium-brak"));
            return;
        }
        if (t.id.equals(pr.costume)) {
            plugin.costumes().unequip(p);
            p.sendMessage(plugin.msg("kostium-zdjety"));
        } else {
            plugin.costumes().equip(p, t);
            p.sendMessage(plugin.msg("kostium-zalozony", "{kostium}", t.displayName()));
        }
        g.refreshCostumes(top, p);
    }

    private void confirm(Player p, int slot) {
        if (slot == Guis.S_YES) {
            plugin.auras().reroll(p);
            plugin.guis().openMain(p);
        } else if (slot == Guis.S_NO) {
            plugin.guis().openMain(p);
        }
    }

    /** Zużywa zwój z ekwipunku i przedłuża aktywny kostium. */
    private void extend(Player p) {
        CostumeType t = plugin.costumes().active(p);
        if (t == null) {
            p.sendMessage(plugin.msg("kostium-brak-aktywnego"));
            return;
        }
        ItemStack[] contents = p.getInventory().getStorageContents();
        for (ItemStack it : contents) {
            Items.ScrollData sd = plugin.items().readScroll(it);
            if (sd == null) continue;
            if (!sd.costume().equals("*") && !sd.costume().equalsIgnoreCase(t.id)) continue;
            it.setAmount(it.getAmount() - 1);
            long exp = plugin.costumes().grant(p, t, sd.days());
            p.sendMessage(plugin.msg("kostium-przedluzony", "{kostium}", t.displayName(), "{data}", Text.date(exp)));
            return;
        }
        p.sendMessage(plugin.msg("zwoj-brak"));
    }
}
