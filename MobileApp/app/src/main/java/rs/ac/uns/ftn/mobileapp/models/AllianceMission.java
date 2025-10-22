package rs.ac.uns.ftn.mobileapp.models;

import java.util.Calendar;

/**
 * Predstavlja specijalnu misiju za savez.
 * Specijalna misija traje 2 nedelje i ima zajedničkog bossa sa HP = 100 * broj članova saveza.
 * Savez može imati samo jednu aktivnu specijalnu misiju u jednom trenutku.
 */
public class AllianceMission {
    private String firebaseUid;         // Firestore document ID
    private String allianceId;          // ID saveza koji je pokrenuo misiju
    private int bossMaxHP;              // Maksimalni HP bossa (100 * broj članova)
    private int bossCurrentHP;          // Trenutni HP bossa
    private Long startTimestamp;        // Timestamp početka misije
    private Long endTimestamp;          // Timestamp kraja misije (2 nedelje od starta)
    private Long bossDefeatedAt;        // Timestamp kada je boss poražen (null ako nije)
    private boolean isCompleted;        // Da li je misija završena (boss pobedjen)
    private boolean isActive;           // Da li je misija još uvek aktivna (nije istekao rok)
    private boolean isFinalized;        // Da li je misija finalizovana (nagrade dodeljene)
    private int memberCount;            // Broj članova saveza u trenutku pokretanja

    // Konstruktor bez parametara (za Firestore)
    public AllianceMission() {
    }

    /**
     * Kreira novu specijalnu misiju za savez
     * @param allianceId ID saveza
     * @param memberCount Broj članova saveza
     */
    public AllianceMission(String allianceId, int memberCount) {
        this.allianceId = allianceId;
        this.memberCount = memberCount;
        this.bossMaxHP = 100 * memberCount;
        this.bossCurrentHP = this.bossMaxHP;
        this.startTimestamp = System.currentTimeMillis();
        this.endTimestamp = calculateEndTimestamp(this.startTimestamp);
        this.isCompleted = false;
        this.isActive = true;
        this.isFinalized = false;
    }

    /**
     * Konstruktor sa svim parametrima (za rekonstrukciju iz Firestore)
     */
    public AllianceMission(String firebaseUid, String allianceId, int bossMaxHP, int bossCurrentHP,
                          Long startTimestamp, Long endTimestamp, Long bossDefeatedAt, boolean isCompleted,
                          boolean isActive, boolean isFinalized, int memberCount) {
        this.firebaseUid = firebaseUid;
        this.allianceId = allianceId;
        this.bossMaxHP = bossMaxHP;
        this.bossCurrentHP = bossCurrentHP;
        this.startTimestamp = startTimestamp;
        this.endTimestamp = endTimestamp;
        this.bossDefeatedAt = bossDefeatedAt;
        this.isCompleted = isCompleted;
        this.isActive = isActive;
        this.isFinalized = isFinalized;
        this.memberCount = memberCount;
    }

    /**
     * Kalkuliše timestamp kraja misije (2 nedelje od starta)
     */
    private Long calculateEndTimestamp(Long startTime) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(startTime);
        cal.add(Calendar.WEEK_OF_YEAR, 2);
        return cal.getTimeInMillis();
    }

    /**
     * Proverava da li je misija istekla
     */
    public boolean hasExpired() {
        return System.currentTimeMillis() > endTimestamp;
    }

    /**
     * Nanosi štetu bosu
     * @param damage Količina štete
     * @return true ako je boss poražen, false inače
     */
    public boolean dealDamage(int damage) {
        this.bossCurrentHP = Math.max(0, this.bossCurrentHP - damage);
        if (this.bossCurrentHP == 0 && !this.isCompleted) {
            this.isCompleted = true;
            this.bossDefeatedAt = System.currentTimeMillis();
            return true;
        }
        return false;
    }

    /**
     * Vraća procenat HP-a koji je preostao
     */
    public double getHealthPercentage() {
        return (double) bossCurrentHP / bossMaxHP * 100.0;
    }

    // Getteri i Setteri
    public String getFirebaseUid() {
        return firebaseUid;
    }

    public void setFirebaseUid(String firebaseUid) {
        this.firebaseUid = firebaseUid;
    }

    public String getAllianceId() {
        return allianceId;
    }

    public void setAllianceId(String allianceId) {
        this.allianceId = allianceId;
    }

    public int getBossMaxHP() {
        return bossMaxHP;
    }

    public void setBossMaxHP(int bossMaxHP) {
        this.bossMaxHP = bossMaxHP;
    }

    public int getBossCurrentHP() {
        return bossCurrentHP;
    }

    public void setBossCurrentHP(int bossCurrentHP) {
        this.bossCurrentHP = bossCurrentHP;
    }

    public Long getStartTimestamp() {
        return startTimestamp;
    }

    public void setStartTimestamp(Long startTimestamp) {
        this.startTimestamp = startTimestamp;
    }

    public Long getEndTimestamp() {
        return endTimestamp;
    }

    public void setEndTimestamp(Long endTimestamp) {
        this.endTimestamp = endTimestamp;
    }

    public Long getBossDefeatedAt() {
        return bossDefeatedAt;
    }

    public void setBossDefeatedAt(Long bossDefeatedAt) {
        this.bossDefeatedAt = bossDefeatedAt;
    }

    public boolean isCompleted() {
        return isCompleted;
    }

    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public boolean isFinalized() {
        return isFinalized;
    }

    public void setFinalized(boolean finalized) {
        isFinalized = finalized;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    @Override
    public String toString() {
        return "AllianceMission{" +
                "firebaseUid='" + firebaseUid + '\'' +
                ", allianceId='" + allianceId + '\'' +
                ", bossHP=" + bossCurrentHP + "/" + bossMaxHP +
                ", isCompleted=" + isCompleted +
                ", isActive=" + isActive +
                ", memberCount=" + memberCount +
                '}';
    }
}
