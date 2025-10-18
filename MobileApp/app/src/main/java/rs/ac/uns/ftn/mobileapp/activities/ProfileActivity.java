package rs.ac.uns.ftn.mobileapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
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
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;

public class ProfileActivity extends AppCompatActivity {

    private ImageView avatarImageView, qrCodeImageView;
    private TextView usernameTextView, titleTextView, levelTextView;
    private TextView xpTextView, ppTextView, coinsTextView, badgesTextView;
    private TextView noEquipmentTextView;
    private RecyclerView equipmentRecyclerView;
    private MaterialButton viewLevelProgressionButton, viewStatisticsButton, changePasswordButton, logoutButton;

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
        qrCodeImageView = findViewById(R.id.qrCodeImageView);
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
        viewStatisticsButton = findViewById(R.id.viewStatisticsButton);
        changePasswordButton = findViewById(R.id.changePasswordButton);
        logoutButton = findViewById(R.id.logoutButton);

        equipmentRecyclerView.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupClickListeners() {
        viewLevelProgressionButton.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, LevelProgressionActivity.class);
            startActivity(intent);
        });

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

        // Generate and display QR code with user's firebaseUid
        Bitmap qrCodeBitmap = generateQRCode(user.getFirebaseUid());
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

    /**
     * Generates QR code bitmap from user data
     * QR code contains user's firebaseUid which can be used to identify and add the user as friend
     */
    private Bitmap generateQRCode(String data) {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        try {
            // Generate QR code matrix (512x512 pixels)
            BitMatrix bitMatrix = qrCodeWriter.encode(data, BarcodeFormat.QR_CODE, 512, 512);
            int width = bitMatrix.getWidth();
            int height = bitMatrix.getHeight();

            // Create bitmap from matrix
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    bitmap.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return bitmap;
        } catch (WriterException e) {
            e.printStackTrace();
            Toast.makeText(this, "Greška pri generisanju QR koda", Toast.LENGTH_SHORT).show();
            return null;
        }
    }
}
