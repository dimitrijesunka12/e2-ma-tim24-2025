package rs.ac.uns.ftn.mobileapp.enums;

public enum TaskImportance {
    NORMAL(1),
    IMPORTANT(3),
    EXTREMLY_IMPORTANT(10),
    SPECIAL(100);

    private final int xp;

    TaskImportance(int xp) {
        this.xp = xp;
    }

    public int getXp() {
        return xp;
    }
}
