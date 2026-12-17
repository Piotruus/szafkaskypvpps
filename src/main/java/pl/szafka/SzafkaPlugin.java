package pl.szafka;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class SzafkaPlugin extends JavaPlugin {

    private ProfileStore profiles;
    private Items items;
    private PerkService perks;
    private CostumeService costumes;
    private AuraService auras;
    private Guis guis;
    private CostumeVisuals visuals;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Text.setSmallCaps(getConfig().getBoolean("maly-tekst", true));

        profiles = new ProfileStore(this);
        items = new Items(this);
        perks = new PerkService(this);
        costumes = new CostumeService(this);
        auras = new AuraService(this);
        guis = new Guis(this);
        visuals = new CostumeVisuals(this);
        visuals.start();

        getServer().getPluginManager().registerEvents(new GuiListener(this), this);
        getServer().getPluginManager().registerEvents(new CostumeListener(this), this);
        getServer().getPluginManager().registerEvents(new SessionListener(this), this);

        Commands commands = new Commands(this);
        for (String name : new String[]{"szafka", "kostium", "aury", "adminszafka"}) {
            PluginCommand pc = getCommand(name);
            if (pc != null) {
                pc.setExecutor(commands);
                pc.setTabCompleter(commands);
            }
        }

        // co sekundę: wygasanie i odświeżanie efektów aury
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player p : getServer().getOnlinePlayers()) {
                costumes.tick(p);
                auras.tick(p);
            }
        }, 20L, 20L);

        // autozapis co 5 minut
        getServer().getScheduler().runTaskTimer(this, () -> profiles.save(), 6000L, 6000L);

        // /reload - nałóż atrybuty na graczy online
        for (Player p : getServer().getOnlinePlayers()) {
            costumes.apply(p);
        }
        getLogger().info("Szafka wlaczona.");
    }

    @Override
    public void onDisable() {
        if (visuals != null) visuals.shutdown();
        if (costumes != null) {
            for (Player p : getServer().getOnlinePlayers()) costumes.clear(p);
        }
        if (profiles != null) profiles.save();
    }

    public void reloadAll() {
        reloadConfig();
        Text.setSmallCaps(getConfig().getBoolean("maly-tekst", true));
        auras.reload();
        for (Player p : getServer().getOnlinePlayers()) costumes.apply(p);
    }

    /** Wiadomość z configu (z prefiksem), {klucz} -> wartość. */
    public String msg(String key, String... kv) {
        String s = getConfig().getString("wiadomosci." + key, "&cBrak tekstu: " + key);
        for (int i = 0; i + 1 < kv.length; i += 2) s = s.replace(kv[i], kv[i + 1]);
        return Text.c(getConfig().getString("wiadomosci.prefix", "") + s);
    }

    public void actionBar(Player p, String text) {
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(text));
    }

    /** Napis na środku ekranu (tytuł + podtytuł). */
    public void showTitle(Player p, String key, String subtitle) {
        String t = getConfig().getString("tytuly." + key, "");
        if (t.isEmpty()) return;
        p.sendTitle(Text.t(t), subtitle == null ? "" : subtitle, 8, 50, 15);
    }

    public CostumeVisuals visuals() {
        return visuals;
    }

    public ProfileStore profiles() {
        return profiles;
    }

    public Items items() {
        return items;
    }

    public PerkService perks() {
        return perks;
    }

    public CostumeService costumes() {
        return costumes;
    }

    public AuraService auras() {
        return auras;
    }

    public Guis guis() {
        return guis;
    }
}
