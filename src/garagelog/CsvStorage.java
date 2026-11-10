package garagelog;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves and loads the log as a plain text file, one entry per line, columns separated by ';'.
 *
 *   FUEL;2026-11-01;120450;35.5;6.19
 *   SERVICE;2026-10-01;118000;Oil change;123000
 */
public final class CsvStorage {

    private CsvStorage() {
    }

    public static void save(GarageLog log, Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        for (FuelEntry f : log.fuelEntries()) {
            lines.add(String.join(";", "FUEL", f.date().toString(), String.valueOf(f.odometerKm()),
                    String.valueOf(f.liters()), String.valueOf(f.pricePerLiter())));
        }
        for (ServiceEntry s : log.serviceEntries()) {
            lines.add(String.join(";", "SERVICE", s.date().toString(), String.valueOf(s.odometerKm()),
                    s.description(), String.valueOf(s.nextDueKm())));
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    /** A file that does not exist yet simply gives an empty log (first start of the app). */
    public static GarageLog load(Path file) throws IOException {
        GarageLog log = new GarageLog();
        if (!Files.exists(file)) {
            return log;
        }
        int lineNumber = 0;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            String[] p = line.split(";", -1);
            try {
                switch (p[0]) {
                    case "FUEL" -> log.addFuel(new FuelEntry(LocalDate.parse(p[1]), Integer.parseInt(p[2]),
                            Double.parseDouble(p[3]), Double.parseDouble(p[4])));
                    case "SERVICE" -> log.addService(new ServiceEntry(LocalDate.parse(p[1]),
                            Integer.parseInt(p[2]), p[3], Integer.parseInt(p[4])));
                    default -> throw new IllegalArgumentException("unknown entry type '" + p[0] + "'");
                }
            } catch (RuntimeException e) {
                // Turn any parsing problem into one clear message that says where the problem is.
                throw new IOException("Bad data in " + file + ", line " + lineNumber + ": " + e.getMessage(), e);
            }
        }
        return log;
    }
}
