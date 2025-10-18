package rs.ac.uns.ftn.mobileapp.services;

import android.content.Context;
import android.util.Log;

import java.util.List;
import java.util.UUID;

import rs.ac.uns.ftn.mobileapp.models.Boss;
import rs.ac.uns.ftn.mobileapp.models.BossBattle;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.repositories.TaskOccurrenceRepository;

/**
 * Service za kreiranje i inicijalizaciju Boss Battle-a
 * Upravlja logikom primene equipment bonusa i kreiranja battle instance-a
 */
public class BossBattleService {
    private static final String TAG = "BossBattleService";
    private TaskOccurrenceRepository taskOccurrenceRepository;
    public BossBattleService(Context context) {
        this.taskOccurrenceRepository = new TaskOccurrenceRepository(context);
    }

    /**
     * Kreira novu BossBattle instancu sa primenjenim equipment bonusima
     *
     * @param user Korisnik
     * @param boss Boss
     * @param equippedItems Lista equipped items sa kojima korisnik ulazi u borbu
     * @return Nova BossBattle instanca
     */
    public BossBattle createBossBattle(User user, Boss boss, List<UserEquipment> equippedItems) {
        String battleId = UUID.randomUUID().toString();

        // Osnovni success rate iz task completion ratio
        double baseSuccessRate = calculateSuccessRate(user.getFirebaseUid(), user.getLevel());

        // Osnovni PP iz user profila
        int basePP = calculateTotalPP(user);

        // TODO: Primeniti equipment bonuse
        // Za sada samo koristimo base vrednosti
        double finalSuccessRate = baseSuccessRate;
        int finalPP = basePP;
        int attacksCount = 5; // Default broj napada

        Log.d(TAG, String.format("Creating battle with %d equipped items",
                equippedItems != null ? equippedItems.size() : 0));
        Log.d(TAG, String.format("Base stats - PP: %d, Success Rate: %.2f%%",
                basePP, baseSuccessRate * 100));

        // TODO: Iterirati kroz equippedItems i primeniti bonuse
        // Primeri:
        // - PP_BOOST: finalPP += (basePP * bonusValue / 100)
        // - ATTACK_CHANCE: finalSuccessRate += (bonusValue / 100.0)
        // - EXTRA_ATTACK: attacksCount += bonusValue
        // - COIN_BOOST: čuvati za kasnije pri nagradi

        BossBattle battle = new BossBattle(
                battleId,
                user.getFirebaseUid(),
                boss.getId(),
                boss.getMaxHealthPoints(),
                finalSuccessRate,
                finalPP,
                attacksCount
        );

        Log.d(TAG, String.format("Boss battle created: Level %d, HP: %d, PP: %d, Success Rate: %.2f%%",
                boss.getLevel(), boss.getMaxHealthPoints(), finalPP, finalSuccessRate * 100));

        return battle;
    }
    /**
     * Računa ukupan PP korisnika
     * Za sada koristi samo base PP (powerPoints iz User modela)
     *
     * TODO: Dodati equipment bonuse kada kolega doradi tu logiku
     *
     * @param user Korisnik
     * @return Ukupan PP
     */
    private int calculateTotalPP(User user) {
        int basePP = user.getPowerPoints();
        Log.d(TAG, String.format("Total PP: %d (base only)", basePP));
        return basePP;
    }
    /**
     * Računa success rate korisnika za trenutnu etapu
     *
     * Etapa = vremenski period između dva nivoa
     * Gleda se taskove kreirane dok je user bio na prethodnom nivou (user.level - 1)
     *
     * Formula:
     * successRate = DONE taskova sa isIncludedInUserXp=true za etapu / ukupno taskova za etapu
     *
     * Ukupno taskova = DONE + NOT_DONE + ACTIVE (ignoriše PAUSED, CANCELED, DELETED)
     *
     * @param firebaseUid Firebase UID korisnika
     * @param currentUserLevel Trenutni user level
     * @return Success rate kao decimalni broj (0.0 - 1.0)
     */
    public double calculateSuccessRate(String firebaseUid, int currentUserLevel) {
        // Etapa je prethodni nivo (user level - 1)
        int etapaLevel = currentUserLevel - 1;

        // Za level 1, nema prethodne etape, koristimo default
        if (etapaLevel < 1) {
            Log.d(TAG, "User is level 1, no previous etapa. Using default 50% success rate.");
            return 0.5;
        }

        // Broj uspešnih taskova (DONE sa isIncludedInUserXp=true) za etapu
        int successfulTasks = taskOccurrenceRepository.countSuccessfulTasksForEtapa(firebaseUid, etapaLevel);

        // Ukupan broj taskova (DONE + NOT_DONE + ACTIVE) za etapu
        int totalTasks = taskOccurrenceRepository.countTotalTasksForEtapa(firebaseUid, etapaLevel);

        if (totalTasks == 0) {
            // Ako nema taskova za tu etapu, daj default 50% šansu
            Log.d(TAG, String.format("No tasks found for etapa (level %d). Using default 50%% success rate.", etapaLevel));
            return 0.5;
        }

        double successRate = (double) successfulTasks / totalTasks;
        Log.d(TAG, String.format("Success rate for user %s (etapa level %d): %.2f%% (%d/%d)",
                firebaseUid, etapaLevel, successRate * 100, successfulTasks, totalTasks));

        return successRate;
    }
}
