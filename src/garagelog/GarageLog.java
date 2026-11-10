package garagelog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * The "brain" of the app: keeps all fill-ups and services in memory and does the calculations.
 * It knows nothing about the keyboard or files, which makes it easy to test.
 */
public class GarageLog {

    /** A reminder is shown when fewer than this many kilometres are left. */
    public static final int DUE_SOON_KM = 1000;

    private final List<FuelEntry> fuel = new ArrayList<>();
    private final List<ServiceEntry> services = new ArrayList<>();

    public void addFuel(FuelEntry entry) {
        if (!fuel.isEmpty()) {
            int lastKm = fuel.get(fuel.size() - 1).odometerKm();
            if (entry.odometerKm() <= lastKm) {
                throw new IllegalArgumentException(
                        "The odometer must be higher than at the last fill-up (" + lastKm + " km).");
            }
        }
        fuel.add(entry);
    }

    public void addService(ServiceEntry entry) {
        services.add(entry);
    }

    /** Copies, so nobody outside can change our lists by accident. */
    public List<FuelEntry> fuelEntries() {
        return List.copyOf(fuel);
    }

    public List<ServiceEntry> serviceEntries() {
        return List.copyOf(services);
    }

    /**
     * Consumption in liters per 100 km for every fill-up except the first.
     * "Fill to full" method: the liters you put in at fill-up N were used since fill-up N-1.
     * It is only accurate if you fill the tank completely each time.
     */
    public List<Double> consumptionPerFillUp() {
        List<Double> result = new ArrayList<>();
        for (int i = 1; i < fuel.size(); i++) {
            int km = fuel.get(i).odometerKm() - fuel.get(i - 1).odometerKm();
            result.add(fuel.get(i).liters() / km * 100);
        }
        return result;
    }

    /** Total liters (without the first fill-up) divided by total km, times 100. */
    public OptionalDouble averageConsumption() {
        if (fuel.size() < 2) {
            return OptionalDouble.empty();
        }
        double liters = 0;
        for (int i = 1; i < fuel.size(); i++) {
            liters += fuel.get(i).liters();
        }
        int km = fuel.get(fuel.size() - 1).odometerKm() - fuel.get(0).odometerKm();
        return OptionalDouble.of(liters / km * 100);
    }

    public double totalFuelCost() {
        double sum = 0;
        for (FuelEntry entry : fuel) {
            sum += entry.totalCost();
        }
        return sum;
    }

    /** The highest odometer reading we know about, from fill-ups and services. */
    public OptionalInt latestOdometerKm() {
        int max = -1;
        for (FuelEntry entry : fuel) {
            max = Math.max(max, entry.odometerKm());
        }
        for (ServiceEntry entry : services) {
            max = Math.max(max, entry.odometerKm());
        }
        return max < 0 ? OptionalInt.empty() : OptionalInt.of(max);
    }

    /**
     * Jobs that are overdue or due within DUE_SOON_KM, most urgent first.
     * If the same job (same description) was done several times, only the newest one counts.
     */
    public List<Reminder> reminders(int currentKm) {
        Map<String, ServiceEntry> newestPerJob = new LinkedHashMap<>();
        for (ServiceEntry entry : services) {
            String key = entry.description().toLowerCase(Locale.ROOT);
            ServiceEntry known = newestPerJob.get(key);
            if (known == null || entry.odometerKm() >= known.odometerKm()) {
                newestPerJob.put(key, entry);
            }
        }

        List<Reminder> result = new ArrayList<>();
        for (ServiceEntry entry : newestPerJob.values()) {
            if (entry.nextDueKm() == 0) {
                continue; // no next date was set
            }
            int kmLeft = entry.nextDueKm() - currentKm;
            if (kmLeft <= DUE_SOON_KM) {
                result.add(new Reminder(entry.description(), entry.nextDueKm(), kmLeft));
            }
        }
        result.sort((a, b) -> Integer.compare(a.kmLeft(), b.kmLeft()));
        return result;
    }
}
