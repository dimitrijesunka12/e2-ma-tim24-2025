package rs.ac.uns.ftn.mobileapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.List;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.BadgeAdapter;
import rs.ac.uns.ftn.mobileapp.adapters.ProfileEquipmentAdapter;
import rs.ac.uns.ftn.mobileapp.models.Badge;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.EquipmentGroup;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.BadgeRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;
import rs.ac.uns.ftn.mobileapp.utils.QRCodeUtils;

public class ProfileActivity extends AppCompatActivity {

    private ImageView avatarImageView, qrCodeImageView;
    private TextView usernameTextView, titleTextView, levelTextView;
    private TextView xpTextView, ppTextView, coinsTextView, badgesTextView;
    private TextView xpProgressTextView, xpPercentageTextView;
    private ProgressBar xpProgressBar;
    private TextView noEquipmentTextView, noBadgesTextView;
    private RecyclerView equipmentRecyclerView, badgesRecyclerView;
    private MaterialButton viewStatisticsButton, changePasswordButton, logoutButton;

    private FirestoreUserRepository firestoreUserRepository;
    private BadgeRepository badgeRepository;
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
        badgeRepository = new BadgeRepository();

        setupClickListeners();
        loadUserProfile();
    }

    private void initializeViews() {
        avatarImageView = findViewById(R.id.avatarImageView);
        qrCodeImageView = findViewById(R.id.qrCodeImageView);
        usernameTextView = findViewById(R.id.usernameTextView);
        titleTextView = findViewById(R.id.titleTextView);
        levelTextView = findViewById(R.id.levelTextView);
        xpTextView = findViewById(R.id.xpTextView);
        ppTextView = findViewById(R.id.ppTextView);
        coinsTextView = findViewById(R.id.coinsTextView);
        badgesTextView = findViewById(R.id.badgesTextView);
        xpProgressTextView = findViewById(R.id.xpProgressTextView);
        xpPercentageTextView = findViewById(R.id.xpPercentageTextView);
        xpProgressBar = findViewById(R.id.xpProgressBar);
        noEquipmentTextView = findViewById(R.id.noEquipmentTextView);
        noBadgesTextView = findViewById(R.id.noBadgesTextView);
        equipmentRecyclerView = findViewById(R.id.equipmentRecyclerView);
        badgesRecyclerView = findViewById(R.id.badgesRecyclerView);
        viewStatisticsButton = findViewById(R.id.viewStatisticsButton);
        changePasswordButton = findViewById(R.id.changePasswordButton);
        logoutButton = findViewById(R.id.logoutButton);

        equipmentRecyclerView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        badgesRecyclerView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
    }

    private void setupClickListeners() {
        viewStatisticsButton.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, StatisticsActivity.class);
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

        // Set XP progress bar
        int currentXp = user.getCurrentLevelXp();
        int requiredXp = user.getXpRequiredForNextLevel();
        int percentage = requiredXp > 0 ? (int) ((currentXp / (float) requiredXp) * 100) : 0;

        xpProgressTextView.setText(currentXp + " / " + requiredXp + " XP");
        xpPercentageTextView.setText(percentage + "%");
        xpProgressBar.setMax(requiredXp);
        xpProgressBar.setProgress(currentXp);

        // Generate and display QR code with user's firebaseUid
        Bitmap qrCodeBitmap = QRCodeUtils.generateQRCode(user.getFirebaseUid(), 512, 512);
        if (qrCodeBitmap != null) {
            qrCodeImageView.setImageBitmap(qrCodeBitmap);
        }

        // Set equipment (inventory)
        List<UserEquipment> inventory = user.getInventory();
        if (inventory == null || inventory.isEmpty()) {
            noEquipmentTextView.setVisibility(View.VISIBLE);
            equipmentRecyclerView.setVisibility(View.GONE);
        } else {
            noEquipmentTextView.setVisibility(View.GONE);
            equipmentRecyclerView.setVisibility(View.VISIBLE);

            // Group equipment by equipmentId
            List<EquipmentGroup> equipmentGroups = groupEquipment(inventory);

            // Set adapter
            ProfileEquipmentAdapter adapter = new ProfileEquipmentAdapter(equipmentGroups);
            equipmentRecyclerView.setAdapter(adapter);
        }

        // Load badges
        loadBadges(user.getFirebaseUid());
    }

    /**
     * Učitava badge-eve za korisnika
     */
    private void loadBadges(String userId) {
        android.util.Log.d("ProfileActivity", "Loading badges for user: " + userId);
        badgeRepository.getBadgesForUser(userId, new BadgeRepository.OnBadgesFetchedListener() {
            @Override
            public void onSuccess(List<Badge> badges) {
                android.util.Log.d("ProfileActivity", "Badges loaded: " + (badges != null ? badges.size() : "null"));
                if (badges == null || badges.isEmpty()) {
                    noBadgesTextView.setVisibility(View.VISIBLE);
                    badgesRecyclerView.setVisibility(View.GONE);
                } else {
                    noBadgesTextView.setVisibility(View.GONE);
                    badgesRecyclerView.setVisibility(View.VISIBLE);

                    // Set adapter
                    BadgeAdapter adapter = new BadgeAdapter(badges);
                    badgesRecyclerView.setAdapter(adapter);
                    android.util.Log.d("ProfileActivity", "Badge adapter set with " + badges.size() + " badges");
                }
            }

            @Override
            public void onFailure(Exception e) {
                android.util.Log.e("ProfileActivity", "Failed to load badges", e);
                Toast.makeText(ProfileActivity.this,
                        "Greška pri učitavanju bedževa: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
                noBadgesTextView.setVisibility(View.VISIBLE);
                badgesRecyclerView.setVisibility(View.GONE);
            }
        });
    }

    /**
     * Groups inventory items by equipmentId and counts quantity
     * @param inventory List of UserEquipment from user's inventory
     * @return List of EquipmentGroup with equipment templates and quantities
     */
    private List<EquipmentGroup> groupEquipment(List<UserEquipment> inventory) {
        // Map to count equipment by equipmentId
        Map<String, Integer> equipmentCountMap = new HashMap<>();

        // Count each equipment type
        for (UserEquipment userEquipment : inventory) {
            String equipmentId = userEquipment.getEquipmentId();
            equipmentCountMap.put(equipmentId,
                    equipmentCountMap.getOrDefault(equipmentId, 0) + 1);
        }

        // Create EquipmentGroup list
        List<EquipmentGroup> equipmentGroups = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : equipmentCountMap.entrySet()) {
            String equipmentId = entry.getKey();
            int quantity = entry.getValue();

            // Get equipment template from factory
            Equipment equipment = EquipmentFactory.getEquipmentById(equipmentId);
            if (equipment != null) {
                equipmentGroups.add(new EquipmentGroup(equipmentId, quantity, equipment));
            }
        }

        return equipmentGroups;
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
