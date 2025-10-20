package rs.ac.uns.ftn.mobileapp.models;

import java.util.HashSet;
import java.util.Set;

/**
 * Predstavlja individualni doprinos korisnika tokom specijalne misije saveza.
 * Prati sve specijalne zadatke koje korisnik izvršava.
 */
public class UserMissionContribution {
    private String firebaseUid;             // Firestore document ID
    private String userId;                  // ID korisnika
    private String missionId;               // ID specijalne misije
    private int totalDamageDealt;           // Ukupna šteta naneta bosu

    // Brojači za specijalne zadatke (svaki ima max)
    private int shopPurchases;              // Kupovina u prodavnici (max 5) - 2 HP svaka
    private int bossHits;                   // Uspešan udarac u regularnoj borbi (max 10) - 2 HP svaki
    private int easyTasksCompleted;         // Veoma lak/lak/normalan/važan zadatak (max 10) - 1 HP (lak/normalan = 2)
    private int hardTasksCompleted;         // Težak/veoma težak zadatak (max 6) - 4 HP
    private boolean hasNoUnresolvedTasks;   // Bez nerešenih zadataka - 10 HP
    private Set<String> daysWithMessages;   // Dani kada je poslata poruka - 4 HP po danu

    // Konstruktor bez parametara (za Firestore)
    public UserMissionContribution() {
        this.daysWithMessages = new HashSet<>();
    }

    /**
     * Kreira novi doprinos korisnika u specijalnoj misiji
     */
    public UserMissionContribution(String userId, String missionId) {
        this.userId = userId;
        this.missionId = missionId;
        this.totalDamageDealt = 0;
        this.shopPurchases = 0;
        this.bossHits = 0;
        this.easyTasksCompleted = 0;
        this.hardTasksCompleted = 0;
        this.hasNoUnresolvedTasks = false;
        this.daysWithMessages = new HashSet<>();
    }

    /**
     * Puni konstruktor (za rekonstrukciju iz Firestore)
     */
    public UserMissionContribution(String firebaseUid, String userId, String missionId, int totalDamageDealt,
                                   int shopPurchases, int bossHits, int easyTasksCompleted, int hardTasksCompleted,
                                   boolean hasNoUnresolvedTasks, Set<String> daysWithMessages) {
        this.firebaseUid = firebaseUid;
        this.userId = userId;
        this.missionId = missionId;
        this.totalDamageDealt = totalDamageDealt;
        this.shopPurchases = shopPurchases;
        this.bossHits = bossHits;
        this.easyTasksCompleted = easyTasksCompleted;
        this.hardTasksCompleted = hardTasksCompleted;
        this.hasNoUnresolvedTasks = hasNoUnresolvedTasks;
        this.daysWithMessages = daysWithMessages != null ? daysWithMessages : new HashSet<>();
    }

