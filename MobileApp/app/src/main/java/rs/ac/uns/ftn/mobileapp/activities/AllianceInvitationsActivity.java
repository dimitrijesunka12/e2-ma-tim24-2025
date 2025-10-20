package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.AllianceInvitationAdapter;
import rs.ac.uns.ftn.mobileapp.enums.AllianceInvitationStatus;
import rs.ac.uns.ftn.mobileapp.models.Alliance;
import rs.ac.uns.ftn.mobileapp.models.AllianceInvitation;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.AllianceInvitationRepository;
import rs.ac.uns.ftn.mobileapp.repositories.AllianceRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;

public class AllianceInvitationsActivity extends AppCompatActivity {

    private static final String TAG = "AllianceInvitations";

    private RecyclerView rvInvitations;
    private TextView tvNoInvitations;
    private ProgressBar progressBar;

    private AllianceInvitationAdapter adapter;
    private List<AllianceInvitationAdapter.InvitationItem> invitationItems = new ArrayList<>();

    private AllianceInvitationRepository invitationRepository;
    private AllianceRepository allianceRepository;
    private FirestoreUserRepository userRepository;

    private String currentUserId;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alliance_invitations);

        // Initialize repositories
        invitationRepository = new AllianceInvitationRepository();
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

        initViews();
        setupRecyclerView();
        loadInvitations();
    }

    private void initViews() {
        rvInvitations = findViewById(R.id.rv_invitations);
        tvNoInvitations = findViewById(R.id.tv_no_invitations);
        progressBar = findViewById(R.id.progress_bar);
    }

    private void setupRecyclerView() {
        adapter = new AllianceInvitationAdapter(invitationItems, new AllianceInvitationAdapter.OnInvitationActionListener() {
            @Override
            public void onAccept(String invitationId, String allianceName) {
                handleAcceptInvitation(invitationId, allianceName);
            }

            @Override
            public void onReject(String invitationId) {
                handleRejectInvitation(invitationId);
            }
        });
        rvInvitations.setLayoutManager(new LinearLayoutManager(this));
        rvInvitations.setAdapter(adapter);
    }

    private void loadInvitations() {
        showLoading(true);

        // First load current user to check if they have an alliance
        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                currentUser = user;
                loadPendingInvitations();
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading current user", e);
                Toast.makeText(AllianceInvitationsActivity.this, "Greška pri učitavanju korisnika", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void loadPendingInvitations() {
        invitationRepository.getPendingInvitationsForUser(currentUserId, new AllianceInvitationRepository.OnInvitationsListFetchedListener() {
            @Override
            public void onSuccess(List<AllianceInvitation> invitations) {
                if (invitations.isEmpty()) {
                    showNoInvitations();
                    showLoading(false);
                    return;
                }

                loadInvitationDetails(invitations);
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading invitations", e);
                Toast.makeText(AllianceInvitationsActivity.this, "Greška pri učitavanju poziva", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void loadInvitationDetails(List<AllianceInvitation> invitations) {
        invitationItems.clear();
        int[] loadedCount = {0};

        for (AllianceInvitation invitation : invitations) {
            // Load alliance details
            allianceRepository.getAlliance(invitation.getAllianceId(), new AllianceRepository.OnAllianceFetchedListener() {
                @Override
                public void onSuccess(Alliance alliance) {
                    // Load sender details
                    userRepository.getUserByFirebaseUid(invitation.getFromUserId(), new FirestoreUserRepository.OnUserFetchedListener() {
                        @Override
                        public void onSuccess(User sender) {
                            boolean userHasAlliance = currentUser.getAllianceId() != null && !currentUser.getAllianceId().isEmpty();

                            AllianceInvitationAdapter.InvitationItem item = new AllianceInvitationAdapter.InvitationItem(
                                    invitation.getFirebaseUid(),
                                    alliance.getName(),
                                    sender.getUsername(),
                                    invitation.getCreatedAt(),
                                    userHasAlliance
                            );
                            invitationItems.add(item);

                            loadedCount[0]++;
                            if (loadedCount[0] == invitations.size()) {
                                adapter.updateInvitations(invitationItems);
                                rvInvitations.setVisibility(View.VISIBLE);
                                tvNoInvitations.setVisibility(View.GONE);
                                showLoading(false);
                            }
                        }

                        @Override
                        public void onFailure(Exception e) {
                            Log.e(TAG, "Error loading sender", e);
                            loadedCount[0]++;
                            if (loadedCount[0] == invitations.size()) {
                                adapter.updateInvitations(invitationItems);
                                showLoading(false);
                            }
                        }
                    });
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error loading alliance", e);
                    loadedCount[0]++;
                    if (loadedCount[0] == invitations.size()) {
                        adapter.updateInvitations(invitationItems);
                        showLoading(false);
                    }
                }
            });
        }
    }

    private void handleAcceptInvitation(String invitationId, String allianceName) {
        // Check if user needs to leave current alliance
        if (currentUser.getAllianceId() != null && !currentUser.getAllianceId().isEmpty()) {
            showLeaveAllianceDialog(invitationId, allianceName);
        } else {
            acceptInvitation(invitationId, allianceName);
        }
    }

    private void showLeaveAllianceDialog(String invitationId, String allianceName) {
        // First check if current alliance has active mission
        String oldAllianceId = currentUser.getAllianceId();

        allianceRepository.getAlliance(oldAllianceId, new AllianceRepository.OnAllianceFetchedListener() {
            @Override
            public void onSuccess(Alliance currentAlliance) {
                if (currentAlliance.isMissionActive()) {
                    // Cannot leave - mission is active
                    new AlertDialog.Builder(AllianceInvitationsActivity.this)
                            .setTitle("Nije moguće napustiti savez")
                            .setMessage("Ne možete napustiti trenutni savez dok je misija aktivna!")
                            .setPositiveButton("U redu", null)
                            .show();
                } else {
                    // Can leave - no active mission
                    new AlertDialog.Builder(AllianceInvitationsActivity.this)
                            .setTitle("Napuštanje saveza")
                            .setMessage("Već ste član saveza. Da biste se pridružili savezu \"" + allianceName + "\", morate napustiti trenutni savez. Da li želite da nastavite?")
                            .setPositiveButton("Da, napusti", (dialog, which) -> {
                                leaveCurrentAllianceAndAccept(invitationId, allianceName);
                            })
                            .setNegativeButton("Otkaži", null)
                            .show();
                }
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error checking current alliance", e);
                Toast.makeText(AllianceInvitationsActivity.this, "Greška pri proveri saveza", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void leaveCurrentAllianceAndAccept(String invitationId, String allianceName) {
        showLoading(true);

        String oldAllianceId = currentUser.getAllianceId();

        // Remove user from old alliance
        allianceRepository.getAlliance(oldAllianceId, new AllianceRepository.OnAllianceFetchedListener() {
            @Override
            public void onSuccess(Alliance oldAlliance) {
                oldAlliance.removeMember(currentUserId);

                allianceRepository.updateAlliance(oldAllianceId, oldAlliance, new AllianceRepository.OnAllianceUpdatedListener() {
                    @Override
                    public void onSuccess() {
                        // Now accept new invitation
                        acceptInvitation(invitationId, allianceName);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Error leaving old alliance", e);
                        Toast.makeText(AllianceInvitationsActivity.this, "Greška pri napuštanju saveza", Toast.LENGTH_SHORT).show();
                        showLoading(false);
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading old alliance", e);
                Toast.makeText(AllianceInvitationsActivity.this, "Greška pri napuštanju saveza", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void acceptInvitation(String invitationId, String allianceName) {
        showLoading(true);

        // Get the invitation to get alliance ID
        invitationRepository.getInvitation(invitationId, new AllianceInvitationRepository.OnInvitationFetchedListener() {
            @Override
            public void onSuccess(AllianceInvitation invitation) {
                String allianceId = invitation.getAllianceId();

                // Add user to alliance
                allianceRepository.getAlliance(allianceId, new AllianceRepository.OnAllianceFetchedListener() {
                    @Override
                    public void onSuccess(Alliance alliance) {
                        alliance.addMember(currentUserId);

                        allianceRepository.updateAlliance(allianceId, alliance, new AllianceRepository.OnAllianceUpdatedListener() {
                            @Override
                            public void onSuccess() {
                                // Update user's alliance ID
                                userRepository.updateUserAlliance(currentUserId, allianceId, new FirestoreUserRepository.OnUserUpdatedListener() {
                                    @Override
                                    public void onSuccess() {
                                        // Mark invitation as accepted
                                        invitationRepository.updateInvitationStatus(invitationId, AllianceInvitationStatus.ACCEPTED,
                                                new AllianceInvitationRepository.OnInvitationUpdatedListener() {
                                                    @Override
                                                    public void onSuccess() {
                                                        Toast.makeText(AllianceInvitationsActivity.this,
                                                                "Uspešno ste se pridružili savezu \"" + allianceName + "\"!",
                                                                Toast.LENGTH_SHORT).show();
                                                        adapter.removeInvitation(invitationId);
                                                        showLoading(false);

                                                        if (invitationItems.isEmpty()) {
                                                            showNoInvitations();
                                                        }
                                                    }

                                                    @Override
                                                    public void onFailure(Exception e) {
                                                        Log.e(TAG, "Error updating invitation status", e);
                                                        showLoading(false);
                                                    }
                                                });
                                    }

                                    @Override
                                    public void onFailure(Exception e) {
                                        Log.e(TAG, "Error updating user alliance", e);
                                        Toast.makeText(AllianceInvitationsActivity.this, "Greška pri ažuriranju korisnika", Toast.LENGTH_SHORT).show();
                                        showLoading(false);
                                    }
                                });
                            }

                            @Override
                            public void onFailure(Exception e) {
                                Log.e(TAG, "Error updating alliance", e);
                                Toast.makeText(AllianceInvitationsActivity.this, "Greška pri pridruživanju savezu", Toast.LENGTH_SHORT).show();
                                showLoading(false);
                            }
                        });
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Error loading alliance", e);
                        Toast.makeText(AllianceInvitationsActivity.this, "Greška pri učitavanju saveza", Toast.LENGTH_SHORT).show();
                        showLoading(false);
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading invitation", e);
                Toast.makeText(AllianceInvitationsActivity.this, "Greška pri učitavanju poziva", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void handleRejectInvitation(String invitationId) {
        new AlertDialog.Builder(this)
                .setTitle("Odbijanje poziva")
                .setMessage("Da li ste sigurni da želite da odbijete ovaj poziv?")
                .setPositiveButton("Da, odbij", (dialog, which) -> {
                    rejectInvitation(invitationId);
                })
                .setNegativeButton("Otkaži", null)
                .show();
    }

    private void rejectInvitation(String invitationId) {
        showLoading(true);

        invitationRepository.updateInvitationStatus(invitationId, AllianceInvitationStatus.REJECTED,
                new AllianceInvitationRepository.OnInvitationUpdatedListener() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(AllianceInvitationsActivity.this, "Poziv je odbijen", Toast.LENGTH_SHORT).show();
                        adapter.removeInvitation(invitationId);
                        showLoading(false);

                        if (invitationItems.isEmpty()) {
                            showNoInvitations();
                        }
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Error rejecting invitation", e);
                        Toast.makeText(AllianceInvitationsActivity.this, "Greška pri odbijanju poziva", Toast.LENGTH_SHORT).show();
                        showLoading(false);
                    }
                });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showNoInvitations() {
        rvInvitations.setVisibility(View.GONE);
        tvNoInvitations.setVisibility(View.VISIBLE);
    }
}
