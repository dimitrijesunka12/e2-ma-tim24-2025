package rs.ac.uns.ftn.mobileapp.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.activities.FriendsActivity;

public class NotificationHelper {

    private static final String CHANNEL_ID = "friend_requests_channel";
    private static final String CHANNEL_NAME = "Friend Requests";
    private static final String CHANNEL_DESCRIPTION = "Notifications for friend requests";
    private static final int NOTIFICATION_ID_FRIEND_REQUEST = 1001;

    /**
     * Creates notification channel for Android O and above
     */
    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager == null) return;

            // Friend requests channel
            NotificationChannel friendRequestChannel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            friendRequestChannel.setDescription(CHANNEL_DESCRIPTION);
            friendRequestChannel.enableVibration(true);
            friendRequestChannel.enableLights(true);

            notificationManager.createNotificationChannel(friendRequestChannel);
        }
    }

    /**
     * Shows a notification for a new friend request
     * @param context Application context
     * @param fromUsername Username of the user who sent the friend request
     * @param fromUserId User ID of the sender
     */
    public static void showFriendRequestNotification(Context context, String fromUsername, String fromUserId) {
        // Create intent to open FriendsActivity when notification is clicked
        Intent intent = new Intent(context, FriendsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("open_tab", 2); // Open friend requests tab

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Build notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Novi zahtev za prijateljstvo")
                .setContentText(fromUsername + " želi da bude vaš prijatelj")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(fromUsername + " vam je poslao zahtev za prijateljstvo. Kliknite da vidite."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setVibrate(new long[]{0, 500, 200, 500});

        // Show notification
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        try {
            notificationManager.notify(NOTIFICATION_ID_FRIEND_REQUEST, builder.build());
        } catch (SecurityException e) {
            // Permission not granted
            e.printStackTrace();
        }
    }

    /**
     * Shows a notification when friend request is accepted
     * @param context Application context
     * @param username Username of the user who accepted the request
     */
    public static void showFriendRequestAcceptedNotification(Context context, String username) {
        Intent intent = new Intent(context, FriendsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("open_tab", 1); // Open friends tab

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Zahtev prihvaćen!")
                .setContentText(username + " je prihvatio vaš zahtev za prijateljstvo")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(username + " je prihvatio vaš zahtev za prijateljstvo. Sada ste prijatelji!"))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        try {
            notificationManager.notify(NOTIFICATION_ID_FRIEND_REQUEST + 1, builder.build());
        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }

    /**
     * Cancels all friend request notifications
     */
    public static void cancelFriendRequestNotifications(Context context) {
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        notificationManager.cancel(NOTIFICATION_ID_FRIEND_REQUEST);
    }
}