    /**
     * Dodaje kupovinu u prodavnici (max 5)
     * @return Šteta naneta bosu (2 HP)
     */
    public int addShopPurchase() {
        if (shopPurchases < 5) {
            shopPurchases++;
            int damage = 2;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    /**
     * Dodaje uspešan udarac u regularnoj borbi (max 10)
     * @return Šteta naneta bosu (2 HP)
     */
    public int addBossHit() {
        if (bossHits < 10) {
            bossHits++;
            int damage = 2;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    /**
     * Dodaje laki zadatak (max 10 puta, lak/normalan se računa kao 2)
     * @param isEasyOrNormal Da li je zadatak lak ili normalan (računa se kao 2 puta)
     * @return Šteta naneta bosu (1 HP ili 2 HP)
     */
    public int addEasyTask(boolean isEasyOrNormal) {
        int timesToAdd = isEasyOrNormal ? 2 : 1;
        int damageDealt = 0;

        for (int i = 0; i < timesToAdd && easyTasksCompleted < 10; i++) {
            easyTasksCompleted++;
            damageDealt += 1;
        }

        totalDamageDealt += damageDealt;
        return damageDealt;
    }

    /**
     * Dodaje težak zadatak (max 6)
     * @return Šteta naneta bosu (4 HP)
     */
    public int addHardTask() {
        if (hardTasksCompleted < 6) {
            hardTasksCompleted++;
            int damage = 4;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    /**
     * Označava da korisnik nema nerešenih zadataka
     * @return Šteta naneta bosu (10 HP ako je prvi put)
     */
    public int markNoUnresolvedTasks() {
        if (!hasNoUnresolvedTasks) {
            hasNoUnresolvedTasks = true;
            int damage = 10;
            totalDamageDealt += damage;
            return damage;
        }
        return 0;
    }

    /**
     * Dodaje dan kada je poslata poruka (format: YYYYMMDD)
     * @param dayKey Dan u formatu YYYYMMDD
     * @return Šteta naneta bosu (4 HP ako je prvi put tog dana)
     */
    public int addMessageDay(String dayKey) {
        if (daysWithMessages.add(dayKey)) {
            int damage = 4;
            totalDamageDealt += damage;
            return damage;
        }
        return 0; // Već je poslao poruku danas
    }

    /**
     * Vraća ukupnu štetu koju korisnik može naneti (teorijski maksimum)
     * Max: (5*2) + (10*2) + (10*1) + (6*4) + 10 + (14*4) = 10 + 20 + 10 + 24 + 10 + 56 = 130 HP
     */
    public static int getMaxPossibleDamage() {
        return (5 * 2) + (10 * 2) + (10 * 1) + (6 * 4) + 10 + (14 * 4);
    }

    // Getteri i Setteri
    public String getFirebaseUid() {
        return firebaseUid;
    }

    public void setFirebaseUid(String firebaseUid) {
        this.firebaseUid = firebaseUid;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getMissionId() {
        return missionId;
    }

    public void setMissionId(String missionId) {
        this.missionId = missionId;
    }

    public int getTotalDamageDealt() {
        return totalDamageDealt;
    }

    public void setTotalDamageDealt(int totalDamageDealt) {
        this.totalDamageDealt = totalDamageDealt;
    }

    public int getShopPurchases() {
        return shopPurchases;
    }

    public void setShopPurchases(int shopPurchases) {
        this.shopPurchases = shopPurchases;
    }

    public int getBossHits() {
        return bossHits;
    }

    public void setBossHits(int bossHits) {
        this.bossHits = bossHits;
    }

    public int getEasyTasksCompleted() {
        return easyTasksCompleted;
    }

    public void setEasyTasksCompleted(int easyTasksCompleted) {
        this.easyTasksCompleted = easyTasksCompleted;
    }

    public int getHardTasksCompleted() {
        return hardTasksCompleted;
    }

    public void setHardTasksCompleted(int hardTasksCompleted) {
        this.hardTasksCompleted = hardTasksCompleted;
    }

    public boolean isHasNoUnresolvedTasks() {
        return hasNoUnresolvedTasks;
    }

    public void setHasNoUnresolvedTasks(boolean hasNoUnresolvedTasks) {
        this.hasNoUnresolvedTasks = hasNoUnresolvedTasks;
    }

    public Set<String> getDaysWithMessages() {
        return daysWithMessages;
    }

    public void setDaysWithMessages(Set<String> daysWithMessages) {
        this.daysWithMessages = daysWithMessages;
    }

    @Override
    public String toString() {
        return "UserMissionContribution{" +
                "userId='" + userId + '\'' +
                ", missionId='" + missionId + '\'' +
                ", totalDamage=" + totalDamageDealt +
                ", shops=" + shopPurchases +
                ", hits=" + bossHits +
                ", easyTasks=" + easyTasksCompleted +
                ", hardTasks=" + hardTasksCompleted +
                ", noUnresolved=" + hasNoUnresolvedTasks +
                ", messageDays=" + daysWithMessages.size() +
                '}';
    }
}
