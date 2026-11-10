package garagelog;

import garagelog.obd.CoolantZone;
import garagelog.obd.FaultGuide;
import garagelog.obd.ObdDecoder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Small self-made test runner (no libraries needed). Run it with:
 *   javac --release 17 -d out @sources.txt test/garagelog/Tests.java
 *   java -cp out garagelog.Tests
 * Next step in the learning plan: move these checks to JUnit 5.
 */
public class Tests {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        consumption();
        validation();
        reminders();
        csvRoundTrip();
        coolant();
        faultCodes();
        faultGuide();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------- GarageLog ----------

    private static GarageLog logWithThreeFillUps() {
        GarageLog log = new GarageLog();
        log.addFuel(new FuelEntry(LocalDate.of(2026, 10, 1), 100000, 40.0, 6.0));
        log.addFuel(new FuelEntry(LocalDate.of(2026, 10, 15), 100500, 30.0, 6.0));   // 30 L over 500 km = 6.0
        log.addFuel(new FuelEntry(LocalDate.of(2026, 11, 1), 101100, 42.0, 6.0));    // 42 L over 600 km = 7.0
        return log;
    }

    private static void consumption() {
        GarageLog log = logWithThreeFillUps();
        List<Double> per = log.consumptionPerFillUp();
        check("consumption has one value per fill-up after the first", per.size() == 2);
        check("consumption 30 L / 500 km = 6.0 L/100km", near(per.get(0), 6.0));
        check("consumption 42 L / 600 km = 7.0 L/100km", near(per.get(1), 7.0));
        // (30 + 42) liters over 1100 km = 6.5454...
        check("average = 72 L / 1100 km", near(log.averageConsumption().getAsDouble(), 72.0 / 1100 * 100));
        check("average is empty with one fill-up", singleFillUp().averageConsumption().isEmpty());
        check("total cost = 112 L * 6.0", near(log.totalFuelCost(), 672.0));
        check("latest odometer", log.latestOdometerKm().getAsInt() == 101100);
        check("latest odometer is empty for an empty log", new GarageLog().latestOdometerKm().isEmpty());
    }

    private static GarageLog singleFillUp() {
        GarageLog log = new GarageLog();
        log.addFuel(new FuelEntry(LocalDate.of(2026, 10, 1), 100000, 40.0, 6.0));
        return log;
    }

    private static void validation() {
        GarageLog log = singleFillUp();
        expectError("odometer must go up", () -> log.addFuel(new FuelEntry(LocalDate.of(2026, 10, 2), 100000, 10, 6)));
        expectError("liters of 0 are rejected", () -> new FuelEntry(LocalDate.of(2026, 10, 2), 100100, 0, 6));
        expectError("NaN liters are rejected", () -> new FuelEntry(LocalDate.of(2026, 10, 2), 100100, Double.NaN, 6));
        expectError("negative price is rejected", () -> new FuelEntry(LocalDate.of(2026, 10, 2), 100100, 10, -1));
        expectError("service: next due must be above odometer",
                () -> new ServiceEntry(LocalDate.of(2026, 10, 2), 100000, "Oil change", 100000));
        expectError("service: blank description is rejected",
                () -> new ServiceEntry(LocalDate.of(2026, 10, 2), 100000, "   ", 0));
        ServiceEntry cleaned = new ServiceEntry(LocalDate.of(2026, 10, 2), 100000, "  Oil; change  ", 0);
        check("service: ';' in text is replaced", cleaned.description().equals("Oil, change"));
    }

    private static void reminders() {
        GarageLog log = new GarageLog();
        log.addService(new ServiceEntry(LocalDate.of(2026, 1, 1), 100000, "Oil change", 110000));

        check("far away: no reminder", log.reminders(105000).isEmpty());

        List<Reminder> soon = log.reminders(109500);
        check("due soon: one reminder", soon.size() == 1);
        check("due soon: 500 km left", soon.get(0).kmLeft() == 500 && !soon.get(0).isOverdue());

        List<Reminder> overdue = log.reminders(110200);
        check("overdue: flagged", overdue.size() == 1 && overdue.get(0).isOverdue());
        check("overdue: 200 km past", overdue.get(0).kmLeft() == -200);

        // Doing the same job again replaces the old reminder.
        log.addService(new ServiceEntry(LocalDate.of(2026, 6, 1), 110100, "oil change", 120000));
        check("newer service replaces the older one", log.reminders(110200).isEmpty());

        // Most urgent first.
        GarageLog two = new GarageLog();
        two.addService(new ServiceEntry(LocalDate.of(2026, 1, 1), 100000, "Brake pads", 111000));
        two.addService(new ServiceEntry(LocalDate.of(2026, 1, 1), 100000, "Oil change", 110000));
        List<Reminder> sorted = two.reminders(110500);
        check("sorted by urgency", sorted.size() == 2 && sorted.get(0).description().equals("Oil change"));
    }

