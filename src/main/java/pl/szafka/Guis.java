package pl.szafka;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Wszystkie menu: Garderoba, Lista kostiumów, potwierdzenie przelosowania. */
public final class Guis {

    public enum Kind {MAIN, COSTUMES, CONFIRM}

    public static final class Holder implements InventoryHolder {
        public final Kind kind;
        private Inventory inv;

        Holder(Kind kind) {
            this.kind = kind;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    // sloty garderoby (5 rzędów)
    public static final int S_AURA = 12;
    public static final int S_COSTUME = 16;
    public static final int S_REROLL = 21;
    public static final int S_LIST = 25;
    public static final int S_EXTEND = 34;
    // lista kostiumów (6 rzędów)
    public static final int S_BACK = 49;
    public static final int S_FIRST_COSTUME = 10;
    // potwierdzenie (3 rzędy)
    public static final int S_YES = 11;
    public static final int S_INFO = 13;
    public static final int S_NO = 15;

    private static final String[] MAIN_PATTERN = {
            "YOLLGLLOY",
            "OGGGGGGGO",
            "LGGGGGGGL",
            "OGGGGGGGO",
            "YOLLLLLOY"};

    private static final String[] LIST_PATTERN = {
            "YOLLGLLOY",
            "OGGGGGGGO",
            "LGGGGGGGL",
            "LGGGGGGGL",
            "OGGGGGGGO",
            "YOLLLLLOY"};

    private static final String[] CONFIRM_PATTERN = {
            "YOLLGLLOY",
            "OGGGGGGGO",
            "YOLLLLLOY"};

    private final SzafkaPlugin plugin;

    public Guis(SzafkaPlugin plugin) {
        this.plugin = plugin;
    }

    private Material paneFor(char c) {
        return switch (c) {
            case 'Y' -> Material.YELLOW_STAINED_GLASS_PANE;
            case 'O' -> Material.ORANGE_STAINED_GLASS_PANE;
            case 'L' -> Material.LIGHT_GRAY_STAINED_GLASS_PANE;
            default -> Material.GRAY_STAINED_GLASS_PANE;
        };
    }

    private void fill(Inventory inv, String[] pattern) {
        for (int r = 0; r < pattern.length; r++) {
            for (int c = 0; c < 9; c++) {
                inv.setItem(r * 9 + c, plugin.items().pane(paneFor(pattern[r].charAt(c))));
            }
        }
    }

    // ------------------------------------------------------------------ garderoba

    public void openMain(Player p) {
        Holder h = new Holder(Kind.MAIN);
        Inventory inv = Bukkit.createInventory(h, 45, Text.t("&a&lGarderoba"));
        h.inv = inv;
        fill(inv, MAIN_PATTERN);
        refreshMain(inv, p);
        p.openInventory(inv);
    }

    public void refreshMain(Inventory inv, Player p) {
        Profile pr = plugin.profiles().get(p);
        Items items = plugin.items();

        // aura
        if (pr.aura != null && plugin.auras().get(pr.aura.id()) != null) {
            inv.setItem(S_AURA, items.aura(plugin.auras().get(pr.aura.id()), pr.aura, true));
        } else {
            inv.setItem(S_AURA, items.simple(Material.GRAY_DYE, Text.sc("&c&lBrak aktywnej aury"), 0,
                    List.of("", "&8✕ " + Text.sc("&7Więcej informacji pod ") + "&6/aury"), false));
        }

        // kostium
        CostumeType ct = plugin.costumes().active(p);
        if (ct != null) {
            List<String> extra = new ArrayList<>();
            extra.add("&7" + Text.sc("Wygasa: ") + "&e" + Text.date(plugin.costumes().expiry(pr, ct)));
            extra.add("");
            extra.add(Text.sc("&eKliknij, aby zdjąć kostium!"));
            inv.setItem(S_COSTUME, items.costumeIcon(ct, extra, true));
        } else {
            inv.setItem(S_COSTUME, items.simple(Material.ARMOR_STAND, Text.sc("&c&lBrak aktywnego kostiumu"), 0,
                    List.of("", "&8✕ " + Text.sc("&7Aktywuj kostium z listy poniżej.")), false));
        }

        // przelosowanie aury
        int cost = plugin.getConfig().getInt("aury-ustawienia.koszt-przelosowania-lvl", 5);
        inv.setItem(S_REROLL, items.simple(Material.NETHER_STAR, Text.sc("&d&lPrzelosuj efekt aury"), 0,
                List.of("", Text.sc("&cKliknij, aby przejść do przelosowania efektu aury."),
                        "", "&8✕ " + Text.sc("&7Koszt: ") + "&e" + cost + " " + Text.sc("&7poziomów")), false));

        // lista kostiumów
        inv.setItem(S_LIST, items.simple(Material.KNOWLEDGE_BOOK, Text.sc("&6&lLista kostiumów"), 0,
                List.of("", Text.sc("&aKliknij, aby otworzyć")), false));

        // przedłużanie
        List<String> ext = new ArrayList<>();
        ext.add("");
        if (ct == null) {
            ext.add("&8✕ " + Text.sc("&7Nie masz aktywnego kostiumu."));
        } else {
            ext.add("&8✕ " + Text.sc("&7Kostium wygasa: ") + "&c" + Text.date(plugin.costumes().expiry(pr, ct)));
            ext.add("");
            ext.add(Text.sc("&eKliknij, aby użyć zwoju z ekwipunku!"));
        }
        inv.setItem(S_EXTEND, items.simple(Material.CLOCK, Text.sc("&e&lPrzedłuż kostium"), 0, ext, false));
    }

    // ------------------------------------------------------------------ lista kostiumów

    public void openCostumes(Player p) {
        Holder h = new Holder(Kind.COSTUMES);
        Inventory inv = Bukkit.createInventory(h, 54, Text.t("&6&lLista Kostiumów"));
        h.inv = inv;
        fill(inv, LIST_PATTERN);
        refreshCostumes(inv, p);
        p.openInventory(inv);
    }

    public void refreshCostumes(Inventory inv, Player p) {
        Profile pr = plugin.profiles().get(p);
        CostumeService cs = plugin.costumes();
        CostumeType[] all = CostumeType.values();
        for (int i = 0; i < all.length; i++) {
            CostumeType t = all[i];
            boolean owned = cs.owns(pr, t);
            boolean active = owned && t.id.equals(pr.costume);
            List<String> extra = new ArrayList<>();
            if (owned) {
                if (active) extra.add("&a✔ " + Text.sc("&aAktywny"));
                extra.add("&7" + Text.sc("Wygasa: ") + "&e" + Text.date(cs.expiry(pr, t)));
                extra.add("");
                extra.add(Text.sc(active ? "&eKliknij, aby zdjąć kostium!" : "&aKliknij, aby założyć kostium!"));
            } else {
                extra.add("&c✕ " + Text.sc("&cNie posiadasz tego kostiumu"));
            }
            inv.setItem(S_FIRST_COSTUME + i, plugin.items().costumeIcon(t, extra, active));
        }
        inv.setItem(S_BACK, plugin.items().simple(Material.ARROW, Text.sc("&c&lPowrót"), 0,
                List.of("", Text.sc("&7Wróć do garderoby")), false));
    }

    // ------------------------------------------------------------------ potwierdzenie

    public void openConfirmReroll(Player p) {
        Profile pr = plugin.profiles().get(p);
        if (pr.aura == null) {
            p.sendMessage(plugin.msg("aura-brak"));
            return;
        }
        Holder h = new Holder(Kind.CONFIRM);
        Inventory inv = Bukkit.createInventory(h, 27, Text.t("&d&lPrzelosowanie aury"));
        h.inv = inv;
        fill(inv, CONFIRM_PATTERN);
        int cost = plugin.getConfig().getInt("aury-ustawienia.koszt-przelosowania-lvl", 5);
        inv.setItem(S_YES, plugin.items().simple(Material.LIME_DYE, Text.sc("&a&lPotwierdź"), 0,
                List.of("", "&8✕ " + Text.sc("&7Koszt: ") + "&e" + cost + " " + Text.sc("&7poziomów"),
                        "", Text.sc("&eKliknij, aby przelosować efekty!")), false));
        AuraDef def = plugin.auras().get(pr.aura.id());
        if (def != null) {
            inv.setItem(S_INFO, plugin.items().aura(def, pr.aura, true));
        }
        inv.setItem(S_NO, plugin.items().simple(Material.RED_DYE, Text.sc("&c&lAnuluj"), 0,
                List.of("", Text.sc("&7Wróć do garderoby")), false));
        p.openInventory(inv);
    }
}
