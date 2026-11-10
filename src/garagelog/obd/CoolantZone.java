package garagelog.obd;

/** Traffic-light style zones for engine coolant temperature. */
public enum CoolantZone {
    COLD("Cold - still warming up"),
    NORMAL("Green - normal operating range"),
    HOT("Yellow - running hot, keep an eye on it"),
    DANGER("Red - too hot, stop safely and let it cool");

    private final String label;

    CoolantZone(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
