package pl.szafka;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Profile {
    public final UUID id;
    public String name = "";
    /** aktywna aura (lub null) */
    public AuraData aura;
    /** id aktywnego kostiumu (lub null) */
    public String costume;
    /** posiadane kostiumy: id -> data wygaśnięcia (ms) */
    public final Map<String, Long> costumes = new HashMap<>();

    public Profile(UUID id) {
        this.id = id;
    }
}
