package rs.ac.uns.ftn.mobileapp.models;

public class Equipment {

    public enum EquipmentType {
        POTION,     // Napitak
        CLOTHING,   // Odeća
        WEAPON      // Oružje
    }

    private String id;
    private String name;
    private EquipmentType type;
    private int bonusValue;
    private boolean isEquipped; // Da li je trenutno korišćena oprema

    // Empty constructor required for Firestore
    public Equipment() {
    }

    public Equipment(String id, String name, EquipmentType type, int bonusValue, boolean isEquipped) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.bonusValue = bonusValue;
        this.isEquipped = isEquipped;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public EquipmentType getType() {
        return type;
    }

    public void setType(EquipmentType type) {
        this.type = type;
    }

    public int getBonusValue() {
        return bonusValue;
    }

    public void setBonusValue(int bonusValue) {
        this.bonusValue = bonusValue;
    }

    public boolean isEquipped() {
        return isEquipped;
    }

    public void setEquipped(boolean equipped) {
        isEquipped = equipped;
    }

    @Override
    public String toString() {
        return name + " (" + type + ") +" + bonusValue;
    }
}
