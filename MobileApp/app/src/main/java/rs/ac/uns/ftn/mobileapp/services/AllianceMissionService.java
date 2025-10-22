package rs.ac.uns.ftn.mobileapp.services;

import android.content.Context;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.Badge;
import rs.ac.uns.ftn.mobileapp.models.Boss;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.MissionReward;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.models.TaskOccurrence;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.models.UserMissionContribution;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.repositories.AllianceMissionRepository;
import rs.ac.uns.ftn.mobileapp.repositories.AllianceRepository;
import rs.ac.uns.ftn.mobileapp.repositories.BadgeRepository;
import rs.ac.uns.ftn.mobileapp.repositories.BossRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.repositories.MissionRewardRepository;
import rs.ac.uns.ftn.mobileapp.repositories.TaskOccurrenceRepository;
import rs.ac.uns.ftn.mobileapp.repositories.TaskRepository;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

/**
 * Service za upravljanje specijalnim misijama saveza
 *
 * Specijalna misija:
 * - Traje 2 nedelje
 * - Boss HP = 100 * broj članova saveza
 * - Svaki član doprinosi rešavajući specijalne zadatke
 * - Nakon pobede, svi članovi dobijaju nagrade
 */
public class AllianceMissionService {
    private static final String TAG = "AllianceMissionService";

    private AllianceMissionRepository repository;
    private TaskRepository taskRepository;
    private TaskOccurrenceRepository occurrenceRepository;
    private FirestoreUserRepository userRepository;
    private BossRepository bossRepository;
    private AllianceRepository allianceRepository;
    private BadgeRepository badgeRepository;
    private MissionRewardRepository rewardRepository;
    private Context context;
    private Random random;

    public AllianceMissionService() {
        this.repository = new AllianceMissionRepository();
        this.userRepository = new FirestoreUserRepository();
        this.bossRepository = new BossRepository();
        this.allianceRepository = new AllianceRepository();
        this.badgeRepository = new BadgeRepository();
        this.rewardRepository = new MissionRewardRepository();
        this.random = new Random();
    }

    public AllianceMissionService(Context context) {
        this.repository = new AllianceMissionRepository();
        this.taskRepository = new TaskRepository(context);
        this.occurrenceRepository = new TaskOccurrenceRepository(context);
        this.userRepository = new FirestoreUserRepository();
        this.bossRepository = new BossRepository();
        this.allianceRepository = new AllianceRepository();
        this.badgeRepository = new BadgeRepository();
        this.rewardRepository = new MissionRewardRepository();
        this.context = context;
        this.random = new Random();
    }

    // ============ LISTENER INTERFEJSI ============

    public interface OnMissionStartedListener {
        void onSuccess(AllianceMission mission);
        void onFailure(Exception e);
    }

    public interface OnMissionFetchedListener {
        void onSuccess(AllianceMission mission);
        void onFailure(Exception e);
    }

    public interface OnContributionFetchedListener {
        void onSuccess(UserMissionContribution contribution);
        void onFailure(Exception e);
    }

    public interface OnProgressUpdatedListener {
        void onSuccess(int damageDealt);
        void onFailure(Exception e);
    }

    public interface OnMissionCompletedListener {
        void onSuccess(List<Equipment> rewards, int coins);
        void onFailure(Exception e);
    }

    public interface OnContributionsListFetchedListener {
        void onSuccess(List<UserMissionContribution> contributions);
        void onFailure(Exception e);
    }

    // ============ MAIN METHODS ============

