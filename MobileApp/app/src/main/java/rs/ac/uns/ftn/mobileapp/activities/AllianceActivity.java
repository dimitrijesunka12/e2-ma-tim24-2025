package rs.ac.uns.ftn.mobileapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.AllianceMemberAdapter;
import rs.ac.uns.ftn.mobileapp.dialogs.MissionRewardDialog;
import rs.ac.uns.ftn.mobileapp.models.Alliance;
import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.MissionReward;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.AllianceRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.repositories.MissionRewardRepository;
import rs.ac.uns.ftn.mobileapp.services.AllianceMissionService;

public class AllianceActivity extends AppCompatActivity {

    private static final String TAG = "AllianceActivity";

    private TextView tvAllianceName, tvNoAlliance;
    private RecyclerView rvMembers;
    private ProgressBar progressBar;
    private Button btnInviteMembers, btnDeleteAlliance, btnLeaveAlliance, btnMessages;
    private Button btnStartSpecialMission, btnViewMissionProgress;

    private AllianceRepository allianceRepository;
    private FirestoreUserRepository userRepository;
    private AllianceMissionService missionService;
    private MissionRewardRepository rewardRepository;
    private AllianceMemberAdapter memberAdapter;

    private String currentUserId;
    private User currentUser;
    private Alliance alliance;
    private List<User> members = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alliance);

        // Initialize repositories and services
        allianceRepository = new AllianceRepository();
        userRepository = new FirestoreUserRepository();
        missionService = new AllianceMissionService(this);
        rewardRepository = new MissionRewardRepository();

        // Get current user
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            currentUserId = firebaseUser.getUid();
        } else {
            Toast.makeText(this, "Niste prijavljeni", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupRecyclerView();
        loadCurrentUserAndAlliance();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Proveri rewards svaki put kada se activity vrati u fokus
        checkForUnclaimedRewards();
    }

    /**
     * Proverava da li korisnik ima nepokupljene nagrade iz završene misije
     */
    private void checkForUnclaimedRewards() {
        Log.d(TAG, "checkForUnclaimedRewards called for userId: " + currentUserId);
        rewardRepository.getUnclaimedRewardForUser(currentUserId, new MissionRewardRepository.OnRewardFetchedListener() {
            @Override
            public void onSuccess(MissionReward reward) {
                Log.d(TAG, "Reward fetch success - reward is " + (reward != null ? "NOT NULL" : "NULL"));
                if (reward != null) {
                    Log.d(TAG, "Showing reward dialog for missionId: " + reward.getMissionId());
                    // Prikaži popup sa nagradama
                    showRewardDialog(reward);
                } else {
                    Log.d(TAG, "No unclaimed rewards found for user");
                }
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Failed to check for unclaimed rewards", e);
            }
        });
    }

    /**
     * Prikazuje dialog sa nagradama iz završene misije
     */
    private void showRewardDialog(MissionReward reward) {
        MissionRewardDialog dialog = new MissionRewardDialog(this, reward, new MissionRewardDialog.OnRewardClaimedListener() {
            @Override
            public void onClaimed() {
                // Obriši reward iz Firestore nakon što korisnik pokupi nagrade
                rewardRepository.deleteReward(reward.getUserId(), reward.getMissionId(), new MissionRewardRepository.OnRewardDeletedListener() {
                    @Override
                    public void onSuccess() {
                        Log.d(TAG, "Reward deleted after being claimed");
                        Toast.makeText(AllianceActivity.this, "Nagrade pokupljene!", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Failed to delete reward", e);
                    }
                });
            }
        });
        dialog.show();
    }

    private void initViews() {
        tvAllianceName = findViewById(R.id.tv_alliance_name);
        tvNoAlliance = findViewById(R.id.tv_no_alliance);
        rvMembers = findViewById(R.id.rv_members);
        progressBar = findViewById(R.id.progress_bar);
        btnInviteMembers = findViewById(R.id.btn_invite_members);
        btnDeleteAlliance = findViewById(R.id.btn_delete_alliance);
        btnLeaveAlliance = findViewById(R.id.btn_leave_alliance);
        btnMessages = findViewById(R.id.btn_messages);
        btnStartSpecialMission = findViewById(R.id.btn_start_special_mission);
        btnViewMissionProgress = findViewById(R.id.btn_view_mission_progress);

        btnInviteMembers.setOnClickListener(v -> {
            if (alliance != null) {
                Intent intent = new Intent(AllianceActivity.this, InviteMembersActivity.class);
                intent.putExtra("ALLIANCE_ID", alliance.getFirebaseUid());
                intent.putExtra("ALLIANCE_NAME", alliance.getName());
                startActivity(intent);
            } else {
                Toast.makeText(this, "Savez još nije učitan", Toast.LENGTH_SHORT).show();
            }
        });

        btnDeleteAlliance.setOnClickListener(v -> {
            if (alliance != null) {
                showDeleteAllianceConfirmation();
            } else {
                Toast.makeText(this, "Savez još nije učitan", Toast.LENGTH_SHORT).show();
            }
        });

        btnLeaveAlliance.setOnClickListener(v -> {
            if (alliance != null) {
                showLeaveAllianceConfirmation();
            } else {
                Toast.makeText(this, "Savez još nije učitan", Toast.LENGTH_SHORT).show();
            }
        });

        btnMessages.setOnClickListener(v -> {
            if (alliance != null) {
                Intent intent = new Intent(AllianceActivity.this, AllianceMessagesActivity.class);
                intent.putExtra("ALLIANCE_ID", alliance.getFirebaseUid());
                intent.putExtra("ALLIANCE_NAME", alliance.getName());
                startActivity(intent);
            } else {
                Toast.makeText(this, "Savez još nije učitan", Toast.LENGTH_SHORT).show();
            }
        });

        btnStartSpecialMission.setOnClickListener(v -> {
            if (alliance != null) {
                showStartMissionConfirmation();
            } else {
                Toast.makeText(this, "Savez još nije učitan", Toast.LENGTH_SHORT).show();
            }
        });

        btnViewMissionProgress.setOnClickListener(v -> {
            if (alliance != null) {
                Intent intent = new Intent(AllianceActivity.this, AllianceMissionProgressActivity.class);
                intent.putExtra("ALLIANCE_ID", alliance.getFirebaseUid());
                intent.putExtra("ALLIANCE_NAME", alliance.getName());
                startActivity(intent);
            } else {
                Toast.makeText(this, "Savez još nije učitan", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupRecyclerView() {
        memberAdapter = new AllianceMemberAdapter(members, currentUserId);
        rvMembers.setLayoutManager(new LinearLayoutManager(this));
        rvMembers.setAdapter(memberAdapter);
    }

    private void loadCurrentUserAndAlliance() {
        showLoading(true);

        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                currentUser = user;

                if (user.getAllianceId() == null || user.getAllianceId().isEmpty()) {
                    // User is not in any alliance
                    showNoAlliance();
                    showLoading(false);
                } else {
                    // Load alliance
                    loadAlliance(user.getAllianceId());
                }
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading current user", e);
                Toast.makeText(AllianceActivity.this, "Greška pri učitavanju korisnika", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void loadAlliance(String allianceId) {
        allianceRepository.getAlliance(allianceId, new AllianceRepository.OnAllianceFetchedListener() {
            @Override
            public void onSuccess(Alliance loadedAlliance) {
                alliance = loadedAlliance;
                displayAlliance();
                loadMembers();
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading alliance", e);
                Toast.makeText(AllianceActivity.this, "Greška pri učitavanju saveza", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void displayAlliance() {
        tvNoAlliance.setVisibility(View.GONE);
        tvAllianceName.setVisibility(View.VISIBLE);
        rvMembers.setVisibility(View.VISIBLE);

        tvAllianceName.setText(alliance.getName());

        // Show buttons based on user role and mission status
        if (alliance.isLeader(currentUserId)) {
            // Leader: show invite, delete, messages, and mission buttons
            btnInviteMembers.setVisibility(View.VISIBLE);
            btnDeleteAlliance.setVisibility(View.VISIBLE);
            btnLeaveAlliance.setVisibility(View.GONE);
            btnMessages.setVisibility(View.VISIBLE);

            // Show start mission button only if no mission is active
            if (!alliance.isMissionActive()) {
                btnStartSpecialMission.setVisibility(View.VISIBLE);
                btnViewMissionProgress.setVisibility(View.GONE);
            } else {
                btnStartSpecialMission.setVisibility(View.GONE);
                btnViewMissionProgress.setVisibility(View.VISIBLE);
            }
        } else {
            // Regular member: show leave, messages, and view progress buttons
            btnInviteMembers.setVisibility(View.GONE);
            btnDeleteAlliance.setVisibility(View.GONE);
            btnLeaveAlliance.setVisibility(View.VISIBLE);
            btnMessages.setVisibility(View.VISIBLE);
            btnStartSpecialMission.setVisibility(View.GONE);

            // Show view progress only if mission is active
            if (alliance.isMissionActive()) {
                btnViewMissionProgress.setVisibility(View.VISIBLE);
            } else {
                btnViewMissionProgress.setVisibility(View.GONE);
            }
        }
    }

    private void loadMembers() {
        members.clear();

        List<String> memberIds = alliance.getMemberIds();
        if (memberIds == null || memberIds.isEmpty()) {
            memberAdapter.updateMembers(members, alliance.getLeaderId());
            showLoading(false);
            return;
        }

        int[] loadedCount = {0};

        for (String memberId : memberIds) {
            userRepository.getUserByFirebaseUid(memberId, new FirestoreUserRepository.OnUserFetchedListener() {
                @Override
                public void onSuccess(User user) {
                    members.add(user);
                    loadedCount[0]++;

                    if (loadedCount[0] == memberIds.size()) {
                        memberAdapter.updateMembers(members, alliance.getLeaderId());
                        showLoading(false);
                    }
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error loading member", e);
                    loadedCount[0]++;

                    if (loadedCount[0] == memberIds.size()) {
                        memberAdapter.updateMembers(members, alliance.getLeaderId());
                        showLoading(false);
                    }
                }
            });
        }
    }

    private void showNoAlliance() {
        tvNoAlliance.setVisibility(View.VISIBLE);
        tvAllianceName.setVisibility(View.GONE);
        rvMembers.setVisibility(View.GONE);
        btnInviteMembers.setVisibility(View.GONE);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showDeleteAllianceConfirmation() {
        // Check if mission is active
        if (alliance.isMissionActive()) {
            Toast.makeText(this, "Ne možete ukinuti savez dok je misija aktivna!", Toast.LENGTH_LONG).show();
            return;
        }

        // Show confirmation dialog
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Ukinite savez")
                .setMessage("Da li ste sigurni da želite da ukinete savez \"" + alliance.getName() + "\"?\n\nSvi članovi će automatski biti uklonjeni iz saveza.")
                .setPositiveButton("Da, ukini", (dialog, which) -> deleteAlliance())
                .setNegativeButton("Otkaži", null)
                .show();
    }

    private void deleteAlliance() {
        showLoading(true);

        String allianceId = alliance.getFirebaseUid();

        allianceRepository.deleteAllianceAndUpdateMembers(allianceId, new AllianceRepository.OnAllianceUpdatedListener() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Alliance deleted successfully");

                // Update current user's allianceId to null locally
                if (currentUser != null) {
                    currentUser.setAllianceId(null);
                }

                showLoading(false);
                Toast.makeText(AllianceActivity.this, "Savez je uspešno ukinut", Toast.LENGTH_LONG).show();

                // Refresh the activity to show "no alliance" message
                loadCurrentUserAndAlliance();
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error deleting alliance", e);
                showLoading(false);
                Toast.makeText(AllianceActivity.this, "Greška pri ukidanju saveza: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showLeaveAllianceConfirmation() {
        // Check if mission is active
        if (alliance.isMissionActive()) {
            Toast.makeText(this, "Ne možete napustiti savez dok je misija aktivna!", Toast.LENGTH_LONG).show();
            return;
        }

        // Show confirmation dialog
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Napuštanje saveza")
                .setMessage("Da li ste sigurni da želite da napustite savez \"" + alliance.getName() + "\"?")
                .setPositiveButton("Da, napusti", (dialog, which) -> leaveAlliance())
                .setNegativeButton("Otkaži", null)
                .show();
    }

    private void leaveAlliance() {
        showLoading(true);

        String allianceId = alliance.getFirebaseUid();

        // Remove user from alliance member list
        alliance.removeMember(currentUserId);

        allianceRepository.updateAlliance(allianceId, alliance, new AllianceRepository.OnAllianceUpdatedListener() {
            @Override
            public void onSuccess() {
                // Update user's allianceId to null
                userRepository.updateUserAlliance(currentUserId, null, new FirestoreUserRepository.OnUserUpdatedListener() {
                    @Override
                    public void onSuccess() {
                        Log.d(TAG, "Successfully left alliance");

                        // Update local user object
                        if (currentUser != null) {
                            currentUser.setAllianceId(null);
                        }

                        showLoading(false);
                        Toast.makeText(AllianceActivity.this, "Uspešno ste napustili savez", Toast.LENGTH_LONG).show();

                        // Refresh the activity to show "no alliance" message
                        loadCurrentUserAndAlliance();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Error updating user alliance", e);
                        showLoading(false);
                        Toast.makeText(AllianceActivity.this, "Greška pri ažuriranju korisnika: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error leaving alliance", e);
                showLoading(false);
                Toast.makeText(AllianceActivity.this, "Greška pri napuštanju saveza: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showStartMissionConfirmation() {
        // Show confirmation dialog
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Pokretanje Specijalne Misije")
                .setMessage("Da li ste sigurni da želite da pokrenete specijalnu misiju?\n\n" +
                        "• Misija traje 2 nedelje\n" +
                        "• Boss HP: " + (100 * alliance.getMemberCount()) + " (100 x " + alliance.getMemberCount() + " članova)\n" +
                        "• Svi članovi će automatski učestvovati\n" +
                        "• Misija ne može biti prekinuta")
                .setPositiveButton("Da, pokreni", (dialog, which) -> startSpecialMission())
                .setNegativeButton("Otkaži", null)
                .show();
    }

    private void startSpecialMission() {
        showLoading(true);

        String allianceId = alliance.getFirebaseUid();
        int memberCount = alliance.getMemberCount();
        List<String> memberIds = alliance.getMemberIds();

        missionService.startSpecialMission(allianceId, memberCount, memberIds, new AllianceMissionService.OnMissionStartedListener() {
            @Override
            public void onSuccess(AllianceMission mission) {
                Log.d(TAG, "Special mission started successfully");

                // Update alliance isMissionActive flag
                allianceRepository.updateMissionStatus(allianceId, true, new AllianceRepository.OnAllianceUpdatedListener() {
                    @Override
                    public void onSuccess() {
                        alliance.setMissionActive(true);
                        showLoading(false);
                        Toast.makeText(AllianceActivity.this,
                                "Specijalna misija je pokrenuta!\nBoss HP: " + mission.getBossMaxHP(),
                                Toast.LENGTH_LONG).show();

                        // Refresh display to show new buttons
                        displayAlliance();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Error updating alliance mission status", e);
                        showLoading(false);
                        Toast.makeText(AllianceActivity.this,
                                "Misija je pokrenuta ali greška pri ažuriranju saveza",
                                Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error starting special mission", e);
                showLoading(false);
                Toast.makeText(AllianceActivity.this,
                        "Greška pri pokretanju misije: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
