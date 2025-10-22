package rs.ac.uns.ftn.mobileapp.models;

import java.io.Serializable;
import java.util.List;

/**
 * Model koji čuva podatke o nagradama iz uspešno završene specijalne misije
 * Koristi se za prikaz rezultata korisniku
 */
public class MissionReward implements Serializable {
    private String userId;                // Firebase UID korisnika
    private String missionId;             // ID završene misije
    private int coinsEarned;              // Broj dobijenih coins (50% od narednog bosa)
    private List<Equipment> equipmentRewards; // Lista dobijenih equipment-a (napitak + odeća)

    public MissionReward() {
    }

    public MissionReward(String userId, String missionId, int coinsEarned, List<Equipment> equipmentRewards) {
        this.userId = userId;
        this.missionId = missionId;
        this.coinsEarned = coinsEarned;
        this.equipmentRewards = equipmentRewards;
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

    public int getCoinsEarned() {
        return coinsEarned;
    }

    public void setCoinsEarned(int coinsEarned) {
        this.coinsEarned = coinsEarned;
    }

    public List<Equipment> getEquipmentRewards() {
        return equipmentRewards;
    }

    public void setEquipmentRewards(List<Equipment> equipmentRewards) {
        this.equipmentRewards = equipmentRewards;
    }

    @Override
    public String toString() {
        return "MissionReward{" +
                "userId='" + userId + '\'' +
                ", missionId='" + missionId + '\'' +
                ", coinsEarned=" + coinsEarned +
                ", equipmentRewards=" + (equipmentRewards != null ? equipmentRewards.size() : 0) +
                '}';
    }
}
