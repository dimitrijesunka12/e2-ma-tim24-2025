package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.models.Alliance;

public class AllianceRepository {
    private static final String TAG = "AllianceRepo";
    private static final String COLLECTION_ALLIANCES = "alliances";

    private FirebaseFirestore db;

    public AllianceRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    // Listener interfaces
    public interface OnAllianceCreatedListener {
        void onSuccess(String allianceId);
        void onFailure(Exception e);
    }

    public interface OnAllianceFetchedListener {
        void onSuccess(Alliance alliance);
        void onFailure(Exception e);
    }

    public interface OnAlliancesListFetchedListener {
        void onSuccess(List<Alliance> alliances);
        void onFailure(Exception e);
    }

    public interface OnAllianceUpdatedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    // Create a new alliance
    public void createAlliance(Alliance alliance, OnAllianceCreatedListener listener) {
        Map<String, Object> allianceData = new HashMap<>();
        allianceData.put("name", alliance.getName());
        allianceData.put("leaderId", alliance.getLeaderId());
        allianceData.put("isMissionActive", alliance.isMissionActive());
        allianceData.put("memberIds", alliance.getMemberIds());
        allianceData.put("createdAt", alliance.getCreatedAt());

        db.collection(COLLECTION_ALLIANCES)
                .add(allianceData)
                .addOnSuccessListener(documentReference -> {
                    String allianceId = documentReference.getId();
                    alliance.setFirebaseUid(allianceId);
                    Log.d(TAG, "Alliance created with ID: " + allianceId);
                    listener.onSuccess(allianceId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating alliance", e);
                    listener.onFailure(e);
                });
    }

    // Get a specific alliance by ID
    public void getAlliance(String allianceId, OnAllianceFetchedListener listener) {
        db.collection(COLLECTION_ALLIANCES)
                .document(allianceId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Alliance alliance = documentToAlliance(documentSnapshot);
                        listener.onSuccess(alliance);
                    } else {
                        listener.onFailure(new Exception("Alliance not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching alliance", e);
                    listener.onFailure(e);
                });
    }

    // Get all alliances where user is a member
    public void getAlliancesForUser(String userId, OnAlliancesListFetchedListener listener) {
        db.collection(COLLECTION_ALLIANCES)
                .whereArrayContains("memberIds", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Alliance> alliances = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        alliances.add(documentToAlliance(doc));
                    }
                    Log.d(TAG, "Found " + alliances.size() + " alliances for user");
                    listener.onSuccess(alliances);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching alliances for user", e);
                    listener.onFailure(e);
                });
    }

    // Get alliances where user is the leader
    public void getAlliancesLedByUser(String userId, OnAlliancesListFetchedListener listener) {
        db.collection(COLLECTION_ALLIANCES)
                .whereEqualTo("leaderId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Alliance> alliances = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        alliances.add(documentToAlliance(doc));
                    }
                    Log.d(TAG, "Found " + alliances.size() + " alliances led by user");
                    listener.onSuccess(alliances);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching alliances led by user", e);
                    listener.onFailure(e);
                });
    }

    // Add a member to an alliance
    public void addMember(String allianceId, String userId, OnAllianceUpdatedListener listener) {
        db.collection(COLLECTION_ALLIANCES)
                .document(allianceId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Alliance alliance = documentToAlliance(documentSnapshot);
                        alliance.addMember(userId);

                        Map<String, Object> updates = new HashMap<>();
                        updates.put("memberIds", alliance.getMemberIds());

                        db.collection(COLLECTION_ALLIANCES)
                                .document(allianceId)
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Member added to alliance");
                                    listener.onSuccess();
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error updating alliance with new member", e);
                                    listener.onFailure(e);
                                });
                    } else {
                        listener.onFailure(new Exception("Alliance not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching alliance for adding member", e);
                    listener.onFailure(e);
                });
    }

    // Remove a member from an alliance
    public void removeMember(String allianceId, String userId, OnAllianceUpdatedListener listener) {
        db.collection(COLLECTION_ALLIANCES)
                .document(allianceId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Alliance alliance = documentToAlliance(documentSnapshot);
                        alliance.removeMember(userId);

                        Map<String, Object> updates = new HashMap<>();
                        updates.put("memberIds", alliance.getMemberIds());

                        db.collection(COLLECTION_ALLIANCES)
                                .document(allianceId)
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Member removed from alliance");
                                    listener.onSuccess();
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error updating alliance after removing member", e);
                                    listener.onFailure(e);
                                });
                    } else {
                        listener.onFailure(new Exception("Alliance not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching alliance for removing member", e);
                    listener.onFailure(e);
                });
    }

    // Update mission status
    public void updateMissionStatus(String allianceId, boolean isMissionActive, OnAllianceUpdatedListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("isMissionActive", isMissionActive);

        db.collection(COLLECTION_ALLIANCES)
                .document(allianceId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Alliance mission status updated");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating mission status", e);
                    listener.onFailure(e);
                });
    }

    // Delete an alliance
    public void deleteAlliance(String allianceId, OnAllianceUpdatedListener listener) {
        db.collection(COLLECTION_ALLIANCES)
                .document(allianceId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Alliance deleted");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting alliance", e);
                    listener.onFailure(e);
                });
    }

    // Delete alliance and update all members' allianceId to null
    public void deleteAllianceAndUpdateMembers(String allianceId, OnAllianceUpdatedListener listener) {
        // First, get the alliance to retrieve member IDs
        getAlliance(allianceId, new OnAllianceFetchedListener() {
            @Override
            public void onSuccess(Alliance alliance) {
                List<String> memberIds = alliance.getMemberIds();

                if (memberIds == null || memberIds.isEmpty()) {
                    // No members to update, just delete the alliance
                    deleteAlliance(allianceId, listener);
                    return;
                }

                // Update all members' allianceId to null
                final int[] updatedCount = {0};
                final boolean[] hasError = {false};

                for (String memberId : memberIds) {
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("allianceId", null);

                    db.collection("users")
                            .document(memberId)
                            .update(updates)
                            .addOnSuccessListener(aVoid -> {
                                updatedCount[0]++;
                                Log.d(TAG, "Updated member " + memberId + " allianceId to null");

                                // If all members updated, delete the alliance
                                if (updatedCount[0] == memberIds.size()) {
                                    if (!hasError[0]) {
                                        deleteAlliance(allianceId, listener);
                                    }
                                }
                            })
                            .addOnFailureListener(e -> {
                                hasError[0] = true;
                                updatedCount[0]++;
                                Log.e(TAG, "Error updating member " + memberId, e);

                                // If all update attempts completed (success or failure)
                                if (updatedCount[0] == memberIds.size()) {
                                    listener.onFailure(new Exception("Greška pri ažuriranju članova saveza"));
                                }
                            });
                }
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error fetching alliance for deletion", e);
                listener.onFailure(e);
            }
        });
    }

    // Update alliance name
    public void updateAllianceName(String allianceId, String newName, OnAllianceUpdatedListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", newName);

        db.collection(COLLECTION_ALLIANCES)
                .document(allianceId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Alliance name updated");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating alliance name", e);
                    listener.onFailure(e);
                });
    }

    // Update entire alliance object
    public void updateAlliance(String allianceId, Alliance alliance, OnAllianceUpdatedListener listener) {
        Map<String, Object> allianceData = new HashMap<>();
        allianceData.put("name", alliance.getName());
        allianceData.put("leaderId", alliance.getLeaderId());
        allianceData.put("isMissionActive", alliance.isMissionActive());
        allianceData.put("memberIds", alliance.getMemberIds());
        allianceData.put("createdAt", alliance.getCreatedAt());

        db.collection(COLLECTION_ALLIANCES)
                .document(allianceId)
                .update(allianceData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Alliance updated");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating alliance", e);
                    listener.onFailure(e);
                });
    }

    // Helper method to convert Firestore document to Alliance object
    private Alliance documentToAlliance(DocumentSnapshot doc) {
        String firebaseUid = doc.getId();
        String name = doc.getString("name");
        String leaderId = doc.getString("leaderId");
        Boolean isMissionActive = doc.getBoolean("isMissionActive");
        List<String> memberIds = (List<String>) doc.get("memberIds");
        Long createdAt = doc.getLong("createdAt");

        Alliance alliance = new Alliance(firebaseUid, name, leaderId,
                isMissionActive != null ? isMissionActive : false,
                memberIds != null ? memberIds : new ArrayList<>());
        alliance.setCreatedAt(createdAt);

        return alliance;
    }
}
