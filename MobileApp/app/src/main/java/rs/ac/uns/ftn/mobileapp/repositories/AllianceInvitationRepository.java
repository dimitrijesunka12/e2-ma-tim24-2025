package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.enums.AllianceInvitationStatus;
import rs.ac.uns.ftn.mobileapp.models.AllianceInvitation;

public class AllianceInvitationRepository {
    private static final String TAG = "AllianceInvitationRepo";
    private static final String COLLECTION_ALLIANCE_INVITATIONS = "allianceInvitations";

    private FirebaseFirestore db;

    public AllianceInvitationRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    // Listener interfaces
    public interface OnInvitationCreatedListener {
        void onSuccess(String invitationId);
        void onFailure(Exception e);
    }

    public interface OnInvitationFetchedListener {
        void onSuccess(AllianceInvitation invitation);
        void onFailure(Exception e);
    }

    public interface OnInvitationsListFetchedListener {
        void onSuccess(List<AllianceInvitation> invitations);
        void onFailure(Exception e);
    }

    public interface OnInvitationUpdatedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    // Create an alliance invitation
    public void createInvitation(AllianceInvitation invitation, OnInvitationCreatedListener listener) {
        Map<String, Object> invitationData = new HashMap<>();
        invitationData.put("allianceId", invitation.getAllianceId());
        invitationData.put("fromUserId", invitation.getFromUserId());
        invitationData.put("toUserId", invitation.getToUserId());
        invitationData.put("status", invitation.getStatus().name());
        invitationData.put("createdAt", invitation.getCreatedAt());

        db.collection(COLLECTION_ALLIANCE_INVITATIONS)
                .add(invitationData)
                .addOnSuccessListener(documentReference -> {
                    String invitationId = documentReference.getId();
                    invitation.setFirebaseUid(invitationId);
                    Log.d(TAG, "Alliance invitation created with ID: " + invitationId);
                    listener.onSuccess(invitationId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating alliance invitation", e);
                    listener.onFailure(e);
                });
    }

    // Get a specific invitation by ID
    public void getInvitation(String invitationId, OnInvitationFetchedListener listener) {
        db.collection(COLLECTION_ALLIANCE_INVITATIONS)
                .document(invitationId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        AllianceInvitation invitation = documentToInvitation(documentSnapshot);
                        listener.onSuccess(invitation);
                    } else {
                        listener.onFailure(new Exception("Alliance invitation not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching alliance invitation", e);
                    listener.onFailure(e);
                });
    }

    // Get all pending invitations for a user
    public void getPendingInvitationsForUser(String userId, OnInvitationsListFetchedListener listener) {
        db.collection(COLLECTION_ALLIANCE_INVITATIONS)
                .whereEqualTo("toUserId", userId)
                .whereEqualTo("status", AllianceInvitationStatus.PENDING.name())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<AllianceInvitation> invitations = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        invitations.add(documentToInvitation(doc));
                    }
                    Log.d(TAG, "Found " + invitations.size() + " pending invitations for user");
                    listener.onSuccess(invitations);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching pending invitations", e);
                    listener.onFailure(e);
                });
    }

    // Get all invitations for an alliance
    public void getInvitationsForAlliance(String allianceId, OnInvitationsListFetchedListener listener) {
        db.collection(COLLECTION_ALLIANCE_INVITATIONS)
                .whereEqualTo("allianceId", allianceId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<AllianceInvitation> invitations = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        invitations.add(documentToInvitation(doc));
                    }
                    Log.d(TAG, "Found " + invitations.size() + " invitations for alliance");
                    listener.onSuccess(invitations);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching invitations for alliance", e);
                    listener.onFailure(e);
                });
    }

    // Get pending invitations for an alliance
    public void getPendingInvitationsForAlliance(String allianceId, OnInvitationsListFetchedListener listener) {
        db.collection(COLLECTION_ALLIANCE_INVITATIONS)
                .whereEqualTo("allianceId", allianceId)
                .whereEqualTo("status", AllianceInvitationStatus.PENDING.name())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<AllianceInvitation> invitations = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        invitations.add(documentToInvitation(doc));
                    }
                    Log.d(TAG, "Found " + invitations.size() + " pending invitations for alliance");
                    listener.onSuccess(invitations);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching pending invitations for alliance", e);
                    listener.onFailure(e);
                });
    }

    // Check if user has pending invitation for specific alliance
    public void checkPendingInvitation(String allianceId, String userId, OnInvitationFetchedListener listener) {
        db.collection(COLLECTION_ALLIANCE_INVITATIONS)
                .whereEqualTo("allianceId", allianceId)
                .whereEqualTo("toUserId", userId)
                .whereEqualTo("status", AllianceInvitationStatus.PENDING.name())
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        AllianceInvitation invitation = documentToInvitation(querySnapshot.getDocuments().get(0));
                        listener.onSuccess(invitation);
                    } else {
                        listener.onFailure(new Exception("No pending invitation found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking pending invitation", e);
                    listener.onFailure(e);
                });
    }

    // Update invitation status (accept/reject)
    public void updateInvitationStatus(String invitationId, AllianceInvitationStatus status, OnInvitationUpdatedListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status.name());

        db.collection(COLLECTION_ALLIANCE_INVITATIONS)
                .document(invitationId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Alliance invitation status updated to: " + status.name());
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating alliance invitation status", e);
                    listener.onFailure(e);
                });
    }

    // Delete an invitation
    public void deleteInvitation(String invitationId, OnInvitationUpdatedListener listener) {
        db.collection(COLLECTION_ALLIANCE_INVITATIONS)
                .document(invitationId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Alliance invitation deleted");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting alliance invitation", e);
                    listener.onFailure(e);
                });
    }

    // Delete all invitations for an alliance
    public void deleteAllInvitationsForAlliance(String allianceId, OnInvitationUpdatedListener listener) {
        db.collection(COLLECTION_ALLIANCE_INVITATIONS)
                .whereEqualTo("allianceId", allianceId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        listener.onSuccess();
                        return;
                    }

                    int totalDeletions = querySnapshot.size();
                    int[] completedDeletions = {0};

                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        doc.getReference().delete()
                                .addOnSuccessListener(aVoid -> {
                                    completedDeletions[0]++;
                                    if (completedDeletions[0] == totalDeletions) {
                                        Log.d(TAG, "All invitations for alliance deleted");
                                        listener.onSuccess();
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error deleting invitation in batch", e);
                                    listener.onFailure(e);
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching invitations for deletion", e);
                    listener.onFailure(e);
                });
    }

    // Helper method to convert Firestore document to AllianceInvitation object
    private AllianceInvitation documentToInvitation(DocumentSnapshot doc) {
        String firebaseUid = doc.getId();
        String allianceId = doc.getString("allianceId");
        String fromUserId = doc.getString("fromUserId");
        String toUserId = doc.getString("toUserId");
        String statusStr = doc.getString("status");
        Long createdAt = doc.getLong("createdAt");

        AllianceInvitationStatus status = AllianceInvitationStatus.valueOf(statusStr);

        return new AllianceInvitation(firebaseUid, allianceId, fromUserId, toUserId, status, createdAt);
    }
}
