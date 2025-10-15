package rs.ac.uns.ftn.mobileapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;

import rs.ac.uns.ftn.mobileapp.activities.CategoryManagementActivity;
import rs.ac.uns.ftn.mobileapp.activities.LoginActivity;
import rs.ac.uns.ftn.mobileapp.activities.RegistrationActivity;

public class MainActivity extends AppCompatActivity {

    private Button btnRegister;
    private Button btnManageCategories;
    private Button btnLogout;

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
        btnLogout = findViewById(R.id.btn_logout);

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

        // Set click listener for logout
        btnLogout.setOnClickListener(v -> logout());
    }

    private void logout() {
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