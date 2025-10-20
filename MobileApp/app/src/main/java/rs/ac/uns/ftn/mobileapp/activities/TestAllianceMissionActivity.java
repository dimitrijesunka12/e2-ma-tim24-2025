package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.ContributorAdapter;
import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.models.UserMissionContribution;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.services.AllianceMissionService;

public class TestAllianceMissionActivity extends AppCompatActivity {

    // Views
    private TextView missionStatusText, missionTimeText;
    private TextView bossHpText, bossHpPercentText;
    private ProgressBar bossHpProgressBar;
    private TextView myDamageText, myShopPurchasesText, myBossHitsText;
    private TextView myEasyTasksText, myHardTasksText, myMessagesText;
    private Button startMissionButton, refreshButton, finalizeMissionButton;
    private CardView bossHpCard, myContributionCard, contributorsCard;
    private RecyclerView contributorsRecyclerView;

    // Services
    private AllianceMissionService missionService;
    private FirestoreUserRepository userRepository;

    // Data
    private String currentUserId;
    private AllianceMission currentMission;
    private UserMissionContribution myContribution;
    private ContributorAdapter contributorAdapter;

    // Test alliance ID
    private static final String TEST_ALLIANCE_ID = "test_alliance_001";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test_alliance_mission);

        // Initialize services
        missionService = new AllianceMissionService(this);
        userRepository = new FirestoreUserRepository();
        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Initialize views
        initViews();

        // Load current mission
        loadMissionData();
    }

    private void initViews() {
        missionStatusText = findViewById(R.id.missionStatusText);
        missionTimeText = findViewById(R.id.missionTimeText);
        bossHpText = findViewById(R.id.bossHpText);
        bossHpPercentText = findViewById(R.id.bossHpPercentText);
        bossHpProgressBar = findViewById(R.id.bossHpProgressBar);

        myDamageText = findViewById(R.id.myDamageText);
        myShopPurchasesText = findViewById(R.id.myShopPurchasesText);
        myBossHitsText = findViewById(R.id.myBossHitsText);
        myEasyTasksText = findViewById(R.id.myEasyTasksText);
        myHardTasksText = findViewById(R.id.myHardTasksText);
        myMessagesText = findViewById(R.id.myMessagesText);

        bossHpCard = findViewById(R.id.bossHpCard);
        myContributionCard = findViewById(R.id.myContributionCard);
        contributorsCard = findViewById(R.id.contributorsCard);

        startMissionButton = findViewById(R.id.startMissionButton);
        refreshButton = findViewById(R.id.refreshButton);
        finalizeMissionButton = findViewById(R.id.finalizeMissionButton);

        contributorsRecyclerView = findViewById(R.id.contributorsRecyclerView);
        contributorsRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Button listeners
        startMissionButton.setOnClickListener(v -> startMission());
        refreshButton.setOnClickListener(v -> loadMissionData());
        finalizeMissionButton.setOnClickListener(v -> finalizeMission());
    }

    private void loadMissionData() {
        missionService.getActiveMission(TEST_ALLIANCE_ID, new AllianceMissionService.OnMissionFetchedListener() {
            @Override
            public void onSuccess(AllianceMission mission) {
                currentMission = mission;
                if (mission != null && mission.isActive()) {
                    displayMissionData(mission);
                    loadMyContribution();
                    loadContributors();
                } else {
                    displayNoMission();
                }
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(TestAllianceMissionActivity.this, "Greška: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                displayNoMission();
            }
        });
    }

    private void displayMissionData(AllianceMission mission) {
        // Status
        String status = missionService.getMissionStatus(mission);
        missionStatusText.setText("Status: " + status.toUpperCase());

        // Time
        int remainingDays = missionService.getRemainingDays(mission);
        missionTimeText.setText("Preostalo: " + remainingDays + " dana");

        // Boss HP
        bossHpText.setText(mission.getBossCurrentHP() + " / " + mission.getBossMaxHP() + " HP");
        double progress = missionService.getMissionProgress(mission);
        bossHpProgressBar.setMax(100);
        bossHpProgressBar.setProgress((int) progress);
        bossHpPercentText.setText(String.format("%.1f%% damage dealt", progress));

        // Show cards
        bossHpCard.setVisibility(View.VISIBLE);
        startMissionButton.setVisibility(View.GONE);
        finalizeMissionButton.setVisibility(View.VISIBLE);

        // Check if completed
        if (mission.isCompleted()) {
            missionStatusText.setText("Boss Pobedjen!");
            missionStatusText.setTextColor(getResources().getColor(android.R.color.holo_green_light));
        }
    }

    private void displayNoMission() {
        missionStatusText.setText("Nema aktivne misije");
        missionTimeText.setText("");
        bossHpCard.setVisibility(View.GONE);
        myContributionCard.setVisibility(View.GONE);
        contributorsCard.setVisibility(View.GONE);
        startMissionButton.setVisibility(View.VISIBLE);
        finalizeMissionButton.setVisibility(View.GONE);
    }

    private void loadMyContribution() {
        if (currentMission == null) return;

        missionService.getUserContribution(currentUserId, currentMission.getFirebaseUid(), new AllianceMissionService.OnContributionFetchedListener() {
            @Override
            public void onSuccess(UserMissionContribution contribution) {
                myContribution = contribution;
                if (contribution != null) {
                    displayMyContribution(contribution);
                }
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(TestAllianceMissionActivity.this, "Greška pri učitavanju doprinosa", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void displayMyContribution(UserMissionContribution contribution) {
        myDamageText.setText("Ukupna šteta: " + contribution.getTotalDamageDealt() + " HP");

        int shopDamage = contribution.getShopPurchases() * 2;
        myShopPurchasesText.setText("Kupovina: " + contribution.getShopPurchases() + "/5 (" + shopDamage + " HP)");

        int bossDamage = contribution.getBossHits() * 2;
        myBossHitsText.setText("Boss udarci: " + contribution.getBossHits() + "/10 (" + bossDamage + " HP)");

        myEasyTasksText.setText("Laki zadaci: " + contribution.getEasyTasksCompleted() + "/10 (" + contribution.getEasyTasksCompleted() + " HP)");

        int hardDamage = contribution.getHardTasksCompleted() * 4;
        myHardTasksText.setText("Teški zadaci: " + contribution.getHardTasksCompleted() + "/6 (" + hardDamage + " HP)");

        int messageDays = contribution.getDaysWithMessages() != null ? contribution.getDaysWithMessages().size() : 0;
        int messageDamage = messageDays * 4;
        myMessagesText.setText("Poruke: " + messageDays + " dana (" + messageDamage + " HP)");

        myContributionCard.setVisibility(View.VISIBLE);
    }

    private void loadContributors() {
        if (currentMission == null) return;

        missionService.getTopContributors(currentMission.getFirebaseUid(), 10, new AllianceMissionService.OnContributionsListFetchedListener() {
            @Override
            public void onSuccess(List<UserMissionContribution> contributions) {
                displayContributors(contributions);
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(TestAllianceMissionActivity.this, "Greška pri učitavanju contributora", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void displayContributors(List<UserMissionContribution> contributions) {
        if (contributorAdapter == null) {
            contributorAdapter = new ContributorAdapter(currentMission);
            contributorsRecyclerView.setAdapter(contributorAdapter);
        }
        contributorAdapter.setContributions(contributions);
        contributorsCard.setVisibility(View.VISIBLE);
    }

    private void startMission() {
        // Za test, kreiraj listu sa trenutnim korisnikom
        List<String> memberIds = new ArrayList<>();
        memberIds.add(currentUserId);

        int memberCount = 3; // Test: simuliraj 3 člana

        missionService.startSpecialMission(TEST_ALLIANCE_ID, memberCount, memberIds, new AllianceMissionService.OnMissionStartedListener() {
            @Override
            public void onSuccess(AllianceMission mission) {
                Toast.makeText(TestAllianceMissionActivity.this, "Misija pokrenuta! Boss HP: " + mission.getBossMaxHP(), Toast.LENGTH_LONG).show();
                loadMissionData();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(TestAllianceMissionActivity.this, "Greška: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void finalizeMission() {
        if (currentMission == null) {
            Toast.makeText(this, "Nema aktivne misije", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Finalizuj Misiju")
                .setMessage("Da li želiš da finalizuješ misiju? Ovo će obračunati sve bonuse i dodeliti nagrade.")
                .setPositiveButton("Da", (dialog, which) -> {
                    missionService.finalizeMission(currentMission.getFirebaseUid(), new AllianceMissionService.OnMissionFinalizedListener() {
                        @Override
                        public void onSuccess(AllianceMission finalMission) {
                            if (finalMission.isCompleted()) {
                                showRewardsDialog();
                            } else {
                                Toast.makeText(TestAllianceMissionActivity.this, "Misija završena. Boss nije pobedjen.", Toast.LENGTH_LONG).show();
                            }
                            loadMissionData();
                        }

                        @Override
                        public void onFailure(Exception e) {
                            Toast.makeText(TestAllianceMissionActivity.this, "Greška: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Ne", null)
                .show();
    }

    private void showRewardsDialog() {
        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                int badge = user.getCompletedSpecialMissions() != null ? user.getCompletedSpecialMissions() : 0;

                String message = "Čestitamo! Pobedili ste bossa!\n\n" +
                        "Dobili ste:\n" +
                        "• 1 Random Napitak\n" +
                        "• 1 Random Odeću\n" +
                        "• Bonus Novčiće\n" +
                        "• Badge: " + badge + " uspešnih misija";

                new AlertDialog.Builder(TestAllianceMissionActivity.this)
                        .setTitle("Pobeda!")
                        .setMessage(message)
                        .setPositiveButton("OK", (dialog, which) -> {
                            // Zatvori dialog
                        })
                        .show();
            }

            @Override
            public void onFailure(Exception e) {
                new AlertDialog.Builder(TestAllianceMissionActivity.this)
                        .setTitle("Pobeda!")
                        .setMessage("Čestitamo! Pobedili ste bossa i dobili nagrade!")
                        .setPositiveButton("OK", null)
                        .show();
            }
        });
    }
}
