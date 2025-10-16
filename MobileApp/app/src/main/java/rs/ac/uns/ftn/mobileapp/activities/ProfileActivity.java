package rs.ac.uns.ftn.mobileapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;

public class ProfileActivity extends AppCompatActivity {

    private ImageView avatarImageView;
    private TextView usernameTextView, titleTextView, levelTextView;
    private TextView xpTextView, ppTextView, coinsTextView, badgesTextView;
    private TextView noEquipmentTextView;
    private RecyclerView equipmentRecyclerView;
    private MaterialButton viewLevelProgressionButton, changePasswordButton, logoutButton;

    private FirestoreUserRepository firestoreUserRepository;
    private FirebaseAuth firebaseAuth;

    private static final String PREFS_NAME = "UserPrefs";

    // Avatar drawable resources (avatarId 0-4 maps to avatar_1.xml - avatar_5.xml)
    private static final int[] AVATAR_DRAWABLES = {
            R.drawable.avatar_1, // avatarId 0 -> avatar_1
            R.drawable.avatar_2, // avatarId 1 -> avatar_2
            R.drawable.avatar_3, // avatarId 2 -> avatar_3
            R.drawable.avatar_4, // avatarId 3 -> avatar_4
            R.drawable.avatar_5  // avatarId 4 -> avatar_5
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        initializeViews();
        firebaseAuth = FirebaseAuth.getInstance();
        firestoreUserRepository = new FirestoreUserRepository();

        setupClickListeners();
        loadUserProfile();
    }

    private void initializeViews() {
        avatarImageView = findViewById(R.id.avatarImageView);
        usernameTextView = findViewById(R.id.usernameTextView);
        titleTextView = findViewById(R.id.titleTextView);
        levelTextView = findViewById(R.id.levelTextView);
        xpTextView = findViewById(R.id.xpTextView);
        ppTextView = findViewById(R.id.ppTextView);
        coinsTextView = findViewById(R.id.coinsTextView);
        badgesTextView = findViewById(R.id.badgesTextView);
        noEquipmentTextView = findViewById(R.id.noEquipmentTextView);
        equipmentRecyclerView = findViewById(R.id.equipmentRecyclerView);
        viewLevelProgressionButton = findViewById(R.id.viewLevelProgressionButton);
        changePasswordButton = findViewById(R.id.changePasswordButton);
        logoutButton = findViewById(R.id.logoutButton);

        equipmentRecyclerView.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupClickListeners() {
        viewLevelProgressionButton.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, LevelProgressionActivity.class);
            startActivity(intent);
        });

        changePasswordButton.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, ChangePasswordActivity.class);
            startActivity(intent);
        });

        logoutButton.setOnClickListener(v -> logout());
    }

    private void loadUserProfile() {
        String uid = firebaseAuth.getCurrentUser().getUid();

        firestoreUserRepository.getUserByFirebaseUid(uid,
                new FirestoreUserRepository.OnUserFetchedListener() {
                    @Override
                    public void onSuccess(User user) {
                        displayUserProfile(user);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(ProfileActivity.this,
                                "Greška pri učitavanju profila",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void displayUserProfile(User user) {
        // Set avatar
        if (user.getAvatarId() >= 0 && user.getAvatarId() < AVATAR_DRAWABLES.length) {
            avatarImageView.setImageResource(AVATAR_DRAWABLES[user.getAvatarId()]);
        }

        // Set basic info
        usernameTextView.setText(user.getUsername());
        titleTextView.setText(user.getTitle());

        // Set stats
        levelTextView.setText(String.valueOf(user.getLevel()));
        xpTextView.setText(String.valueOf(user.getExperiencePoints()));
        ppTextView.setText(String.valueOf(user.getPowerPoints()));
        coinsTextView.setText(String.valueOf(user.getCoins()));
        badgesTextView.setText(String.valueOf(user.getBadgeCount()));

        // Set equipment
        List<Equipment> equipment = user.getEquipment();
        if (equipment == null || equipment.isEmpty()) {
            noEquipmentTextView.setVisibility(View.VISIBLE);
            equipmentRecyclerView.setVisibility(View.GONE);
        } else {
            noEquipmentTextView.setVisibility(View.GONE);
            equipmentRecyclerView.setVisibility(View.VISIBLE);
            // TODO: Set up RecyclerView adapter when we create it
        }
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        LoginActivity.clearLoginState(this);

        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
