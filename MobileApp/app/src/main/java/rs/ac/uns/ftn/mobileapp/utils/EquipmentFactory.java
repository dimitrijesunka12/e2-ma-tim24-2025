package rs.ac.uns.ftn.mobileapp.utils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.enums.BonusType;
import rs.ac.uns.ftn.mobileapp.enums.ClothingSubType;
import rs.ac.uns.ftn.mobileapp.enums.EquipmentType;
import rs.ac.uns.ftn.mobileapp.enums.PotionSubType;
import rs.ac.uns.ftn.mobileapp.enums.WeaponSubType;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.Boss;

/**
 * Factory class that defines all 10 equipment templates in the game
 */
public class EquipmentFactory {

    // Equipment IDs - konstante
    public static final String POTION_STRENGTH_20 = "potion_strength_20";
    public static final String POTION_STRENGTH_40 = "potion_strength_40";
    public static final String POTION_PERMANENT_5 = "potion_permanent_5";
    public static final String POTION_PERMANENT_10 = "potion_permanent_10";
    public static final String CLOTHING_GLOVES = "clothing_gloves";
    public static final String CLOTHING_SHIELD = "clothing_shield";
    public static final String CLOTHING_BOOTS = "clothing_boots";
    public static final String WEAPON_SWORD = "weapon_sword";
    public static final String WEAPON_BOW = "weapon_bow";

    private static Map<String, Equipment> equipmentTemplates;

    /**
     * Inicijalizuje sve equipment template-e
     */
    private static void initializeTemplates() {
        if (equipmentTemplates != null) {
            return;
        }

        equipmentTemplates = new HashMap<>();

        // NAPICI (4 komada)
        equipmentTemplates.put(POTION_STRENGTH_20, new Equipment(
                POTION_STRENGTH_20,
                "Napitak snage (+20%)",
                EquipmentType.POTION,
                PotionSubType.STRENGTH_20.name(),
                20,
                BonusType.PP_BOOST,
                0, // Cena će se računati dinamički
                false, // Jednokratan
                R.drawable.potion_strength_20
        ));

        equipmentTemplates.put(POTION_STRENGTH_40, new Equipment(
                POTION_STRENGTH_40,
                "Napitak snage (+40%)",
                EquipmentType.POTION,
                PotionSubType.STRENGTH_40.name(),
                40,
                BonusType.PP_BOOST,
                0, // Cena će se računati dinamički
                false, // Jednokratan
                R.drawable.potion_strength_40
        ));

        equipmentTemplates.put(POTION_PERMANENT_5, new Equipment(
                POTION_PERMANENT_5,
                "Napitak večne snage (+5%)",
                EquipmentType.POTION,
                PotionSubType.PERMANENT_5.name(),
                5,
                BonusType.PP_BOOST,
                0, // Cena će se računati dinamički
                true, // Trajan
                R.drawable.potion_permanent_5
        ));

        equipmentTemplates.put(POTION_PERMANENT_10, new Equipment(
                POTION_PERMANENT_10,
                "Napitak večne snage (+10%)",
                EquipmentType.POTION,
                PotionSubType.PERMANENT_10.name(),
                10,
                BonusType.PP_BOOST,
                0, // Cena će se računati dinamički
                true, // Trajan
                R.drawable.potion_permanent_10
        ));

        // ODEĆA (3 komada)
        equipmentTemplates.put(CLOTHING_GLOVES, new Equipment(
                CLOTHING_GLOVES,
                "Rukavice moći",
                EquipmentType.CLOTHING,
                ClothingSubType.GLOVES.name(),
                10,
                BonusType.PP_BOOST,
                0, // Cena će se računati dinamički
                false, // Traje 2 borbe
                R.drawable.equipment_gloves
        ));

        equipmentTemplates.put(CLOTHING_SHIELD, new Equipment(
                CLOTHING_SHIELD,
                "Štit odbrane",
                EquipmentType.CLOTHING,
                ClothingSubType.SHIELD.name(),
                10,
                BonusType.ATTACK_CHANCE,
                0, // Cena će se računati dinamički
                false, // Traje 2 borbe
                R.drawable.equipment_shield
        ));

        equipmentTemplates.put(CLOTHING_BOOTS, new Equipment(
                CLOTHING_BOOTS,
                "Čizme brzine",
                EquipmentType.CLOTHING,
                ClothingSubType.BOOTS.name(),
                40,
                BonusType.EXTRA_ATTACK,
                0, // Cena će se računati dinamički
                false, // Traje 2 borbe
                R.drawable.equipment_boots
        ));

        // ORUŽJE (2 komada) - NE MOŽE SE KUPITI, SAMO DOBITI OD BOSA
        equipmentTemplates.put(WEAPON_SWORD, new Equipment(
                WEAPON_SWORD,
                "Mač heroja",
                EquipmentType.WEAPON,
                WeaponSubType.SWORD.name(),
                5,
                BonusType.PP_BOOST,
                0, // Ne može se kupiti
                true, // Trajan
                R.drawable.equipment_sword
        ));

        equipmentTemplates.put(WEAPON_BOW, new Equipment(
                WEAPON_BOW,
                "Luk i strela",
                EquipmentType.WEAPON,
                WeaponSubType.BOW.name(),
                5,
                BonusType.COIN_BOOST,
                0, // Ne može se kupiti
                true, // Trajan
                R.drawable.equipment_bow
        ));
    }

    /**
     * Vraća equipment template po ID-ju
     */
    public static Equipment getEquipmentById(String equipmentId) {
        initializeTemplates();
        return equipmentTemplates.get(equipmentId);
    }

    /**
     * Vraća sve equipment template-e
     */
    public static List<Equipment> getAllEquipment() {
        initializeTemplates();
        return new ArrayList<>(equipmentTemplates.values());
    }

