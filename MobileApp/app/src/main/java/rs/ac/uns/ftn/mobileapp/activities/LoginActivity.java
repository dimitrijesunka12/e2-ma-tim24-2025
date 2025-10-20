package rs.ac.uns.ftn.mobileapp.activities;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import androidx.work.Constraints;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import rs.ac.uns.ftn.mobileapp.MainActivity;
import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.services.AllianceInvitationListenerService;
import rs.ac.uns.ftn.mobileapp.services.FriendRequestListenerService;
import rs.ac.uns.ftn.mobileapp.workers.CleanupExpiredUsersWorker;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText emailEditText, passwordEditText;
    private TextInputLayout emailInputLayout, passwordInputLayout;
    private MaterialButton loginButton, forceCleanupButton;
    private TextView registerTextView, resendVerificationTextView;
    private ProgressBar progressBar;

    private FirebaseAuth firebaseAuth;
    private FirestoreUserRepository firestoreUserRepository;

    private static final String PREFS_NAME = "UserPrefs";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_USER_UID = "userUid";

    // Permission launcher for notifications
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    android.util.Log.d("LoginActivity", "Notification permission granted");
                } else {
                    Toast.makeText(this,
                        "Notifikacije su onemogućene. Nećete primati obaveštenja.",
                        Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check if user is already logged in
        if (isUserLoggedIn()) {
            navigateToMain();
            return;
        }

        setContentView(R.layout.activity_login);

        initializeViews();
        firebaseAuth = FirebaseAuth.getInstance();
        firestoreUserRepository = new FirestoreUserRepository();

        setupClickListeners();
    }

    private void initializeViews() {
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        emailInputLayout = findViewById(R.id.emailInputLayout);
        passwordInputLayout = findViewById(R.id.passwordInputLayout);
        loginButton = findViewById(R.id.loginButton);
        forceCleanupButton = findViewById(R.id.forceCleanupButton);
        registerTextView = findViewById(R.id.registerTextView);
        resendVerificationTextView = findViewById(R.id.resendVerificationTextView);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupClickListeners() {
        loginButton.setOnClickListener(v -> loginUser());

        registerTextView.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegistrationActivity.class);
            startActivity(intent);
        });

        resendVerificationTextView.setOnClickListener(v -> resendVerificationEmail());

        forceCleanupButton.setOnClickListener(v -> forceCleanupWorker());
    }

    private void loginUser() {
        // Clear previous errors
        emailInputLayout.setError(null);
        passwordInputLayout.setError(null);

        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString();

        // Validate inputs
        if (!validateInputs(email, password)) {
            return;
        }

        setLoading(true);

        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                        if (firebaseUser != null) {
                            // Check if email is verified
                            if (firebaseUser.isEmailVerified()) {
                                // Email is verified - update Firestore and login
                                updateVerificationStatusAndLogin(firebaseUser);
                            } else {
                                // Email not verified - check if account expired
                                checkAccountExpiration(firebaseUser);
                            }
                        }
                    } else {
                        setLoading(false);
                        String errorMessage = "Prijava neuspešna";
                        if (task.getException() != null) {
                            String exceptionMessage = task.getException().getMessage();
                            if (exceptionMessage != null) {
                                if (exceptionMessage.contains("no user record") ||
                                    exceptionMessage.contains("INVALID_LOGIN_CREDENTIALS")) {
                                    errorMessage = "Pogrešan email ili lozinka";
                                } else if (exceptionMessage.contains("password is invalid")) {
                                    errorMessage = "Pogrešna lozinka";
                                } else {
                                    errorMessage = "Greška: " + exceptionMessage;
                                }
                            }
                        }
                        Toast.makeText(LoginActivity.this,
                                errorMessage,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void checkAccountExpiration(FirebaseUser firebaseUser) {
        // Called when email is NOT verified
        firestoreUserRepository.getUserByFirebaseUid(firebaseUser.getUid(),
            new FirestoreUserRepository.OnUserFetchedListener() {
                @Override
                public void onSuccess(rs.ac.uns.ftn.mobileapp.models.User user) {
                    if (user.isRegistrationExpired()) {
                        // Account expired and not verified - delete it
                        setLoading(false);
                        showAccountExpiredDialog(firebaseUser);
                    } else {
                        // Account not expired yet - show verification dialog
                        setLoading(false);
                        showEmailNotVerifiedDialog(firebaseUser);
                    }
                }

                @Override
                public void onFailure(Exception e) {
                    setLoading(false);
                    // If user document doesn't exist in Firestore, it was likely deleted by Worker
                    // This means the account expired and was cleaned up
                    showAccountExpiredDialog(firebaseUser);
                }
            });
    }

    private void updateVerificationStatusAndLogin(FirebaseUser firebaseUser) {
        // Called when email IS verified
        // Get user from Firestore to update active days
        firestoreUserRepository.getUserByFirebaseUid(firebaseUser.getUid(),
                new FirestoreUserRepository.OnUserFetchedListener() {
                    @Override
                    public void onSuccess(rs.ac.uns.ftn.mobileapp.models.User user) {
                        // Update verification status
                        firestoreUserRepository.updateEmailVerificationStatus(
                                firebaseUser.getUid(),
                                true
                        );

                        // Update active days count
                        user.updateActiveDays();

                        // Save updated user back to Firestore
                        firestoreUserRepository.updateUserActiveDays(
                                firebaseUser.getUid(),
                                user.getActiveDaysCount(),
                                user.getLastActiveDate()
                        );

                        // Login successful
                        saveLoginState(firebaseUser.getUid());
                        setLoading(false);
                        navigateToMain();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        // If we can't fetch user, still allow login but don't update active days
                        setLoading(false);
                        saveLoginState(firebaseUser.getUid());
                        navigateToMain();
                    }
                });
    }

    private void showEmailNotVerifiedDialog(FirebaseUser firebaseUser) {
        new AlertDialog.Builder(this)
                .setTitle("Email nije verifikovan")
                .setMessage("Moraš verifikovati svoj email pre prijavljivanja.\n\n" +
                        "Proveri svoj inbox za verifikacioni link.")
                .setPositiveButton("U redu", null)
                .setNegativeButton("Ponovo pošalji email", (dialog, which) -> {
                    resendVerificationEmailForUser(firebaseUser);
                })
                .show();

        // Show resend button
        resendVerificationTextView.setVisibility(View.VISIBLE);
        firebaseAuth.signOut();
    }

    private void showAccountExpiredDialog(FirebaseUser firebaseUser) {
        new AlertDialog.Builder(this)
                .setTitle("Nalog istekao")
                .setMessage("Tvoj nalog nije verifikovan u roku od 1 minut i automatski je obrisan.\n\n" +
                        "Moraćeš ponovo da se registruješ.")
                .setPositiveButton("U redu", (dialog, which) -> {
                    // Delete from Firestore and Firebase Auth
                    firestoreUserRepository.deleteUser(firebaseUser.getUid());
                    firebaseUser.delete();
                    firebaseAuth.signOut();
                })
                .setCancelable(false)
                .show();
    }

    private void resendVerificationEmail() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user != null) {
            resendVerificationEmailForUser(user);
        } else {
            Toast.makeText(this,
                "Prvo se prijavi da bi poslao verifikacioni email",
                Toast.LENGTH_SHORT).show();
        }
    }

    private void resendVerificationEmailForUser(FirebaseUser user) {
        user.sendEmailVerification()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(LoginActivity.this,
                                "Verifikacioni email poslat na: " + user.getEmail(),
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(LoginActivity.this,
                                "Greška pri slanju email-a",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private boolean validateInputs(String email, String password) {
        boolean isValid = true;

        if (TextUtils.isEmpty(email)) {
            emailInputLayout.setError("Email je obavezan");
            isValid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInputLayout.setError("Unesite validnu email adresu");
            isValid = false;
        }

        if (TextUtils.isEmpty(password)) {
            passwordInputLayout.setError("Lozinka je obavezna");
            isValid = false;
        }

        return isValid;
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            loginButton.setEnabled(false);
            emailEditText.setEnabled(false);
            passwordEditText.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            loginButton.setEnabled(true);
            emailEditText.setEnabled(true);
            passwordEditText.setEnabled(true);
        }
    }

    private boolean isUserLoggedIn() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false);

        // Also check Firebase Auth state
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        return isLoggedIn && currentUser != null && currentUser.isEmailVerified();
    }

    private void saveLoginState(String uid) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USER_UID, uid);
        editor.apply();
    }

    public static void clearLoginState(android.content.Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();
    }

    private void navigateToMain() {
        // Request notification permission for Android 13+
        requestNotificationPermission();

        // Start friend request listener service
        Intent friendServiceIntent = new Intent(this, FriendRequestListenerService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(friendServiceIntent);
        } else {
            startService(friendServiceIntent);
        }

        // Start alliance invitation listener service
        Intent allianceServiceIntent = new Intent(this, AllianceInvitationListenerService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(allianceServiceIntent);
        } else {
            startService(allianceServiceIntent);
        }

        // Start alliance message listener service
        Intent messageServiceIntent = new Intent(this, rs.ac.uns.ftn.mobileapp.services.AllianceMessageListenerService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(messageServiceIntent);
        } else {
            startService(messageServiceIntent);
        }

        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void forceCleanupWorker() {
        // Constraints: requires internet connection
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        // Create a one-time work request to run immediately
        OneTimeWorkRequest cleanupWorkRequest = new OneTimeWorkRequest.Builder(CleanupExpiredUsersWorker.class)
                .setConstraints(constraints)
                .build();

        // Enqueue the work
        WorkManager.getInstance(this).enqueue(cleanupWorkRequest);

        Toast.makeText(this,
                "Cleanup Worker pokrenut! Proveri Logcat (tag:CleanupWorker)",
                Toast.LENGTH_LONG).show();
    }
}
