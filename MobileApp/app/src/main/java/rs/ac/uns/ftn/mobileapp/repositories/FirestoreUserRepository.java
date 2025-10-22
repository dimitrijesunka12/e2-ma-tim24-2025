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

    public interface OnUserUpdatedListener {
        void onSuccess();
        void onFailure(Exception e);
    }

    public interface OnUsersListFetchedListener {
        void onSuccess(java.util.List<User> users);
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

        // Profile fields
        userData.put("level", user.getLevel());
        userData.put("levelStartTimestamp", user.getLevelStartTimestamp());
        userData.put("title", user.getTitle());
        userData.put("powerPoints", user.getPowerPoints());
        userData.put("experiencePoints", user.getExperiencePoints());
        userData.put("currentLevelXp", user.getCurrentLevelXp());
        userData.put("xpRequiredForNextLevel", user.getXpRequiredForNextLevel());
        userData.put("coins", user.getCoins());
        userData.put("badgeCount", user.getBadgeCount());
        userData.put("inventory", user.getInventory());
        userData.put("friendsIds", user.getFriendsIds() != null ? user.getFriendsIds() : new java.util.ArrayList<>());
        userData.put("allianceId", user.getAllianceId());
        userData.put("startedSpecialMissions", user.getStartedSpecialMissions() != null ? user.getStartedSpecialMissions() : 0);
        userData.put("completedSpecialMissions", user.getCompletedSpecialMissions() != null ? user.getCompletedSpecialMissions() : 0);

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

    public void updateUser(User user, OnUserUpdatedListener listener) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("level", user.getLevel());
        userData.put("levelStartTimestamp", user.getLevelStartTimestamp());
        userData.put("title", user.getTitle());
        userData.put("powerPoints", user.getPowerPoints());
        userData.put("experiencePoints", user.getExperiencePoints());
        userData.put("currentLevelXp", user.getCurrentLevelXp());
        userData.put("xpRequiredForNextLevel", user.getXpRequiredForNextLevel());
        userData.put("coins", user.getCoins());
        userData.put("badgeCount", user.getBadgeCount());

        db.collection(COLLECTION_USERS)
                .document(user.getFirebaseUid())
                .update(userData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User updated in Firestore");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating user in Firestore", e);
                    listener.onFailure(e);
                });
    }

    public void deleteUnverifiedExpiredUsers() {
        long currentTime = System.currentTimeMillis();
        long oneMinuteAgo = currentTime - (1 * 60 * 1000);

        db.collection(COLLECTION_USERS)
                .whereLessThan("registrationTimestamp", oneMinuteAgo)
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

        // Profile fields with default values if not present (for existing users)
        user.setLevel(doc.contains("level") ? doc.getLong("level").intValue() : 1);
        user.setLevelStartTimestamp(doc.contains("levelStartTimestamp") ? doc.getLong("levelStartTimestamp") : user.getRegistrationTimestamp());
        user.setTitle(doc.contains("title") ? doc.getString("title") : "Početnik");
        user.setPowerPoints(doc.contains("powerPoints") ? doc.getLong("powerPoints").intValue() : 0);
        user.setExperiencePoints(doc.contains("experiencePoints") ? doc.getLong("experiencePoints").intValue() : 0);
        user.setCurrentLevelXp(doc.contains("currentLevelXp") ? doc.getLong("currentLevelXp").intValue() : 0);
        user.setXpRequiredForNextLevel(doc.contains("xpRequiredForNextLevel") ? doc.getLong("xpRequiredForNextLevel").intValue() : 200);
        user.setCoins(doc.contains("coins") ? doc.getLong("coins").intValue() : 0);
        user.setBadgeCount(doc.contains("badgeCount") ? doc.getLong("badgeCount").intValue() : 0);

        // Inventory - handle null/missing gracefully
        if (doc.contains("inventory") && doc.get("inventory") != null) {
            try {
                java.util.List<java.util.Map<String, Object>> inventoryList =
                    (java.util.List<java.util.Map<String, Object>>) doc.get("inventory");

                java.util.List<rs.ac.uns.ftn.mobileapp.models.UserEquipment> inventory =
                    new java.util.ArrayList<>();

                if (inventoryList != null) {
                    for (java.util.Map<String, Object> item : inventoryList) {
                        rs.ac.uns.ftn.mobileapp.models.UserEquipment userEquipment =
                            new rs.ac.uns.ftn.mobileapp.models.UserEquipment();

                        if (item.get("id") != null) {
                            userEquipment.setId((String) item.get("id"));
                        }
                        if (item.get("equipmentId") != null) {
                            userEquipment.setEquipmentId((String) item.get("equipmentId"));
                        }
                        if (item.get("equipped") != null) {
                            userEquipment.setEquipped((Boolean) item.get("equipped"));
                        }
                        if (item.get("remainingUses") != null) {
                            Long uses = (Long) item.get("remainingUses");
                            userEquipment.setRemainingUses(uses.intValue());
                        }
                        if (item.get("acquiredAt") != null) {
                            userEquipment.setAcquiredAt((Long) item.get("acquiredAt"));
                        }

                        inventory.add(userEquipment);
                    }
                }
                user.setInventory(inventory);
            } catch (Exception e) {
                Log.e(TAG, "Error parsing inventory", e);
                user.setInventory(new java.util.ArrayList<>());
            }
        } else {
            user.setInventory(new java.util.ArrayList<>());
        }

        // Statistics fields with default values if not present
        user.setActiveDaysCount(doc.contains("activeDaysCount") ? doc.getLong("activeDaysCount").intValue() : 0);
        user.setLastActiveDate(doc.contains("lastActiveDate") ? doc.getLong("lastActiveDate") : null);
        user.setLongestTaskStreak(doc.contains("longestTaskStreak") ? doc.getLong("longestTaskStreak").intValue() : 0);
        user.setCurrentTaskStreak(doc.contains("currentTaskStreak") ? doc.getLong("currentTaskStreak").intValue() : 0);
        user.setLastTaskCompletedDate(doc.contains("lastTaskCompletedDate") ? doc.getLong("lastTaskCompletedDate") : null);

        // Friends and alliance
        if (doc.contains("friendsIds") && doc.get("friendsIds") != null) {
            user.setFriendsIds((java.util.List<String>) doc.get("friendsIds"));
        } else {
            user.setFriendsIds(new java.util.ArrayList<>());
        }
        user.setAllianceId(doc.contains("allianceId") ? doc.getString("allianceId") : null);

        // Special missions statistics
        user.setStartedSpecialMissions(doc.contains("startedSpecialMissions") && doc.get("startedSpecialMissions") != null
            ? ((Long) doc.get("startedSpecialMissions")).intValue() : 0);
        user.setCompletedSpecialMissions(doc.contains("completedSpecialMissions") && doc.get("completedSpecialMissions") != null
            ? ((Long) doc.get("completedSpecialMissions")).intValue() : 0);

        return user;
    }

    /**
     * Updates user's active days count and last active date in Firestore
     */
    public void updateUserActiveDays(String firebaseUid, int activeDaysCount, Long lastActiveDate) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("activeDaysCount", activeDaysCount);
        updates.put("lastActiveDate", lastActiveDate);

        db.collection(COLLECTION_USERS)
                .document(firebaseUid)
                .update(updates)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Active days updated: " + activeDaysCount))
                .addOnFailureListener(e -> Log.e(TAG, "Error updating active days", e));
    }

    /**
     * Updates user's task streak statistics in Firestore
     */
    public void updateUserTaskStreak(String firebaseUid, int currentTaskStreak, int longestTaskStreak, Long lastTaskCompletedDate, OnUserUpdatedListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("currentTaskStreak", currentTaskStreak);
        updates.put("longestTaskStreak", longestTaskStreak);
        updates.put("lastTaskCompletedDate", lastTaskCompletedDate);

        db.collection(COLLECTION_USERS)
                .document(firebaseUid)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Task streak updated - Current: " + currentTaskStreak + ", Longest: " + longestTaskStreak);
                    if (listener != null) {
                        listener.onSuccess();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating task streak", e);
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }

    /**
     * Updates user's inventory in Firestore
     */
    public void updateInventory(String firebaseUid, java.util.List<rs.ac.uns.ftn.mobileapp.models.UserEquipment> inventory, OnUserUpdatedListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("inventory", inventory);

        db.collection(COLLECTION_USERS)
                .document(firebaseUid)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Inventory updated successfully");
                    if (listener != null) {
                        listener.onSuccess();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating inventory", e);
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }

    /**
     * Search users by username (partial match, case-insensitive)
     */
    public void searchUsersByUsername(String query, OnUsersListFetchedListener listener) {
        String queryLower = query.toLowerCase();

        db.collection(COLLECTION_USERS)
                .orderBy("username")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    java.util.List<User> users = new java.util.ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        String username = doc.getString("username");
                        if (username != null && username.toLowerCase().contains(queryLower)) {
                            users.add(documentSnapshotToUser(doc));
                        }
                    }
                    Log.d(TAG, "Found " + users.size() + " users matching query: " + query);
                    listener.onSuccess(users);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error searching users", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Add a friend to user's friends list
     */
    public void addFriend(String userId, String friendId, OnUserUpdatedListener listener) {
        db.collection(COLLECTION_USERS)
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshotToUser(documentSnapshot);

                        // Get current friends list or create new one
                        java.util.List<String> friendsIds = user.getFriendsIds();
                        if (friendsIds == null) {
                            friendsIds = new java.util.ArrayList<>();
                        }

                        // Add friend if not already in list
                        if (!friendsIds.contains(friendId)) {
                            friendsIds.add(friendId);

                            Map<String, Object> updates = new HashMap<>();
                            updates.put("friendsIds", friendsIds);

                            db.collection(COLLECTION_USERS)
                                    .document(userId)
                                    .update(updates)
                                    .addOnSuccessListener(aVoid -> {
                                        Log.d(TAG, "Friend added successfully");
                                        listener.onSuccess();
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Error updating friends list", e);
                                        listener.onFailure(e);
                                    });
                        } else {
                            // Friend already in list
                            listener.onSuccess();
                        }
                    } else {
                        listener.onFailure(new Exception("User not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching user for adding friend", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Remove a friend from user's friends list
     */
    public void removeFriend(String userId, String friendId, OnUserUpdatedListener listener) {
        db.collection(COLLECTION_USERS)
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User user = documentSnapshotToUser(documentSnapshot);

                        java.util.List<String> friendsIds = user.getFriendsIds();
                        if (friendsIds != null && friendsIds.contains(friendId)) {
                            friendsIds.remove(friendId);

                            Map<String, Object> updates = new HashMap<>();
                            updates.put("friendsIds", friendsIds);

                            db.collection(COLLECTION_USERS)
                                    .document(userId)
                                    .update(updates)
                                    .addOnSuccessListener(aVoid -> {
                                        Log.d(TAG, "Friend removed successfully");
                                        listener.onSuccess();
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Error updating friends list", e);
                                        listener.onFailure(e);
                                    });
                        } else {
                            // Friend not in list
                            listener.onSuccess();
                        }
                    } else {
                        listener.onFailure(new Exception("User not found"));
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching user for removing friend", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Updates user's alliance ID
     */
    public void updateUserAlliance(String userId, String allianceId, OnUserUpdatedListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("allianceId", allianceId);

        db.collection(COLLECTION_USERS)
                .document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User alliance updated successfully");
                    listener.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating user alliance", e);
                    listener.onFailure(e);
                });
    }

    /**
     * Updates user's inventory, coins and special missions badge in Firestore
     * Used for distributing special mission rewards
     */
    public void updateUserInventoryCoinsAndBadge(String firebaseUid, java.util.List<rs.ac.uns.ftn.mobileapp.models.UserEquipment> inventory, int coins, Integer completedSpecialMissions, OnUserUpdatedListener listener) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("inventory", inventory);
        updates.put("coins", coins);
        updates.put("completedSpecialMissions", completedSpecialMissions);

        db.collection(COLLECTION_USERS)
                .document(firebaseUid)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User inventory, coins and badge updated - Coins: " + coins + ", Badge: " + completedSpecialMissions);
                    if (listener != null) {
                        listener.onSuccess();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating user inventory, coins and badge", e);
                    if (listener != null) {
                        listener.onFailure(e);
                    }
                });
    }

    /**
     * Inkrementira broj započetih specijalnih misija za korisnika
     */
    public void incrementStartedSpecialMissions(String firebaseUid, OnUserUpdatedListener listener) {
        // Prvo dohvati korisnika
        getUserByFirebaseUid(firebaseUid, new OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                int currentCount = user.getStartedSpecialMissions() != null ? user.getStartedSpecialMissions() : 0;
                int newCount = currentCount + 1;

                Map<String, Object> updates = new HashMap<>();
                updates.put("startedSpecialMissions", newCount);

                db.collection(COLLECTION_USERS)
                        .document(firebaseUid)
                        .update(updates)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "User started special missions updated: " + newCount);
                            if (listener != null) {
                                listener.onSuccess();
                            }
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error updating started special missions", e);
                            if (listener != null) {
                                listener.onFailure(e);
                            }
                        });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error fetching user for started missions update", e);
                if (listener != null) {
                    listener.onFailure(e);
                }
            }
        });
    }

    /**
     * Ažurira badgeCount za korisnika (broj bedževa koji se prikazuje u profilu)
     */
    public void incrementBadgeCount(String firebaseUid, OnUserUpdatedListener listener) {
        getUserByFirebaseUid(firebaseUid, new OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                int currentCount = user.getBadgeCount();
                int newCount = currentCount + 1;

                Map<String, Object> updates = new HashMap<>();
                updates.put("badgeCount", newCount);

                db.collection(COLLECTION_USERS)
                        .document(firebaseUid)
                        .update(updates)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "User badgeCount updated: " + newCount);
                            if (listener != null) {
                                listener.onSuccess();
                            }
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error updating badgeCount", e);
                            if (listener != null) {
                                listener.onFailure(e);
                            }
                        });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error fetching user for badgeCount update", e);
                if (listener != null) {
                    listener.onFailure(e);
                }
            }
        });
    }
}
