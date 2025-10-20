package rs.ac.uns.ftn.mobileapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import rs.ac.uns.ftn.mobileapp.activities.AllianceActivity;
import rs.ac.uns.ftn.mobileapp.activities.AllianceInvitationsActivity;
import rs.ac.uns.ftn.mobileapp.activities.CalendarActivity;
import com.google.firebase.auth.FirebaseAuth;

import rs.ac.uns.ftn.mobileapp.activities.CategoryManagementActivity;
import rs.ac.uns.ftn.mobileapp.activities.TaskListActivity;
import rs.ac.uns.ftn.mobileapp.activities.TaskManagementActivity;
import rs.ac.uns.ftn.mobileapp.activities.LoginActivity;
import rs.ac.uns.ftn.mobileapp.activities.ProfileActivity;
import rs.ac.uns.ftn.mobileapp.activities.RegistrationActivity;
import rs.ac.uns.ftn.mobileapp.activities.ShopActivity;
import rs.ac.uns.ftn.mobileapp.activities.EquipmentActivationActivity;
import rs.ac.uns.ftn.mobileapp.activities.FriendsActivity;
import rs.ac.uns.ftn.mobileapp.services.AllianceInvitationListenerService;
import rs.ac.uns.ftn.mobileapp.services.FriendRequestListenerService;

public class MainActivity extends AppCompatActivity {

    private Button btnManageCategories, btnCreateTask, btnViewCalendar, btnViewTaskList;
    private Button btnRegister;
    private Button btnLogout;
    private Button btnProfile;
    private Button btnShop;
    private Button btnStartBattle;
    private Button btnFriends;
    private Button btnAlliance;
    private Button btnAllianceInvitations;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize buttons
        btnRegister = findViewById(R.id.btn_register);
        btnManageCategories = findViewById(R.id.btn_manage_categories);
        btnCreateTask = findViewById(R.id.btn_create_task);
        btnViewCalendar = findViewById(R.id.btn_view_calendar);
        btnViewTaskList = findViewById(R.id.btn_view_task_list);
        btnProfile = findViewById(R.id.btn_profile);
        btnShop = findViewById(R.id.btn_shop);
        btnStartBattle = findViewById(R.id.btn_start_battle);
        btnFriends = findViewById(R.id.btn_friends);
        btnLogout = findViewById(R.id.btn_logout);
        btnAlliance = findViewById(R.id.btn_alliance);
        btnAllianceInvitations = findViewById(R.id.btn_alliance_invitations);
        // Set click listener to launch RegistrationActivity
        btnRegister.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RegistrationActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch CategoryManagementActivity
        btnManageCategories.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CategoryManagementActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch TaskManagementActivity
        btnCreateTask.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TaskManagementActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch CalendarActivity
        btnViewCalendar.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CalendarActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch TaskListActivity
        btnViewTaskList.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TaskListActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch ProfileActivity
        btnProfile.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch ShopActivity
        btnShop.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ShopActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch EquipmentActivationActivity
        btnStartBattle.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, EquipmentActivationActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch FriendsActivity
        btnFriends.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, FriendsActivity.class);
            startActivity(intent);
        });

        btnAlliance.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AllianceActivity.class);
            startActivity(intent);
        });

        btnAllianceInvitations.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AllianceInvitationsActivity.class);
            startActivity(intent);
        });
        // Set click listener for logout
        btnLogout.setOnClickListener(v -> logout());
    }

    private void logout() {
        // Stop friend request listener service
        Intent friendServiceIntent = new Intent(this, FriendRequestListenerService.class);
        stopService(friendServiceIntent);

        // Stop alliance invitation listener service
        Intent allianceServiceIntent = new Intent(this, AllianceInvitationListenerService.class);
        stopService(allianceServiceIntent);

        // Sign out from Firebase
        FirebaseAuth.getInstance().signOut();

        // Clear login state from SharedPreferences
        LoginActivity.clearLoginState(this);

        // Navigate to LoginActivity
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

}