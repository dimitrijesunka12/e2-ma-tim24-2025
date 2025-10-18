package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;

public class LevelProgressionActivity extends AppCompatActivity {

    // UI komponente
    private TextView usernameTextView;
    private TextView titleTextView;
    private TextView levelTextView;
    private TextView ppTextView;
    private TextView xpProgressTextView;
    private TextView xpPercentageTextView;
    private ProgressBar xpProgressBar;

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
    }

    private void initializeViews() {
        usernameTextView = findViewById(R.id.usernameTextView);
        titleTextView = findViewById(R.id.titleTextView);
        levelTextView = findViewById(R.id.levelTextView);
        ppTextView = findViewById(R.id.ppTextView);
        xpProgressTextView = findViewById(R.id.xpProgressTextView);
        xpPercentageTextView = findViewById(R.id.xpPercentageTextView);
        xpProgressBar = findViewById(R.id.xpProgressBar);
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
}
