package garagelog;

/** A maintenance job that is due soon or overdue. kmLeft is negative when overdue. */
public record Reminder(String description, int dueAtKm, int kmLeft) {

    public boolean isOverdue() {
        return kmLeft < 0;
    }
}
