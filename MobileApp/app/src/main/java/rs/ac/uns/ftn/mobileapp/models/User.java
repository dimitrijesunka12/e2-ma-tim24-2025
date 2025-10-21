package rs.ac.uns.ftn.mobileapp.models;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class User {
    private Long id;
    private String firebaseUid;
    private String email;
    private String username;
    private int avatarId; // 0-4 representing avatar index
    private boolean emailVerified;
    private Long registrationTimestamp;

    // Profile fields
    private int level; // Trenutni nivo korisnika
    private Long levelStartTimestamp; // Timestamp kada je user postao trenutni nivo (za etapu)
    private String title; // Titula korisnika (npr. "Novak", "Ratnik")
    private int powerPoints; // PP - snaga (privatno)
    private int experiencePoints; // XP - iskustvo (javno)
    private int currentLevelXp; // XP u trenutnom nivou (reset na 0 svaki level up)
    private int xpRequiredForNextLevel; // Koliko XP treba za sledeći nivo
    private int coins; // Broj novčića (privatno)
    private int badgeCount; // Broj bedževa (javno)
    private List<UserEquipment> inventory; // Inventory - svi equipmenti koje korisnik poseduje
    private List<String> friendsIds; // Prijeatelji - njihovi id-jevi
    private String allianceId; // trenutni savez kojem pripada
    private Integer startedSpecialMissions; // Broj započetih specijalnih misija
    private Integer completedSpecialMissions; // Broj uspešno rešenih specijalnih misija (badge)

    // Statistics fields (minimal - rest is calculated from database queries)
    private int activeDaysCount; // Broj dana aktivnog korišćenja aplikacije (uzastopno)
    private Long lastActiveDate; // Timestamp poslednjeg aktivnog dana (YYYYMMDD format)
    private int longestTaskStreak; // Najduži niz uspešno urađenih zadataka
    private int currentTaskStreak; // Trenutni niz uspešno urađenih zadataka
    private Long lastTaskCompletedDate; // Timestamp poslednjeg urađenog taska

    public User() {
    }

    public User(Long id, String firebaseUid, String email, String username, int avatarId) {
        this.id = id;
        this.firebaseUid = firebaseUid;
        this.email = email;
        this.username = username;
        this.avatarId = avatarId;
        this.emailVerified = false;
        this.allianceId = null;
        this.registrationTimestamp = System.currentTimeMillis();
        initializeProfileDefaults();
    }

    public User(String firebaseUid, String email, String username, int avatarId) {
        this.firebaseUid = firebaseUid;
        this.email = email;
        this.username = username;
        this.avatarId = avatarId;
        this.emailVerified = false;
        this.allianceId = null;
        this.registrationTimestamp = System.currentTimeMillis();
        initializeProfileDefaults();
    }

    private void initializeProfileDefaults() {
        this.level = 1;
        this.levelStartTimestamp = this.registrationTimestamp; // Level 1 = datum registracije
        this.title = "Početnik";
        this.powerPoints = 0; // Dobija se tek nakon prelaska na nivo 2
        this.experiencePoints = 0;
        this.currentLevelXp = 0;
        this.xpRequiredForNextLevel = 50; // Prvi nivo zahteva 200 XP
        this.coins = 0;
        this.badgeCount = 0;
        this.inventory = new ArrayList<>();
        this.startedSpecialMissions = 0;
        this.completedSpecialMissions = 0;
        this.activeDaysCount = 0;
        this.lastActiveDate = null;
        this.longestTaskStreak = 0;
        this.currentTaskStreak = 0;
        this.lastTaskCompletedDate = null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFirebaseUid() {
        return firebaseUid;
    }

    public void setFirebaseUid(String firebaseUid) {
        this.firebaseUid = firebaseUid;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public int getAvatarId() {
        return avatarId;
    }

    public void setAvatarId(int avatarId) {
        this.avatarId = avatarId;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public Long getRegistrationTimestamp() {
        return registrationTimestamp;
    }

    public void setRegistrationTimestamp(Long registrationTimestamp) {
        this.registrationTimestamp = registrationTimestamp;
    }

    public boolean isRegistrationExpired() {
        if (registrationTimestamp == null) {
            return false;
        }
        long currentTime = System.currentTimeMillis();
        long timeDifference = currentTime - registrationTimestamp;
        long oneMinuteInMillis = 1 * 60 * 1000; // 1 minute in milliseconds
        return timeDifference > oneMinuteInMillis;
    }

    // Profile getters and setters
    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public Long getLevelStartTimestamp() {
        return levelStartTimestamp;
    }

    public void setLevelStartTimestamp(Long levelStartTimestamp) {
        this.levelStartTimestamp = levelStartTimestamp;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getPowerPoints() {
        return powerPoints;
    }

    public void setPowerPoints(int powerPoints) {
        this.powerPoints = powerPoints;
    }

    public int getExperiencePoints() {
        return experiencePoints;
    }

    public void setExperiencePoints(int experiencePoints) {
        this.experiencePoints = experiencePoints;
    }

    public int getCoins() {
        return coins;
    }

    public void setCoins(int coins) {
        this.coins = coins;
    }

    public int getBadgeCount() {
        return badgeCount;
    }

    public void setBadgeCount(int badgeCount) {
        this.badgeCount = badgeCount;
    }

    public List<UserEquipment> getInventory() {
        return inventory;
    }

    public void setInventory(List<UserEquipment> inventory) {
        this.inventory = inventory;
    }

    // Helper method to get only equipped items (publicly visible)
    public List<UserEquipment> getEquippedItems() {
        List<UserEquipment> equippedItems = new ArrayList<>();
        if (inventory != null) {
            for (UserEquipment item : inventory) {
                if (item.isEquipped()) {
                    equippedItems.add(item);
                }
            }
        }
        return equippedItems;
    }

    // Helper method to add equipment to inventory
    public void addToInventory(UserEquipment equipment) {
        if (inventory == null) {
            inventory = new ArrayList<>();
        }
        inventory.add(equipment);
    }

    // Helper method to remove equipment from inventory
    public void removeFromInventory(String userEquipmentId) {
        if (inventory != null) {
            inventory.removeIf(item -> item.getId().equals(userEquipmentId));
        }
    }

    // Helper method to get equipment by ID
    public UserEquipment getEquipmentById(String userEquipmentId) {
        if (inventory != null) {
            for (UserEquipment item : inventory) {
                if (item.getId().equals(userEquipmentId)) {
                    return item;
                }
            }
        }
        return null;
    }

    public int getCurrentLevelXp() {
        return currentLevelXp;
    }

    public void setCurrentLevelXp(int currentLevelXp) {
        this.currentLevelXp = currentLevelXp;
    }

    public int getXpRequiredForNextLevel() {
        return xpRequiredForNextLevel;
    }

    public void setXpRequiredForNextLevel(int xpRequiredForNextLevel) {
        this.xpRequiredForNextLevel = xpRequiredForNextLevel;
    }

    public int getActiveDaysCount() {
        return activeDaysCount;
    }

    public void setActiveDaysCount(int activeDaysCount) {
        this.activeDaysCount = activeDaysCount;
    }

    public Long getLastActiveDate() {
        return lastActiveDate;
    }

    public void setLastActiveDate(Long lastActiveDate) {
        this.lastActiveDate = lastActiveDate;
    }

    public int getLongestTaskStreak() {
        return longestTaskStreak;
    }

    public void setLongestTaskStreak(int longestTaskStreak) {
        this.longestTaskStreak = longestTaskStreak;
    }

    public int getCurrentTaskStreak() {
        return currentTaskStreak;
    }

    public void setCurrentTaskStreak(int currentTaskStreak) {
        this.currentTaskStreak = currentTaskStreak;
    }

    public Long getLastTaskCompletedDate() {
        return lastTaskCompletedDate;
    }

    public void setLastTaskCompletedDate(Long lastTaskCompletedDate) {
        this.lastTaskCompletedDate = lastTaskCompletedDate;
    }

    // Helper methods for active days tracking

    /**
     * Updates the active days count based on current login
     * Should be called every time user logs in or opens the app
     *
     * Logic:
     * - If first time: set count to 1
     * - If same day: do nothing
     * - If next consecutive day: increment count
     * - If gap in days: reset count to 1
     */
    public void updateActiveDays() {
        Long today = getTodayTimestamp();

        if (lastActiveDate == null) {
            // First time user is active
            activeDaysCount = 1;
            lastActiveDate = today;
        } else if (isSameDay(lastActiveDate, today)) {
            // User already logged in today, do nothing
            // Don't update lastActiveDate to preserve the original login time
        } else if (isNextDay(lastActiveDate, today)) {
            // User logged in the next consecutive day
            activeDaysCount++;
            lastActiveDate = today;
        } else {
            // There was a gap in activity, reset the streak
            activeDaysCount = 1;
            lastActiveDate = today;
        }
    }

    /**
     * Gets today's date as timestamp with time set to 00:00:00
     * This allows us to compare dates without worrying about exact time
     */
    private Long getTodayTimestamp() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    /**
     * Checks if two timestamps are on the same day
     */
    private boolean isSameDay(Long date1, Long date2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTimeInMillis(date1);

        Calendar cal2 = Calendar.getInstance();
        cal2.setTimeInMillis(date2);

        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    /**
     * Checks if date2 is exactly one day after date1
     */
    private boolean isNextDay(Long date1, Long date2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTimeInMillis(date1);
        cal1.add(Calendar.DAY_OF_YEAR, 1);

        Calendar cal2 = Calendar.getInstance();
        cal2.setTimeInMillis(date2);

        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    // Helper methods for task streak tracking

    /**
     * Updates the task streak based on completing a task
     * Should be called every time a task is marked as DONE
     *
     * Logic:
     * - If first time: set current streak to 1
     * - If same day: do nothing (already counted today)
     * - If next consecutive day (yesterday): increment current streak
     * - If gap in days: reset current streak to 1
     * - Update longest streak if current streak exceeds it
     */
    public void updateTaskStreak() {
        Long today = getTodayTimestamp();

        if (lastTaskCompletedDate == null) {
            // First time completing a task
            currentTaskStreak = 1;
            lastTaskCompletedDate = today;
        } else if (isSameDay(lastTaskCompletedDate, today)) {
            // Already completed a task today, do nothing
            // Streak continues, no change needed
        } else if (isNextDay(lastTaskCompletedDate, today)) {
            // Completed a task the next consecutive day
            currentTaskStreak++;
            lastTaskCompletedDate = today;
        } else {
            // There was a gap in task completion, reset the streak
            currentTaskStreak = 1;
            lastTaskCompletedDate = today;
        }

        // Update longest streak if current exceeds it
        if (currentTaskStreak > longestTaskStreak) {
            longestTaskStreak = currentTaskStreak;
        }
    }

    public List<String> getFriendsIds() {
        return friendsIds;
    }

    public void setFriendsIds(List<String> friendsIds) {
        this.friendsIds = friendsIds;
    }

    public String getAllianceId() {
        return allianceId;
    }

    public void setAllianceId(String allianceId) {
        this.allianceId = allianceId;
    }

    public Integer getStartedSpecialMissions() {
        return startedSpecialMissions;
    }

    public void setStartedSpecialMissions(Integer startedSpecialMissions) {
        this.startedSpecialMissions = startedSpecialMissions;
    }

    public Integer getCompletedSpecialMissions() {
        return completedSpecialMissions;
    }

    public void setCompletedSpecialMissions(Integer completedSpecialMissions) {
        this.completedSpecialMissions = completedSpecialMissions;
    }
}
