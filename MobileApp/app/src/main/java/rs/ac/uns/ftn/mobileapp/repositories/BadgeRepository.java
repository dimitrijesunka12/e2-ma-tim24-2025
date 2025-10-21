package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.models.Badge;

/**
 * Repository za upravljanje Badge objektima u Firestore.
 * Svaki badge predstavlja jednu završenu specijalnu misiju.
 */
public class BadgeRepository {

    private static final String TAG = "BadgeRepository";
    private static final String COLLECTION_BADGES = "badges";

    private FirebaseFirestore db;

    public BadgeRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    // ============ LISTENER INTERFEJSI ============

    public interface OnBadgeCreatedListener {
        void onSuccess(String badgeId);
        void onFailure(Exception e);
    }

    public interface OnBadgesFetchedListener {
        void onSuccess(List<Badge> badges);
        void onFailure(Exception e);
    }

    public interface OnBadgeCountFetchedListener {
        void onSuccess(int count);
        void onFailure(Exception e);
    }

    // ============ CRUD OPERACIJE ============

    /**
     * Kreira novi badge za korisnika
     *
     * @param badge Badge objekat koji se kreira
     * @param listener Callback listener
     */
    public void createBadge(Badge badge, OnBadgeCreatedListener listener) {
        Map<String, Object> badgeData = new HashMap<>();
        badgeData.put("userId", badge.getUserId());
        badgeData.put("missionId", badge.getMissionId());
        badgeData.put("specialTasksCompleted", badge.getSpecialTasksCompleted());
        badgeData.put("timestamp", badge.getTimestamp());

        db.collection(COLLECTION_BADGES)
                .add(badgeData)
                .addOnSuccessListener(documentReference -> {
                    String badgeId = documentReference.getId();
                    Log.d(TAG, "Badge created with ID: " + badgeId);
                    listener.onSuccess(badgeId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating badge", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Dohvata sve badge-eve za korisnika, sortirane po timestamp-u (najnoviji prvo)
     *
     * @param userId Firebase UID korisnika
     * @param listener Callback listener
     */
    public void getBadgesForUser(String userId, OnBadgesFetchedListener listener) {
        db.collection(COLLECTION_BADGES)
                .whereEqualTo("userId", userId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Badge> badges = new ArrayList<>();
                    for (DocumentSnapshot document : queryDocumentSnapshots.getDocuments()) {
                        Badge badge = documentToBadge(document);
                        if (badge != null) {
                            badges.add(badge);
                        }
                    }
                    Log.d(TAG, "Fetched " + badges.size() + " badges for user: " + userId);
                    listener.onSuccess(badges);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching badges for user", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Broji ukupan broj badge-eva za korisnika
     *
     * @param userId Firebase UID korisnika
     * @param listener Callback listener
     */
    public void getBadgeCountForUser(String userId, OnBadgeCountFetchedListener listener) {
        db.collection(COLLECTION_BADGES)
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int count = queryDocumentSnapshots.size();
                    Log.d(TAG, "User " + userId + " has " + count + " badges");
                    listener.onSuccess(count);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error counting badges", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Dohvata badge za specifičnu misiju korisnika
     *
     * @param userId Firebase UID korisnika
     * @param missionId ID misije
     * @param listener Callback listener
     */
    public void getBadgeForMission(String userId, String missionId, OnBadgesFetchedListener listener) {
        db.collection(COLLECTION_BADGES)
                .whereEqualTo("userId", userId)
                .whereEqualTo("missionId", missionId)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Badge> badges = new ArrayList<>();
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                        Badge badge = documentToBadge(document);
                        if (badge != null) {
                            badges.add(badge);
                        }
                    }
                    listener.onSuccess(badges);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching badge for mission", e);
                    listener.onFailure(e);
                });
    }

    // ============ HELPER METODE ============

    /**
     * Konvertuje Firestore DocumentSnapshot u Badge objekat
     */
    private Badge documentToBadge(DocumentSnapshot document) {
        try {
            String firebaseUid = document.getId();
            String userId = document.getString("userId");
            String missionId = document.getString("missionId");
            Long specialTasksCompletedLong = document.getLong("specialTasksCompleted");
            Long timestamp = document.getLong("timestamp");

            int specialTasksCompleted = specialTasksCompletedLong != null ? specialTasksCompletedLong.intValue() : 0;

            return new Badge(firebaseUid, userId, missionId, specialTasksCompleted, timestamp);
        } catch (Exception e) {
            Log.e(TAG, "Error converting document to Badge", e);
            return null;
        }
    }
}
