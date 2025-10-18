package rs.ac.uns.ftn.mobileapp.models;

import rs.ac.uns.ftn.mobileapp.enums.BonusType;
import rs.ac.uns.ftn.mobileapp.enums.EquipmentType;

public class Equipment {

    private String id;
    private String name;
    private EquipmentType type;
    private String subType;         // PotionSubType, ClothingSubType, ili WeaponSubType (kao String za Firestore)
    private int bonusValue;         // Vrednost bonusa (npr. 20 za 20%, 10 za 10%)
    private BonusType bonusType;    // Tip bonusa
    private int price;              // Cena u novčićima
    private boolean isPermanent;    // Da li je efekat trajan
    private boolean isEquipped;     // Da li je trenutno aktivirana oprema
    private int drawableResId;      // Resource ID za sliku opreme

    // Za odeću - trajanje u borbama
    private int remainingUses;      // Broj preostalih korišćenja (za odeću: 2 borbe)

    // Empty constructor required for Firestore
    public Equipment() {
    }

    public Equipment(String id, String name, EquipmentType type, String subType,
                     int bonusValue, BonusType bonusType, int price, boolean isPermanent,
                     int drawableResId) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.subType = subType;
        this.bonusValue = bonusValue;
        this.bonusType = bonusType;
        this.price = price;
        this.isPermanent = isPermanent;
        this.isEquipped = false;
        this.drawableResId = drawableResId;
        this.remainingUses = type == EquipmentType.CLOTHING ? 2 : 0;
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

    public String getSubType() {
        return subType;
    }

    public void setSubType(String subType) {
        this.subType = subType;
    }

    public int getBonusValue() {
        return bonusValue;
    }

    public void setBonusValue(int bonusValue) {
        this.bonusValue = bonusValue;
    }

    public BonusType getBonusType() {
        return bonusType;
    }

    public void setBonusType(BonusType bonusType) {
        this.bonusType = bonusType;
    }

    public int getPrice() {
        return price;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public boolean isPermanent() {
        return isPermanent;
    }

    public void setPermanent(boolean permanent) {
        isPermanent = permanent;
    }

    public boolean isEquipped() {
        return isEquipped;
    }

    public void setEquipped(boolean equipped) {
        isEquipped = equipped;
    }

    public int getDrawableResId() {
        return drawableResId;
    }

    public void setDrawableResId(int drawableResId) {
        this.drawableResId = drawableResId;
    }

    public int getRemainingUses() {
        return remainingUses;
    }

    public void setRemainingUses(int remainingUses) {
        this.remainingUses = remainingUses;
    }

    // Helper methods

    /**
     * Decrements remaining uses for clothing items
     * @return true if item is still usable, false if depleted
     */
    public boolean decrementUses() {
        if (type == EquipmentType.CLOTHING && remainingUses > 0) {
            remainingUses--;
            return remainingUses > 0;
        }
        return true;
    }

    /**
     * Checks if equipment can be purchased (not weapons - they drop from bosses)
     */
    public boolean canBePurchased() {
        return type == EquipmentType.POTION || type == EquipmentType.CLOTHING;
    }

    @Override
    public String toString() {
        return name + " (" + type + ") +" + bonusValue + "% " + bonusType;
    }
}
