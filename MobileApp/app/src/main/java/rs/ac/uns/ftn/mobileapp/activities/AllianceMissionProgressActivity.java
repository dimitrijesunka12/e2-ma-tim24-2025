package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;

import java.util.List;

import java.util.HashMap;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.ContributorAdapter;
import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.models.UserMissionContribution;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.services.AllianceMissionService;

/**
 * Activity za prikaz napredovanja specijalne misije saveza.
 * Prikazuje:
 * - Status misije i preostalo vreme
 * - HP bossa i progress
 * - Individualni doprinos trenutnog korisnika
 * - Top contributori (svi članovi sortirani po šteti)
 */
public class AllianceMissionProgressActivity extends AppCompatActivity {

    private static final String TAG = "AllianceMissionProgress";

    // Views
    private TextView tvAllianceName;
    private TextView missionStatusText, missionTimeText;
    private TextView bossHpText, bossHpPercentText;
    private ProgressBar bossHpProgressBar;
    private TextView myDamageText, myShopPurchasesText, myBossHitsText;
    private TextView myEasyTasksText, myHardTasksText, myMessagesText;
    private Button refreshButton;
    private CardView bossHpCard, myContributionCard, contributorsCard;
    private RecyclerView contributorsRecyclerView;
    private TextView noMissionText;

    // Services
    private AllianceMissionService missionService;
    private FirestoreUserRepository userRepository;

    // Data
    private String currentUserId;
    private String allianceId;
    private String allianceName;
    private AllianceMission currentMission;
    private UserMissionContribution myContribution;
    private ContributorAdapter contributorAdapter;
    private Map<String, String> userNames; // userId -> username

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alliance_mission_progress);

        // Get alliance info from intent
        allianceId = getIntent().getStringExtra("ALLIANCE_ID");
        allianceName = getIntent().getStringExtra("ALLIANCE_NAME");

        if (allianceId == null) {
            Toast.makeText(this, "Greška: Nema ID saveza", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize services
        missionService = new AllianceMissionService(this);
        userRepository = new FirestoreUserRepository();
        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        userNames = new HashMap<>();

        // Initialize views
        initViews();

        // Load current mission
        loadMissionData();
    }

    private void initViews() {
        tvAllianceName = findViewById(R.id.tv_alliance_name);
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
        noMissionText = findViewById(R.id.noMissionText);

        refreshButton = findViewById(R.id.refreshButton);

        contributorsRecyclerView = findViewById(R.id.contributorsRecyclerView);
        contributorsRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Set alliance name
        if (allianceName != null) {
            tvAllianceName.setText(allianceName);
        }

        // Button listeners
        refreshButton.setOnClickListener(v -> loadMissionData());
    }

    private void loadMissionData() {
        missionService.getActiveMission(allianceId, new AllianceMissionService.OnMissionFetchedListener() {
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
                Toast.makeText(AllianceMissionProgressActivity.this, "Greška: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                displayNoMission();
            }
        });
    }

    private void displayMissionData(AllianceMission mission) {
        // Hide "no mission" message
        noMissionText.setVisibility(View.GONE);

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

        // Check if completed
        if (mission.isCompleted()) {
            missionStatusText.setText("Boss Pobedjen!");
            missionStatusText.setTextColor(getResources().getColor(android.R.color.holo_green_light));
        }
    }

    private void displayNoMission() {
        noMissionText.setVisibility(View.VISIBLE);
        bossHpCard.setVisibility(View.GONE);
        myContributionCard.setVisibility(View.GONE);
        contributorsCard.setVisibility(View.GONE);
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
                Toast.makeText(AllianceMissionProgressActivity.this, "Greška pri učitavanju doprinosa", Toast.LENGTH_SHORT).show();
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

        missionService.getAllContributionsForMission(currentMission.getFirebaseUid(), new AllianceMissionService.OnContributionsListFetchedListener() {
            @Override
            public void onSuccess(List<UserMissionContribution> contributions) {
                // Sort by damage (descending)
                contributions.sort((c1, c2) -> Integer.compare(c2.getTotalDamageDealt(), c1.getTotalDamageDealt()));

                // Load user names for all contributors
                loadUserNamesForContributors(contributions);
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(AllianceMissionProgressActivity.this, "Greška pri učitavanju contributora", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadUserNamesForContributors(List<UserMissionContribution> contributions) {
        final int[] loadedCount = {0};
        final int totalUsers = contributions.size();

        if (totalUsers == 0) {
            displayContributors(contributions);
            return;
        }

        for (UserMissionContribution contribution : contributions) {
            String userId = contribution.getUserId();

            userRepository.getUserByFirebaseUid(userId, new FirestoreUserRepository.OnUserFetchedListener() {
                @Override
                public void onSuccess(User user) {
                    userNames.put(userId, user.getUsername());
                    loadedCount[0]++;

                    // Kada su svi učitani, prikaži
                    if (loadedCount[0] == totalUsers) {
                        displayContributors(contributions);
                    }
                }

                @Override
                public void onFailure(Exception e) {
                    userNames.put(userId, "Unknown");
                    loadedCount[0]++;

                    // Kada su svi učitani, prikaži
                    if (loadedCount[0] == totalUsers) {
                        displayContributors(contributions);
                    }
                }
            });
        }
    }

    private void displayContributors(List<UserMissionContribution> contributions) {
        if (contributorAdapter == null) {
            contributorAdapter = new ContributorAdapter(currentMission);
            contributorsRecyclerView.setAdapter(contributorAdapter);
        }
        contributorAdapter.setContributions(contributions);
        contributorAdapter.setUserNames(userNames);
        contributorsCard.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh data when returning to this activity
        loadMissionData();
    }
}
