package rs.ac.uns.ftn.mobileapp.services;

import android.content.Context;
import android.util.Log;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import rs.ac.uns.ftn.mobileapp.models.Boss;
import rs.ac.uns.ftn.mobileapp.models.BossBattle;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.BossRepository;
import rs.ac.uns.ftn.mobileapp.repositories.TaskOccurrenceRepository;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

/**
 * Service za Boss Battle logiku
 * Upravlja borbama sa bossevima, računanjem success rate-a po etapama i nagrada
 */
public class BossService {
    private static final String TAG = "BossService";

    private BossRepository bossRepository;
    private TaskOccurrenceRepository taskOccurrenceRepository;
    private Random random;

    // Drop rate konstante
    private static final double FULL_VICTORY_EQUIPMENT_DROP_CHANCE = 0.20; // 20%
    private static final double PARTIAL_VICTORY_EQUIPMENT_DROP_CHANCE = 0.10; // 10%
    private static final double CLOTHING_DROP_RATE = 0.95; // 95%
    private static final double WEAPON_DROP_RATE = 0.05; // 5%

    public BossService(Context context) {
        this.bossRepository = new BossRepository();
        this.taskOccurrenceRepository = new TaskOccurrenceRepository(context);
        this.random = new Random();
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

    /**
     * Računa ukupan PP korisnika
     * Za sada koristi samo base PP (powerPoints iz User modela)
     *
     * TODO: Dodati equipment bonuse kada kolega doradi tu logiku
     *
     * @param user Korisnik
     * @return Ukupan PP
     */
    public int calculateTotalPP(User user) {
        int basePP = user.getPowerPoints();
        Log.d(TAG, String.format("Total PP: %d (base only)", basePP));
        return basePP;
    }

    /**
     * Računa nagrade nakon borbe
     *
     * @param bossBattle Trenutna borba
     * @param boss Boss sa kojim se borilo
     */
    public void calculateRewards(BossBattle bossBattle, Boss boss) {
        int bossMaxHP = boss.getMaxHealthPoints();
        int bossCurrentHP = bossBattle.getBossCurrentHP();
        int baseCoins = boss.getBaseCoins();

        if (bossBattle.isBossDefeated()) {
            // Puna pobeda
            bossBattle.setStatus(BossBattle.BattleStatus.WON);
            bossBattle.setCoinsEarned(baseCoins);

            // 20% šansa za equipment drop
            if (random.nextDouble() < FULL_VICTORY_EQUIPMENT_DROP_CHANCE) {
                String droppedEquipmentId = generateEquipmentDrop();
                bossBattle.setEquipmentDropped(droppedEquipmentId);
                Log.d(TAG, "Equipment dropped: " + droppedEquipmentId);
            }

            Log.d(TAG, String.format("Full victory! Coins: %d", baseCoins));
        } else if (bossCurrentHP <= (bossMaxHP / 2)) {
            // Delimična pobeda (50%+ HP oduzeto)
            bossBattle.setStatus(BossBattle.BattleStatus.WON);
            int reducedCoins = baseCoins / 2;
            bossBattle.setCoinsEarned(reducedCoins);

            // 10% šansa za equipment drop
            if (random.nextDouble() < PARTIAL_VICTORY_EQUIPMENT_DROP_CHANCE) {
                String droppedEquipmentId = generateEquipmentDrop();
                bossBattle.setEquipmentDropped(droppedEquipmentId);
                Log.d(TAG, "Equipment dropped (partial victory): " + droppedEquipmentId);
            }

            Log.d(TAG, String.format("Partial victory! Coins: %d (50%% HP reduced)", reducedCoins));
        } else {
            // Poraz
            bossBattle.setStatus(BossBattle.BattleStatus.LOST);
            bossBattle.setCoinsEarned(0);
            Log.d(TAG, "Defeat! No rewards.");
        }

        bossBattle.setCompletedAt(System.currentTimeMillis());
    }

    /**
     * Generiše random equipment drop
     * 95% šansa za CLOTHING, 5% šansa za WEAPON
     *
     * @return Equipment ID
     */
    private String generateEquipmentDrop() {
        double roll = random.nextDouble();

        if (roll < WEAPON_DROP_RATE) {
            // 5% - Weapon
            List<Equipment> weapons = EquipmentFactory.getAllWeapons();
            if (!weapons.isEmpty()) {
                Equipment randomWeapon = weapons.get(random.nextInt(weapons.size()));
                return randomWeapon.getId();
            }
        }

        // 95% - Clothing
        List<Equipment> clothing = EquipmentFactory.getAllClothing();
        if (!clothing.isEmpty()) {
            Equipment randomClothing = clothing.get(random.nextInt(clothing.size()));
            return randomClothing.getId();
        }

        // Fallback (ne bi trebalo da se desi)
        return EquipmentFactory.CLOTHING_GLOVES;
    }

    /**
     * Kreira novu BossBattle instancu
     *
     * @param user Korisnik
     * @param boss Boss
     * @return Nova BossBattle instanca
     */
    public BossBattle createBossBattle(User user, Boss boss) {
        String battleId = UUID.randomUUID().toString();
        double successRate = calculateSuccessRate(user.getFirebaseUid(), user.getLevel());
        int totalPP = calculateTotalPP(user);

        BossBattle battle = new BossBattle(
                battleId,
                user.getFirebaseUid(),
                boss.getId(),
                boss.getMaxHealthPoints(),
                successRate,
                totalPP
        );

        Log.d(TAG, String.format("Boss battle created: Level %d, HP: %d, PP: %d, Success Rate: %.2f%%",
                boss.getLevel(), boss.getMaxHealthPoints(), totalPP, successRate * 100));

        return battle;
    }

    /**
     * Izvršava napad na bossa
     *
     * @param bossBattle Trenutna borba
     * @return true ako je napad uspeo, false ako je promašio
     */
    public boolean executeAttack(BossBattle bossBattle) {
        return bossBattle.performAttack();
    }

    /**
     * Proverava da li je borba završena nakon napada
     * Ako jeste, računa nagrade i postavlja status
     *
     * @param bossBattle Trenutna borba
     * @param boss Boss sa kojim se bori
     * @return true ako je borba završena, false ako još ima napada
     */
    public boolean checkBattleEnd(BossBattle bossBattle, Boss boss) {
        // Proveri da li je boss pobeđen
        if (bossBattle.isBossDefeated()) {
            calculateRewards(bossBattle, boss);
            return true;
        }

        // Proveri da li više nema napada
        if (!bossBattle.hasAttacksRemaining()) {
            calculateRewards(bossBattle, boss);
            return true;
        }

        // Borba još traje
        return false;
    }

    /**
     * Priprema bossa za borbu nakon level-up
     * Logika:
     * - Ako je boss.isDefeated == true → update bossa na user.level i postavi isDefeated = false
     * - Ako je boss.isDefeated == false → user mora da se bori sa istim bossom
     *
     * @param user Trenutni user
     * @param listener Callback
     */
    public void prepareBossForBattle(User user, OnBossPreparedListener listener) {
        String userId = user.getFirebaseUid();
        int userLevel = user.getLevel();

        // Dohvati trenutnog bossa
        bossRepository.getCurrentBoss(userId, new BossRepository.OnBossFetchedListener() {
            @Override
            public void onSuccess(Boss boss) {
                if (boss.isDefeated()) {
                    // Boss je pobeđen, update na novi level
                    bossRepository.updateBossToNewLevel(boss, userLevel, new BossRepository.OnBossUpdatedListener() {
                        @Override
                        public void onSuccess() {
                            // Dohvati ažuriranog bossa
                            bossRepository.getCurrentBoss(userId, new BossRepository.OnBossFetchedListener() {
                                @Override
                                public void onSuccess(Boss updatedBoss) {
                                    listener.onSuccess(updatedBoss);
                                }

                                @Override
                                public void onFailure(Exception e) {
                                    listener.onFailure(e);
                                }
                            });
                        }

                        @Override
                        public void onFailure(Exception e) {
                            listener.onFailure(e);
                        }
                    });
                } else {
                    // Boss nije pobeđen, user se bori sa njim ponovo
                    listener.onSuccess(boss);
                }
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Dohvata trenutnog bossa za korisnika (wrapper oko repository metode)
     */
    public void getCurrentBoss(String userId, OnBossFetchedListener listener) {
        bossRepository.getCurrentBoss(userId, new BossRepository.OnBossFetchedListener() {
            @Override
            public void onSuccess(Boss boss) {
                listener.onSuccess(boss);
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Listener interfejsi
     */
    public interface OnBossPreparedListener {
        void onSuccess(Boss boss);
        void onFailure(Exception e);
    }

    public interface OnBossFetchedListener {
        void onSuccess(Boss boss);
        void onFailure(Exception e);
    }

    public interface OnBattleCompletedListener {
        void onSuccess(BossBattle battle, Boss boss);
        void onFailure(Exception e);
    }
}
