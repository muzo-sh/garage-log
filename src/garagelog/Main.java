package garagelog;

import garagelog.obd.FaultGuide;
import garagelog.obd.ObdDecoder;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.OptionalInt;
import java.util.Scanner;

/** The text menu. It only talks to the user; the real work happens in GarageLog and ObdDecoder. */
public class Main {

    public static void main(String[] args) {
        Path file = Path.of(args.length > 0 ? args[0] : "garage-log.csv");
        GarageLog log;
        try {
            log = CsvStorage.load(file);
        } catch (IOException e) {
            System.out.println("Could not read the data file: " + e.getMessage());
            return;
        }

        Scanner in = new Scanner(System.in);
        System.out.println("Garage Log - data file: " + file.toAbsolutePath());
        try {
            boolean running = true;
            while (running) {
                printMenu();
                switch (ask(in, "Choose: ")) {
                    case "1" -> addFuel(in, log, file);
                    case "2" -> addService(in, log, file);
                    case "3" -> printReport(log);
                    case "4" -> obdTools(in);
                    case "5" -> running = false;
                    default -> System.out.println("Please type a number from 1 to 5.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed.");
        }
        System.out.println("Bye!");
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("1) Add a fill-up");
        System.out.println("2) Add a service");
        System.out.println("3) Report (consumption and reminders)");
        System.out.println("4) OBD tools (temperature and fault codes)");
        System.out.println("5) Quit");
    }

    private static void addFuel(Scanner in, GarageLog log, Path file) {
        try {
            LocalDate date = askDate(in);
            int odometer = askInt(in, "Odometer (km): ");
            double liters = askDouble(in, "Liters filled (tank filled up completely): ");
            double price = askDouble(in, "Price per liter: ");
            log.addFuel(new FuelEntry(date, odometer, liters, price));
            save(log, file);
        } catch (IllegalArgumentException e) {
            System.out.println("Not saved: " + e.getMessage());
        }
    }

    private static void addService(Scanner in, GarageLog log, Path file) {
        try {
            LocalDate date = askDate(in);
            int odometer = askInt(in, "Odometer (km): ");
            String what = ask(in, "What was done (e.g. Oil change): ");
            int nextDue = askInt(in, "Next due at (km, 0 = none): ");
            log.addService(new ServiceEntry(date, odometer, what, nextDue));
            save(log, file);
        } catch (IllegalArgumentException e) {
            System.out.println("Not saved: " + e.getMessage());
        }
    }

    private static void printReport(GarageLog log) {
        System.out.println("\n--- Report ---");
        List<FuelEntry> fuel = log.fuelEntries();
        List<Double> consumption = log.consumptionPerFillUp();
        if (consumption.isEmpty()) {
            System.out.println("Consumption: add at least 2 fill-ups to see it.");
        } else {
            for (int i = 0; i < consumption.size(); i++) {
                System.out.printf(Locale.ROOT, "  %s: %.2f L/100 km%n", fuel.get(i + 1).date(), consumption.get(i));
            }
            System.out.printf(Locale.ROOT, "Average: %.2f L/100 km%n", log.averageConsumption().getAsDouble());
        }
        System.out.printf(Locale.ROOT, "Total spent on fuel: %.2f%n", log.totalFuelCost());

        OptionalInt odometer = log.latestOdometerKm();
        if (odometer.isEmpty()) {
            System.out.println("No entries yet.");
            return;
        }
        System.out.println("Reminders (latest odometer in your log: " + odometer.getAsInt() + " km):");
        List<Reminder> reminders = log.reminders(odometer.getAsInt());
        if (reminders.isEmpty()) {
            System.out.println("  Nothing due soon.");
        }
        for (Reminder r : reminders) {
            if (r.isOverdue()) {
                System.out.println("  " + r.description() + ": OVERDUE by " + (-r.kmLeft()) + " km (was due at " + r.dueAtKm() + " km)");
            } else {
                System.out.println("  " + r.description() + ": due in " + r.kmLeft() + " km (at " + r.dueAtKm() + " km)");
            }
        }
    }

    private static void obdTools(Scanner in) {
        System.out.println("\n  a) Decode a coolant temperature reply (e.g. 41 05 7B)");
        System.out.println("  b) Fault code help (e.g. P0101, or raw bytes like 01 01)");
        String choice = ask(in, "Choose a or b: ").toLowerCase(Locale.ROOT);
        try {
            if (choice.equals("a")) {
                int celsius = ObdDecoder.coolantTempC(ask(in, "Reply: "));
                System.out.printf(Locale.ROOT, "%d C (%.0f F) - %s%n", celsius,
                        ObdDecoder.toFahrenheit(celsius), ObdDecoder.zoneForCoolant(celsius).label());
            } else if (choice.equals("b")) {
                String input = ask(in, "Code: ");
                String code = input.matches("(?i)[PCBU][0-9A-F]{4}") ? input.toUpperCase(Locale.ROOT)
                        : ObdDecoder.decodeDtc(input);
                printFaultHelp(code);
            } else {
                System.out.println("Please type a or b.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    private static void printFaultHelp(String code) {
        System.out.println("Fault code: " + code);
        FaultGuide.lookup(code).ifPresentOrElse(info -> {
            System.out.println(info.meaning());
            int number = 1;
            for (String step : info.steps()) {
                System.out.println("  " + number++ + ". " + step);
            }
            System.out.println(FaultGuide.SAFETY_NOTE);
        }, () -> System.out.println("No guide for this code yet. Guides exist for: " + FaultGuide.knownCodes()
                + ". Look the code up for your exact car, or ask a mechanic."));
    }

    // ---- small helpers for reading from the keyboard ----

    private static String ask(Scanner in, String prompt) {
        System.out.print(prompt);
        return in.nextLine().trim(); // throws NoSuchElementException when the input ends
    }

    private static int askInt(Scanner in, String prompt) {
        while (true) {
            try {
                return Integer.parseInt(ask(in, prompt));
            } catch (NumberFormatException e) {
                System.out.println("Please type a whole number.");
            }
        }
    }

    /** Accepts both 6.5 and 6,5 - many keyboards and countries use a comma. */
    private static double askDouble(Scanner in, String prompt) {
        while (true) {
            try {
                return Double.parseDouble(ask(in, prompt).replace(',', '.'));
            } catch (NumberFormatException e) {
                System.out.println("Please type a number, like 35.5");
            }
        }
    }

    private static LocalDate askDate(Scanner in) {
        while (true) {
            String text = ask(in, "Date (yyyy-mm-dd, Enter = today): ");
            if (text.isEmpty()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                System.out.println("Please use the format 2026-11-09.");
            }
        }
    }

    private static void save(GarageLog log, Path file) {
        try {
            CsvStorage.save(log, file);
            System.out.println("Saved.");
        } catch (IOException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }
}
