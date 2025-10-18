package rs.ac.uns.ftn.mobileapp.models;

/**
 * Represents a group of same equipment items with their count
 */
public class EquipmentGroup {
    private String equipmentId;     // ID template equipmenta
    private int quantity;           // Broj istih equipmenta
    private Equipment equipment;    // Template equipmenta iz EquipmentFactory

    public EquipmentGroup(String equipmentId, int quantity, Equipment equipment) {
        this.equipmentId = equipmentId;
        this.quantity = quantity;
        this.equipment = equipment;
    }

    public String getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(String equipmentId) {
        this.equipmentId = equipmentId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public void setEquipment(Equipment equipment) {
        this.equipment = equipment;
    }
}
