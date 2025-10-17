package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;

/**
 * Activity for displaying user statistics according to specification section 1.4
 *
 * Currently displays (directly from User model):
 * - Active days count (without interruption)
 * - Current task streak
 * - Longest task streak
 * - Total XP earned
 *
 * Future implementation (will query from database when Student 2 implements tasks/missions):
 * - Total tasks created/completed/incomplete/canceled
 * - Completed tasks by category
 * - Average task difficulty
 * - Missions started/completed
 */
public class StatisticsActivity extends AppCompatActivity {

    // UI Components
    private TextView activeDaysTextView;
    private TextView currentStreakTextView;
    private TextView longestStreakTextView;
    private TextView totalXpTextView;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private FirestoreUserRepository firestoreUserRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        initializeViews();
        firebaseAuth = FirebaseAuth.getInstance();
        firestoreUserRepository = new FirestoreUserRepository();

        loadUserStatistics();
    }

    private void initializeViews() {
        activeDaysTextView = findViewById(R.id.activeDaysTextView);
        currentStreakTextView = findViewById(R.id.currentStreakTextView);
        longestStreakTextView = findViewById(R.id.longestStreakTextView);
        totalXpTextView = findViewById(R.id.totalXpTextView);
    }

    private void loadUserStatistics() {
        String uid = firebaseAuth.getCurrentUser().getUid();

        firestoreUserRepository.getUserByFirebaseUid(uid,
                new FirestoreUserRepository.OnUserFetchedListener() {
                    @Override
                    public void onSuccess(User user) {
                        displayStatistics(user);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(StatisticsActivity.this,
                                "Greška pri učitavanju statistike",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void displayStatistics(User user) {
        // Display statistics directly from User model
        activeDaysTextView.setText(String.valueOf(user.getActiveDaysCount()));
        currentStreakTextView.setText(String.valueOf(user.getCurrentTaskStreak()));
        longestStreakTextView.setText(String.valueOf(user.getLongestTaskStreak()));
        totalXpTextView.setText(String.valueOf(user.getExperiencePoints()));

        // Note: Additional statistics (task counts, category breakdown, missions, etc.)
        // will be calculated by querying the database when Student 2 implements
        // tasks and missions. Those queries will go here in the future.
    }
}
