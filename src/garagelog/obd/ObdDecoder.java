package garagelog.obd;

import java.util.Locale;

/**
 * Turns raw OBD-II replies (hex bytes from a diagnostic adapter) into something a human can read.
 * Only pure calculations live here - no adapter, no Bluetooth - so everything can be tested.
 */
public final class ObdDecoder {

    // Starting values for a typical petrol or hybrid engine. NOT official specs for any car:
    // check your own car's manual and adjust them.
    public static final int COLD_BELOW_C = 70;
    public static final int HOT_FROM_C = 105;
    public static final int DANGER_FROM_C = 112;

    private ObdDecoder() {
    }

    /**
     * Mode 01, PID 05 = engine coolant temperature.
     * The adapter answers like "41 05 7B": 41 = answer to mode 01, 05 = which value, 7B = the data.
     * Temperature in Celsius = data byte - 40 (so the byte can also show negative temperatures).
     */
    public static int coolantTempC(String reply) {
        int[] bytes = parseHexBytes(reply);
        if (bytes.length < 3 || bytes[0] != 0x41 || bytes[1] != 0x05) {
            throw new IllegalArgumentException("Expected a coolant temperature reply like '41 05 7B'.");
        }
        return bytes[2] - 40;
    }

    public static double toFahrenheit(double celsius) {
        return celsius * 9.0 / 5.0 + 32;
    }

    public static CoolantZone zoneForCoolant(int celsius) {
        if (celsius < COLD_BELOW_C) {
            return CoolantZone.COLD;
        }
        if (celsius < HOT_FROM_C) {
            return CoolantZone.NORMAL;
        }
        if (celsius < DANGER_FROM_C) {
            return CoolantZone.HOT;
        }
        return CoolantZone.DANGER;
    }

    /**
     * Turns the two raw bytes of a fault code into the familiar text, e.g. "01 01" -> "P0101".
     *   first letter  = top 2 bits of byte 1:  00 P (engine/gearbox), 01 C (chassis), 10 B (body), 11 U (network)
     *   first digit   = next 2 bits of byte 1 (0-3)
     *   second digit  = low 4 bits of byte 1 (hex)
     *   last 2 digits = byte 2 (hex)
     */
    public static String decodeDtc(String twoBytes) {
        int[] b = parseHexBytes(twoBytes);
        if (b.length != 2) {
            throw new IllegalArgumentException("A fault code is exactly 2 bytes, like '01 01'.");
        }
        char system = "PCBU".charAt(b[0] >> 6);
        int digit1 = (b[0] >> 4) & 0x3;
        int digit2 = b[0] & 0xF;
        return String.format(Locale.ROOT, "%c%d%X%02X", system, digit1, digit2, b[1]);
    }

    /** "41 05 7B", "41057b" and " 41 05 7b " all work. */
    private static int[] parseHexBytes(String text) {
        String clean = text.replaceAll("\\s+", "");
        if (clean.isEmpty() || clean.length() % 2 != 0 || !clean.matches("[0-9A-Fa-f]+")) {
            throw new IllegalArgumentException("Expected hex bytes like '41 05 7B'.");
        }
        int[] bytes = new int[clean.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = Integer.parseInt(clean.substring(2 * i, 2 * i + 2), 16);
        }
        return bytes;
    }
}
