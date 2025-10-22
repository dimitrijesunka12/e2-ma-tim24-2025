package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.UserMissionContribution;

/**
 * Repository za AllianceMission i UserMissionContribution u Firestore
 * Collections:
 * - allianceMissions: Sve specijalne misije saveza
 * - userMissionContributions: Individualni doprinosi korisnika u misijama
 */
public class AllianceMissionRepository {
    private static final String TAG = "AllianceMissionRepo";
    private static final String COLLECTION_MISSIONS = "allianceMissions";
    private static final String COLLECTION_CONTRIBUTIONS = "userMissionContributions";

    private FirebaseFirestore db;

    public AllianceMissionRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    // ============ LISTENER INTERFEJSI ============

    public interface OnMissionCreatedListener {
        void onSuccess(String missionId);
        void onFailure(Exception e);
    }

    public interface OnMissionFetchedListener {
        void onSuccess(AllianceMission mission);
        void onFailure(Exception e);
    }

    public interface OnMissionUpdatedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    public interface OnContributionCreatedListener {
        void onSuccess(String contributionId);
        void onFailure(Exception e);
    }

    public interface OnContributionFetchedListener {
        void onSuccess(UserMissionContribution contribution);
        void onFailure(Exception e);
    }

    public interface OnContributionUpdatedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    public interface OnContributionsListFetchedListener {
        void onSuccess(List<UserMissionContribution> contributions);
        void onFailure(Exception e);
    }

    // ============ ALLIANCE MISSION METHODS ============

