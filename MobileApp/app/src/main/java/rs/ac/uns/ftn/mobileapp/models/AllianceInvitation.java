package rs.ac.uns.ftn.mobileapp.models;

import rs.ac.uns.ftn.mobileapp.enums.AllianceInvitationStatus;

public class AllianceInvitation {
    private String firebaseUid;
    private String allianceId;
    private String fromUserId; // Leader who sent the invitation
    private String toUserId; // Friend who received the invitation
    private AllianceInvitationStatus status;
    private Long createdAt;

    public AllianceInvitation() {
    }

    public AllianceInvitation(String allianceId, String fromUserId, String toUserId) {
        this.allianceId = allianceId;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.status = AllianceInvitationStatus.PENDING;
        this.createdAt = System.currentTimeMillis();
    }

    public AllianceInvitation(String firebaseUid, String allianceId, String fromUserId, String toUserId, AllianceInvitationStatus status, Long createdAt) {
        this.firebaseUid = firebaseUid;
        this.allianceId = allianceId;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.status = status;
        this.createdAt = createdAt;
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

    public String getFromUserId() {
        return fromUserId;
    }

    public void setFromUserId(String fromUserId) {
        this.fromUserId = fromUserId;
    }

    public String getToUserId() {
        return toUserId;
    }

    public void setToUserId(String toUserId) {
        this.toUserId = toUserId;
    }

    public AllianceInvitationStatus getStatus() {
        return status;
    }

    public void setStatus(AllianceInvitationStatus status) {
        this.status = status;
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    // Helper methods
    public boolean isPending() {
        return this.status == AllianceInvitationStatus.PENDING;
    }

    public boolean isAccepted() {
        return this.status == AllianceInvitationStatus.ACCEPTED;
    }

    public boolean isRejected() {
        return this.status == AllianceInvitationStatus.REJECTED;
    }

    public void accept() {
        this.status = AllianceInvitationStatus.ACCEPTED;
    }

    public void reject() {
        this.status = AllianceInvitationStatus.REJECTED;
    }
}
