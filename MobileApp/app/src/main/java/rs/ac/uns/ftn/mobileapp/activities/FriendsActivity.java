package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.FriendRequestAdapter;
import rs.ac.uns.ftn.mobileapp.adapters.UserAdapter;
import rs.ac.uns.ftn.mobileapp.enums.FriendRequestStatus;
import rs.ac.uns.ftn.mobileapp.models.FriendRequest;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FriendRequestRepository;

public class FriendsActivity extends AppCompatActivity {
    private static final String TAG = "FriendsActivity";

    // UI Components
    private TabLayout tabLayout;
    private TextInputEditText etSearch;
    private TextView tvSearchHint;
    private RecyclerView rvSearchResults;
    private RecyclerView rvFriends;
    private RecyclerView rvFriendRequests;
    private ProgressBar progressBar;
    private View layoutSearchResults;
    private Button btnScanQR;
    private Button btnCreateAlliance;

    // Adapters
    private UserAdapter searchAdapter;
    private UserAdapter friendsAdapter;
    private FriendRequestAdapter friendRequestsAdapter;

    // Data
    private List<User> searchResults = new ArrayList<>();
    private List<User> friendsList = new ArrayList<>();
    private List<FriendRequest> friendRequests = new ArrayList<>();
    private List<User> friendRequestUsers = new ArrayList<>();

    // Repositories
    private FirestoreUserRepository userRepository;
    private FriendRequestRepository friendRequestRepository;

    // Current User
    private String currentUserId;
    private User currentUser;