    /**
     * Kreira novu specijalnu misiju za savez
     */
    public void createMission(AllianceMission mission, OnMissionCreatedListener listener) {
        Map<String, Object> missionData = new HashMap<>();
        missionData.put("allianceId", mission.getAllianceId());
        missionData.put("bossMaxHP", mission.getBossMaxHP());
        missionData.put("bossCurrentHP", mission.getBossCurrentHP());
        missionData.put("startTimestamp", mission.getStartTimestamp());
        missionData.put("endTimestamp", mission.getEndTimestamp());
        missionData.put("bossDefeatedAt", mission.getBossDefeatedAt());
        missionData.put("isCompleted", mission.isCompleted());
        missionData.put("isActive", mission.isActive());
        missionData.put("isFinalized", mission.isFinalized());
        missionData.put("memberCount", mission.getMemberCount());

        db.collection(COLLECTION_MISSIONS)
                .add(missionData)
                .addOnSuccessListener(documentReference -> {
                    String missionId = documentReference.getId();
                    Log.d(TAG, "Mission created for alliance " + mission.getAllianceId() + " with ID: " + missionId);
                    listener.onSuccess(missionId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating mission", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Dohvata aktivnu misiju za savez
     */
    public void getActiveMissionForAlliance(String allianceId, OnMissionFetchedListener listener) {
        db.collection(COLLECTION_MISSIONS)
                .whereEqualTo("allianceId", allianceId)
                .whereEqualTo("isActive", true)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                        AllianceMission mission = documentSnapshotToMission(document);
                        listener.onSuccess(mission);
                    } else {
                        listener.onSuccess(null); // Nema aktivne misije
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching active mission", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Dohvata misiju po ID-u
     */
    public void getMissionById(String missionId, OnMissionFetchedListener listener) {
        db.collection(COLLECTION_MISSIONS)
                .document(missionId)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        AllianceMission mission = documentSnapshotToMission(document);
                        listener.onSuccess(mission);
                    } else {
                        listener.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching mission by ID", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Nanosi štetu bosu (umanjuje HP)
     */
    public void dealDamageToBoss(String missionId, int damage, OnMissionUpdatedListener listener) {
        db.collection(COLLECTION_MISSIONS)
                .document(missionId)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        AllianceMission mission = documentSnapshotToMission(document);
                        boolean isBossDefeated = mission.dealDamage(damage);

                        Map<String, Object> updates = new HashMap<>();
                        updates.put("bossCurrentHP", mission.getBossCurrentHP());
                        if (isBossDefeated) {
                            updates.put("isCompleted", true);
                            updates.put("bossDefeatedAt", mission.getBossDefeatedAt());
                        }

                        db.collection(COLLECTION_MISSIONS)
                                .document(missionId)
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Dealt " + damage + " damage to boss. Remaining HP: " + mission.getBossCurrentHP());
                                    if (isBossDefeated) {
                                        Log.d(TAG, "Boss defeated! Mission should be finalized.");
                                    }
                                    listener.onSuccess();
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error updating boss HP", e);
                                    listener.onFailure(e);
                                });
                    } else {
                        listener.onFailure(new Exception("Mission not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching mission for damage update", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Označava misiju kao neaktivnu
     */
    public void deactivateMission(String missionId, OnMissionUpdatedListener listener) {
        db.collection(COLLECTION_MISSIONS)
                .document(missionId)
                .update("isActive", false)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Mission " + missionId + " deactivated");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deactivating mission", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Označava misiju kao finalizovanu (deaktivira je i postavlja isFinalized flag)
     */
    public void finalizeMission(String missionId, OnMissionUpdatedListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("isActive", false);
        updates.put("isFinalized", true);

        db.collection(COLLECTION_MISSIONS)
                .document(missionId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Mission " + missionId + " finalized");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error finalizing mission", e);
                    listener.onFailure(e);
                });
    }

    // ============ USER MISSION CONTRIBUTION METHODS ============

    /**
     * Kreira novi doprinos korisnika u misiji
     */
    public void createContribution(UserMissionContribution contribution, OnContributionCreatedListener listener) {
        Map<String, Object> contributionData = new HashMap<>();
        contributionData.put("userId", contribution.getUserId());
        contributionData.put("missionId", contribution.getMissionId());
        contributionData.put("totalDamageDealt", contribution.getTotalDamageDealt());
        contributionData.put("shopPurchases", contribution.getShopPurchases());
        contributionData.put("bossHits", contribution.getBossHits());
        contributionData.put("easyTasksCompleted", contribution.getEasyTasksCompleted());
        contributionData.put("hardTasksCompleted", contribution.getHardTasksCompleted());
        contributionData.put("hasNoUnresolvedTasks", contribution.isHasNoUnresolvedTasks());
        contributionData.put("daysWithMessages", new ArrayList<>(contribution.getDaysWithMessages()));

        db.collection(COLLECTION_CONTRIBUTIONS)
                .add(contributionData)
                .addOnSuccessListener(documentReference -> {
                    String contributionId = documentReference.getId();
                    Log.d(TAG, "Contribution created for user " + contribution.getUserId() + " in mission " + contribution.getMissionId());
                    listener.onSuccess(contributionId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating contribution", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Dohvata doprinos korisnika za specifičnu misiju
     */
    public void getContributionForUserAndMission(String userId, String missionId, OnContributionFetchedListener listener) {
        db.collection(COLLECTION_CONTRIBUTIONS)
                .whereEqualTo("userId", userId)
                .whereEqualTo("missionId", missionId)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                        UserMissionContribution contribution = documentSnapshotToContribution(document);
                        listener.onSuccess(contribution);
                    } else {
                        listener.onSuccess(null); // Nema doprinosa
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching contribution", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Dohvata sve doprinose za određenu misiju (za prikaz napretka saveza)
     */
    public void getAllContributionsForMission(String missionId, OnContributionsListFetchedListener listener) {
        db.collection(COLLECTION_CONTRIBUTIONS)
                .whereEqualTo("missionId", missionId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<UserMissionContribution> contributions = new ArrayList<>();
                    for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                        contributions.add(documentSnapshotToContribution(document));
                    }
                    Log.d(TAG, "Fetched " + contributions.size() + " contributions for mission " + missionId);
                    listener.onSuccess(contributions);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching contributions for mission", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Ažurira doprinos korisnika
     */
    public void updateContribution(UserMissionContribution contribution, OnContributionUpdatedListener listener) {
        if (contribution.getFirebaseUid() == null) {
            listener.onFailure(new Exception("Contribution ID is null"));
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("totalDamageDealt", contribution.getTotalDamageDealt());
        updates.put("shopPurchases", contribution.getShopPurchases());
        updates.put("bossHits", contribution.getBossHits());
        updates.put("easyTasksCompleted", contribution.getEasyTasksCompleted());
        updates.put("hardTasksCompleted", contribution.getHardTasksCompleted());
        updates.put("hasNoUnresolvedTasks", contribution.isHasNoUnresolvedTasks());
        updates.put("daysWithMessages", new ArrayList<>(contribution.getDaysWithMessages()));

        db.collection(COLLECTION_CONTRIBUTIONS)
                .document(contribution.getFirebaseUid())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Contribution updated for user " + contribution.getUserId());
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating contribution", e);
                    listener.onFailure(e);
                });
    }

    // ============ HELPER METHODS ============

    /**
     * Konvertuje Firestore DocumentSnapshot u AllianceMission objekat
     */
    private AllianceMission documentSnapshotToMission(DocumentSnapshot snapshot) {
        AllianceMission mission = new AllianceMission();
        mission.setFirebaseUid(snapshot.getId());
        mission.setAllianceId(snapshot.getString("allianceId"));
        mission.setBossMaxHP(snapshot.getLong("bossMaxHP").intValue());
        mission.setBossCurrentHP(snapshot.getLong("bossCurrentHP").intValue());
        mission.setStartTimestamp(snapshot.getLong("startTimestamp"));
        mission.setEndTimestamp(snapshot.getLong("endTimestamp"));
        mission.setBossDefeatedAt(snapshot.getLong("bossDefeatedAt"));
        mission.setCompleted(snapshot.getBoolean("isCompleted"));
        mission.setActive(snapshot.getBoolean("isActive"));

        // isFinalized može biti null ako je stara misija
        Boolean isFinalized = snapshot.getBoolean("isFinalized");
        mission.setFinalized(isFinalized != null ? isFinalized : false);

        mission.setMemberCount(snapshot.getLong("memberCount").intValue());
        return mission;
    }

    /**
     * Konvertuje Firestore DocumentSnapshot u UserMissionContribution objekat
     */
    private UserMissionContribution documentSnapshotToContribution(DocumentSnapshot snapshot) {
        UserMissionContribution contribution = new UserMissionContribution();
        contribution.setFirebaseUid(snapshot.getId());
        contribution.setUserId(snapshot.getString("userId"));
        contribution.setMissionId(snapshot.getString("missionId"));
        contribution.setTotalDamageDealt(snapshot.getLong("totalDamageDealt").intValue());
        contribution.setShopPurchases(snapshot.getLong("shopPurchases").intValue());
        contribution.setBossHits(snapshot.getLong("bossHits").intValue());
        contribution.setEasyTasksCompleted(snapshot.getLong("easyTasksCompleted").intValue());
        contribution.setHardTasksCompleted(snapshot.getLong("hardTasksCompleted").intValue());
        contribution.setHasNoUnresolvedTasks(snapshot.getBoolean("hasNoUnresolvedTasks"));

        // Konvertuj daysWithMessages iz List<String> u Set<String>
        List<String> daysList = (List<String>) snapshot.get("daysWithMessages");
        if (daysList != null) {
            contribution.setDaysWithMessages(new HashSet<>(daysList));
        }

        return contribution;
    }
}
