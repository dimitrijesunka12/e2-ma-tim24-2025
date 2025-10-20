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

import java.util.HashMap;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.MainActivity;
import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.activities.AllianceMessagesActivity;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;

public class AllianceMessageListenerService extends Service {

    private static final String TAG = "AllianceMessageListener";
    private static final String SERVICE_CHANNEL_ID = "alliance_message_listener_service_channel";
    private static final String CHANNEL_ID = "alliance_messages_channel";
    private static final int FOREGROUND_NOTIFICATION_ID = 1002;
    private static final int NOTIFICATION_ID_BASE = 3000;

    private FirebaseFirestore db;
    private ListenerRegistration messageListener;
    private String currentUserId;
    private String currentUserAllianceId;

    private FirestoreUserRepository userRepository;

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

        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            currentUserId = firebaseUser.getUid();
            loadUserAndStartListening();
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
            serviceChannel.setDescription("Omogućava praćenje poruka saveza u pozadini");
            serviceChannel.setShowBadge(false);

            // Channel for alliance messages
            NotificationChannel messageChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Poruke saveza",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            messageChannel.setDescription("Notifikacije za nove poruke u savezu");

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(serviceChannel);
                notificationManager.createNotificationChannel(messageChannel);
            }
        }
    }

    private Notification createForegroundNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
                .setContentTitle("Praćenje poruka saveza")
                .setContentText("Pratiš poruke saveza")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();
    }

    private void loadUserAndStartListening() {
        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                currentUserAllianceId = user.getAllianceId();

                if (currentUserAllianceId != null && !currentUserAllianceId.isEmpty()) {
                    startListening();
                } else {
                    Log.d(TAG, "User is not in any alliance, not starting listener");
                }
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading user", e);
                stopSelf();
            }
        });
    }

    private void startListening() {
        Log.d(TAG, "Starting to listen for alliance messages in alliance: " + currentUserAllianceId);

        messageListener = db.collection("alliance_messages")
                .whereEqualTo("allianceId", currentUserAllianceId)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening to alliance messages", error);
                        return;
                    }

                    if (snapshots != null) {
                        for (DocumentChange dc : snapshots.getDocumentChanges()) {
                            if (dc.getType() == DocumentChange.Type.ADDED) {
                                String senderId = dc.getDocument().getString("senderUserId");
                                String senderUsername = dc.getDocument().getString("senderUsername");
                                String messageText = dc.getDocument().getString("messageText");
                                Long timestamp = dc.getDocument().getLong("timestamp");

                                // Only show notification if message is from another user
                                if (senderId != null && !senderId.equals(currentUserId)) {
                                    showMessageNotification(senderUsername, messageText);
                                }
                            }
                        }
                    }
                });
    }

    private void showMessageNotification(String senderUsername, String messageText) {
        // Load current user's alliance to get alliance name
        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                String allianceId = user.getAllianceId();
                if (allianceId != null) {
                    showNotification(senderUsername, messageText, allianceId);
                }
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading user for notification", e);
            }
        });
    }

    private void showNotification(String senderUsername, String messageText, String allianceId) {
        Intent intent = new Intent(this, AllianceMessagesActivity.class);
        intent.putExtra("ALLIANCE_ID", allianceId);
        intent.putExtra("ALLIANCE_NAME", "Savez"); // You can load alliance name if needed
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String notificationText = messageText;
        if (messageText.length() > 50) {
            notificationText = messageText.substring(0, 50) + "...";
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Nova poruka od " + senderUsername)
                .setContentText(notificationText)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(messageText))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        int notificationId = getNotificationId();
        notificationManager.notify(notificationId, builder.build());

        Log.d(TAG, "Notification shown for message from: " + senderUsername);
    }

    private int getNotificationId() {
        return nextNotificationId++;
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
        if (messageListener != null) {
            messageListener.remove();
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
