package rs.ac.uns.ftn.mobileapp.models;

public class AllianceMessage {
    private String firebaseUid;
    private String allianceId;
    private String senderUserId;
    private String senderUsername;
    private String messageText;
    private Long timestamp;

    public AllianceMessage() {
        // Required empty constructor for Firestore
    }

    public AllianceMessage(String allianceId, String senderUserId, String senderUsername, String messageText) {
        this.allianceId = allianceId;
        this.senderUserId = senderUserId;
        this.senderUsername = senderUsername;
        this.messageText = messageText;
        this.timestamp = System.currentTimeMillis();
    }

    public AllianceMessage(String firebaseUid, String allianceId, String senderUserId,
                          String senderUsername, String messageText, Long timestamp) {
        this.firebaseUid = firebaseUid;
        this.allianceId = allianceId;
        this.senderUserId = senderUserId;
        this.senderUsername = senderUsername;
        this.messageText = messageText;
        this.timestamp = timestamp;
    }

    public String getFirebaseUid() {
        return firebaseUid;
    }

    public void setFirebaseUid(String firebaseUid) {
        this.firebaseUid = firebaseUid;
    }

    public String getAllianceId() {
        return allianceId;
    }

    public void setAllianceId(String allianceId) {
        this.allianceId = allianceId;
    }

    public String getSenderUserId() {
        return senderUserId;
    }

    public void setSenderUserId(String senderUserId) {
        this.senderUserId = senderUserId;
    }

    public String getSenderUsername() {
        return senderUsername;
    }

    public void setSenderUsername(String senderUsername) {
        this.senderUsername = senderUsername;
    }

    public String getMessageText() {
        return messageText;
    }

    public void setMessageText(String messageText) {
        this.messageText = messageText;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    // Helper method to check if current user is the sender
    public boolean isSentByUser(String userId) {
        return this.senderUserId != null && this.senderUserId.equals(userId);
    }
}
