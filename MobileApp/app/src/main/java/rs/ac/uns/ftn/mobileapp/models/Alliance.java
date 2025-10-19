package rs.ac.uns.ftn.mobileapp.models;

import java.util.List;

public class Alliance {
    private String firebaseUid;
    private String name;
    private String leaderId;
    private boolean isMissionActive;
    private List<String> memberIds;
    private Long createdAt;

    public Alliance() {
    }

    public Alliance(String firebaseUid, String name, String leaderId, boolean isMissionActive, List<String> memberIds) {
        this.firebaseUid = firebaseUid;
        this.name = name;
        this.leaderId = leaderId;
        this.isMissionActive = isMissionActive;
        this.memberIds = memberIds;
        this.createdAt = System.currentTimeMillis();
    }

    public Alliance(String name, String leaderId) {
        this.name = name;
        this.leaderId = leaderId;
        this.isMissionActive = false;
        this.memberIds = new java.util.ArrayList<>();
        this.memberIds.add(leaderId); // Leader is automatically a member
        this.createdAt = System.currentTimeMillis();
    }

    public String getFirebaseUid() {
        return firebaseUid;
    }

    public void setFirebaseUid(String firebaseUid) {
        this.firebaseUid = firebaseUid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(String leaderId) {
        this.leaderId = leaderId;
    }

    public boolean isMissionActive() {
        return isMissionActive;
    }

    public void setMissionActive(boolean missionActive) {
        isMissionActive = missionActive;
    }

    public List<String> getMemberIds() {
        return memberIds;
    }

    public void setMemberIds(List<String> memberIds) {
        this.memberIds = memberIds;
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    // Helper methods
    public boolean isLeader(String userId) {
        return this.leaderId.equals(userId);
    }

    public boolean isMember(String userId) {
        return this.memberIds != null && this.memberIds.contains(userId);
    }

    public void addMember(String userId) {
        if (this.memberIds == null) {
            this.memberIds = new java.util.ArrayList<>();
        }
        if (!this.memberIds.contains(userId)) {
            this.memberIds.add(userId);
        }
    }

    public void removeMember(String userId) {
        if (this.memberIds != null) {
            this.memberIds.remove(userId);
        }
    }

    public int getMemberCount() {
        return this.memberIds != null ? this.memberIds.size() : 0;
    }
}
