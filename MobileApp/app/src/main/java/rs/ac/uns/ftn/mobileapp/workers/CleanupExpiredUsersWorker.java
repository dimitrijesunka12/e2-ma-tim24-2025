package rs.ac.uns.ftn.mobileapp.workers;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class CleanupExpiredUsersWorker extends Worker {

    private static final String TAG = "CleanupWorker";
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    public CleanupExpiredUsersWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.d(TAG, "Starting cleanup of expired unverified users");

        try {
            long currentTime = System.currentTimeMillis();
            long fiveMinutesAgo = currentTime - (5 * 60 * 1000); // 5 minutes in milliseconds

            CountDownLatch latch = new CountDownLatch(1);
            AtomicInteger deletedCount = new AtomicInteger(0);

            // Query expired unverified users
            db.collection("users")
                    .whereLessThan("registrationTimestamp", fiveMinutesAgo)
                    .whereEqualTo("emailVerified", false)
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        if (queryDocumentSnapshots.isEmpty()) {
                            Log.d(TAG, "No expired users found");
                            latch.countDown();
                            return;
                        }

                        int totalUsers = queryDocumentSnapshots.size();
                        Log.d(TAG, "Found " + totalUsers + " expired users to delete");

                        CountDownLatch deletionLatch = new CountDownLatch(totalUsers);

                        for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                            String firebaseUid = document.getString("firebaseUid");
                            if (firebaseUid != null) {
                                deleteExpiredUser(firebaseUid, deletedCount, deletionLatch);
                            } else {
                                deletionLatch.countDown();
                            }
                        }

                        // Wait for all deletions to complete
                        new Thread(() -> {
                            try {
                                deletionLatch.await(30, TimeUnit.SECONDS);
                            } catch (InterruptedException e) {
                                Log.e(TAG, "Deletion wait interrupted", e);
                            }
                            latch.countDown();
                        }).start();
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error querying expired users", e);
                        latch.countDown();
                    });

            // Wait for the query to complete
            latch.await(60, TimeUnit.SECONDS);

            Log.d(TAG, "Cleanup completed. Deleted " + deletedCount.get() + " users");
            return Result.success();

        } catch (Exception e) {
            Log.e(TAG, "Error during cleanup", e);
            return Result.failure();
        }
    }

    private void deleteExpiredUser(String firebaseUid, AtomicInteger deletedCount, CountDownLatch latch) {
        // Delete from Firestore
        db.collection("users")
                .document(firebaseUid)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Deleted user from Firestore: " + firebaseUid);
                    deletedCount.incrementAndGet();
                    latch.countDown();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete user from Firestore: " + firebaseUid, e);
                    latch.countDown();
                });

        // Note: Deleting from Firebase Auth requires Admin SDK which is not available on client side
        // Firebase Auth users will remain but won't be able to login without verified email
        // They will be cleaned up by the login flow when they attempt to login
    }
}
