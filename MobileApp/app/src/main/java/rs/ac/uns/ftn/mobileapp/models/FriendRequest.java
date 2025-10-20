package rs.ac.uns.ftn.mobileapp.models;

import rs.ac.uns.ftn.mobileapp.enums.FriendRequestStatus;

public class FriendRequest {
    private String firebaseUid;
    private String fromUserId;
    private String toUserId;
    private FriendRequestStatus status;
    private Long createdAt;

    public FriendRequest() {
    }

    public FriendRequest(String fromUserId, String toUserId) {
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.status = FriendRequestStatus.PENDING;
        this.createdAt = System.currentTimeMillis();
    }

    public FriendRequest(String firebaseUid, String fromUserId, String toUserId, FriendRequestStatus status, Long createdAt) {
        this.firebaseUid = firebaseUid;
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

    public FriendRequestStatus getStatus() {
        return status;
    }

    public void setStatus(FriendRequestStatus status) {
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
        return this.status == FriendRequestStatus.PENDING;
    }

    public boolean isAccepted() {
        return this.status == FriendRequestStatus.ACCEPTED;
    }

    public boolean isRejected() {
        return this.status == FriendRequestStatus.REJECTED;
    }

    public void accept() {
        this.status = FriendRequestStatus.ACCEPTED;
    }

    public void reject() {
        this.status = FriendRequestStatus.REJECTED;
    }

    public boolean involves(String userId) {
        return this.fromUserId.equals(userId) || this.toUserId.equals(userId);
    }
}