    // ---------- CsvStorage ----------

    private static void csvRoundTrip() throws IOException {
        Path file = Files.createTempFile("garagelog-test", ".csv");
        try {
            GarageLog log = logWithThreeFillUps();
            log.addService(new ServiceEntry(LocalDate.of(2026, 9, 1), 99000, "Oil change", 109000));
            CsvStorage.save(log, file);

            GarageLog loaded = CsvStorage.load(file);
            check("csv: fuel entries survive save and load", loaded.fuelEntries().equals(log.fuelEntries()));
            check("csv: service entries survive save and load", loaded.serviceEntries().equals(log.serviceEntries()));

            Path missing = file.resolveSibling("garagelog-does-not-exist.csv");
            check("csv: missing file gives an empty log", CsvStorage.load(missing).fuelEntries().isEmpty());

            Files.writeString(file, "FUEL;not-a-date;1;2;3\n", StandardCharsets.UTF_8);
            try {
                CsvStorage.load(file);
                check("csv: bad line is reported", false);
            } catch (IOException e) {
                check("csv: bad line is reported with its line number", e.getMessage().contains("line 1"));
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // ---------- OBD ----------

    private static void coolant() {
        check("coolant 41 05 7B = 83 C (0x7B is 123, minus 40)", ObdDecoder.coolantTempC("41 05 7B") == 83);
        check("coolant works without spaces, lower case", ObdDecoder.coolantTempC("41057b") == 83);
        check("coolant 0x28 = 0 C", ObdDecoder.coolantTempC("41 05 28") == 0);
        check("coolant 0x00 = -40 C", ObdDecoder.coolantTempC("41 05 00") == -40);
        expectError("coolant: wrong PID is rejected", () -> ObdDecoder.coolantTempC("41 0C 1A F8"));
        expectError("coolant: not hex is rejected", () -> ObdDecoder.coolantTempC("hello"));
        expectError("coolant: too short is rejected", () -> ObdDecoder.coolantTempC("41 05"));
        check("83 C = 181.4 F", near(ObdDecoder.toFahrenheit(83), 181.4));
        check("0 C = 32 F", near(ObdDecoder.toFahrenheit(0), 32));

        check("zone: 69 C is cold", ObdDecoder.zoneForCoolant(69) == CoolantZone.COLD);
        check("zone: 70 C is normal", ObdDecoder.zoneForCoolant(70) == CoolantZone.NORMAL);
        check("zone: 104 C is normal", ObdDecoder.zoneForCoolant(104) == CoolantZone.NORMAL);
        check("zone: 105 C is hot", ObdDecoder.zoneForCoolant(105) == CoolantZone.HOT);
        check("zone: 111 C is hot", ObdDecoder.zoneForCoolant(111) == CoolantZone.HOT);
        check("zone: 112 C is danger", ObdDecoder.zoneForCoolant(112) == CoolantZone.DANGER);
    }

    private static void faultCodes() {
        check("dtc 01 01 = P0101", ObdDecoder.decodeDtc("01 01").equals("P0101"));
        check("dtc 0103 = P0103", ObdDecoder.decodeDtc("0103").equals("P0103"));
        check("dtc 03 00 = P0300", ObdDecoder.decodeDtc("03 00").equals("P0300"));
        check("dtc 04 20 = P0420", ObdDecoder.decodeDtc("04 20").equals("P0420"));
        check("dtc 41 00 = C0100 (chassis)", ObdDecoder.decodeDtc("41 00").equals("C0100"));
        check("dtc 81 23 = B0123 (body)", ObdDecoder.decodeDtc("81 23").equals("B0123"));
        check("dtc C1 00 = U0100 (network)", ObdDecoder.decodeDtc("C1 00").equals("U0100"));
        check("dtc 11 AF = P1 1AF (manufacturer code, hex digits)", ObdDecoder.decodeDtc("11 AF").equals("P11AF"));
        check("dtc 21 00 = P2100", ObdDecoder.decodeDtc("21 00").equals("P2100"));
        expectError("dtc: 3 bytes is rejected", () -> ObdDecoder.decodeDtc("01 01 02"));
    }

    private static void faultGuide() {
        check("guide: P0101 found, any letter case", FaultGuide.lookup(" p0101 ").isPresent());
        check("guide: P0101 has several steps", FaultGuide.lookup("P0101").get().steps().size() >= 4);
        check("guide: unknown code gives empty", FaultGuide.lookup("P9999").isEmpty());
        check("guide: four codes known", FaultGuide.knownCodes().size() == 4);
    }

    // ---------- tiny test helpers ----------

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("FAILED: " + name);
        }
    }

    private static void expectError(String name, Runnable code) {
        try {
            code.run();
            check(name, false);
        } catch (IllegalArgumentException e) {
            check(name, true);
        }
    }
}
