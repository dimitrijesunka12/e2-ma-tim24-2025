package rs.ac.uns.ftn.mobileapp.services;

import android.content.Context;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import rs.ac.uns.ftn.mobileapp.enums.BonusType;
import rs.ac.uns.ftn.mobileapp.models.Boss;
import rs.ac.uns.ftn.mobileapp.models.BossBattle;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.TaskOccurrenceRepository;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

/**
 * Service za kreiranje i inicijalizaciju Boss Battle-a
 * Upravlja logikom primene equipment bonusa i kreiranja battle instance-a
 */
public class BossBattleService {
    private static final String TAG = "BossBattleService";
    private TaskOccurrenceRepository taskOccurrenceRepository;
    private Random random;

    public BossBattleService(Context context) {
        this.taskOccurrenceRepository = new TaskOccurrenceRepository(context);
        this.random = new Random();
    }

    /**
     * Kreira novu BossBattle instancu sa primenjenim equipment bonusima
     *
     * @param user Korisnik
     * @param boss Boss
     * @param equippedEquipmentIds Lista ID-eva equipped opreme sa kojom korisnik ulazi u borbu
     * @return Nova BossBattle instanca
     */
    public BossBattle createBossBattle(User user, Boss boss, List<String> equippedEquipmentIds) {
        String battleId = UUID.randomUUID().toString();

        // Osnovni success rate iz task completion ratio (za trenutnu etapu)
        double baseSuccessRate = calculateSuccessRate(user);

        // Osnovni PP iz user profila + equipment bonusi
        int finalPP = calculateTotalPP(user, equippedEquipmentIds);

        // Success rate sa equipment bonusima (ATTACK_CHANCE)
        double finalSuccessRate = calculateSuccessRateWithBonuses(baseSuccessRate, equippedEquipmentIds);

        // Broj napada sa EXTRA_ATTACK bonusima
        int attacksCount = calculateExtraAttacks(equippedEquipmentIds);

        // Coin multiplier sa COIN_BOOST bonusima (luk)
        double coinMultiplier = calculateCoinMultiplier(equippedEquipmentIds);

        Log.d(TAG, String.format("Creating battle with %d equipped items",
                equippedEquipmentIds != null ? equippedEquipmentIds.size() : 0));

        // TODO: Iterirati kroz equippedEquipmentIds i primeniti ostale bonuse
        // Za svaki equipmentId:
        // - Equipment equipment = EquipmentFactory.getEquipmentById(equipmentId)
        // - Switch po equipment.getBonusType():
        //   - ATTACK_CHANCE: finalSuccessRate += (bonusValue / 100.0)
        //   - EXTRA_ATTACK: attacksCount += bonusValue
        //   - COIN_BOOST: čuvati za kasnije pri nagradi

        BossBattle battle = new BossBattle(
                battleId,
                user.getFirebaseUid(),
                boss.getId(),
                boss.getMaxHealthPoints(),
                finalSuccessRate,
                finalPP,
                attacksCount
        );

        // Postavi equipped items i coin multiplier
        battle.setEquippedItems(equippedEquipmentIds);
        battle.setCoinMultiplier(coinMultiplier);

        return battle;
    }
    /**
     * Računa ukupan PP korisnika sa equipment bonusima
     * Primenjuje PP_BOOST bonuse iz equipped opreme
     *
     * @param user Korisnik
     * @param equippedEquipmentIds Lista ID-eva equipped opreme
     * @return Ukupan PP sa bonusima
     */
    private int calculateTotalPP(User user, List<String> equippedEquipmentIds) {
        int basePP = user.getPowerPoints();
        int totalPPBonus = 0;

        if (equippedEquipmentIds != null && !equippedEquipmentIds.isEmpty()) {
            for (String equipmentId : equippedEquipmentIds) {
                Equipment equipment = EquipmentFactory.getEquipmentById(equipmentId);

                if (equipment != null && equipment.getBonusType() == BonusType.PP_BOOST) {
                    // Primeni PP_BOOST bonus
                    // bonusValue je procenat (npr. 20 za +20%)
                    int bonusAmount = (basePP * equipment.getBonusValue()) / 100;
                    totalPPBonus += bonusAmount;
                }
            }
        }
        return basePP + totalPPBonus;
    }

    /**
     * Računa success rate sa equipment bonusima
     * Primenjuje ATTACK_CHANCE bonuse iz equipped opreme
     * Bonusi se sabiraju ako ima više equipmenta sa istim bonusom
     *
     * @param baseSuccessRate Osnovni success rate (0.0 - 1.0)
     * @param equippedEquipmentIds Lista ID-eva equipped opreme
     * @return Success rate sa bonusima (0.0 - 1.0, maksimalno 1.0)
     */
    private double calculateSuccessRateWithBonuses(double baseSuccessRate, List<String> equippedEquipmentIds) {
        double totalSuccessRateBonus = 0.0;

        if (equippedEquipmentIds != null && !equippedEquipmentIds.isEmpty()) {
            for (String equipmentId : equippedEquipmentIds) {
                Equipment equipment = EquipmentFactory.getEquipmentById(equipmentId);

                if (equipment != null && equipment.getBonusType() == BonusType.ATTACK_CHANCE) {
                    // Primeni ATTACK_CHANCE bonus
                    // bonusValue je procenat (npr. 10 za +10%)
                    // Konvertujemo u decimalni broj (10% = 0.10)
                    double bonusAmount = equipment.getBonusValue() / 100.0;
                    totalSuccessRateBonus += bonusAmount;

                    Log.d(TAG, String.format("Equipment '%s' adds +%d%% Attack Chance (+%.2f)",
                            equipment.getName(), equipment.getBonusValue(), bonusAmount));
                }
            }
        }
        double finalSuccessRate = baseSuccessRate + totalSuccessRateBonus;

        if (finalSuccessRate > 1.0) {
            finalSuccessRate = 1.0;
        }
        return finalSuccessRate;
    }

