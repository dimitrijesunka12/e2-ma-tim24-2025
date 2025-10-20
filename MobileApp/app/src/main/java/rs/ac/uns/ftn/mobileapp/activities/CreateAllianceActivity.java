package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.Alliance;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.AllianceRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;

public class CreateAllianceActivity extends AppCompatActivity {

    private static final String TAG = "CreateAllianceActivity";

    private TextInputEditText etAllianceName;
    private Button btnCreate, btnCancel;

    private AllianceRepository allianceRepository;
    private FirestoreUserRepository userRepository;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_alliance);

        // Initialize repositories
        allianceRepository = new AllianceRepository();
        userRepository = new FirestoreUserRepository();

        // Get current user
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            currentUserId = firebaseUser.getUid();
        } else {
            Toast.makeText(this, "Niste prijavljeni", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Check if user already has an alliance
        checkExistingAlliance();

        initViews();
        setupClickListeners();
    }

    private void initViews() {
        etAllianceName = findViewById(R.id.et_alliance_name);
        btnCreate = findViewById(R.id.btn_create);
        btnCancel = findViewById(R.id.btn_cancel);
    }

    private void setupClickListeners() {
        btnCreate.setOnClickListener(v -> createAlliance());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void checkExistingAlliance() {
        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                if (user.getAllianceId() != null && !user.getAllianceId().isEmpty()) {
                    Toast.makeText(CreateAllianceActivity.this,
                            "Već ste član saveza. Prvo napustite trenutni savez.",
                            Toast.LENGTH_LONG).show();
                    finish();
                }
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error checking user alliance", e);
            }
        });
    }

    private void createAlliance() {
        String allianceName = etAllianceName.getText().toString().trim();

        // Validate input
        if (TextUtils.isEmpty(allianceName)) {
            etAllianceName.setError("Unesite naziv saveza");
            return;
        }

        if (allianceName.length() < 3) {
            etAllianceName.setError("Naziv mora imati najmanje 3 karaktera");
            return;
        }

        // Create alliance
        Alliance alliance = new Alliance(allianceName, currentUserId);

        allianceRepository.createAlliance(alliance, new AllianceRepository.OnAllianceCreatedListener() {
            @Override
            public void onSuccess(String allianceId) {
                Log.d(TAG, "Alliance created with ID: " + allianceId);

                // Update user's allianceId
                userRepository.updateUserAlliance(currentUserId, allianceId, new FirestoreUserRepository.OnUserUpdatedListener() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(CreateAllianceActivity.this,
                                "Savez \"" + allianceName + "\" uspešno kreiran!",
                                Toast.LENGTH_SHORT).show();
                        // TODO: Navigate to Alliance detail screen or friend invitation screen
                        finish();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Error updating user alliance", e);
                        Toast.makeText(CreateAllianceActivity.this,
                                "Greška pri ažuriranju korisnika", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error creating alliance", e);
                Toast.makeText(CreateAllianceActivity.this,
                        "Greška pri kreiranju saveza", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