    /**
     * Pokreće novu specijalnu misiju za savez (samo leader može)
     *
     * @param allianceId ID saveza
     * @param memberCount Broj članova saveza
     * @param memberIds Lista ID-eva svih članova
     * @param listener Callback
     */
    public void startSpecialMission(String allianceId, int memberCount, List<String> memberIds, OnMissionStartedListener listener) {
        // Proveri da li već postoji aktivna misija
        repository.getActiveMissionForAlliance(allianceId, new AllianceMissionRepository.OnMissionFetchedListener() {
            @Override
            public void onSuccess(AllianceMission existingMission) {
                if (existingMission != null) {
                    listener.onFailure(new Exception("Savez već ima aktivnu specijalnu misiju"));
                    return;
                }

                // Kreiraj novu misiju
                AllianceMission newMission = new AllianceMission(allianceId, memberCount);
                repository.createMission(newMission, new AllianceMissionRepository.OnMissionCreatedListener() {
                    @Override
                    public void onSuccess(String missionId) {
                        newMission.setFirebaseUid(missionId);

                        // Kreiraj doprinose za sve članove saveza
                        createContributionsForMembers(missionId, memberIds, new OnContributionsCreatedListener() {
                            @Override
                            public void onSuccess() {
                                Log.d(TAG, "Special mission started for alliance " + allianceId + " with " + memberCount + " members");
                                listener.onSuccess(newMission);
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
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Dohvata aktivnu misiju za savez
     */
    public void getActiveMission(String allianceId, OnMissionFetchedListener listener) {
        repository.getActiveMissionForAlliance(allianceId, new AllianceMissionRepository.OnMissionFetchedListener() {
            @Override
            public void onSuccess(AllianceMission mission) {
                // Proveri da li je misija istekla i treba da se finalizuje
                if (mission != null && mission.hasExpired() && mission.isActive() && !mission.isFinalized()) {
                    // Finalizuj misiju (obračunaj bonuse i dodeli nagrade)
                    Log.d(TAG, "Mission expired - automatically finalizing mission: " + mission.getFirebaseUid());
                    finalizeMission(mission.getFirebaseUid(), new OnMissionFinalizedListener() {
                        @Override
                        public void onSuccess(AllianceMission finalizedMission) {
                            Log.d(TAG, "Mission automatically finalized - Boss defeated: " + finalizedMission.isCompleted());
                            listener.onSuccess(finalizedMission);
                        }

                        @Override
                        public void onFailure(Exception e) {
                            Log.e(TAG, "Failed to finalize mission automatically", e);
                            // Ako finalizacija ne uspe, samo vrati originalnu misiju
                            listener.onSuccess(mission);
                        }
                    });
                } else {
                    listener.onSuccess(mission);
                }
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Dohvata doprinos korisnika u aktivnoj misiji
     */
    public void getUserContribution(String userId, String missionId, OnContributionFetchedListener listener) {
        repository.getContributionForUserAndMission(userId, missionId, new AllianceMissionRepository.OnContributionFetchedListener() {
            @Override
            public void onSuccess(UserMissionContribution contribution) {
                listener.onSuccess(contribution);
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Dohvata sve doprinose za misiju (za prikaz napretka saveza)
     */
    public void getAllContributionsForMission(String missionId, OnContributionsListFetchedListener listener) {
        repository.getAllContributionsForMission(missionId, new AllianceMissionRepository.OnContributionsListFetchedListener() {
            @Override
            public void onSuccess(List<UserMissionContribution> contributions) {
                listener.onSuccess(contributions);
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    // ============ PROGRESS TRACKING METHODS ============

    /**
     * Registruje kupovinu u prodavnici (max 5) - 2 HP
     */
    public void trackShopPurchase(String userId, String missionId, OnProgressUpdatedListener listener) {
        updateContributionAndDealDamage(userId, missionId, contribution -> contribution.addShopPurchase(), listener);
    }

    /**
     * Registruje uspešan udarac u regularnoj borbi (max 10) - 2 HP
     */
    public void trackBossHit(String userId, String missionId, OnProgressUpdatedListener listener) {
        updateContributionAndDealDamage(userId, missionId, contribution -> contribution.addBossHit(), listener);
    }

    /**
     * Registruje rešen zadatak (easy ili hard kategorija)
     *
     * Easy kategorija (max 10): Veoma lak (1 HP), Lak (2 HP), Normalan (2 HP), Važan (1 HP)
     * Hard kategorija (max 6): Težak/Veoma težak (4 HP)
     */
    public void trackTaskCompleted(String userId, String missionId, TaskDifficulty difficulty, TaskImportance importance, OnProgressUpdatedListener listener) {
        // Težak zadatak = HARD/EXTREMELY_HARD difficulty ILI EXTREMLY_IMPORTANT/SPECIAL importance
        boolean isHardTask = (difficulty == TaskDifficulty.HARD ||
                             difficulty == TaskDifficulty.EXTREMELY_HARD ||
                             importance == TaskImportance.EXTREMLY_IMPORTANT ||
                             importance == TaskImportance.SPECIAL);

        if (isHardTask) {
            // Težak zadatak (max 6) - 4 HP
            updateContributionAndDealDamage(userId, missionId, contribution -> contribution.addHardTask(), listener);
        } else {
            // Laki zadaci (max 10) - 1 HP ili 2 HP
            // Računa se kao 2 puta (2 HP) samo ako je EASY **I** NORMAL
            boolean isEasyAndNormal = (difficulty == TaskDifficulty.EASY && importance == TaskImportance.NORMAL);
            updateContributionAndDealDamage(userId, missionId, contribution -> contribution.addEasyTask(isEasyAndNormal), listener);
        }
    }

    /**
     * Registruje da korisnik nema nerešenih zadataka - 10 HP (samo jednom)
     */
    public void trackNoUnresolvedTasks(String userId, String missionId, OnProgressUpdatedListener listener) {
        updateContributionAndDealDamage(userId, missionId, contribution -> contribution.markNoUnresolvedTasks(), listener);
    }

    /**
     * Registruje poslatu poruku u savezu (računa se po danu) - 4 HP
     */
    public void trackAllianceMessage(String userId, String missionId, OnProgressUpdatedListener listener) {
        String dayKey = getCurrentDayKey();
        updateContributionAndDealDamage(userId, missionId, contribution -> contribution.addMessageDay(dayKey), listener);
    }

    // ============ REWARD METHODS ============

    /**
     * Kalkuli ra i dodeljuje nagrade nakon uspešnog završetka misije
     *
     * Nagrade:
     * - 1 napitak (random)
     * - 1 komad odeće (random)
     * - 50% novčića od ukupne nagrade za pobedu narednog bosa u regularnom nivou
     */
    public void calculateMissionRewards(User user, int nextBossCoins, OnMissionCompletedListener listener) {
        List<Equipment> rewards = new ArrayList<>();

        // Dodaj random napitak
        List<Equipment> potions = EquipmentFactory.getAllPotions();
        if (!potions.isEmpty()) {
            Equipment randomPotion = potions.get((int) (Math.random() * potions.size()));
            rewards.add(randomPotion);
        }

        // Dodaj random odeću
        List<Equipment> clothing = EquipmentFactory.getAllClothing();
        if (!clothing.isEmpty()) {
            Equipment randomClothing = clothing.get((int) (Math.random() * clothing.size()));
            rewards.add(randomClothing);
        }

        // Kalkuliši novčiće (50% od narednog bossa)
        int coins = nextBossCoins / 2;

        Log.d(TAG, "Mission rewards calculated: " + rewards.size() + " items, " + coins + " coins");
        listener.onSuccess(rewards, coins);
    }

    // ============ HELPER METHODS ============

    /**
     * Kreira doprinose za sve članove saveza
     */
    private void createContributionsForMembers(String missionId, List<String> memberIds, OnContributionsCreatedListener listener) {
        if (memberIds == null || memberIds.isEmpty()) {
            listener.onSuccess();
            return;
        }

        final int[] createdCount = {0};
        final int totalMembers = memberIds.size();

        for (String memberId : memberIds) {
            UserMissionContribution contribution = new UserMissionContribution(memberId, missionId);
            repository.createContribution(contribution, new AllianceMissionRepository.OnContributionCreatedListener() {
                @Override
                public void onSuccess(String contributionId) {
                    // Inkrementira broj započetih specijalnih misija za korisnika
                    userRepository.incrementStartedSpecialMissions(memberId, new FirestoreUserRepository.OnUserUpdatedListener() {
                        @Override
                        public void onSuccess() {
                            Log.d(TAG, "User " + memberId + " started special missions count incremented");
                            createdCount[0]++;
                            if (createdCount[0] == totalMembers) {
                                listener.onSuccess();
                            }
                        }

                        @Override
                        public void onFailure(Exception e) {
                            Log.e(TAG, "Failed to increment started missions for user " + memberId, e);
                            // Ne blokiraj kreiranje misije ako ažuriranje broja ne uspe
                            createdCount[0]++;
                            if (createdCount[0] == totalMembers) {
                                listener.onSuccess();
                            }
                        }
                    });
                }

                @Override
                public void onFailure(Exception e) {
                    listener.onFailure(e);
                }
            });
        }
    }

    /**
     * Pomoćna metoda za ažuriranje doprinosa i nanošenje štete bosu
     */
    private void updateContributionAndDealDamage(String userId, String missionId, ContributionUpdater updater, OnProgressUpdatedListener listener) {
        repository.getContributionForUserAndMission(userId, missionId, new AllianceMissionRepository.OnContributionFetchedListener() {
            @Override
            public void onSuccess(UserMissionContribution contribution) {
                if (contribution == null) {
                    listener.onFailure(new Exception("Contribution not found for user"));
                    return;
                }

                // Ažuriraj doprinos i dobij štetu
                int damage = updater.update(contribution);

                if (damage > 0) {
                    // Sačuvaj ažurirani doprinos
                    repository.updateContribution(contribution, new AllianceMissionRepository.OnContributionUpdatedListener() {
                        @Override
                        public void onSuccess() {
                            // Nanese štetu bosu
                            repository.dealDamageToBoss(missionId, damage, new AllianceMissionRepository.OnMissionUpdatedListener() {
                                @Override
                                public void onSuccess() {
                                    Log.d(TAG, "User " + userId + " dealt " + damage + " damage to boss");

                                    // Proveri da li je boss poražen nakon nanošenja štete
                                    repository.getMissionById(missionId, new AllianceMissionRepository.OnMissionFetchedListener() {
                                        @Override
                                        public void onSuccess(AllianceMission updatedMission) {
                                            if (updatedMission != null && updatedMission.isCompleted() && !updatedMission.isFinalized()) {
                                                // Boss je poražen! Finalizuj misiju odmah
                                                Log.d(TAG, "Boss defeated by user " + userId + "! Finalizing mission early.");
                                                finalizeMission(missionId, new OnMissionFinalizedListener() {
                                                    @Override
                                                    public void onSuccess(AllianceMission finalizedMission) {
                                                        Log.d(TAG, "Mission finalized after early boss defeat");
                                                        listener.onSuccess(damage);
                                                    }

                                                    @Override
                                                    public void onFailure(Exception e) {
                                                        Log.e(TAG, "Failed to finalize mission after boss defeat", e);
                                                        // Ipak vrati uspeh jer je šteta nanesena
                                                        listener.onSuccess(damage);
                                                    }
                                                });
                                            } else {
                                                // Boss još uvek živi, nastavi normalno
                                                listener.onSuccess(damage);
                                            }
                                        }

                                        @Override
                                        public void onFailure(Exception e) {
                                            // Ne blokiraj normalan tok ako ne uspe provera
                                            Log.e(TAG, "Failed to check if boss defeated", e);
                                            listener.onSuccess(damage);
                                        }
                                    });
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
                    // Nema dodatne štete (već izvršeno max puta)
                    listener.onSuccess(0);
                }
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Deaktivira misiju
     */
    private void deactivateMission(String missionId, AllianceMissionRepository.OnMissionUpdatedListener listener) {
        repository.deactivateMission(missionId, listener);
    }

    /**
     * Vraća trenutni dan u formatu YYYYMMDD
     */
    private String getCurrentDayKey() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        return sdf.format(new Date());
    }

    // ============ MISSION FINALIZATION METHODS ============

    /**
     * Proverava da li korisnik ima nerešenih zadataka u periodu misije
     * Nerešeni zadaci = ACTIVE, NOT_DONE, PAUSED
     *
     * @param userId Firebase UID korisnika
     * @param startTimestamp Početak perioda (mission.startTimestamp)
     * @param endTimestamp Kraj perioda (bossDefeatedAt ako je boss poražen ranije, inače endTimestamp)
     * @return true ako nema nerešenih zadataka, false ako ima
     */
    public boolean checkNoUnresolvedTasksInMissionPeriod(String userId, Long startTimestamp, Long endTimestamp) {
        if (taskRepository == null || occurrenceRepository == null) {
            Log.e(TAG, "TaskRepository or OccurrenceRepository is null - AllianceMissionService must be initialized with Context");
            return false;
        }

        // Konvertuj timestamp u LocalDate
        LocalDate missionStartDate = Instant.ofEpochMilli(startTimestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
        LocalDate missionEndDate = Instant.ofEpochMilli(endTimestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        // Dohvati sve taskove korisnika
        List<Task> allTasks = taskRepository.getByFirebaseUid(userId);

        // Proveri sve occurrence za svaki task
        for (Task task : allTasks) {
            List<TaskOccurrence> occurrences = occurrenceRepository.getByTaskId(task.getId());

            for (TaskOccurrence occurrence : occurrences) {
                LocalDate occurrenceDate = occurrence.getOccurrenceDate();

                // Proverava da li occurrence pada u period misije
                if (!occurrenceDate.isBefore(missionStartDate) && !occurrenceDate.isAfter(missionEndDate)) {
                    // Proveri da li je nerešen (ACTIVE, NOT_DONE, PAUSED)
                    TaskStatus status = occurrence.getStatus();
                    if (status == TaskStatus.ACTIVE || status == TaskStatus.NOT_DONE || status == TaskStatus.PAUSED) {
                        // Pronađen nerešen zadatak u periodu misije
                        Log.d(TAG, "User " + userId + " has unresolved task: " + task.getName() + " on " + occurrenceDate);
                        return false;
                    }
                }
            }
        }

        // Nema nerešenih zadataka u periodu misije
        Log.d(TAG, "User " + userId + " has NO unresolved tasks in mission period");
        return true;
    }

    /**
     * Finalizuje misiju i računa finalne rezultate
     * - Proverava za svakog korisnika da li ima nerešenih zadataka u periodu misije
     * - Ako nema, dodaje 10 HP bonus
     * - Deaktivira misiju
     *
     * @param missionId ID specijalne misije
     * @param listener Callback
     */
    public void finalizeMission(String missionId, OnMissionFinalizedListener listener) {
        // Dohvati misiju
        repository.getMissionById(missionId, new AllianceMissionRepository.OnMissionFetchedListener() {
            @Override
            public void onSuccess(AllianceMission mission) {
                if (mission == null) {
                    listener.onFailure(new Exception("Mission not found"));
                    return;
                }

                // Odredi period za proveru nerešenih zadataka
                // Ako je boss poražen ranije (bossDefeatedAt != null), koristi taj timestamp
                // Inače koristi planirani kraj misije (endTimestamp)
                Long periodEndTimestamp = mission.getBossDefeatedAt() != null
                        ? mission.getBossDefeatedAt()
                        : mission.getEndTimestamp();

                Log.d(TAG, "Finalizing mission - checking unresolved tasks from "
                        + mission.getStartTimestamp() + " to " + periodEndTimestamp
                        + (mission.getBossDefeatedAt() != null ? " (early boss defeat)" : " (mission expired)"));

                // Dohvati sve contributions
                repository.getAllContributionsForMission(missionId, new AllianceMissionRepository.OnContributionsListFetchedListener() {
                    @Override
                    public void onSuccess(List<UserMissionContribution> contributions) {
                        // Za svakog korisnika proveri nerešene zadatke
                        final int[] processedUsers = {0};
                        final int totalUsers = contributions.size();

                        for (UserMissionContribution contribution : contributions) {
                            // Proveri da li korisnik ima nerešenih zadataka u periodu
                            boolean noUnresolvedTasks = checkNoUnresolvedTasksInMissionPeriod(
                                    contribution.getUserId(),
                                    mission.getStartTimestamp(),
                                    periodEndTimestamp
                            );

                            if (noUnresolvedTasks) {
                                // Dodaj bonus (10 HP)
                                int damage = contribution.markNoUnresolvedTasks();

                                if (damage > 0) {
                                    // Ažuriraj contribution
                                    repository.updateContribution(contribution, new AllianceMissionRepository.OnContributionUpdatedListener() {
                                        @Override
                                        public void onSuccess() {
                                            // Nanese štetu bosu
                                            repository.dealDamageToBoss(missionId, damage, new AllianceMissionRepository.OnMissionUpdatedListener() {
                                                @Override
                                                public void onSuccess() {
                                                    Log.d(TAG, "User " + contribution.getUserId() + " received 'no unresolved tasks' bonus: " + damage + " HP");
                                                    processedUsers[0]++;
                                                    checkFinalizationComplete(processedUsers[0], totalUsers, mission, listener);
                                                }

                                                @Override
                                                public void onFailure(Exception e) {
                                                    Log.e(TAG, "Failed to deal damage for bonus", e);
                                                    processedUsers[0]++;
                                                    checkFinalizationComplete(processedUsers[0], totalUsers, mission, listener);
                                                }
                                            });
                                        }

                                        @Override
                                        public void onFailure(Exception e) {
                                            Log.e(TAG, "Failed to update contribution", e);
                                            processedUsers[0]++;
                                            checkFinalizationComplete(processedUsers[0], totalUsers, mission, listener);
                                        }
                                    });
                                } else {
                                    // Već je dobio bonus
                                    processedUsers[0]++;
                                    checkFinalizationComplete(processedUsers[0], totalUsers, mission, listener);
                                }
                            } else {
                                // Ima nerešenih zadataka, bez bonusa
                                processedUsers[0]++;
                                checkFinalizationComplete(processedUsers[0], totalUsers, mission, listener);
                            }
                        }

                        // Ako nema korisnika
                        if (totalUsers == 0) {
                            deactivateMissionAndComplete(missionId, mission, listener);
                        }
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
    }

    /**
     * Proverava da li je finalizacija završena za sve korisnike
     */
    private void checkFinalizationComplete(int processed, int total, AllianceMission mission, OnMissionFinalizedListener listener) {
        if (processed == total) {
            // Svi korisnici su obrađeni, deaktiviraj misiju
            deactivateMissionAndComplete(mission.getFirebaseUid(), mission, listener);
        }
    }

    /**
     * Deaktivira misiju i vraća finalni rezultat
     */
    private void deactivateMissionAndComplete(String missionId, AllianceMission mission, OnMissionFinalizedListener listener) {
        // Koristi finalizeMission() umesto deactivateMission() da postavi i isFinalized flag
        repository.finalizeMission(missionId, new AllianceMissionRepository.OnMissionUpdatedListener() {
            @Override
            public void onSuccess() {
                // Dohvati ažuriranu misiju sa finalnim HP
                repository.getMissionById(missionId, new AllianceMissionRepository.OnMissionFetchedListener() {
                    @Override
                    public void onSuccess(AllianceMission finalMission) {
                        Log.d(TAG, "Mission finalized - Boss HP: " + finalMission.getBossCurrentHP() + "/" + finalMission.getBossMaxHP());

                        // Ažuriraj alliance.isMissionActive = false u Firebase
                        updateAllianceMissionStatus(finalMission.getAllianceId(), false);

                        // Dodeli nagrade ako je boss pobedjen
                        if (finalMission.isCompleted()) {
                            distributeRewards(finalMission, new OnRewardsDistributedListener() {
                                @Override
                                public void onSuccess() {
                                    Log.d(TAG, "Rewards distributed successfully");
                                    listener.onSuccess(finalMission);
                                }

                                @Override
                                public void onFailure(Exception e) {
                                    Log.e(TAG, "Failed to distribute rewards, but mission is complete", e);
                                    listener.onSuccess(finalMission); // Misija je završena čak i ako nagrade nisu uspele
                                }
                            });
                        } else {
                            // Boss nije pobedjen, nema nagrada
                            Log.d(TAG, "Boss not defeated - no rewards");
                            listener.onSuccess(finalMission);
                        }
                    }

                    @Override
                    public void onFailure(Exception e) {
                        // Ako fetch ne uspe, vrati originalnu misiju
                        listener.onSuccess(mission);
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Ažurira status misije u Alliance dokumentu
     */
    private void updateAllianceMissionStatus(String allianceId, boolean isMissionActive) {
        allianceRepository.updateMissionStatus(allianceId, isMissionActive, new AllianceRepository.OnAllianceUpdatedListener() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Alliance mission status updated to: " + isMissionActive);
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Failed to update alliance mission status", e);
            }
        });
    }

    /**
     * Distribuira nagrade svim članovima saveza nakon uspešne misije
     * Nagrade:
     * - 1 random napitak
     * - 1 random komad odeće
     * - 50% coins od narednog boss levela
     * - Badge za broj uspešno rešenih specijalnih misija
     */
    private void distributeRewards(AllianceMission mission, OnRewardsDistributedListener listener) {
        // Dohvati sve contributions
        repository.getAllContributionsForMission(mission.getFirebaseUid(), new AllianceMissionRepository.OnContributionsListFetchedListener() {
            @Override
            public void onSuccess(List<UserMissionContribution> contributions) {
                final int[] processedUsers = {0};
                final int totalUsers = contributions.size();

                if (totalUsers == 0) {
                    listener.onSuccess();
                    return;
                }

                for (UserMissionContribution contribution : contributions) {
                    distributeRewardToUser(contribution, mission.getFirebaseUid(), new OnUserRewardDistributedListener() {
                        @Override
                        public void onSuccess() {
                            processedUsers[0]++;
                            if (processedUsers[0] == totalUsers) {
                                listener.onSuccess();
                            }
                        }

                        @Override
                        public void onFailure(Exception e) {
                            Log.e(TAG, "Failed to distribute reward to user " + contribution.getUserId(), e);
                            processedUsers[0]++;
                            if (processedUsers[0] == totalUsers) {
                                listener.onSuccess(); // Nastavi čak i ako neki korisnici nisu dobili nagrade
                            }
                        }
                    });
                }
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Distribuira nagrade pojedinačnom korisniku
     *
     * @param contribution UserMissionContribution sa podacima o doprinosu korisnika
     * @param missionId ID specijalne misije
     * @param listener Callback listener
     */
    private void distributeRewardToUser(UserMissionContribution contribution, String missionId, OnUserRewardDistributedListener listener) {
        String userId = contribution.getUserId();

        // Izračunaj ukupan broj specijalnih zadataka
        int totalTasksCompleted = calculateTotalTasksFromContribution(contribution);

        // Dohvati korisnika
        userRepository.getUserByFirebaseUid(userId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                // Generiši nagrade
                List<Equipment> rewards = new ArrayList<>();

                // 1. Random napitak
                List<Equipment> potions = EquipmentFactory.getAllPotions();
                if (!potions.isEmpty()) {
                    Equipment randomPotion = potions.get(random.nextInt(potions.size()));
                    rewards.add(randomPotion);
                }

                // 2. Random odeća
                List<Equipment> clothing = EquipmentFactory.getAllClothing();
                if (!clothing.isEmpty()) {
                    Equipment randomClothing = clothing.get(random.nextInt(clothing.size()));
                    rewards.add(randomClothing);
                }

                // Dodaj nagrade u inventory
                for (Equipment equipment : rewards) {
                    String userEquipmentId = UUID.randomUUID().toString();
                    int initialUses = EquipmentFactory.getInitialUses(equipment.getId());
                    UserEquipment userEquipment = new UserEquipment(userEquipmentId, equipment.getId(), initialUses);
                    user.addToInventory(userEquipment);
                }

                // 3. Dohvati naredni boss level za coins kalkulaciju
                bossRepository.getCurrentBoss(userId, new BossRepository.OnBossFetchedListener() {
                    @Override
                    public void onSuccess(Boss currentBoss) {
                        // Kalkuliši coins za naredni level
                        int nextBossLevel = currentBoss.getLevel() + 1;
                        int nextBossCoins = calculateNextBossCoins(currentBoss.getBaseCoins(),nextBossLevel);
                        int rewardCoins = nextBossCoins / 2; // 50% od narednog boss-a

                        // Dodaj coins
                        user.setCoins(user.getCoins() + rewardCoins);

                        // Ažuriraj badge (broj uspešno rešenih specijalnih misija)
                        int currentBadge = user.getCompletedSpecialMissions() != null ? user.getCompletedSpecialMissions() : 0;
                        user.setCompletedSpecialMissions(currentBadge + 1);

                        // Sačuvaj korisnika sa novim nagradama
                        userRepository.updateUserInventoryCoinsAndBadge(
                                userId,
                                user.getInventory(),
                                user.getCoins(),
                                user.getCompletedSpecialMissions(),
                                new FirestoreUserRepository.OnUserUpdatedListener() {
                                    @Override
                                    public void onSuccess() {
                                        Log.d(TAG, "User " + userId + " received rewards: " + rewards.size() + " items, " + rewardCoins + " coins, completedMissions: " + user.getCompletedSpecialMissions());

                                        // Kreiraj Badge sa brojem rešenih specijalnih zadataka
                                        Badge badge = new Badge(userId, missionId, totalTasksCompleted);
                                        badgeRepository.createBadge(badge, new BadgeRepository.OnBadgeCreatedListener() {
                                            @Override
                                            public void onSuccess(String badgeId) {
                                                Log.d(TAG, "Badge created for user " + userId + ": " + totalTasksCompleted + " tasks completed");

                                                // Ažuriraj badgeCount u Firestore
                                                userRepository.incrementBadgeCount(userId, new FirestoreUserRepository.OnUserUpdatedListener() {
                                                    @Override
                                                    public void onSuccess() {
                                                        Log.d(TAG, "BadgeCount incremented for user " + userId);

                                                        // Sačuvaj MissionReward za prikaz u popup-u
                                                        MissionReward missionReward = new MissionReward(userId, missionId, rewardCoins, rewards);
                                                        rewardRepository.saveReward(missionReward, new MissionRewardRepository.OnRewardSavedListener() {
                                                            @Override
                                                            public void onSuccess(String rewardId) {
                                                                Log.d(TAG, "MissionReward saved for user " + userId);
                                                                listener.onSuccess();
                                                            }

                                                            @Override
                                                            public void onFailure(Exception e) {
                                                                Log.e(TAG, "Failed to save MissionReward", e);
                                                                listener.onSuccess(); // Nagrade su već dodeljene, nastavi dalje
                                                            }
                                                        });
                                                    }

                                                    @Override
                                                    public void onFailure(Exception e) {
                                                        Log.e(TAG, "Failed to increment badgeCount", e);
                                                        listener.onSuccess(); // Badge je kreiran, nastavi dalje
                                                    }
                                                });
                                            }

                                            @Override
                                            public void onFailure(Exception e) {
                                                Log.e(TAG, "Failed to create badge, but user rewards were saved", e);
                                                listener.onSuccess(); // Nagrade su sačuvane, badge nije kritičan
                                            }
                                        });
                                    }

                                    @Override
                                    public void onFailure(Exception e) {
                                        listener.onFailure(e);
                                    }
                                }
                        );
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Failed to fetch boss for user " + userId + ", using default coins", e);
                        // Fallback: koristi default vrednost za coins
                        int defaultCoins = 100;
                        user.setCoins(user.getCoins() + defaultCoins);

                        int currentBadge = user.getCompletedSpecialMissions() != null ? user.getCompletedSpecialMissions() : 0;
                        user.setCompletedSpecialMissions(currentBadge + 1);

                        userRepository.updateUserInventoryCoinsAndBadge(
                                userId,
                                user.getInventory(),
                                user.getCoins(),
                                user.getCompletedSpecialMissions(),
                                new FirestoreUserRepository.OnUserUpdatedListener() {
                                    @Override
                                    public void onSuccess() {
                                        // Kreiraj Badge sa brojem rešenih specijalnih zadataka
                                        Badge badge = new Badge(userId, missionId, totalTasksCompleted);
                                        badgeRepository.createBadge(badge, new BadgeRepository.OnBadgeCreatedListener() {
                                            @Override
                                            public void onSuccess(String badgeId) {
                                                Log.d(TAG, "Badge created for user " + userId + ": " + totalTasksCompleted + " tasks completed (fallback)");

                                                // Ažuriraj badgeCount u Firestore
                                                userRepository.incrementBadgeCount(userId, new FirestoreUserRepository.OnUserUpdatedListener() {
                                                    @Override
                                                    public void onSuccess() {
                                                        Log.d(TAG, "BadgeCount incremented for user " + userId + " (fallback)");

                                                        // Sačuvaj MissionReward za prikaz u popup-u
                                                        MissionReward missionReward = new MissionReward(userId, missionId, defaultCoins, rewards);
                                                        rewardRepository.saveReward(missionReward, new MissionRewardRepository.OnRewardSavedListener() {
                                                            @Override
                                                            public void onSuccess(String rewardId) {
                                                                Log.d(TAG, "MissionReward saved for user " + userId + " (fallback)");
                                                                listener.onSuccess();
                                                            }

                                                            @Override
                                                            public void onFailure(Exception e) {
                                                                Log.e(TAG, "Failed to save MissionReward (fallback)", e);
                                                                listener.onSuccess(); // Nagrade su već dodeljene
                                                            }
                                                        });
                                                    }

                                                    @Override
                                                    public void onFailure(Exception e) {
                                                        Log.e(TAG, "Failed to increment badgeCount (fallback)", e);
                                                        listener.onSuccess(); // Badge je kreiran, nastavi dalje
                                                    }
                                                });
                                            }

                                            @Override
                                            public void onFailure(Exception e) {
                                                Log.e(TAG, "Failed to create badge, but user rewards were saved (fallback)", e);
                                                listener.onSuccess(); // Nagrade su sačuvane, badge nije kritičan
                                            }
                                        });
                                    }

                                    @Override
                                    public void onFailure(Exception ex) {
                                        listener.onFailure(ex);
                                    }
                                }
                        );
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Kalkuliše coins za naredni boss level
     * Logika: newCoins = currentCoins * 1.2
     */
    private int calculateNextBossCoins(int currentCoins, int currentLevel) {
        return (int) (currentCoins * 1.2);
    }

    // ============ UI HELPER METHODS ============

    /**
     * Vraća napredak misije u procentima (koliko HP je skinuto)
     */
    public double getMissionProgress(AllianceMission mission) {
        if (mission == null) return 0.0;
        int totalDamage = mission.getBossMaxHP() - mission.getBossCurrentHP();
        return ((double) totalDamage / mission.getBossMaxHP()) * 100.0;
    }

    /**
     * Vraća doprinos korisnika u procentima od ukupne štete
     */
    public double getUserContributionPercentage(UserMissionContribution contribution, AllianceMission mission) {
        if (contribution == null || mission == null) return 0.0;
        int totalDamage = mission.getBossMaxHP() - mission.getBossCurrentHP();
        if (totalDamage == 0) return 0.0;
        return ((double) contribution.getTotalDamageDealt() / totalDamage) * 100.0;
    }

    /**
     * Vraća top N contributora sortiranih po ukupnoj šteti
     */
    public void getTopContributors(String missionId, int topN, OnContributionsListFetchedListener listener) {
        repository.getAllContributionsForMission(missionId, new AllianceMissionRepository.OnContributionsListFetchedListener() {
            @Override
            public void onSuccess(List<UserMissionContribution> contributions) {
                // Sortiraj po totalDamageDealt u opadajućem redosledu
                contributions.sort((c1, c2) -> Integer.compare(c2.getTotalDamageDealt(), c1.getTotalDamageDealt()));

                // Vrati top N
                int limit = Math.min(topN, contributions.size());
                List<UserMissionContribution> topContributors = contributions.subList(0, limit);
                listener.onSuccess(topContributors);
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Vraća status misije (active, completed, expired)
     */
    public String getMissionStatus(AllianceMission mission) {
        if (mission == null) return "not_found";
        if (mission.isCompleted()) return "completed";
        if (mission.hasExpired()) return "expired";
        if (mission.isActive()) return "active";
        return "inactive";
    }

    /**
     * Proverava da li je boss pobedjen
     */
    public boolean isBossDefeated(AllianceMission mission) {
        return mission != null && mission.isCompleted();
    }

    /**
     * Vraća preostalo vreme misije u milisekundama
     */
    public long getRemainingTime(AllianceMission mission) {
        if (mission == null) return 0;
        long currentTime = System.currentTimeMillis();
        long remainingTime = mission.getEndTimestamp() - currentTime;
        return Math.max(0, remainingTime);
    }

    /**
     * Vraća broj dana do kraja misije
     */
    public int getRemainingDays(AllianceMission mission) {
        long remainingMillis = getRemainingTime(mission);
        return (int) (remainingMillis / (1000 * 60 * 60 * 24));
    }

    // ============ LISTENER INTERFEJSI ============

    public interface OnMissionFinalizedListener {
        void onSuccess(AllianceMission mission);
        void onFailure(Exception e);
    }

    private interface OnRewardsDistributedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    private interface OnUserRewardDistributedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    // ============ FUNCTIONAL INTERFACES ============

    private interface ContributionUpdater {
        int update(UserMissionContribution contribution);
    }

    private interface OnContributionsCreatedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    // ============ HELPER METODE ============

    /**
     * Računa ukupan broj specijalnih zadataka iz UserMissionContribution
     *
     * @param contribution User's contribution to the mission
     * @return Total number of special tasks completed (max 46)
     */
    private int calculateTotalTasksFromContribution(UserMissionContribution contribution) {
        int total = 0;

        // Kupovina (max 5)
        total += contribution.getShopPurchases();

        // Boss udarci (max 10)
        total += contribution.getBossHits();

        // Laki zadaci (max 10)
        total += contribution.getEasyTasksCompleted();

        // Teški zadaci (max 6)
        total += contribution.getHardTasksCompleted();

        // Bez nerešenih zadataka (1 ili 0)
        if (contribution.isHasNoUnresolvedTasks()) {
            total += 1;
        }

        // Poruke (max 14 dana)
        if (contribution.getDaysWithMessages() != null) {
            total += contribution.getDaysWithMessages().size();
        }

        Log.d(TAG, "User " + contribution.getUserId() + " completed " + total + " special tasks");
        return total;
    }
}
