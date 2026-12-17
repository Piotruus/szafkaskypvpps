package pl.szafka;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Commands implements CommandExecutor, TabCompleter {

    private final SzafkaPlugin plugin;

    public Commands(SzafkaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "szafka" -> {
                if (!(s instanceof Player p)) {
                    s.sendMessage(plugin.msg("tylko-gracz"));
                    return true;
                }
                if (!p.hasPermission("szafka.use")) {
                    p.sendMessage(plugin.msg("brak-uprawnien"));
                    return true;
                }
                plugin.guis().openMain(p);
            }
            case "kostium" -> {
                if (!(s instanceof Player p)) {
                    s.sendMessage(plugin.msg("tylko-gracz"));
                    return true;
                }
                if (!p.hasPermission("szafka.use")) {
                    p.sendMessage(plugin.msg("brak-uprawnien"));
                    return true;
                }
                plugin.guis().openCostumes(p);
            }
            case "aury" -> auraInfo(s);
            case "adminszafka" -> admin(s, a);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void auraInfo(CommandSender s) {
        s.sendMessage(Text.t("&8&m      &r &6&lAury &8&m      "));
        for (AuraDef d : plugin.auras().all()) {
            StringBuilder sb = new StringBuilder();
            for (EffectSpec e : d.pool()) {
                if (sb.length() > 0) sb.append("&7, ");
                sb.append("&f").append(e.type().toLowerCase().replace('_', ' ')).append(' ').append(e.level());
            }
            s.sendMessage(Text.c("&8↪ " + d.color() + "&l" + d.name() + " &7(" + d.count() + " efekty)"));
            s.sendMessage(Text.c("   &7Możliwe efekty: " + sb));
        }
        if (s instanceof Player p) {
            Profile pr = plugin.profiles().get(p);
            if (pr.aura != null) {
                s.sendMessage(Text.c("&7Twoja aura wygasa: &c" + Text.date(pr.aura.expires())));
            }
        }
        s.sendMessage(Text.c("&7Aurę zakładasz klikając ją &fPPM&7, a zarządzasz nią w &6/szafka&7."));
    }

    private void admin(CommandSender s, String[] a) {
        if (!s.hasPermission("szafka.admin")) {
            s.sendMessage(plugin.msg("brak-uprawnien"));
            return;
        }
        if (a.length == 0 || a[0].equalsIgnoreCase("help")) {
            help(s);
            return;
        }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadAll();
                s.sendMessage(plugin.msg("admin-reload"));
            }
            case "give" -> give(s, a);
            case "kostium" -> costume(s, a);
            default -> help(s);
        }
    }

    private void help(CommandSender s) {
        for (String l : plugin.getConfig().getStringList("wiadomosci.admin-pomoc")) s.sendMessage(Text.c(l));
    }

    private void give(CommandSender s, String[] a) {
        if (a.length < 4) {
            help(s);
            return;
        }
        Player target = Bukkit.getPlayerExact(a[2]);
        if (target == null) {
            s.sendMessage(plugin.msg("admin-nie-ma-gracza"));
            return;
        }
        if (a[1].equalsIgnoreCase("aura")) {
            AuraDef def = plugin.auras().get(a[3]);
            if (def == null) {
                s.sendMessage(plugin.msg("admin-zla-aura"));
                return;
            }
            int days = a.length > 4 ? parse(a[4], 7) : plugin.getConfig().getInt("aury-ustawienia.domyslne-dni", 7);
            AuraData d = plugin.auras().create(def, target.getName(), days);
            AuraService.giveItem(target, plugin.items().aura(def, d, false));
            s.sendMessage(plugin.msg("admin-ok"));
        } else if (a[1].equalsIgnoreCase("kostium")) {
            CostumeType ct = CostumeType.byId(a[3]);
            if (ct == null) {
                s.sendMessage(plugin.msg("admin-zly-kostium"));
                return;
            }
            int days = a.length > 4 ? parse(a[4], 7) : 7;
            int amount = a.length > 5 ? parse(a[5], 1) : 1;
            AuraService.giveItem(target, plugin.items().costumeItem(ct, days, amount));
            s.sendMessage(plugin.msg("admin-ok"));
        } else if (a[1].equalsIgnoreCase("zwoj")) {
            String id = a[3].equals("*") ? "*" : a[3].toLowerCase(Locale.ROOT);
            if (!id.equals("*") && CostumeType.byId(id) == null) {
                s.sendMessage(plugin.msg("admin-zly-kostium"));
                return;
            }
            int days = a.length > 4 ? parse(a[4], 7) : 7;
            int amount = a.length > 5 ? parse(a[5], 1) : 1;
            AuraService.giveItem(target, plugin.items().scroll(id, days, amount));
            s.sendMessage(plugin.msg("admin-ok"));
        } else {
            help(s);
        }
    }

    private void costume(CommandSender s, String[] a) {
        if (a.length < 4) {
            help(s);
            return;
        }
        Player target = Bukkit.getPlayerExact(a[2]);
        if (target == null) {
            s.sendMessage(plugin.msg("admin-nie-ma-gracza"));
            return;
        }
        CostumeType t = CostumeType.byId(a[3]);
        if (t == null) {
            s.sendMessage(plugin.msg("admin-zly-kostium"));
            return;
        }
        if (a[1].equalsIgnoreCase("give")) {
            int days = a.length > 4 ? parse(a[4], 7) : 7;
            plugin.costumes().grant(target, t, days);
            s.sendMessage(plugin.msg("admin-ok"));
        } else if (a[1].equalsIgnoreCase("take")) {
            plugin.costumes().take(target, t);
            s.sendMessage(plugin.msg("admin-ok"));
        } else {
            help(s);
        }
    }

    private static int parse(String s, int def) {
        try {
            return Math.max(1, Integer.parseInt(s));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> out = new ArrayList<>();
        if (!cmd.getName().equalsIgnoreCase("adminszafka") || !s.hasPermission("szafka.admin")) return out;
        if (a.length == 1) {
            out.addAll(List.of("give", "kostium", "reload", "help"));
        } else if (a.length == 2 && a[0].equalsIgnoreCase("give")) {
            out.addAll(List.of("aura", "kostium", "zwoj"));
        } else if (a.length == 2 && a[0].equalsIgnoreCase("kostium")) {
            out.addAll(List.of("give", "take"));
        } else if (a.length == 3) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        } else if (a.length == 4 && a[0].equalsIgnoreCase("give") && a[1].equalsIgnoreCase("aura")) {
            for (AuraDef d : plugin.auras().all()) out.add(d.id());
        } else if (a.length == 4) {
            if (a[1].equalsIgnoreCase("zwoj")) out.add("*");
            for (CostumeType t : CostumeType.values()) out.add(t.id);
        }
        String last = a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
