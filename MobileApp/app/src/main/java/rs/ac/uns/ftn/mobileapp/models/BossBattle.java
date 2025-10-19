
package rs.ac.uns.ftn.mobileapp.models;

import java.util.ArrayList;
import java.util.List;

/**
 * Predstavlja trenutno stanje borbe sa bosom
 * Koristi se za praćenje HP-a, napada i rezultata borbe
 */
public class BossBattle {
    private String id;              // Unique ID ove borbe
    private String userId;          // Firebase UID korisnika
    private String bossId;          // ID bossa sa kojim se bori
    private int bossCurrentHP;      // Trenutni HP bossa
    private int attacksUsed;        // Broj iskorišćenih napada
    private int attacksRemaining;   // Preostali napadi
    private int initialAttacks;     // Početni broj napada (može biti više od 5 sa EXTRA_ATTACK bonusom)
    private double successRate;     // Šansa za uspešan napad (0.0 - 1.0)
    private int playerPP;           // PP igrača (sa equipmentom)
    private BattleStatus status;    // Status borbe
    private long startedAt;         // Timestamp početka borbe
    private long completedAt;       // Timestamp završetka borbe

    // Equipped oprema za prikaz tokom borbe
    private List<String> equippedItemIds; // Lista equipped opreme

    // Coin multiplier za nagrade (1.0 = default, 1.05 = +5%, itd.)
    private double coinMultiplier;  // Množilac za coin nagrade (iz COIN_BOOST equipmenta)

    // Rezultat borbe
    private int coinsEarned;        // Broj osvojenih novčića
    private String equipmentDropped; // ID opreme koja je dropovana (null ako nije)

    public enum BattleStatus {
        IN_PROGRESS,    // Borba u toku
        WON,            // Pobeda - boss poražen
        LOST            // Poraz - boss nije poražen nakon 5 napada
    }

    // Konstruktor bez parametara (za Firestore)
    public BossBattle() {
        this.equippedItemIds = new ArrayList<>();
        this.coinMultiplier = 1.0; // Default
    }

    // Konstruktor za novu borbu
    public BossBattle(String id, String userId, String bossId, int bossMaxHP,
                      double successRate, int playerPP, int attacksRemaining) {
        this.id = id;
        this.userId = userId;
        this.bossId = bossId;
        this.bossCurrentHP = bossMaxHP;
        this.attacksUsed = 0;
        this.attacksRemaining = attacksRemaining;
        this.initialAttacks = attacksRemaining; // Sačuvaj početni broj napada
        this.successRate = successRate;
        this.playerPP = playerPP;
        this.status = BattleStatus.IN_PROGRESS;
        this.startedAt = System.currentTimeMillis();
        this.completedAt = 0;
        this.coinsEarned = 0;
        this.equipmentDropped = null;
        this.equippedItemIds = new ArrayList<>();
        this.coinMultiplier = 1.0; // Default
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

    public String getBossId() {
        return bossId;
    }

    public void setBossId(String bossId) {
        this.bossId = bossId;
    }

    public int getBossCurrentHP() {
        return bossCurrentHP;
    }

    public void setBossCurrentHP(int bossCurrentHP) {
        this.bossCurrentHP = bossCurrentHP;
    }

    public int getAttacksUsed() {
        return attacksUsed;
    }

    public void setAttacksUsed(int attacksUsed) {
        this.attacksUsed = attacksUsed;
    }

    public int getAttacksRemaining() {
        return attacksRemaining;
    }

    public void setAttacksRemaining(int attacksRemaining) {
        this.attacksRemaining = attacksRemaining;
    }

    public int getInitialAttacks() {
        return initialAttacks;
    }

    public void setInitialAttacks(int initialAttacks) {
        this.initialAttacks = initialAttacks;
    }

    public double getSuccessRate() {
        return successRate;
    }

    public void setSuccessRate(double successRate) {
        this.successRate = successRate;
    }

    public int getPlayerPP() {
        return playerPP;
    }

    public void setPlayerPP(int playerPP) {
        this.playerPP = playerPP;
    }

    public BattleStatus getStatus() {
        return status;
    }

    public void setStatus(BattleStatus status) {
        this.status = status;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(long startedAt) {
        this.startedAt = startedAt;
    }

    public long getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(long completedAt) {
        this.completedAt = completedAt;
    }

    public int getCoinsEarned() {
        return coinsEarned;
    }

    public void setCoinsEarned(int coinsEarned) {
        this.coinsEarned = coinsEarned;
    }

    public String getEquipmentDropped() {
        return equipmentDropped;
    }

    public void setEquipmentDropped(String equipmentDropped) {
        this.equipmentDropped = equipmentDropped;
    }

    public List<String> getEquippedItems() {
        return equippedItemIds;
    }

    public void setEquippedItems(List<String> equippedItems) {
        this.equippedItemIds = equippedItems != null ? equippedItems : new ArrayList<>();
    }

    public double getCoinMultiplier() {
        return coinMultiplier;
    }

    public void setCoinMultiplier(double coinMultiplier) {
        this.coinMultiplier = coinMultiplier;
    }

    /**
     * Proverava da li je boss pobeđen
     */
    public boolean isBossDefeated() {
        return bossCurrentHP <= 0;
    }

    /**
     * Proverava da li ima još napada
     */
    public boolean hasAttacksRemaining() {
        return attacksRemaining > 0;
    }

    /**
     * Izvršava napad
     * @return true ako je napad uspeo, false ako je promašio
     */
    public boolean performAttack() {
        if (!hasAttacksRemaining()) {
            return false;
        }

        attacksUsed++;
        attacksRemaining--;

        // RNG za uspešnost napada
        double randomValue = Math.random();
        boolean attackSuccess = randomValue < successRate;

        if (attackSuccess) {
            bossCurrentHP = Math.max(0, bossCurrentHP - playerPP);
        }

        return attackSuccess;
    }

    @Override
    public String toString() {
        return "BossBattle{" +
                "id='" + id + '\'' +
                ", bossId='" + bossId + '\'' +
                ", bossCurrentHP=" + bossCurrentHP +
                ", attacksRemaining=" + attacksRemaining +
                ", successRate=" + (int)(successRate * 100) + "%" +
                ", status=" + status +
                '}';
    }
}
