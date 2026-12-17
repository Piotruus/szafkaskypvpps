package pl.szafka;

import java.util.List;

/** Stan konkretnej aury (na przedmiocie lub aktywnej na graczu). */
public record AuraData(String id, long expires, String owner, int rerolls, List<EffectSpec> effects) {
}
