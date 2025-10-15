package rs.ac.uns.ftn.mobileapp.enums;

public enum RepeatUnit {
    DAY("Day"),
    WEEK("Week");

    private final String displayName;

    RepeatUnit(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
