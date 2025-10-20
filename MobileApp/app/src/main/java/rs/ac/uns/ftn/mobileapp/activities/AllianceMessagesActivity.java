package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.AllianceMessageAdapter;
import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.AllianceMessage;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.AllianceMessageRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.services.AllianceMissionService;

public class AllianceMessagesActivity extends AppCompatActivity {

    private static final String TAG = "AllianceMessagesActivity";

    private TextView tvAllianceName;
    private TextView tvNoMessages;
    private RecyclerView rvMessages;
    private ProgressBar progressBar;
    private EditText etMessage;
    private Button btnSend;

    private AllianceMessageAdapter adapter;
    private List<AllianceMessage> messages = new ArrayList<>();

    private AllianceMessageRepository messageRepository;
    private FirestoreUserRepository userRepository;
    private AllianceMissionService missionService;

    private String currentUserId;
    private User currentUser;
    private String allianceId;
    private String allianceName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alliance_messages);

        // Get alliance info from intent
        allianceId = getIntent().getStringExtra("ALLIANCE_ID");
        allianceName = getIntent().getStringExtra("ALLIANCE_NAME");

        if (allianceId == null || allianceName == null) {
            Toast.makeText(this, "Greška pri učitavanju saveza", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize repositories and services
        messageRepository = new AllianceMessageRepository();
        userRepository = new FirestoreUserRepository();
        missionService = new AllianceMissionService();

        // Get current user
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            currentUserId = firebaseUser.getUid();
        } else {
            Toast.makeText(this, "Niste prijavljeni", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupRecyclerView();
        setupSendButton();
        loadCurrentUserAndMessages();
    }

    private void initViews() {
        tvAllianceName = findViewById(R.id.tv_alliance_name);
        tvNoMessages = findViewById(R.id.tv_no_messages);
        rvMessages = findViewById(R.id.rv_messages);
        progressBar = findViewById(R.id.progress_bar);
        etMessage = findViewById(R.id.et_message);
        btnSend = findViewById(R.id.btn_send);

        tvAllianceName.setText(allianceName);
    }

    private void setupRecyclerView() {
        adapter = new AllianceMessageAdapter(messages, currentUserId);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true); // Start from bottom (like a chat)
        rvMessages.setLayoutManager(layoutManager);
        rvMessages.setAdapter(adapter);
    }

    private void setupSendButton() {
        // Enable send button only when there's text
        etMessage.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnSend.setEnabled(s.toString().trim().length() > 0);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnSend.setOnClickListener(v -> sendMessage());
    }

    private void loadCurrentUserAndMessages() {
        showLoading(true);

        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                currentUser = user;
                listenToMessages();
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading current user", e);
                Toast.makeText(AllianceMessagesActivity.this, "Greška pri učitavanju korisnika", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void listenToMessages() {
        // Listen to real-time message updates
        messageRepository.listenToMessages(allianceId, new AllianceMessageRepository.OnMessagesLoadedListener() {
            @Override
            public void onSuccess(List<AllianceMessage> loadedMessages) {
                messages.clear();
                messages.addAll(loadedMessages);
                adapter.updateMessages(messages);

                if (messages.isEmpty()) {
                    showNoMessages();
                } else {
                    rvMessages.setVisibility(View.VISIBLE);
                    tvNoMessages.setVisibility(View.GONE);
                    // Scroll to bottom to show latest message
                    rvMessages.scrollToPosition(messages.size() - 1);
                }

                showLoading(false);
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading messages", e);
                Toast.makeText(AllianceMessagesActivity.this, "Greška pri učitavanju poruka", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void sendMessage() {
        String messageText = etMessage.getText().toString().trim();

        if (messageText.isEmpty()) {
            return;
        }

        if (currentUser == null) {
            Toast.makeText(this, "Greška: Korisnik nije učitan", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create message object
        AllianceMessage message = new AllianceMessage(
                allianceId,
                currentUserId,
                currentUser.getUsername(),
                messageText
        );

        // Disable send button while sending
        btnSend.setEnabled(false);

        // Send message to Firestore
        messageRepository.sendMessage(message, new AllianceMessageRepository.OnMessageSentListener() {
            @Override
            public void onSuccess(String messageId) {
                Log.d(TAG, "Message sent successfully");
                // Clear input field
                etMessage.setText("");
                btnSend.setEnabled(false);

                // Track message for special mission (if active)
                trackAllianceMessageForSpecialMission();

                // Note: The message will be added to the list automatically
                // through the real-time listener (listenToMessages)
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error sending message", e);
                Toast.makeText(AllianceMessagesActivity.this, "Greška pri slanju poruke", Toast.LENGTH_SHORT).show();
                btnSend.setEnabled(true);
            }
        });
    }

    /**
     * Prati slanje poruke u savezu za specijalnu misiju (4 HP po danu)
     */
    private void trackAllianceMessageForSpecialMission() {
        if (currentUser == null || currentUser.getAllianceId() == null || currentUser.getAllianceId().isEmpty()) {
            // Korisnik nije u savezu, preskoči
            return;
        }

        // Proveri da li savez ima aktivnu specijalnu misiju
        missionService.getActiveMission(currentUser.getAllianceId(), new AllianceMissionService.OnMissionFetchedListener() {
            @Override
            public void onSuccess(AllianceMission mission) {
                if (mission == null || !mission.isActive()) {
                    // Nema aktivne misije, preskoči
                    return;
                }

                // Registruj poruku za specijalnu misiju (trackuje se po danu)
                missionService.trackAllianceMessage(
                        currentUserId,
                        mission.getFirebaseUid(),
                        new AllianceMissionService.OnProgressUpdatedListener() {
                            @Override
                            public void onSuccess(int damageDealt) {
                                if (damageDealt > 0) {
                                    Log.d(TAG, "Special mission: Alliance message dealt " + damageDealt + " damage");
                                }
                            }

                            @Override
                            public void onFailure(Exception e) {
                                Log.e(TAG, "Failed to track alliance message for special mission", e);
                            }
                        }
                );
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Failed to check for active mission", e);
            }
        });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showNoMessages() {
        rvMessages.setVisibility(View.GONE);
        tvNoMessages.setVisibility(View.VISIBLE);
    }
}
