package rs.ac.uns.ftn.mobileapp.services;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import rs.ac.uns.ftn.mobileapp.enums.FriendRequestStatus;
import rs.ac.uns.ftn.mobileapp.models.FriendRequest;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.utils.NotificationHelper;

public class FriendRequestListenerService extends Service {
    private static final String TAG = "FriendRequestListener";

    private FirebaseFirestore db;
    private FirestoreUserRepository userRepository;
    private String currentUserId;
    private ListenerRegistration pendingRequestsListener;
    private ListenerRegistration acceptedRequestsListener;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "Service created");

        db = FirebaseFirestore.getInstance();
        userRepository = new FirestoreUserRepository();

        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            currentUserId = firebaseUser.getUid();
            startListening();
        }
    }

    private void startListening() {
        // Listen for new pending friend requests (requests sent TO current user)
        pendingRequestsListener = db.collection("friendRequests")
            .whereEqualTo("toUserId", currentUserId)
            .whereEqualTo("status", FriendRequestStatus.PENDING.name())
            .addSnapshotListener((snapshots, error) -> {
                if (error != null) {
                    Log.e(TAG, "Error listening for pending requests", error);
                    return;
                }

                if (snapshots != null) {
                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        if (dc.getType() == DocumentChange.Type.ADDED) {
                            FriendRequest request = dc.getDocument().toObject(FriendRequest.class);
                            request.setFirebaseUid(dc.getDocument().getId());

                            // Notify about new friend request
                            notifyNewFriendRequest(request);
                        }
                    }
                }
            });

        // Listen for accepted friend requests (requests sent BY current user that got accepted)
        acceptedRequestsListener = db.collection("friendRequests")
            .whereEqualTo("fromUserId", currentUserId)
            .whereEqualTo("status", FriendRequestStatus.ACCEPTED.name())
            .addSnapshotListener((snapshots, error) -> {
                if (error != null) {
                    Log.e(TAG, "Error listening for accepted requests", error);
                    return;
                }

                if (snapshots != null) {
                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        if (dc.getType() == DocumentChange.Type.MODIFIED) {
                            FriendRequest request = dc.getDocument().toObject(FriendRequest.class);
                            request.setFirebaseUid(dc.getDocument().getId());

                            // Notify about accepted friend request
                            notifyAcceptedFriendRequest(request);
                        }
                    }
                }
            });
    }

    private void notifyNewFriendRequest(FriendRequest request) {
        // Load the user who sent the request
        userRepository.getUserByFirebaseUid(request.getFromUserId(),
            new FirestoreUserRepository.OnUserFetchedListener() {
                @Override
                public void onSuccess(User user) {
                    Log.d(TAG, "New friend request from: " + user.getUsername());
                    NotificationHelper.showFriendRequestNotification(
                        getApplicationContext(),
                        user.getUsername(),
                        user.getFirebaseUid()
                    );
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error loading user for notification", e);
                }
            });
    }

    private void notifyAcceptedFriendRequest(FriendRequest request) {
        // Load the user who accepted the request
        userRepository.getUserByFirebaseUid(request.getToUserId(),
            new FirestoreUserRepository.OnUserFetchedListener() {
                @Override
                public void onSuccess(User user) {
                    Log.d(TAG, "Friend request accepted by: " + user.getUsername());
                    NotificationHelper.showFriendRequestAcceptedNotification(
                        getApplicationContext(),
                        user.getUsername()
                    );
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error loading user for notification", e);
                }
            });
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY; // Service will be restarted if killed
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "Service destroyed");

        // Unregister listeners
        if (pendingRequestsListener != null) {
            pendingRequestsListener.remove();
        }
        if (acceptedRequestsListener != null) {
            acceptedRequestsListener.remove();
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
