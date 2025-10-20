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
import com.google.firebase.firestore.QuerySnapshot;

import java.util.HashMap;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.MainActivity;
import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.activities.AllianceInvitationsActivity;
import rs.ac.uns.ftn.mobileapp.enums.AllianceInvitationStatus;
import rs.ac.uns.ftn.mobileapp.models.Alliance;
import rs.ac.uns.ftn.mobileapp.models.AllianceInvitation;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.AllianceRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;

public class AllianceInvitationListenerService extends Service {

    private static final String TAG = "AllianceInviteListener";
    private static final String SERVICE_CHANNEL_ID = "alliance_listener_service_channel";
    private static final String CHANNEL_ID = "alliance_invitations_channel";
    private static final int FOREGROUND_NOTIFICATION_ID = 1001;
    private static final int NOTIFICATION_ID_BASE = 2000;

    private FirebaseFirestore db;
    private ListenerRegistration invitationListener;
    private String currentUserId;

    private FirestoreUserRepository userRepository;
    private AllianceRepository allianceRepository;

    private Map<String, Integer> notificationIdMap = new HashMap<>();
    private int nextNotificationId = NOTIFICATION_ID_BASE;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "Service created");

        createNotificationChannels();
        startForeground(FOREGROUND_NOTIFICATION_ID, createForegroundNotification());

        db = FirebaseFirestore.getInstance();
        userRepository = new FirestoreUserRepository();
        allianceRepository = new AllianceRepository();

        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            currentUserId = firebaseUser.getUid();
            startListening();
        } else {
            Log.e(TAG, "No authenticated user");
            stopSelf();
        }
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Channel for foreground service
            NotificationChannel serviceChannel = new NotificationChannel(
                    SERVICE_CHANNEL_ID,
                    "Listener servisi",
                    NotificationManager.IMPORTANCE_LOW
            );
            serviceChannel.setDescription("Omogućava praćenje poziva u savez u pozadini");
            serviceChannel.setShowBadge(false);

            // Channel for alliance invitations
            NotificationChannel invitationChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Pozivi u savez",
                    NotificationManager.IMPORTANCE_HIGH
            );
            invitationChannel.setDescription("Notifikacije za pozive u savez");

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(serviceChannel);
                notificationManager.createNotificationChannel(invitationChannel);
            }
        }
    }

    private Notification createForegroundNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
                .setContentTitle("Praćenje poziva u savez")
                .setContentText("Pratiš pozive u savez")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();
    }

    private void startListening() {
        Log.d(TAG, "Starting to listen for alliance invitations for user: " + currentUserId);

        invitationListener = db.collection("allianceInvitations")
                .whereEqualTo("toUserId", currentUserId)
                .whereEqualTo("status", AllianceInvitationStatus.PENDING.name())
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening to alliance invitations", error);
                        return;
                    }

                    if (snapshots != null) {
                        for (DocumentChange dc : snapshots.getDocumentChanges()) {
                            switch (dc.getType()) {
                                case ADDED:
                                    handleNewInvitation(dc.getDocument().getId(),
                                            dc.getDocument().getString("allianceId"),
                                            dc.getDocument().getString("fromUserId"));
                                    break;
                                case MODIFIED:
                                    Log.d(TAG, "Invitation modified: " + dc.getDocument().getId());
                                    break;
                                case REMOVED:
                                    Log.d(TAG, "Invitation removed: " + dc.getDocument().getId());
                                    cancelNotification(dc.getDocument().getId());
                                    break;
                            }
                        }
                    }
                });
    }

    private void handleNewInvitation(String invitationId, String allianceId, String fromUserId) {
        Log.d(TAG, "New alliance invitation received from: " + fromUserId);

        // Get alliance details
        allianceRepository.getAlliance(allianceId, new AllianceRepository.OnAllianceFetchedListener() {
            @Override
            public void onSuccess(Alliance alliance) {
                // Get sender details
                userRepository.getUserByFirebaseUid(fromUserId, new FirestoreUserRepository.OnUserFetchedListener() {
                    @Override
                    public void onSuccess(User sender) {
                        showInvitationNotification(invitationId, alliance.getName(), sender.getUsername());
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Error loading sender details", e);
                        showInvitationNotification(invitationId, alliance.getName(), "Nepoznat korisnik");
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading alliance details", e);
            }
        });
    }

    private void showInvitationNotification(String invitationId, String allianceName, String senderName) {
        Intent intent = new Intent(this, AllianceInvitationsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Poziv u savez")
                .setContentText(senderName + " vas poziva u savez \"" + allianceName + "\"")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(senderName + " vas poziva da se pridružite savezu \"" + allianceName + "\". Otvorite aplikaciju da prihvatite ili odbijete poziv."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(false) // Don't auto-cancel - user must respond
                .setContentIntent(pendingIntent);

        NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        int notificationId = getNotificationId(invitationId);
        notificationManager.notify(notificationId, builder.build());

        Log.d(TAG, "Notification shown for invitation: " + invitationId);
    }

    private void cancelNotification(String invitationId) {
        Integer notificationId = notificationIdMap.get(invitationId);
        if (notificationId != null) {
            NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            notificationManager.cancel(notificationId);
            notificationIdMap.remove(invitationId);
            Log.d(TAG, "Notification cancelled for invitation: " + invitationId);
        }
    }

    private int getNotificationId(String invitationId) {
        if (!notificationIdMap.containsKey(invitationId)) {
            notificationIdMap.put(invitationId, nextNotificationId++);
        }
        return notificationIdMap.get(invitationId);
    }


    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "Service started");
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "Service destroyed");
        if (invitationListener != null) {
            invitationListener.remove();
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
