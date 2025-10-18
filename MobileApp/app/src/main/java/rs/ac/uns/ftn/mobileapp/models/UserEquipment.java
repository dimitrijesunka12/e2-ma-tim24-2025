package rs.ac.uns.ftn.mobileapp.models;

/**
 * Represents a specific equipment item in user's inventory
 */
public class UserEquipment {

    private String id;              // Unique ID ovog konkretnog itema u inventory-ju
    private String equipmentId;     // Reference na template iz EquipmentFactory
    private boolean isEquipped;     // Da li je trenutno aktiviran
    private int remainingUses;      // Broj preostalih korišćenja (za odeću: 2 borbe, za napitke: 1)
    private long acquiredAt;        // Timestamp kada je dobijen

    // Empty constructor required for Firestore
    public UserEquipment() {
    }

    public UserEquipment(String id, String equipmentId, boolean isEquipped, int remainingUses, long acquiredAt) {
        this.id = id;
        this.equipmentId = equipmentId;
        this.isEquipped = isEquipped;
        this.remainingUses = remainingUses;
        this.acquiredAt = acquiredAt;
    }

    public UserEquipment(String id, String equipmentId, int remainingUses) {
        this.id = id;
        this.equipmentId = equipmentId;
        this.isEquipped = false;
        this.remainingUses = remainingUses;
        this.acquiredAt = System.currentTimeMillis();
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(String equipmentId) {
        this.equipmentId = equipmentId;
    }

    public boolean isEquipped() {
        return isEquipped;
    }

    public void setEquipped(boolean equipped) {
        isEquipped = equipped;
    }

    public int getRemainingUses() {
        return remainingUses;
    }

    public void setRemainingUses(int remainingUses) {
        this.remainingUses = remainingUses;
    }

    public long getAcquiredAt() {
        return acquiredAt;
    }

    public void setAcquiredAt(long acquiredAt) {
        this.acquiredAt = acquiredAt;
    }

    /**
     * Decrements remaining uses
     * @return true if item is still usable, false if depleted
     */
    public boolean decrementUses() {
        if (remainingUses > 0) {
            remainingUses--;
            return remainingUses > 0;
        }
        return false;
    }

    @Override
    public String toString() {
        return "UserEquipment{" +
                "id='" + id + '\'' +
                ", equipmentId='" + equipmentId + '\'' +
                ", isEquipped=" + isEquipped +
                ", remainingUses=" + remainingUses +
                '}';
    }
}
