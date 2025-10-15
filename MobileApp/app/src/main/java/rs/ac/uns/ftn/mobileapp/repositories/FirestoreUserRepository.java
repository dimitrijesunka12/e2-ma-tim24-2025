package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.models.User;

public class FirestoreUserRepository {
    private static final String TAG = "FirestoreUserRepo";
    private static final String COLLECTION_USERS = "users";

    private FirebaseFirestore db;

    public FirestoreUserRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    public interface OnUserCreatedListener {
        void onSuccess(String userId);
        void onFailure(Exception e);
    }

    public interface OnUserFetchedListener {
        void onSuccess(User user);
        void onFailure(Exception e);
    }

    public interface OnUsernameCheckListener {
        void onResult(boolean isAvailable);
        void onFailure(Exception e);
    }

    public void createUser(User user, OnUserCreatedListener listener) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("firebaseUid", user.getFirebaseUid());
        userData.put("email", user.getEmail());
        userData.put("username", user.getUsername());
        userData.put("avatarId", user.getAvatarId());
        userData.put("emailVerified", user.isEmailVerified());
        userData.put("registrationTimestamp", user.getRegistrationTimestamp());

        db.collection(COLLECTION_USERS)
                .document(user.getFirebaseUid())
                .set(userData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User created in Firestore");
                    listener.onSuccess(user.getFirebaseUid());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating user in Firestore", e);
                    listener.onFailure(e);
                });
    }

    public void getUserByFirebaseUid(String firebaseUid, OnUserFetchedListener listener) {
        db.collection(COLLECTION_USERS)
                .document(firebaseUid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshotToUser(documentSnapshot);
                        listener.onSuccess(user);
                    } else {
                        listener.onFailure(new Exception("User not found"));
                    }
                })
                .addOnFailureListener(listener::onFailure);
    }

    public void isUsernameAvailable(String username, OnUsernameCheckListener listener) {
        db.collection(COLLECTION_USERS)
                .whereEqualTo("username", username)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    boolean isAvailable = queryDocumentSnapshots.isEmpty();
                    listener.onResult(isAvailable);
                })
                .addOnFailureListener(listener::onFailure);
    }

    public void updateEmailVerificationStatus(String firebaseUid, boolean verified) {
        db.collection(COLLECTION_USERS)
                .document(firebaseUid)
                .update("emailVerified", verified)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Email verification status updated"))
                .addOnFailureListener(e -> Log.e(TAG, "Error updating email verification", e));
    }

    public void deleteUser(String firebaseUid) {
        db.collection(COLLECTION_USERS)
                .document(firebaseUid)
                .delete()
                .addOnSuccessListener(aVoid -> Log.d(TAG, "User deleted from Firestore"))
                .addOnFailureListener(e -> Log.e(TAG, "Error deleting user", e));
    }

    public void deleteUnverifiedExpiredUsers() {
        long currentTime = System.currentTimeMillis();
        long twentyFourHoursAgo = currentTime - (24 * 60 * 60 * 1000);

        db.collection(COLLECTION_USERS)
                .whereLessThan("registrationTimestamp", twentyFourHoursAgo)
                .whereEqualTo("emailVerified", false)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                        document.getReference().delete();
                        Log.d(TAG, "Deleted expired unverified user: " + document.getId());
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error deleting expired users", e));
    }

    private User documentSnapshotToUser(DocumentSnapshot doc) {
        User user = new User();
        user.setFirebaseUid(doc.getString("firebaseUid"));
        user.setEmail(doc.getString("email"));
        user.setUsername(doc.getString("username"));
        user.setAvatarId(doc.getLong("avatarId").intValue());
        user.setEmailVerified(doc.getBoolean("emailVerified"));
        user.setRegistrationTimestamp(doc.getLong("registrationTimestamp"));
        return user;
    }
}
