package rs.ac.uns.ftn.mobileapp.models;

import java.util.List;

public class Alliance {
    private String firebaseUid;
    private String name;
    private String leaderId;
    private boolean isMissionActive;
    private List<String> memberIds;

    public Alliance(String firebaseUid, String name, String leaderId, boolean isMissionActive, List<String> memberIds) {
        this.firebaseUid = firebaseUid;
        this.name = name;
        this.leaderId = leaderId;
        this.isMissionActive = isMissionActive;
        this.memberIds = memberIds;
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
}
