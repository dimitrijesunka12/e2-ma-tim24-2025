package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.models.Boss;

/**
 * Repository za Boss entitete u Firestore
 * Bossi se čuvaju kao subcollection: users/{userId}/bosses/{level}
 * Svaki user ima svoj set bosseva
 */
public class BossRepository {
    private static final String TAG = "BossRepository";
    private static final String COLLECTION_USERS = "users";
    private static final String SUBCOLLECTION_BOSSES = "bosses";

    private FirebaseFirestore db;

    public BossRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    // Listener interfejsi
    public interface OnBossCreatedListener {
        void onSuccess(String bossId);
        void onFailure(Exception e);
    }

    public interface OnBossFetchedListener {
        void onSuccess(Boss boss);
        void onFailure(Exception e);
    }

    public interface OnBossListFetchedListener {
        void onSuccess(List<Boss> bosses);
        void onFailure(Exception e);
    }

    public interface OnBossUpdatedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    /**
     * Kreira novog bossa za korisnika
     * Čuva se u: users/{userId}/bosses/{level}
     */
    public void createBoss(Boss boss, OnBossCreatedListener listener) {
        Map<String, Object> bossData = new HashMap<>();
        bossData.put("userId", boss.getUserId());
        bossData.put("level", boss.getLevel());
        bossData.put("maxHealthPoints", boss.getMaxHealthPoints());
        bossData.put("isDefeated", boss.isDefeated());
        bossData.put("imageName", boss.getImageName());
        bossData.put("baseCoins", boss.getBaseCoins());

        db.collection(COLLECTION_USERS)
                .document(boss.getUserId())
                .collection(SUBCOLLECTION_BOSSES)
                .document(String.valueOf(boss.getLevel())) // Document ID je level (1, 2, 3...)
                .set(bossData)
                .addOnSuccessListener(aVoid -> {
                    String bossId = String.valueOf(boss.getLevel());
                    Log.d(TAG, "Boss created for user " + boss.getUserId() + " level " + boss.getLevel());
                    listener.onSuccess(bossId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating boss", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Dobija bossa za određeni nivo korisnika
     * Ako boss ne postoji, kreira ga automatski
     */
    public void getBossByLevel(String userId, int level, OnBossFetchedListener listener) {
        db.collection(COLLECTION_USERS)
                .document(userId)
                .collection(SUBCOLLECTION_BOSSES)
                .document(String.valueOf(level))
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // Boss postoji
                        Boss boss = documentSnapshotToBoss(documentSnapshot);
                        listener.onSuccess(boss);
                    } else {
                        // Boss ne postoji, kreiraj ga
                        Boss newBoss = createBossForLevel(userId, level);
                        createBoss(newBoss, new OnBossCreatedListener() {
                            @Override
                            public void onSuccess(String bossId) {
                                newBoss.setId(bossId);
                                listener.onSuccess(newBoss);
                            }

                            @Override
                            public void onFailure(Exception e) {
                                listener.onFailure(e);
                            }
                        });
                    }
                })
                .addOnFailureListener(listener::onFailure);
    }

    /**
     * Dobija sve bosseve za korisnika
     */
    public void getAllBossesForUser(String userId, OnBossListFetchedListener listener) {
        db.collection(COLLECTION_USERS)
                .document(userId)
                .collection(SUBCOLLECTION_BOSSES)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Boss> bosses = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Boss boss = documentSnapshotToBoss(document);
                        bosses.add(boss);
                    }
                    listener.onSuccess(bosses);
                })
                .addOnFailureListener(listener::onFailure);
    }

    /**
     * Dobija sve nepobeđene bosseve za korisnika
     */
    public void getUndefeatedBosses(String userId, OnBossListFetchedListener listener) {
        db.collection(COLLECTION_USERS)
                .document(userId)
                .collection(SUBCOLLECTION_BOSSES)
                .whereEqualTo("isDefeated", false)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Boss> bosses = new ArrayList<>();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        Boss boss = documentSnapshotToBoss(document);
                        bosses.add(boss);
                    }
                    listener.onSuccess(bosses);
                })
                .addOnFailureListener(listener::onFailure);
    }

    /**
     * Označava bossa kao pobeđenog
     */
    public void markBossAsDefeated(String userId, int level, OnBossUpdatedListener listener) {
        db.collection(COLLECTION_USERS)
                .document(userId)
                .collection(SUBCOLLECTION_BOSSES)
                .document(String.valueOf(level))
                .update("isDefeated", true)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Boss level " + level + " marked as defeated for user " + userId);
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating boss", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Ažurira bossa
     */
    public void updateBoss(Boss boss, OnBossUpdatedListener listener) {
        Map<String, Object> bossData = new HashMap<>();
        bossData.put("userId", boss.getUserId());
        bossData.put("level", boss.getLevel());
        bossData.put("maxHealthPoints", boss.getMaxHealthPoints());
        bossData.put("isDefeated", boss.isDefeated());
        bossData.put("imageName", boss.getImageName());
        bossData.put("baseCoins", boss.getBaseCoins());

        db.collection(COLLECTION_USERS)
                .document(boss.getUserId())
                .collection(SUBCOLLECTION_BOSSES)
                .document(String.valueOf(boss.getLevel()))
                .update(bossData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Boss updated: level " + boss.getLevel());
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating boss", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Konvertuje Firestore DocumentSnapshot u Boss objekat
     */
    private Boss documentSnapshotToBoss(DocumentSnapshot snapshot) {
        Boss boss = new Boss();
        boss.setId(snapshot.getId());
        boss.setUserId(snapshot.getString("userId"));
        boss.setLevel(snapshot.getLong("level").intValue());
        boss.setMaxHealthPoints(snapshot.getLong("maxHealthPoints").intValue());
        boss.setDefeated(snapshot.getBoolean("isDefeated"));
        boss.setImageName(snapshot.getString("imageName"));
        boss.setBaseCoins(snapshot.getLong("baseCoins").intValue());
        return boss;
    }

    /**
     * Kreira novog bossa za određeni nivo
     */
    private Boss createBossForLevel(String userId, int level) {
        int hp = Boss.calculateBossHP(level);
        int coins = Boss.calculateBossCoins(level);
        String imageName = "boss_" + level;
        return new Boss(userId, level, hp, false, imageName, coins);
    }
}