    /**
     * Vraća sve napitke
     */
    public static List<Equipment> getAllPotions() {
        initializeTemplates();
        List<Equipment> potions = new ArrayList<>();
        for (Equipment eq : equipmentTemplates.values()) {
            if (eq.getType() == EquipmentType.POTION) {
                potions.add(eq);
            }
        }
        return potions;
    }

    /**
     * Vraća svu odeću
     */
    public static List<Equipment> getAllClothing() {
        initializeTemplates();
        List<Equipment> clothing = new ArrayList<>();
        for (Equipment eq : equipmentTemplates.values()) {
            if (eq.getType() == EquipmentType.CLOTHING) {
                clothing.add(eq);
            }
        }
        return clothing;
    }

    /**
     * Vraća sva oružja
     */
    public static List<Equipment> getAllWeapons() {
        initializeTemplates();
        List<Equipment> weapons = new ArrayList<>();
        for (Equipment eq : equipmentTemplates.values()) {
            if (eq.getType() == EquipmentType.WEAPON) {
                weapons.add(eq);
            }
        }
        return weapons;
    }

    /**
     * Vraća sve equipmente koje je moguće kupiti u prodavnici
     * (napitke i odeću - bez oružja)
     */
    public static List<Equipment> getPurchasableEquipment() {
        initializeTemplates();
        List<Equipment> purchasable = new ArrayList<>();
        for (Equipment eq : equipmentTemplates.values()) {
            if (eq.canBePurchased()) {
                purchasable.add(eq);
            }
        }
        return purchasable;
    }

    /**
     * Izračunava cenu opreme na osnovu nivoa trenutnog bossa
     *
     * Logika:
     * - Ako boss nije kreiran (null) ili je boss level 1: cena je procenat od 200 (fiksno)
     * - Za boss level 2+: cena je procenat od nagrade za prethodni boss level (Boss.calculateBossCoins)
     *
     * Prema specifikaciji:
     * - Napitak +20% PP = 50% od nagrade
     * - Napitak +40% PP = 70% od nagrade
     * - Napitak trajni +5% = 200% od nagrade
     * - Napitak trajni +10% = 1000% od nagrade
     * - Rukavice = 60% od nagrade
     * - Štit = 60% od nagrade
     * - Čizme = 80% od nagrade
     * - Upgrade oružja = 60% od nagrade
     *
     * @param equipmentId ID opreme
     * @param bossLevel Trenutni nivo bossa za korisnika (može biti null ako boss nije kreiran)
     * @return Cena opreme
     */
    public static int calculatePrice(String equipmentId, Integer bossLevel) {
        // Za slučaj kada boss nije kreiran (user level 1) ili je boss level 1
        // koristimo fiksnu vrednost od 200
        int baseReward;
        if (bossLevel == null || bossLevel == 0 || bossLevel == 1) {
            baseReward = 200;
        } else {
            // Cena se računa na osnovu nagrade od prethodnog boss-a
            // npr. za boss level 3, gledamo nagradu za boss level 2
            baseReward = Boss.calculateBossCoins(bossLevel);
        }

        switch (equipmentId) {
            case POTION_STRENGTH_20:
                return (int) (baseReward * 0.5);
            case POTION_STRENGTH_40:
                return (int) (baseReward * 0.7);
            case POTION_PERMANENT_5:
                return baseReward * 2;
            case POTION_PERMANENT_10:
                return baseReward * 10;
            case CLOTHING_GLOVES:
            case CLOTHING_SHIELD:
                return (int) (baseReward * 0.6);
            case CLOTHING_BOOTS:
                return (int) (baseReward * 0.8);
            case WEAPON_SWORD:
            case WEAPON_BOW:
                // Upgrade oružja = 60% od nagrade
                return (int) (baseReward * 0.6);
            default:
                return 0;
        }
    }

    /**
     * Vraća broj korišćenja za dati equipment
     * - Napici: 1 korišćenje
     * - Odeća: 2 korišćenja (2 borbe)
     * - Oružje: neograničeno (vraća -1)
     */
    public static int getInitialUses(String equipmentId) {
        Equipment equipment = getEquipmentById(equipmentId);
        if (equipment == null) {
            return 0;
        }

        switch (equipment.getType()) {
            case POTION:
                return 1;
            case CLOTHING:
                return 2;
            case WEAPON:
                return -1; // Neograničeno
            default:
                return 0;
        }
    }

    /**
     * Filtrira jedinstvena oružja koja korisnik poseduje u inventaru
     * Ukoliko korisnik ima više istih oružja (npr. 2 mača), vraća samo jedan
     *
     * @param userInventory Lista UserEquipment objekata iz inventara korisnika
     * @return Lista jedinstvenih Equipment objekata (oružja) koja korisnik poseduje
     */
    public static List<Equipment> getUserWeapons(List<rs.ac.uns.ftn.mobileapp.models.UserEquipment> userInventory) {
        List<Equipment> userWeapons = new ArrayList<>();
        List<String> addedWeaponIds = new ArrayList<>(); // Za praćenje već dodanih oružja

        if (userInventory == null || userInventory.isEmpty()) {
            return userWeapons;
        }

        for (rs.ac.uns.ftn.mobileapp.models.UserEquipment userEquipment : userInventory) {
            Equipment equipment = getEquipmentById(userEquipment.getEquipmentId());

            // Dodaj samo ako je oružje i ako već nije dodato
            if (equipment != null && equipment.getType() == EquipmentType.WEAPON) {
                if (!addedWeaponIds.contains(equipment.getId())) {
                    userWeapons.add(equipment);
                    addedWeaponIds.add(equipment.getId());
                }
            }
        }

        return userWeapons;
    }
}
