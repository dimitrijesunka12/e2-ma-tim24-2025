package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.MissionReward;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

/**
 * Repository za čuvanje i dohvatanje MissionReward objekata iz Firestore
 * MissionReward se čuva kada korisnik dobije nagrade iz specijalne misije
 */
public class MissionRewardRepository {

    private static final String TAG = "MissionRewardRepo";
    private static final String COLLECTION_MISSION_REWARDS = "missionRewards";

    private FirebaseFirestore db;

    public MissionRewardRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    // ============ LISTENER INTERFEJSI ============

    public interface OnRewardSavedListener {
        void onSuccess(String rewardId);
        void onFailure(Exception e);
    }

    public interface OnRewardFetchedListener {
        void onSuccess(MissionReward reward);
        void onFailure(Exception e);
    }

    public interface OnRewardDeletedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    // ============ CRUD OPERACIJE ============

    /**
     * Čuva MissionReward u Firestore
     */
    public void saveReward(MissionReward reward, OnRewardSavedListener listener) {
        Map<String, Object> rewardData = new HashMap<>();
        rewardData.put("userId", reward.getUserId());
        rewardData.put("missionId", reward.getMissionId());
        rewardData.put("coinsEarned", reward.getCoinsEarned());

        // Čuvaj equipment IDs umesto celih objekata
        List<String> equipmentIds = new ArrayList<>();
        for (Equipment equipment : reward.getEquipmentRewards()) {
            equipmentIds.add(equipment.getId());
        }
        rewardData.put("equipmentIds", equipmentIds);

        db.collection(COLLECTION_MISSION_REWARDS)
                .add(rewardData)
                .addOnSuccessListener(documentReference -> {
                    String rewardId = documentReference.getId();
                    Log.d(TAG, "MissionReward saved for user " + reward.getUserId() + " with ID: " + rewardId);
                    listener.onSuccess(rewardId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving mission reward", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Dohvata neotvoren MissionReward za korisnika
     * Vraća prvi pronađeni reward koji korisnik još nije "pokupio"
     */
    public void getUnclaimedRewardForUser(String userId, OnRewardFetchedListener listener) {
        Log.d(TAG, "getUnclaimedRewardForUser called for userId: " + userId);
        db.collection(COLLECTION_MISSION_REWARDS)
                .whereEqualTo("userId", userId)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "Query success - found " + queryDocumentSnapshots.size() + " documents");
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                        Log.d(TAG, "Document ID: " + document.getId() + ", exists: " + document.exists());
                        MissionReward reward = documentToReward(document);
                        if (reward != null) {
                            Log.d(TAG, "Found unclaimed reward for user " + userId + " - missionId: " + reward.getMissionId() + ", coins: " + reward.getCoinsEarned());
                            listener.onSuccess(reward);
                        } else {
                            Log.e(TAG, "documentToReward returned NULL for document " + document.getId());
                            listener.onSuccess(null);
                        }
                    } else {
                        Log.d(TAG, "No unclaimed rewards for user " + userId);
                        listener.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching unclaimed reward for user " + userId, e);
                    listener.onFailure(e);
                });
    }

    /**
     * Briše MissionReward nakon što je korisnik "pokupio" nagrade
     */
    public void deleteReward(String userId, String missionId, OnRewardDeletedListener listener) {
        db.collection(COLLECTION_MISSION_REWARDS)
                .whereEqualTo("userId", userId)
                .whereEqualTo("missionId", missionId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                        db.collection(COLLECTION_MISSION_REWARDS)
                                .document(document.getId())
                                .delete()
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Deleted mission reward for user " + userId);
                                    listener.onSuccess();
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error deleting mission reward", e);
                                    listener.onFailure(e);
                                });
                    } else {
                        listener.onSuccess(); // Već obrisan ili ne postoji
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error finding mission reward to delete", e);
                    listener.onFailure(e);
                });
    }

    // ============ HELPER METODE ============

    /**
     * Konvertuje Firestore DocumentSnapshot u MissionReward objekat
     */
    private MissionReward documentToReward(DocumentSnapshot document) {
        try {
            Log.d(TAG, "documentToReward - converting document: " + document.getId());
            String userId = document.getString("userId");
            String missionId = document.getString("missionId");
            Long coinsEarnedLong = document.getLong("coinsEarned");
            int coinsEarned = coinsEarnedLong != null ? coinsEarnedLong.intValue() : 0;

            Log.d(TAG, "Document data - userId: " + userId + ", missionId: " + missionId + ", coins: " + coinsEarned);

            // Rekonstruiši Equipment objekte iz ID-eva
            List<String> equipmentIds = (List<String>) document.get("equipmentIds");
            Log.d(TAG, "Equipment IDs: " + (equipmentIds != null ? equipmentIds.size() + " items" : "NULL"));

            List<Equipment> equipmentRewards = new ArrayList<>();
            if (equipmentIds != null) {
                for (String equipmentId : equipmentIds) {
                    Equipment equipment = EquipmentFactory.getEquipmentById(equipmentId);
                    if (equipment != null) {
                        equipmentRewards.add(equipment);
                        Log.d(TAG, "Added equipment: " + equipmentId);
                    } else {
                        Log.w(TAG, "Equipment not found for ID: " + equipmentId);
                    }
                }
            }

            MissionReward reward = new MissionReward(userId, missionId, coinsEarned, equipmentRewards);
            Log.d(TAG, "Successfully created MissionReward object");
            return reward;
        } catch (Exception e) {
            Log.e(TAG, "Error converting document to MissionReward", e);
            return null;
        }
    }
}
