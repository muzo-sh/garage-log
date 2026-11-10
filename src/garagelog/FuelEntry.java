package garagelog;

import java.time.LocalDate;

/**
 * One fill-up at the fuel station.
 *
 * A "record" is a short way to write a small data class that never changes after it is created.
 * Java creates the constructor, the getters (date(), odometerKm() ...), equals() and toString() for us.
 * The block below (the "compact constructor") runs on every new FuelEntry and rejects bad data early.
 */
public record FuelEntry(LocalDate date, int odometerKm, double liters, double pricePerLiter) {

    public FuelEntry {
        if (date == null) {
            throw new IllegalArgumentException("The date is required.");
        }
        if (odometerKm < 0) {
            throw new IllegalArgumentException("The odometer cannot be negative.");
        }
        // isFinite() also rejects NaN and Infinity, which Double.parseDouble would happily accept.
        if (!Double.isFinite(liters) || liters <= 0) {
            throw new IllegalArgumentException("Liters must be a number above 0.");
        }
        if (!Double.isFinite(pricePerLiter) || pricePerLiter < 0) {
            throw new IllegalArgumentException("The price per liter cannot be negative.");
        }
    }

    public double totalCost() {
        return liters * pricePerLiter;
    }
}
