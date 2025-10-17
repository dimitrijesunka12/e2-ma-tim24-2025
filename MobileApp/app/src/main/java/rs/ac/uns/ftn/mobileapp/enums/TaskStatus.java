package rs.ac.uns.ftn.mobileapp.enums;

public enum TaskStatus {
    NOT_DONE("Not Done"),
    ACTIVE("Active"),
    DONE("Done"),
    PAUSED("Paused"),  // Only for repeating tasks
    CANCELED("Canceled"),
    DELETED("Deleted");

    private final String displayName;

    TaskStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static TaskStatus fromString(String status) {
        for (TaskStatus s : TaskStatus.values()) {
            if (s.name().equalsIgnoreCase(status)) {
                return s;
            }
        }
        return NOT_DONE; // Default
    }
}