    /**
     * Računa ukupan broj napada sa EXTRA_ATTACK bonusima
     * Za svaki equipment sa EXTRA_ATTACK, vrši se RNG roll da li se dobija dodatni napad
     * Ako imaš 2 para čizmi, imaš 2 pokušaja (roll-a) sa po 40% šanse
     *
     * @param equippedEquipmentIds Lista ID-eva equipped opreme
     * @return Ukupan broj napada (default 5 + dodatni)
     */
    private int calculateExtraAttacks(List<String> equippedEquipmentIds) {
        int baseAttacks = 5;  // Default broj napada
        int extraAttacks = 0;

        if (equippedEquipmentIds != null && !equippedEquipmentIds.isEmpty()) {
            for (String equipmentId : equippedEquipmentIds) {
                Equipment equipment = EquipmentFactory.getEquipmentById(equipmentId);

                if (equipment != null && equipment.getBonusType() == BonusType.EXTRA_ATTACK) {
                    // RNG roll za dodatni napad
                    // bonusValue je procenat šanse (npr. 40 za 40%)
                    int chancePercent = equipment.getBonusValue();
                    int roll = random.nextInt(100); // 0-99

                    if (roll < chancePercent) {
                        // Uspešan roll - dobija se dodatni napad
                        extraAttacks++;
                        Log.d(TAG, String.format("Equipment '%s' grants extra attack! (rolled %d, needed < %d)",
                                equipment.getName(), roll, chancePercent));
                    } else {
                        // Neuspešan roll
                        Log.d(TAG, String.format("Equipment '%s' did not grant extra attack (rolled %d, needed < %d)",
                                equipment.getName(), roll, chancePercent));
                    }
                }
            }
        }

        int totalAttacks = baseAttacks + extraAttacks;
        Log.d(TAG, String.format("Total Attacks: %d (base: %d, extra: +%d)",
                totalAttacks, baseAttacks, extraAttacks));

        return totalAttacks;
    }

    /**
     * Računa coin multiplier na osnovu COIN_BOOST equipmenta (luk)
     * Svaki luk dodaje +5% na coin nagrade
     *
     * Formula:
     * - 0 lukova: 1.0 (100% - default)
     * - 1 luk:    1.05 (105% - +5%)
     * - 2 luka:   1.10 (110% - +10%)
     * - 3 luka:   1.15 (115% - +15%)
     * itd.
     *
     * @param equippedEquipmentIds Lista ID-eva equipped opreme
     * @return Coin multiplier (1.0 = default, 1.05 = +5%, itd.)
     */
    private double calculateCoinMultiplier(List<String> equippedEquipmentIds) {
        double baseCoinMultiplier = 1.0;  // Default (100%)
        int coinBoostCount = 0;

        if (equippedEquipmentIds != null && !equippedEquipmentIds.isEmpty()) {
            for (String equipmentId : equippedEquipmentIds) {
                Equipment equipment = EquipmentFactory.getEquipmentById(equipmentId);

                if (equipment != null && equipment.getBonusType() == BonusType.COIN_BOOST) {
                    // Broji koliko COIN_BOOST equipmenta ima (lukova)
                    coinBoostCount++;
                    Log.d(TAG, String.format("Equipment '%s' adds coin boost", equipment.getName()));
                }
            }
        }

        // Svaki luk dodaje +5% (0.05)
        double coinMultiplier = baseCoinMultiplier + (coinBoostCount * 0.05);

        Log.d(TAG, String.format("Coin Multiplier: %.2fx (bow count: %d)",
                coinMultiplier, coinBoostCount));

        return coinMultiplier;
    }

    /**
     * Računa success rate korisnika za trenutnu etapu
     *
     * Etapa = vremenski period između dva nivoa (od levelStartTimestamp do sada)
     * Gleda taskove završene NAKON levelStartTimestamp
     *
     * Formula:
     * successRate = DONE taskova sa isIncludedInUserXp=true za etapu / ukupno taskova za etapu
     *
     * Ukupno taskova = DONE + NOT_DONE + ACTIVE (ignoriše PAUSED, CANCELED, DELETED)
     *
     * @param user User objekat sa firebaseUid i levelStartTimestamp
     * @return Success rate kao decimalni broj (0.0 - 1.0)
     */
    public double calculateSuccessRate(User user) {
        // Za level 1, nema prethodne etape, koristimo default
        if (user.getLevel() == 1) {
            Log.d(TAG, "User is level 1, no previous etapa. Using default 50% success rate.");
            return 0.5;
        }

        // Broj uspešnih taskova (DONE sa isIncludedInUserXp=true) za etapu
        int successfulTasks = taskOccurrenceRepository.countSuccessfulTasksForEtapa(
                user.getFirebaseUid(),
                user.getLevelStartTimestamp()
        );

        // Ukupan broj taskova (DONE + NOT_DONE + ACTIVE) za etapu
        int totalTasks = taskOccurrenceRepository.countTotalTasksForEtapa(
                user.getFirebaseUid(),
                user.getLevelStartTimestamp()
        );

        if (totalTasks == 0) {
            // Ako nema taskova za tu etapu, daj default 50% šansu
            Log.d(TAG, String.format("No tasks found for etapa (level %d). Using default 50%% success rate.",
                    user.getLevel()));
            return 0.5;
        }

        double successRate = (double) successfulTasks / totalTasks;
        Log.d(TAG, String.format("Success rate for user %s (level %d): %.2f%% (%d/%d)",
                user.getFirebaseUid(), user.getLevel(), successRate * 100, successfulTasks, totalTasks));

        return successRate;
    }
}