    // Search handler for debouncing
    private Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_friends);

        // Initialize repositories
        userRepository = new FirestoreUserRepository();
        friendRequestRepository = new FriendRequestRepository();

        // Get current user
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            currentUserId = firebaseUser.getUid();
            loadCurrentUser();
        } else {
            Toast.makeText(this, "Niste prijavljeni", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize views
        initViews();

        // Setup adapters
        setupAdapters();

        // Setup tab layout
        setupTabs();

        // Setup search
        setupSearch();

        // Handle notification intent
        handleNotificationIntent();

        // Load initial data
        loadFriendRequests();
    }

    private void handleNotificationIntent() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("open_tab")) {
            int tabIndex = intent.getIntExtra("open_tab", 0);
            TabLayout.Tab tab = tabLayout.getTabAt(tabIndex);
            if (tab != null) {
                tab.select();
            }
        }
    }

    private void initViews() {
        tabLayout = findViewById(R.id.tab_layout);
        etSearch = findViewById(R.id.et_search);
        tvSearchHint = findViewById(R.id.tv_search_hint);
        rvSearchResults = findViewById(R.id.rv_search_results);
        rvFriends = findViewById(R.id.rv_friends);
        rvFriendRequests = findViewById(R.id.rv_friend_requests);
        progressBar = findViewById(R.id.progress_bar);
        layoutSearchResults = findViewById(R.id.layout_search_results);
        btnScanQR = findViewById(R.id.btn_scan_qr);
        btnCreateAlliance = findViewById(R.id.btn_create_alliance);

        // Set QR scanner button listener
        btnScanQR.setOnClickListener(v -> {
            Intent intent = new Intent(FriendsActivity.this, QRScannerActivity.class);
            startActivity(intent);
        });

        // Set Create Alliance button listener
        btnCreateAlliance.setOnClickListener(v -> {
            Intent intent = new Intent(FriendsActivity.this, CreateAllianceActivity.class);
            startActivity(intent);
        });
    }

    private void setupAdapters() {
        // Search results adapter
        searchAdapter = new UserAdapter(searchResults, (user, actionType) -> {
            if (actionType == UserAdapter.ActionType.ADD_FRIEND) {
                sendFriendRequest(user);
            } else if (actionType == UserAdapter.ActionType.VIEW_PROFILE) {
                viewUserProfile(user);
            }
        }, UserAdapter.ActionType.ADD_FRIEND);
        rvSearchResults.setLayoutManager(new LinearLayoutManager(this));
        rvSearchResults.setAdapter(searchAdapter);

        // Friends list adapter
        friendsAdapter = new UserAdapter(friendsList, (user, actionType) -> {
            viewUserProfile(user);
        }, UserAdapter.ActionType.VIEW_PROFILE);
        rvFriends.setLayoutManager(new LinearLayoutManager(this));
        rvFriends.setAdapter(friendsAdapter);

        // Friend requests adapter
        friendRequestsAdapter = new FriendRequestAdapter(friendRequests, friendRequestUsers,
            new FriendRequestAdapter.OnFriendRequestActionListener() {
                @Override
                public void onAccept(FriendRequest request, User user) {
                    acceptFriendRequest(request, user);
                }

                @Override
                public void onReject(FriendRequest request, User user) {
                    rejectFriendRequest(request, user);
                }
            });
        rvFriendRequests.setLayoutManager(new LinearLayoutManager(this));
        rvFriendRequests.setAdapter(friendRequestsAdapter);
    }

    private void setupTabs() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switchTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Default to first tab (Search Results)
        switchTab(0);
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Cancel previous search
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }

                // Schedule new search with 500ms delay (debouncing)
                searchRunnable = () -> performSearch(s.toString());
                searchHandler.postDelayed(searchRunnable, 500);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void switchTab(int position) {
        // Hide all views
        layoutSearchResults.setVisibility(View.GONE);
        rvFriends.setVisibility(View.GONE);
        rvFriendRequests.setVisibility(View.GONE);

        switch (position) {
            case 0: // Search Results
                layoutSearchResults.setVisibility(View.VISIBLE);
                break;
            case 1: // Friends
                rvFriends.setVisibility(View.VISIBLE);
                loadFriends();
                break;
            case 2: // Friend Requests
                rvFriendRequests.setVisibility(View.VISIBLE);
                loadFriendRequests();
                break;
        }
    }

    private void loadCurrentUser() {
        userRepository.getUserByFirebaseUid(currentUserId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                currentUser = user;
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading current user", e);
            }
        });
    }

    private void performSearch(String query) {
        if (query.trim().isEmpty()) {
            searchResults.clear();
            searchAdapter.updateUsers(searchResults);
            tvSearchHint.setVisibility(View.VISIBLE);
            rvSearchResults.setVisibility(View.GONE);
            return;
        }

        showLoading(true);
        tvSearchHint.setVisibility(View.GONE);

        userRepository.searchUsersByUsername(query, new FirestoreUserRepository.OnUsersListFetchedListener() {
            @Override
            public void onSuccess(List<User> users) {
                // Filter out current user
                searchResults.clear();
                for (User user : users) {
                    if (!user.getFirebaseUid().equals(currentUserId)) {
                        searchResults.add(user);
                    }
                }

                searchAdapter.updateUsers(searchResults);
                rvSearchResults.setVisibility(searchResults.isEmpty() ? View.GONE : View.VISIBLE);

                if (searchResults.isEmpty()) {
                    tvSearchHint.setText("Nema rezultata");
                    tvSearchHint.setVisibility(View.VISIBLE);
                }

                showLoading(false);
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error searching users", e);
                Toast.makeText(FriendsActivity.this, "Greška pri pretrazi", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void loadFriends() {
        if (currentUser == null || currentUser.getFriendsIds() == null || currentUser.getFriendsIds().isEmpty()) {
            friendsList.clear();
            friendsAdapter.updateUsers(friendsList);
            return;
        }

        showLoading(true);
        friendsList.clear();

        List<String> friendIds = currentUser.getFriendsIds();
        int[] loadedCount = {0};

        for (String friendId : friendIds) {
            userRepository.getUserByFirebaseUid(friendId, new FirestoreUserRepository.OnUserFetchedListener() {
                @Override
                public void onSuccess(User user) {
                    friendsList.add(user);
                    loadedCount[0]++;

                    if (loadedCount[0] == friendIds.size()) {
                        friendsAdapter.updateUsers(friendsList);
                        showLoading(false);
                    }
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error loading friend", e);
                    loadedCount[0]++;

                    if (loadedCount[0] == friendIds.size()) {
                        friendsAdapter.updateUsers(friendsList);
                        showLoading(false);
                    }
                }
            });
        }
    }

    private void loadFriendRequests() {
        showLoading(true);

        friendRequestRepository.getPendingRequestsForUser(currentUserId, new FriendRequestRepository.OnFriendRequestsListFetchedListener() {
            @Override
            public void onSuccess(List<FriendRequest> requests) {
                friendRequests.clear();
                friendRequestUsers.clear();
                friendRequests.addAll(requests);

                if (requests.isEmpty()) {
                    friendRequestsAdapter.updateRequests(friendRequests, friendRequestUsers);
                    showLoading(false);
                    return;
                }

                // Load user data for each request
                int[] loadedCount = {0};
                for (FriendRequest request : requests) {
                    userRepository.getUserByFirebaseUid(request.getFromUserId(), new FirestoreUserRepository.OnUserFetchedListener() {
                        @Override
                        public void onSuccess(User user) {
                            friendRequestUsers.add(user);
                            loadedCount[0]++;

                            if (loadedCount[0] == requests.size()) {
                                friendRequestsAdapter.updateRequests(friendRequests, friendRequestUsers);
                                showLoading(false);
                            }
                        }

                        @Override
                        public void onFailure(Exception e) {
                            Log.e(TAG, "Error loading user for friend request", e);
                            loadedCount[0]++;

                            if (loadedCount[0] == requests.size()) {
                                friendRequestsAdapter.updateRequests(friendRequests, friendRequestUsers);
                                showLoading(false);
                            }
                        }
                    });
                }
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading friend requests", e);
                Toast.makeText(FriendsActivity.this, "Greška pri učitavanju zahteva", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    private void sendFriendRequest(User toUser) {
        // First check if request already exists
        friendRequestRepository.checkExistingRequest(currentUserId, toUser.getFirebaseUid(),
            new FriendRequestRepository.OnFriendRequestStatusCheckListener() {
                @Override
                public void onResult(FriendRequest existingRequest) {
                    Toast.makeText(FriendsActivity.this, "Zahtev već postoji", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onNoRequest() {
                    // Create new request
                    FriendRequest request = new FriendRequest(currentUserId, toUser.getFirebaseUid());
                    friendRequestRepository.createFriendRequest(request, new FriendRequestRepository.OnFriendRequestCreatedListener() {
                        @Override
                        public void onSuccess(String requestId) {
                            Toast.makeText(FriendsActivity.this, "Zahtev poslat!", Toast.LENGTH_SHORT).show();
                            // Notification will be sent automatically by FriendRequestListenerService
                        }

                        @Override
                        public void onFailure(Exception e) {
                            Log.e(TAG, "Error sending friend request", e);
                            Toast.makeText(FriendsActivity.this, "Greška pri slanju zahteva", Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error checking existing request", e);
                    Toast.makeText(FriendsActivity.this, "Greška", Toast.LENGTH_SHORT).show();
                }
            });
    }

    private void acceptFriendRequest(FriendRequest request, User user) {
        showLoading(true);

        // Update request status
        friendRequestRepository.updateRequestStatus(request.getFirebaseUid(), FriendRequestStatus.ACCEPTED,
            new FriendRequestRepository.OnFriendRequestUpdatedListener() {
                @Override
                public void onSuccess() {
                    // Add to both users' friends lists
                    addFriendToUser(currentUserId, user.getFirebaseUid());
                    addFriendToUser(user.getFirebaseUid(), currentUserId);

                    Toast.makeText(FriendsActivity.this, "Zahtev prihvaćen!", Toast.LENGTH_SHORT).show();
                    loadFriendRequests();
                    // Notification will be sent automatically by FriendRequestListenerService
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error accepting friend request", e);
                    Toast.makeText(FriendsActivity.this, "Greška pri prihvatanju zahteva", Toast.LENGTH_SHORT).show();
                    showLoading(false);
                }
            });
    }

    private void rejectFriendRequest(FriendRequest request, User user) {
        showLoading(true);

        friendRequestRepository.updateRequestStatus(request.getFirebaseUid(), FriendRequestStatus.REJECTED,
            new FriendRequestRepository.OnFriendRequestUpdatedListener() {
                @Override
                public void onSuccess() {
                    Toast.makeText(FriendsActivity.this, "Zahtev odbijen", Toast.LENGTH_SHORT).show();
                    loadFriendRequests();
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error rejecting friend request", e);
                    Toast.makeText(FriendsActivity.this, "Greška pri odbijanju zahteva", Toast.LENGTH_SHORT).show();
                    showLoading(false);
                }
            });
    }

    private void addFriendToUser(String userId, String friendId) {
        userRepository.addFriend(userId, friendId, new FirestoreUserRepository.OnUserUpdatedListener() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Friend added successfully");
                if (userId.equals(currentUserId)) {
                    loadCurrentUser(); // Refresh current user data
                }
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error adding friend", e);
            }
        });
    }

    private void viewUserProfile(User user) {
        Intent intent = new Intent(this, UserProfileActivity.class);
        intent.putExtra(UserProfileActivity.EXTRA_USER_ID, user.getFirebaseUid());
        startActivity(intent);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }
}
