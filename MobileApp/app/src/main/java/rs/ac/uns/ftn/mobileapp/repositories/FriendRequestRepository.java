package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.enums.FriendRequestStatus;
import rs.ac.uns.ftn.mobileapp.models.FriendRequest;

public class FriendRequestRepository {
    private static final String TAG = "FriendRequestRepo";
    private static final String COLLECTION_FRIEND_REQUESTS = "friendRequests";

    private FirebaseFirestore db;

    public FriendRequestRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    // Listener interfaces
    public interface OnFriendRequestCreatedListener {
        void onSuccess(String requestId);
        void onFailure(Exception e);
    }

    public interface OnFriendRequestFetchedListener {
        void onSuccess(FriendRequest request);
        void onFailure(Exception e);
    }

    public interface OnFriendRequestsListFetchedListener {
        void onSuccess(List<FriendRequest> requests);
        void onFailure(Exception e);
    }

    public interface OnFriendRequestUpdatedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    public interface OnFriendRequestStatusCheckListener {
        void onResult(FriendRequest existingRequest);
        void onNoRequest();
        void onFailure(Exception e);
    }

    // Create a friend request
    public void createFriendRequest(FriendRequest request, OnFriendRequestCreatedListener listener) {
        Map<String, Object> requestData = new HashMap<>();
        requestData.put("fromUserId", request.getFromUserId());
        requestData.put("toUserId", request.getToUserId());
        requestData.put("status", request.getStatus().name());
        requestData.put("createdAt", request.getCreatedAt());

        db.collection(COLLECTION_FRIEND_REQUESTS)
                .add(requestData)
                .addOnSuccessListener(documentReference -> {
                    String requestId = documentReference.getId();
                    request.setFirebaseUid(requestId);
                    Log.d(TAG, "Friend request created with ID: " + requestId);
                    listener.onSuccess(requestId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating friend request", e);
                    listener.onFailure(e);
                });
    }

    // Get a specific friend request by ID
    public void getFriendRequest(String requestId, OnFriendRequestFetchedListener listener) {
        db.collection(COLLECTION_FRIEND_REQUESTS)
                .document(requestId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        FriendRequest request = documentToFriendRequest(documentSnapshot);
                        listener.onSuccess(request);
                    } else {
                        listener.onFailure(new Exception("Friend request not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching friend request", e);
                    listener.onFailure(e);
                });
    }

    // Get all pending requests sent TO a user
    public void getPendingRequestsForUser(String userId, OnFriendRequestsListFetchedListener listener) {
        db.collection(COLLECTION_FRIEND_REQUESTS)
                .whereEqualTo("toUserId", userId)
                .whereEqualTo("status", FriendRequestStatus.PENDING.name())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<FriendRequest> requests = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        requests.add(documentToFriendRequest(doc));
                    }
                    Log.d(TAG, "Found " + requests.size() + " pending requests for user");
                    listener.onSuccess(requests);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching pending requests", e);
                    listener.onFailure(e);
                });
    }

    // Get all pending requests sent BY a user
    public void getSentPendingRequests(String userId, OnFriendRequestsListFetchedListener listener) {
        db.collection(COLLECTION_FRIEND_REQUESTS)
                .whereEqualTo("fromUserId", userId)
                .whereEqualTo("status", FriendRequestStatus.PENDING.name())
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<FriendRequest> requests = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        requests.add(documentToFriendRequest(doc));
                    }
                    Log.d(TAG, "Found " + requests.size() + " sent pending requests");
                    listener.onSuccess(requests);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching sent requests", e);
                    listener.onFailure(e);
                });
    }

    // Check if a friend request already exists between two users (in either direction)
    public void checkExistingRequest(String userId1, String userId2, OnFriendRequestStatusCheckListener listener) {
        // Check if userId1 sent to userId2
        db.collection(COLLECTION_FRIEND_REQUESTS)
                .whereEqualTo("fromUserId", userId1)
                .whereEqualTo("toUserId", userId2)
                .whereEqualTo("status", FriendRequestStatus.PENDING.name())
                .get()
                .addOnSuccessListener(querySnapshot1 -> {
                    if (!querySnapshot1.isEmpty()) {
                        FriendRequest request = documentToFriendRequest(querySnapshot1.getDocuments().get(0));
                        listener.onResult(request);
                    } else {
                        // Check if userId2 sent to userId1
                        db.collection(COLLECTION_FRIEND_REQUESTS)
                                .whereEqualTo("fromUserId", userId2)
                                .whereEqualTo("toUserId", userId1)
                                .whereEqualTo("status", FriendRequestStatus.PENDING.name())
                                .get()
                                .addOnSuccessListener(querySnapshot2 -> {
                                    if (!querySnapshot2.isEmpty()) {
                                        FriendRequest request = documentToFriendRequest(querySnapshot2.getDocuments().get(0));
                                        listener.onResult(request);
                                    } else {
                                        listener.onNoRequest();
                                    }
                                })
                                .addOnFailureListener(listener::onFailure);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking existing request", e);
                    listener.onFailure(e);
                });
    }

    // Update friend request status (accept/reject)
    public void updateRequestStatus(String requestId, FriendRequestStatus status, OnFriendRequestUpdatedListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status.name());

        db.collection(COLLECTION_FRIEND_REQUESTS)
                .document(requestId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Friend request status updated to: " + status.name());
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating friend request status", e);
                    listener.onFailure(e);
                });
    }

    // Delete a friend request
    public void deleteFriendRequest(String requestId, OnFriendRequestUpdatedListener listener) {
        db.collection(COLLECTION_FRIEND_REQUESTS)
                .document(requestId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Friend request deleted");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting friend request", e);
                    listener.onFailure(e);
                });
    }

    // Helper method to convert Firestore document to FriendRequest object
    private FriendRequest documentToFriendRequest(DocumentSnapshot doc) {
        String firebaseUid = doc.getId();
        String fromUserId = doc.getString("fromUserId");
        String toUserId = doc.getString("toUserId");
        String statusStr = doc.getString("status");
        Long createdAt = doc.getLong("createdAt");

        FriendRequestStatus status = FriendRequestStatus.valueOf(statusStr);

        return new FriendRequest(firebaseUid, fromUserId, toUserId, status, createdAt);
    }
}
