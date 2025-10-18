package rs.ac.uns.ftn.mobileapp.models;

/**
 * Predstavlja bossa za određenog korisnika.
 * Čuva informaciju da li je user pobedio bossa na određenom nivou.
 * Vezano za userId - svaki user ima svoj progres sa bossevima.
 */
public class Boss {
    private String id;              // Firestore document ID
    private String userId;          // Firebase UID korisnika
    private int level;              // Nivo bossa (1, 2, 3...)
    private int maxHealthPoints;    // Maksimalni HP (200 za prvog, zatim formula: prevHP * 2 + prevHP / 2)
    private boolean isDefeated;     // Da li je ovaj user pobedio ovog bossa
    private String imageName;       // Ime slike bossa za vizuelnu reprezentaciju (npr. "boss_1")
    private int baseCoins;          // Osnovni broj novčića za pobedu (200 za prvog, 20% više za svaki sledeći)

    // Konstruktor bez parametara (za Firestore)
    public Boss() {
    }

    // Konstruktor za kreiranje novog bossa
    public Boss(String userId, int level, int maxHealthPoints, boolean isDefeated, String imageName, int baseCoins) {
        this.userId = userId;
        this.level = level;
        this.maxHealthPoints = maxHealthPoints;
        this.isDefeated = isDefeated;
        this.imageName = imageName;
        this.baseCoins = baseCoins;
    }

    // Konstruktor sa ID-em
    public Boss(String id, String userId, int level, int maxHealthPoints, boolean isDefeated, String imageName, int baseCoins) {
        this.id = id;
        this.userId = userId;
        this.level = level;
        this.maxHealthPoints = maxHealthPoints;
        this.isDefeated = isDefeated;
        this.imageName = imageName;
        this.baseCoins = baseCoins;
    }

    // Getteri i Setteri
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getMaxHealthPoints() {
        return maxHealthPoints;
    }

    public void setMaxHealthPoints(int maxHealthPoints) {
        this.maxHealthPoints = maxHealthPoints;
    }

    public boolean isDefeated() {
        return isDefeated;
    }

    public void setDefeated(boolean defeated) {
        isDefeated = defeated;
    }

    public String getImageName() {
        return imageName;
    }

    public void setImageName(String imageName) {
        this.imageName = imageName;
    }

    public int getBaseCoins() {
        return baseCoins;
    }

    public void setBaseCoins(int baseCoins) {
        this.baseCoins = baseCoins;
    }

    @Override
    public String toString() {
        return "Boss{" +
                "id='" + id + '\'' +
                ", userId='" + userId + '\'' +
                ", level=" + level +
                ", maxHealthPoints=" + maxHealthPoints +
                ", isDefeated=" + isDefeated +
                ", imageName='" + imageName + '\'' +
                ", baseCoins=" + baseCoins +
                '}';
    }

    /**
     * Kalkuliše HP za bossa na osnovu nivoa
     * Boss 1: 200 HP
     * Boss 2+: prevHP * 2 + prevHP / 2
     */
    public static int calculateBossHP(int bossLevel) {
        if (bossLevel == 1) {
            return 200;
        }
        int prevHP = calculateBossHP(bossLevel - 1);
        return prevHP * 2 + prevHP / 2;
    }

    /**
     * Kalkuliše osnovni broj novčića za bossa na osnovu nivoa
     * Boss 1: 200 coins
     * Boss 2+: prevCoins * 1.2 (20% više)
     */
    public static int calculateBossCoins(int bossLevel) {
        if (bossLevel == 1) {
            return 200;
        }
        int prevCoins = calculateBossCoins(bossLevel - 1);
        return (int) Math.round(prevCoins * 1.2);
    }
}
