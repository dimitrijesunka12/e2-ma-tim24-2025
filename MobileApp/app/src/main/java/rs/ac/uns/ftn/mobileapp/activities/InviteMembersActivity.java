package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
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
import rs.ac.uns.ftn.mobileapp.adapters.FriendInviteAdapter;
import rs.ac.uns.ftn.mobileapp.models.AllianceInvitation;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.AllianceInvitationRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.utils.NotificationHelper;

public class InviteMembersActivity extends AppCompatActivity {

    private static final String TAG = "InviteMembersActivity";

    private TextView tvAllianceName;
    private TextView tvSelectedCount;
    private RecyclerView rvFriends;
    private TextView tvNoFriends;
    private ProgressBar progressBar;
    private Button btnCancel;
    private Button btnSendInvites;

    private FriendInviteAdapter adapter;
    private List<User> availableFriends = new ArrayList<>();

    private FirestoreUserRepository userRepository;
    private AllianceInvitationRepository invitationRepository;

    private String currentUserId;
    private String allianceId;
    private String allianceName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_invite_members);

        // Get alliance info from intent
        allianceId = getIntent().getStringExtra("ALLIANCE_ID");
        allianceName = getIntent().getStringExtra("ALLIANCE_NAME");

        if (allianceId == null || allianceName == null) {
            Toast.makeText(this, "Greška pri učitavanju saveza", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize repositories
        userRepository = new FirestoreUserRepository();
        invitationRepository = new AllianceInvitationRepository();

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
        setupClickListeners();
        loadAvailableFriends();
    }

    private void initViews() {
        tvAllianceName = findViewById(R.id.tv_alliance_name);
        tvSelectedCount = findViewById(R.id.tv_selected_count);
        rvFriends = findViewById(R.id.rv_friends);
        tvNoFriends = findViewById(R.id.tv_no_friends);
        progressBar = findViewById(R.id.progress_bar);
        btnCancel = findViewById(R.id.btn_cancel);
        btnSendInvites = findViewById(R.id.btn_send_invites);

        tvAllianceName.setText(allianceName);
    }

    private void setupRecyclerView() {
        adapter = new FriendInviteAdapter(availableFriends, selectedCount -> {
            tvSelectedCount.setText("Izabrano: " + selectedCount);
            btnSendInvites.setEnabled(selectedCount > 0);
        });
        rvFriends.setLayoutManager(new LinearLayoutManager(this));
        rvFriends.setAdapter(adapter);
    }

    private void setupClickListeners() {
        btnCancel.setOnClickListener(v -> finish());

        btnSendInvites.setOnClickListener(v -> sendInvitations());
    }

    private void loadAvailableFriends() {
        showLoading(true);

        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User currentUser) {
                List<String> friendIds = currentUser.getFriendsIds();

                if (friendIds == null || friendIds.isEmpty()) {
                    showNoFriends();
                    showLoading(false);
                    return;
                }

                loadFriendsDetails(friendIds);
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading current user", e);
                Toast.makeText(InviteMembersActivity.this, "Greška pri učitavanju korisnika", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void loadFriendsDetails(List<String> friendIds) {
        availableFriends.clear();
        int[] loadedCount = {0};

        for (String friendId : friendIds) {
            userRepository.getUserByFirebaseUid(friendId, new FirestoreUserRepository.OnUserFetchedListener() {
                @Override
                public void onSuccess(User friend) {
                    // Check if friend already has a pending invitation for this alliance
                    checkPendingInvitation(friend, hasPendingInvitation -> {
                        if (!hasPendingInvitation) {
                            // Add friend to list only if no pending invitation
                            availableFriends.add(friend);
                        }

                        loadedCount[0]++;
                        if (loadedCount[0] == friendIds.size()) {
                            if (availableFriends.isEmpty()) {
                                showNoFriends();
                            } else {
                                adapter.updateFriends(availableFriends);
                                rvFriends.setVisibility(View.VISIBLE);
                                tvNoFriends.setVisibility(View.GONE);
                            }
                            showLoading(false);
                        }
                    });
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error loading friend details", e);
                    loadedCount[0]++;
                    if (loadedCount[0] == friendIds.size()) {
                        if (availableFriends.isEmpty()) {
                            showNoFriends();
                        } else {
                            adapter.updateFriends(availableFriends);
                        }
                        showLoading(false);
                    }
                }
            });
        }
    }

    private void checkPendingInvitation(User friend, PendingInvitationCallback callback) {
        // Check if friend already has a pending invitation for this alliance
        invitationRepository.checkPendingInvitation(allianceId, friend.getFirebaseUid(),
                new AllianceInvitationRepository.OnInvitationFetchedListener() {
                    @Override
                    public void onSuccess(AllianceInvitation invitation) {
                        // Friend already has pending invitation
                        callback.onResult(true);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        // No pending invitation, friend can be invited
                        callback.onResult(false);
                    }
                });
    }

    private void sendInvitations() {
        List<String> selectedFriendIds = adapter.getSelectedFriendIds();

        if (selectedFriendIds.isEmpty()) {
            Toast.makeText(this, "Niste izabrali nijednog prijatelja", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);
        btnSendInvites.setEnabled(false);

        int[] sentCount = {0};
        int totalInvites = selectedFriendIds.size();

        for (String friendId : selectedFriendIds) {
            AllianceInvitation invitation = new AllianceInvitation(allianceId, currentUserId, friendId);

            invitationRepository.createInvitation(invitation, new AllianceInvitationRepository.OnInvitationCreatedListener() {
                @Override
                public void onSuccess(String invitationId) {
                    // Send notification to the friend
                    sendNotificationToFriend(friendId);

                    sentCount[0]++;
                    if (sentCount[0] == totalInvites) {
                        showLoading(false);
                        Toast.makeText(InviteMembersActivity.this,
                                "Uspešno poslato " + totalInvites + " poziva!",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error creating invitation", e);
                    sentCount[0]++;
                    if (sentCount[0] == totalInvites) {
                        showLoading(false);
                        Toast.makeText(InviteMembersActivity.this,
                                "Neki pozivi nisu uspeli",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }
                }
            });
        }
    }

    private void sendNotificationToFriend(String friendId) {
        // Get friend's username for notification
        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User currentUser) {
                String title = "Poziv u savez";
                String message = currentUser.getUsername() + " vas poziva da se pridružite savezu \"" + allianceName + "\"";

                // TODO: Send FCM notification to friend
                // This will be handled by AllianceInvitationListenerService
                Log.d(TAG, "Notification should be sent to: " + friendId + " - " + message);
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading current user for notification", e);
            }
        });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnSendInvites.setEnabled(!show);
        btnCancel.setEnabled(!show);
    }

    private void showNoFriends() {
        rvFriends.setVisibility(View.GONE);
        tvNoFriends.setVisibility(View.VISIBLE);
        btnSendInvites.setEnabled(false);
    }

    interface PendingInvitationCallback {
        void onResult(boolean hasPendingInvitation);
    }
}
