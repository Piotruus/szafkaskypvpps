package pl.szafka;

import org.bukkit.Material;

import java.util.List;

public record AuraDef(String id, String name, String color, Material material, int cmd,
                      int count, List<EffectSpec> defaults, List<EffectSpec> pool) {
}
