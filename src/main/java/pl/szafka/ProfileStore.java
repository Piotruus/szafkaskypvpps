package pl.szafka;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ProfileStore {

    private final SzafkaPlugin plugin;
    private final File file;
    private final Map<UUID, Profile> map = new HashMap<>();

    public ProfileStore(SzafkaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        load();
    }

    private void load() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = y.getConfigurationSection("players");
        if (players == null) return;
        for (String key : players.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            ConfigurationSection c = players.getConfigurationSection(key);
            if (c == null) continue;
            Profile pr = new Profile(id);
            pr.name = c.getString("name", "");
            pr.costume = c.getString("costume");
            ConfigurationSection cs = c.getConfigurationSection("costumes");
            if (cs != null) {
                for (String ck : cs.getKeys(false)) pr.costumes.put(ck, cs.getLong(ck));
            }
            ConfigurationSection a = c.getConfigurationSection("aura");
            if (a != null && a.getString("id") != null) {
                List<EffectSpec> fx = new ArrayList<>();
                for (String f : a.getStringList("effects")) {
                    EffectSpec es = EffectSpec.parse(f);
                    if (es != null) fx.add(es);
                }
                pr.aura = new AuraData(a.getString("id"), a.getLong("expires"),
                        a.getString("owner", "?"), a.getInt("rerolls"), fx);
            }
            map.put(id, pr);
        }
    }

    public synchronized Profile get(Player p) {
        Profile pr = map.computeIfAbsent(p.getUniqueId(), Profile::new);
        pr.name = p.getName();
        return pr;
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Profile pr : map.values()) {
            String base = "players." + pr.id;
            y.set(base + ".name", pr.name);
            y.set(base + ".costume", pr.costume);
            for (Map.Entry<String, Long> e : pr.costumes.entrySet()) {
                y.set(base + ".costumes." + e.getKey(), e.getValue());
            }
            if (pr.aura != null) {
                y.set(base + ".aura.id", pr.aura.id());
                y.set(base + ".aura.expires", pr.aura.expires());
                y.set(base + ".aura.owner", pr.aura.owner());
                y.set(base + ".aura.rerolls", pr.aura.rerolls());
                List<String> fx = new ArrayList<>();
                for (EffectSpec e : pr.aura.effects()) fx.add(e.toString());
                y.set(base + ".aura.effects", fx);
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udalo sie zapisac data.yml: " + e.getMessage());
        }
    }
}
