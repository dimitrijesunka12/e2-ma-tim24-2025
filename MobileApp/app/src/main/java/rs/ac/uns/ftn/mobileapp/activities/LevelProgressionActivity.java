package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.services.LevelProgressionManager;

public class LevelProgressionActivity extends AppCompatActivity {

    // UI komponente
    private TextView usernameTextView;
    private TextView titleTextView;
    private TextView levelTextView;
    private TextView ppTextView;
    private TextView xpProgressTextView;
    private TextView xpPercentageTextView;
    private ProgressBar xpProgressBar;

    // Mock dugmići za testiranje
    private Button mockEasyImportantButton;
    private Button mockHardNormalButton;
    private Button mockExtremelyHardSpecialButton;
    private Button resetProgressButton;

    private FirestoreUserRepository firestoreUserRepository;
    private FirebaseAuth firebaseAuth;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_level_progression);

        initializeViews();
        firebaseAuth = FirebaseAuth.getInstance();
        firestoreUserRepository = new FirestoreUserRepository();

        loadUserData();
        setupMockButtons();
    }

    private void initializeViews() {
        usernameTextView = findViewById(R.id.usernameTextView);
        titleTextView = findViewById(R.id.titleTextView);
        levelTextView = findViewById(R.id.levelTextView);
        ppTextView = findViewById(R.id.ppTextView);
        xpProgressTextView = findViewById(R.id.xpProgressTextView);
        xpPercentageTextView = findViewById(R.id.xpPercentageTextView);
        xpProgressBar = findViewById(R.id.xpProgressBar);

        // Mock dugmići
        mockEasyImportantButton = findViewById(R.id.mockEasyImportantButton);
        mockHardNormalButton = findViewById(R.id.mockHardNormalButton);
        mockExtremelyHardSpecialButton = findViewById(R.id.mockExtremelyHardSpecialButton);
        resetProgressButton = findViewById(R.id.resetProgressButton);
    }

    private void loadUserData() {
        String uid = firebaseAuth.getCurrentUser().getUid();

        firestoreUserRepository.getUserByFirebaseUid(uid,
                new FirestoreUserRepository.OnUserFetchedListener() {
                    @Override
                    public void onSuccess(User user) {
                        currentUser = user;
                        displayUserProgress(user);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(LevelProgressionActivity.this,
                                "Greška pri učitavanju podataka",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void displayUserProgress(User user) {
        // Prikaz osnovnih informacija
        usernameTextView.setText(user.getUsername());
        titleTextView.setText(user.getTitle());
        levelTextView.setText("Nivo " + user.getLevel());

        // Prikaz PP (samo ako nije nivo 1)
        if (user.getLevel() > 1) {
            ppTextView.setText("⚔️ Snaga: " + user.getPowerPoints() + " PP");
        } else {
            ppTextView.setText("⚔️ Snaga: Dostupna od nivoa 2");
        }

        // Prikaz XP napredovanja
        int currentXp = user.getCurrentLevelXp();
        int requiredXp = user.getXpRequiredForNextLevel();
        int percentage = (int) ((currentXp / (float) requiredXp) * 100);

        xpProgressTextView.setText(currentXp + " / " + requiredXp + " XP");
        xpPercentageTextView.setText(percentage + "%");
        xpProgressBar.setMax(requiredXp);
        xpProgressBar.setProgress(currentXp);
    }

    private void setupMockButtons() {
        // Mock dugme: Lak i Važan task
        mockEasyImportantButton.setOnClickListener(v -> {
            simulateTaskCompletion(TaskDifficulty.EASY, TaskImportance.IMPORTANT);
        });

        // Mock dugme: Težak i Normalan task
        mockHardNormalButton.setOnClickListener(v -> {
            simulateTaskCompletion(TaskDifficulty.HARD, TaskImportance.NORMAL);
        });

        // Mock dugme: Ekstremno težak i Specijalan task (brzi level up)
        mockExtremelyHardSpecialButton.setOnClickListener(v -> {
            simulateTaskCompletion(TaskDifficulty.EXTREMELY_HARD, TaskImportance.SPECIAL);
        });

        // Reset progress (samo za testiranje - resetuje na nivo 1)
        resetProgressButton.setOnClickListener(v -> {
            resetUserProgress();
        });
    }

    /**
     * Simulira završavanje taska i dodavanje XP-a
     */
    private void simulateTaskCompletion(TaskDifficulty difficulty, TaskImportance importance) {
        if (currentUser == null) {
            Toast.makeText(this, "Korisnik nije učitan", Toast.LENGTH_SHORT).show();
            return;
        }

        // Izračunaj XP za ovaj task na osnovu nivoa korisnika
        int earnedXp = LevelProgressionManager.calculateTaskXp(
                difficulty,
                importance,
                currentUser.getLevel()
        );

        // Dodaj XP korisniku
        currentUser.setCurrentLevelXp(currentUser.getCurrentLevelXp() + earnedXp);
        currentUser.setExperiencePoints(currentUser.getExperiencePoints() + earnedXp);

        // Proveri level up
        int oldLevel = currentUser.getLevel();
        currentUser = LevelProgressionManager.checkAndProcessLevelUp(currentUser);
        int newLevel = currentUser.getLevel();

        // Sačuvaj u Firestore
        saveUserProgress();

        // Prikaz poruke
        String message = "Zaradio si " + earnedXp + " XP!";
        if (newLevel > oldLevel) {
            message += "\n🎉 LEVEL UP! Dostigao si nivo " + newLevel + "!";
            message += "\n🏆 Nova titula: " + currentUser.getTitle();
            if (newLevel == 2) {
                message += "\n⚔️ Dobio si " + currentUser.getPowerPoints() + " PP!";
            } else if (newLevel > 2) {
                message += "\n⚔️ PP povećan na " + currentUser.getPowerPoints() + "!";
            }
        }

        Toast.makeText(this, message, Toast.LENGTH_LONG).show();

        // Ažuriraj UI
        displayUserProgress(currentUser);
    }

    /**
     * Resetuje korisnika na nivo 1 (samo za testiranje)
     */
    private void resetUserProgress() {
        if (currentUser == null) return;

        currentUser.setLevel(1);
        currentUser.setTitle("Početnik");
        currentUser.setPowerPoints(0);
        currentUser.setExperiencePoints(0);
        currentUser.setCurrentLevelXp(0);
        currentUser.setXpRequiredForNextLevel(200);

        saveUserProgress();
        displayUserProgress(currentUser);

        Toast.makeText(this, "Napredak resetovan na nivo 1", Toast.LENGTH_SHORT).show();
    }

    /**
     * Čuva napredak korisnika u Firestore
     */
    private void saveUserProgress() {
        firestoreUserRepository.updateUser(currentUser, new FirestoreUserRepository.OnUserUpdatedListener() {
            @Override
            public void onSuccess() {
                // Tiho čuvanje, bez poruke
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(LevelProgressionActivity.this,
                        "Greška pri čuvanju napretka",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}
