package pl.szafka;

public enum Perk {
    SZCZESCIARZ("szczesciarz"),
    DRUGIE_ZYCIE("drugie_zycie"),
    ZWIEKSZONE_OBRAZENIA("zwiekszone_obrazenia"),
    ZYCIE("zycie");

    public final String id;

    Perk(String id) {
        this.id = id;
    }
}
