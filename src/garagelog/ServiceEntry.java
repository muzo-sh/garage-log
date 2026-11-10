package garagelog;

import java.time.LocalDate;

/**
 * One maintenance job (oil change, brake pads, new tyres ...).
 * nextDueKm is the odometer reading when it should be done again, or 0 if there is no next date.
 */
public record ServiceEntry(LocalDate date, int odometerKm, String description, int nextDueKm) {

    public ServiceEntry {
        if (date == null) {
            throw new IllegalArgumentException("The date is required.");
        }
        if (odometerKm < 0) {
            throw new IllegalArgumentException("The odometer cannot be negative.");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Please describe what was done.");
        }
        // ';' separates the columns in our data file, so it must not appear inside the text.
        description = description.trim().replace(';', ',').replaceAll("\\s+", " ");
        if (nextDueKm != 0 && nextDueKm <= odometerKm) {
            throw new IllegalArgumentException("'Next due' must be higher than the odometer (or 0 for none).");
        }
    }
}
