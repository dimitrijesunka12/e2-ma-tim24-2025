package rs.ac.uns.ftn.mobileapp.activities;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.ProfileEquipmentAdapter;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.EquipmentGroup;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;
import rs.ac.uns.ftn.mobileapp.utils.QRCodeUtils;

public class UserProfileActivity extends AppCompatActivity {

    private static final String TAG = "UserProfileActivity";
    public static final String EXTRA_USER_ID = "user_id";

    private ImageView avatarImageView, qrCodeImageView;
    private TextView usernameTextView, titleTextView, levelTextView;
    private TextView xpTextView, badgesTextView;
    private TextView noEquipmentTextView;
    private RecyclerView equipmentRecyclerView;

    private FirestoreUserRepository firestoreUserRepository;
    private String userId;

    // Avatar drawable resources
    private static final int[] AVATAR_DRAWABLES = {
            R.drawable.avatar_1,
            R.drawable.avatar_2,
            R.drawable.avatar_3,
            R.drawable.avatar_4,
            R.drawable.avatar_5
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_profile);

        // Get user ID from intent
        userId = getIntent().getStringExtra(EXTRA_USER_ID);
        if (userId == null) {
            Toast.makeText(this, "Greška: ID korisnika nije pronađen", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
        firestoreUserRepository = new FirestoreUserRepository();
        loadUserProfile();
    }

    private void initializeViews() {
        avatarImageView = findViewById(R.id.avatarImageView);
        qrCodeImageView = findViewById(R.id.qrCodeImageView);
        usernameTextView = findViewById(R.id.usernameTextView);
        titleTextView = findViewById(R.id.titleTextView);
        levelTextView = findViewById(R.id.levelTextView);
        xpTextView = findViewById(R.id.xpTextView);
        badgesTextView = findViewById(R.id.badgesTextView);
        noEquipmentTextView = findViewById(R.id.noEquipmentTextView);
        equipmentRecyclerView = findViewById(R.id.equipmentRecyclerView);

        equipmentRecyclerView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
    }

    private void loadUserProfile() {
        firestoreUserRepository.getUserByFirebaseUid(userId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                displayUserProfile(user);
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading user profile", e);
                Toast.makeText(UserProfileActivity.this,
                    "Greška pri učitavanju profila", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void displayUserProfile(User user) {
        // Set avatar
        int avatarId = user.getAvatarId();
        if (avatarId >= 0 && avatarId < AVATAR_DRAWABLES.length) {
            avatarImageView.setImageResource(AVATAR_DRAWABLES[avatarId]);
        }

        // Set basic info (publicly visible according to spec 1.3)
        usernameTextView.setText(user.getUsername());
        titleTextView.setText(user.getTitle());
        levelTextView.setText("Nivo " + user.getLevel());
        xpTextView.setText("XP: " + user.getExperiencePoints());
        badgesTextView.setText("Bedževi: " + user.getBadgeCount());

        // Generate and display QR code
        Bitmap qrCodeBitmap = QRCodeUtils.generateQRCode(user.getFirebaseUid(), 400, 400);
        if (qrCodeBitmap != null) {
            qrCodeImageView.setImageBitmap(qrCodeBitmap);
        }

        // Display equipment (inventory)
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
}
