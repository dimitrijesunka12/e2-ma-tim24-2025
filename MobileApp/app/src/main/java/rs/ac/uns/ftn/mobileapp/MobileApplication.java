package rs.ac.uns.ftn.mobileapp;

import android.app.Application;
import android.util.Log;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

import rs.ac.uns.ftn.mobileapp.utils.NotificationHelper;
import rs.ac.uns.ftn.mobileapp.workers.CleanupExpiredUsersWorker;

public class MobileApplication extends Application {

    private static final String TAG = "MobileApplication";
    private static final String CLEANUP_WORK_NAME = "cleanup_expired_users";

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "Application started");

        // Initialize notification channels
        NotificationHelper.createNotificationChannel(this);

        // Schedule periodic cleanup work
        scheduleCleanupWork();

        // Schedule one-time cleanup work for testing (runs 2 minutes after app starts)
        scheduleOneTimeCleanupWork();
    }

    private void scheduleCleanupWork() {
        // Constraints: requires internet connection
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        // Periodic work request - runs every 24 hours
        PeriodicWorkRequest cleanupWorkRequest = new PeriodicWorkRequest.Builder(
                CleanupExpiredUsersWorker.class,
                24, TimeUnit.HOURS, // Repeat interval
                15, TimeUnit.MINUTES  // Flex interval - can run 15 minutes before or after
        )
                .setConstraints(constraints)
                .build();

        // Enqueue the work - KEEP means it won't replace existing work
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                CLEANUP_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                cleanupWorkRequest
        );

        Log.d(TAG, "Cleanup work scheduled - runs every 24 hours");
    }

    private void scheduleOneTimeCleanupWork() {
        // Constraints: requires internet connection
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        // One-time work request - runs 2 minutes after app starts
        OneTimeWorkRequest oneTimeCleanupWork = new OneTimeWorkRequest.Builder(CleanupExpiredUsersWorker.class)
                .setInitialDelay(2, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build();

        // Enqueue the one-time work
        WorkManager.getInstance(this).enqueue(oneTimeCleanupWork);

        Log.d(TAG, "One-time cleanup work scheduled - runs 2 minutes after app start");
    }
}
