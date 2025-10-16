package rs.ac.uns.ftn.mobileapp.models;

import java.util.Date;

public class User {
    private Long id;
    private String firebaseUid;
    private String email;
    private String username;
    private int avatarId; // 0-4 representing avatar index
    private boolean emailVerified;
    private Long registrationTimestamp;

    public User() {
    }

    public User(Long id, String firebaseUid, String email, String username, int avatarId) {
        this.id = id;
        this.firebaseUid = firebaseUid;
        this.email = email;
        this.username = username;
        this.avatarId = avatarId;
        this.emailVerified = false;
        this.registrationTimestamp = System.currentTimeMillis();
    }

    public User(String firebaseUid, String email, String username, int avatarId) {
        this.firebaseUid = firebaseUid;
        this.email = email;
        this.username = username;
        this.avatarId = avatarId;
        this.emailVerified = false;
        this.registrationTimestamp = System.currentTimeMillis();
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
        long fiveMinutesInMillis = 5 * 60 * 1000; // 5 minutes in milliseconds
        return timeDifference > fiveMinutesInMillis;
    }
}
