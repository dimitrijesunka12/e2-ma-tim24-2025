package rs.ac.uns.ftn.mobileapp.services;

import android.content.Context;
import android.util.Log;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.Boss;
import rs.ac.uns.ftn.mobileapp.models.BossBattle;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.BossRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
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
    private FirestoreUserRepository firestoreUserRepository;
    private AllianceMissionService allianceMissionService;
    private Random random;

    // Drop rate konstante
    private static final double FULL_VICTORY_EQUIPMENT_DROP_CHANCE = 1; // 20%
    private static final double PARTIAL_VICTORY_EQUIPMENT_DROP_CHANCE = 0.10; // 10%
    private static final double CLOTHING_DROP_RATE = 0.95; // 95%
    private static final double WEAPON_DROP_RATE = 1; // 5%

    public BossService(Context context) {
        this.bossRepository = new BossRepository();
        this.taskOccurrenceRepository = new TaskOccurrenceRepository(context);
        this.firestoreUserRepository = new FirestoreUserRepository();
        this.allianceMissionService = new AllianceMissionService();
        this.random = new Random();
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
     * Izvršava napad na bossa
     *
     * @param bossBattle Trenutna borba
     * @return true ako je napad uspeo, false ako je promašio
     */
    public boolean executeAttack(BossBattle bossBattle) {
        boolean attackSuccess = bossBattle.performAttack();

        // Ako je napad uspešan, trackuj za special mission
        if (attackSuccess) {
            trackBossHitForSpecialMission(bossBattle.getUserId());
        }

        return attackSuccess;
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
     * - Ako je boss.isDefeated == true → update bossa na boss.level + 1 (ne user.level!)
     * - Ako je boss.isDefeated == false → user mora da se bori sa istim bossom
     *
     * Boss level raste nezavisno od user level-a, jedan po jedan!
     *
     * @param user Trenutni user
     * @param listener Callback
     */
    public void prepareBossForBattle(User user, OnBossPreparedListener listener) {
        String userId = user.getFirebaseUid();

        // Dohvati trenutnog bossa
        bossRepository.getCurrentBoss(userId, new BossRepository.OnBossFetchedListener() {
            @Override
            public void onSuccess(Boss boss) {
                if (boss.isDefeated()) {
                    // Boss je pobeđen, update na sledeći boss level (boss.level + 1)
                    int nextBossLevel = boss.getLevel() + 1;
                    bossRepository.updateBossToNewLevel(boss, nextBossLevel, new BossRepository.OnBossUpdatedListener() {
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

    /**
     * Prati uspešan udarac u regularnoj borbi za specijalnu misiju saveza
     * @param firebaseUid User's Firebase UID
     */
    private void trackBossHitForSpecialMission(String firebaseUid) {
        // Dohvati korisnika da bi uzeo alliance info
        firestoreUserRepository.getUserByFirebaseUid(firebaseUid, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                if (user.getAllianceId() == null || user.getAllianceId().isEmpty()) {
                    // Korisnik nije u savezu, preskoči
                    return;
                }

                // Proveri da li savez ima aktivnu specijalnu misiju
                allianceMissionService.getActiveMission(user.getAllianceId(), new AllianceMissionService.OnMissionFetchedListener() {
                    @Override
                    public void onSuccess(AllianceMission mission) {
                        if (mission == null || !mission.isActive()) {
                            // Nema aktivne misije, preskoči
                            return;
                        }

                        // Registruj uspešan udarac za specijalnu misiju
                        allianceMissionService.trackBossHit(
                                firebaseUid,
                                mission.getFirebaseUid(),
                                new AllianceMissionService.OnProgressUpdatedListener() {
                                    @Override
                                    public void onSuccess(int damageDealt) {
                                        if (damageDealt > 0) {
                                            Log.d(TAG, "Special mission: Boss hit dealt " + damageDealt + " damage");
                                        }
                                    }

                                    @Override
                                    public void onFailure(Exception e) {
                                        Log.e(TAG, "Failed to track boss hit for special mission", e);
                                    }
                                }
                        );
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Failed to check for active mission", e);
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Failed to fetch user for mission tracking", e);
            }
        });
    }
}
