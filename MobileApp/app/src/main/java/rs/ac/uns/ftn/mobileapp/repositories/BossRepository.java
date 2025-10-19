package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.models.Boss;

/**
 * Repository za Boss entitete u Firestore
 * Path: bosses (glavna collection, ne subcollection!)
 * Query: WHERE userId == currentUser
 *
 * VAŽNO: Svaki user ima JEDAN Boss dokument koji se reciklira!
 *
 * Logika:
 * - Prvi boss (level 1): HP = 200, coins = 200 (zakucano)
 * - Kada user pobedi bossa: isDefeated = true
 * - Kada user level-up i isDefeated == true:
 *   - newHP = currentHP * 2 + currentHP / 2
 *   - newCoins = currentCoins * 1.2
 *   - level = newLevel
 *   - isDefeated = false
 */
public class BossRepository {
    private static final String TAG = "BossRepository";
    private static final String COLLECTION_BOSSES = "bosses";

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

    public interface OnBossUpdatedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    /**
     * Dohvata trenutnog bossa za korisnika
     * Ako boss ne postoji, kreira level 1 bossa (HP=200, coins=200)
     */
    public void getCurrentBoss(String userId, OnBossFetchedListener listener) {
        db.collection(COLLECTION_BOSSES)
                .whereEqualTo("userId", userId)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        // Boss postoji
                        DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                        Boss boss = documentSnapshotToBoss(document);
                        listener.onSuccess(boss);
                    } else {
                        // Boss ne postoji, kreiraj level 1 bossa sa zakucanim vrednostima
                        Boss newBoss = new Boss(userId, 1, 200, false, 200);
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
     * Kreira novog bossa (samo za level 1)
     */
    private void createBoss(Boss boss, OnBossCreatedListener listener) {
        Map<String, Object> bossData = new HashMap<>();
        bossData.put("userId", boss.getUserId());
        bossData.put("level", boss.getLevel());
        bossData.put("maxHealthPoints", boss.getMaxHealthPoints());
        bossData.put("isDefeated", boss.isDefeated());
        bossData.put("baseCoins", boss.getBaseCoins());

        db.collection(COLLECTION_BOSSES)
                .add(bossData)
                .addOnSuccessListener(documentReference -> {
                    String bossId = documentReference.getId();
                    Log.d(TAG, "Boss created for user " + boss.getUserId() + " with ID: " + bossId);
                    listener.onSuccess(bossId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating boss", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Označava bossa kao pobeđenog (isDefeated = true)
     */
    public void markBossAsDefeated(String bossId, OnBossUpdatedListener listener) {
        db.collection(COLLECTION_BOSSES)
                .document(bossId)
                .update("isDefeated", true)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Boss " + bossId + " marked as defeated");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating boss", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Ažurira bossa na novi level (koristi TRENUTNE HP i coins vrednosti)
     * Formula:
     * - newHP = currentHP * 2 + currentHP / 2
     * - newCoins = currentCoins * 1.2
     * - isDefeated = false
     */
    public void updateBossToNewLevel(Boss currentBoss, int newLevel, OnBossUpdatedListener listener) {
        // Kalkuliši nove vrednosti na osnovu TRENUTNIH vrednosti
        int currentHP = currentBoss.getMaxHealthPoints();
        int currentCoins = currentBoss.getBaseCoins();

        int newHP = currentHP * 2 + currentHP / 2;
        int newCoins = (int) Math.round(currentCoins * 1.2);

        Map<String, Object> updates = new HashMap<>();
        updates.put("level", newLevel);
        updates.put("maxHealthPoints", newHP);
        updates.put("baseCoins", newCoins);
        updates.put("isDefeated", false);

        db.collection(COLLECTION_BOSSES)
                .document(currentBoss.getId())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Boss " + currentBoss.getId() + " updated to level " + newLevel + " (HP: " + newHP + ", Coins: " + newCoins + ")");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating boss to new level", e);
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
        boss.setBaseCoins(snapshot.getLong("baseCoins").intValue());
        return boss;
    }
}
