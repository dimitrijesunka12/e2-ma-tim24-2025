package rs.ac.uns.ftn.mobileapp.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import rs.ac.uns.ftn.mobileapp.MainActivity;
import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.enums.FriendRequestStatus;
import rs.ac.uns.ftn.mobileapp.models.FriendRequest;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.utils.NotificationHelper;

public class FriendRequestListenerService extends Service {
    private static final String TAG = "FriendRequestListener";
    private static final String CHANNEL_ID = "friend_listener_service_channel";
    private static final int FOREGROUND_NOTIFICATION_ID = 1000;

    private FirebaseFirestore db;
    private FirestoreUserRepository userRepository;
    private String currentUserId;
    private ListenerRegistration pendingRequestsListener;
    private ListenerRegistration acceptedRequestsListener;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "Service created");

        createNotificationChannel();
        startForeground(FOREGROUND_NOTIFICATION_ID, createForegroundNotification());

        db = FirebaseFirestore.getInstance();
        userRepository = new FirestoreUserRepository();

        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            currentUserId = firebaseUser.getUid();
            startListening();
        } else {
            Log.e(TAG, "No authenticated user");
            stopSelf();
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Listener servisi",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Omogućava praćenje zahteva za prijateljstvo u pozadini");
            channel.setShowBadge(false);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private Notification createForegroundNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Praćenje zahteva za prijateljstvo")
                .setContentText("Pratiš zahteve za prijateljstvo")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();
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
