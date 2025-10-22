package rs.ac.uns.ftn.mobileapp.models;

/**
 * Predstavlja bedž koji korisnik dobija nakon završetka specijalne misije.
 * Badge prikazuje koliko je specijalnih zadataka korisnik rešio u toj misiji.
 *
 * Svaka završena misija = jedan Badge
 * Broj zadataka određuje tip bedža (bronza/srebro/zlato)
 */
public class
Badge {
    private String firebaseUid;              // Firebase document ID
    private String userId;                   // Firebase UID korisnika
    private String missionId;                // ID specijalne misije
    private int specialTasksCompleted;       // Broj specijalnih zadataka rešenih u toj misiji
    private Long timestamp;                  // Timestamp kada je misija završena

    // Konstruktor bez parametara (za Firestore)
    public Badge() {
    }

    /**
     * Kreira novi badge za završenu misiju
     *
     * @param userId Firebase UID korisnika
     * @param missionId ID specijalne misije
     * @param specialTasksCompleted Broj specijalnih zadataka rešenih u misiji
     */
    public Badge(String userId, String missionId, int specialTasksCompleted) {
        this.userId = userId;
        this.missionId = missionId;
        this.specialTasksCompleted = specialTasksCompleted;
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * Puni konstruktor (za rekonstrukciju iz Firestore)
     */
    public Badge(String firebaseUid, String userId, String missionId, int specialTasksCompleted, Long timestamp) {
        this.firebaseUid = firebaseUid;
        this.userId = userId;
        this.missionId = missionId;
        this.specialTasksCompleted = specialTasksCompleted;
        this.timestamp = timestamp;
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

    public int getSpecialTasksCompleted() {
        return specialTasksCompleted;
    }

    public void setSpecialTasksCompleted(int specialTasksCompleted) {
        this.specialTasksCompleted = specialTasksCompleted;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return "Badge{" +
                "firebaseUid='" + firebaseUid + '\'' +
                ", userId='" + userId + '\'' +
                ", missionId='" + missionId + '\'' +
                ", specialTasksCompleted=" + specialTasksCompleted +
                ", timestamp=" + timestamp +
                '}';
    }
}
