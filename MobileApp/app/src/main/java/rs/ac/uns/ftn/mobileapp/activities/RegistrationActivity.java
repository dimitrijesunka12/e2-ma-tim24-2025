package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;

public class RegistrationActivity extends AppCompatActivity {

    private TextInputEditText emailEditText, usernameEditText, passwordEditText, confirmPasswordEditText;
    private TextInputLayout emailInputLayout, usernameInputLayout, passwordInputLayout, confirmPasswordInputLayout;
    private ImageView avatar1, avatar2, avatar3, avatar4, avatar5;
    private MaterialButton registerButton;
    private TextView loginTextView;
    private ProgressBar progressBar;

    private FirebaseAuth firebaseAuth;
    private FirestoreUserRepository firestoreUserRepository;

    private int selectedAvatarId = -1;
    private ImageView selectedAvatarView = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);

        initializeViews();
        firebaseAuth = FirebaseAuth.getInstance();
        firestoreUserRepository = new FirestoreUserRepository();

        setupAvatarSelection();
        setupClickListeners();
    }

    private void initializeViews() {
        emailEditText = findViewById(R.id.emailEditText);
        usernameEditText = findViewById(R.id.usernameEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);

        emailInputLayout = findViewById(R.id.emailInputLayout);
        usernameInputLayout = findViewById(R.id.usernameInputLayout);
        passwordInputLayout = findViewById(R.id.passwordInputLayout);
        confirmPasswordInputLayout = findViewById(R.id.confirmPasswordInputLayout);

        avatar1 = findViewById(R.id.avatar1);
        avatar2 = findViewById(R.id.avatar2);
        avatar3 = findViewById(R.id.avatar3);
        avatar4 = findViewById(R.id.avatar4);
        avatar5 = findViewById(R.id.avatar5);

        registerButton = findViewById(R.id.registerButton);
        loginTextView = findViewById(R.id.loginTextView);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupAvatarSelection() {
        View.OnClickListener avatarClickListener = v -> {
            // Remove border from previously selected avatar
            if (selectedAvatarView != null) {
                selectedAvatarView.setBackgroundResource(0);
            }

            // Add border to newly selected avatar
            v.setBackgroundResource(R.drawable.avatar_selected_border);
            selectedAvatarView = (ImageView) v;

            // Set selected avatar ID
            if (v.getId() == R.id.avatar1) {
                selectedAvatarId = 0;
            } else if (v.getId() == R.id.avatar2) {
                selectedAvatarId = 1;
            } else if (v.getId() == R.id.avatar3) {
                selectedAvatarId = 2;
            } else if (v.getId() == R.id.avatar4) {
                selectedAvatarId = 3;
            } else if (v.getId() == R.id.avatar5) {
                selectedAvatarId = 4;
            }
        };

        avatar1.setOnClickListener(avatarClickListener);
        avatar2.setOnClickListener(avatarClickListener);
        avatar3.setOnClickListener(avatarClickListener);
        avatar4.setOnClickListener(avatarClickListener);
        avatar5.setOnClickListener(avatarClickListener);
    }

    private void setupClickListeners() {
        registerButton.setOnClickListener(v -> registerUser());

        loginTextView.setOnClickListener(v -> {
            // Navigate to login activity
            finish();
        });
    }

    private void registerUser() {
        // Clear previous errors
        emailInputLayout.setError(null);
        usernameInputLayout.setError(null);
        passwordInputLayout.setError(null);
        confirmPasswordInputLayout.setError(null);

        String email = emailEditText.getText().toString().trim();
        String username = usernameEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString();
        String confirmPassword = confirmPasswordEditText.getText().toString();

        // Validate inputs
        if (!validateInputs(email, username, password, confirmPassword)) {
            return;
        }

        // Show progress bar
        setLoading(true);

        // First check if username is available in Firestore
        firestoreUserRepository.isUsernameAvailable(username, new FirestoreUserRepository.OnUsernameCheckListener() {
            @Override
            public void onResult(boolean isAvailable) {
                if (!isAvailable) {
                    usernameInputLayout.setError("Korisničko ime je već zauzeto");
                    setLoading(false);
                    return;
                }

                // Username is available, proceed with Firebase Authentication
                createFirebaseUser(email, username, password);
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(RegistrationActivity.this,
                        "Greška pri proveri korisničkog imena",
                        Toast.LENGTH_SHORT).show();
                setLoading(false);
            }
        });
    }

    private void createFirebaseUser(String email, String username, String password) {
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                        if (firebaseUser != null) {
                            // Send email verification
                            firebaseUser.sendEmailVerification()
                                    .addOnCompleteListener(emailTask -> {
                                        if (emailTask.isSuccessful()) {
                                            // Save user to Firestore
                                            User user = new User(
                                                    firebaseUser.getUid(),
                                                    email,
                                                    username,
                                                    selectedAvatarId
                                            );

                                            firestoreUserRepository.createUser(user, new FirestoreUserRepository.OnUserCreatedListener() {
                                                @Override
                                                public void onSuccess(String userId) {
                                                    setLoading(false);
                                                    showVerificationDialog(email);
                                                }

                                                @Override
                                                public void onFailure(Exception e) {
                                                    setLoading(false);
                                                    Toast.makeText(RegistrationActivity.this,
                                                            "Greška pri čuvanju korisničkih podataka: " + e.getMessage(),
                                                            Toast.LENGTH_LONG).show();
                                                    // Delete Firebase user if Firestore save failed
                                                    firebaseUser.delete();
                                                }
                                            });
                                        } else {
                                            setLoading(false);
                                            Toast.makeText(RegistrationActivity.this,
                                                    "Greška pri slanju verifikacionog email-a",
                                                    Toast.LENGTH_LONG).show();
                                            firebaseUser.delete();
                                        }
                                    });
                        }
                    } else {
                        String errorMessage = "Registracija neuspešna";
                        if (task.getException() != null) {
                            String exceptionMessage = task.getException().getMessage();
                            android.util.Log.e("RegistrationActivity", "Firebase error: " + exceptionMessage);

                            if (exceptionMessage != null) {
                                if (exceptionMessage.contains("email address is already in use")) {
                                    errorMessage = "Email adresa je već registrovana";
                                } else if (exceptionMessage.contains("password")) {
                                    errorMessage = "Lozinka mora imati najmanje 6 karaktera";
                                } else if (exceptionMessage.contains("CONFIGURATION_NOT_FOUND")) {
                                    errorMessage = "Firebase nije pravilno konfigurisan. Moraš omogućiti Email/Password autentifikaciju u Firebase Console:\n\n" +
                                            "1. Idi na Firebase Console (console.firebase.google.com)\n" +
                                            "2. Otvori projekat 'heroquest-24'\n" +
                                            "3. Authentication → Sign-in method\n" +
                                            "4. Omogući Email/Password provider";
                                } else {
                                    errorMessage = "Greška: " + exceptionMessage;
                                }
                            }
                        }
                        Toast.makeText(RegistrationActivity.this,
                                errorMessage,
                                Toast.LENGTH_LONG).show();
                    }
                    setLoading(false);
                });
    }

    private boolean validateInputs(String email, String username, String password, String confirmPassword) {
        boolean isValid = true;

        // Validate email
        if (TextUtils.isEmpty(email)) {
            emailInputLayout.setError("Email je obavezan");
            isValid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInputLayout.setError("Unesite validnu email adresu");
            isValid = false;
        }

        // Validate username
        if (TextUtils.isEmpty(username)) {
            usernameInputLayout.setError("Korisničko ime je obavezno");
            isValid = false;
        } else if (username.length() < 3) {
            usernameInputLayout.setError("Korisničko ime mora imati najmanje 3 karaktera");
            isValid = false;
        } else if (username.length() > 20) {
            usernameInputLayout.setError("Korisničko ime može imati maksimalno 20 karaktera");
            isValid = false;
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {
            passwordInputLayout.setError("Lozinka je obavezna");
            isValid = false;
        } else if (password.length() < 6) {
            passwordInputLayout.setError("Lozinka mora imati najmanje 6 karaktera");
            isValid = false;
        }

        // Validate confirm password
        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordInputLayout.setError("Potvrda lozinke je obavezna");
            isValid = false;
        } else if (!password.equals(confirmPassword)) {
            confirmPasswordInputLayout.setError("Lozinke se ne poklapaju");
            isValid = false;
        }

        // Validate avatar selection
        if (selectedAvatarId == -1) {
            Toast.makeText(this, "Molimo izaberite avatar", Toast.LENGTH_SHORT).show();
            isValid = false;
        }

        return isValid;
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            registerButton.setEnabled(false);
            emailEditText.setEnabled(false);
            usernameEditText.setEnabled(false);
            passwordEditText.setEnabled(false);
            confirmPasswordEditText.setEnabled(false);
            avatar1.setEnabled(false);
            avatar2.setEnabled(false);
            avatar3.setEnabled(false);
            avatar4.setEnabled(false);
            avatar5.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            registerButton.setEnabled(true);
            emailEditText.setEnabled(true);
            usernameEditText.setEnabled(true);
            passwordEditText.setEnabled(true);
            confirmPasswordEditText.setEnabled(true);
            avatar1.setEnabled(true);
            avatar2.setEnabled(true);
            avatar3.setEnabled(true);
            avatar4.setEnabled(true);
            avatar5.setEnabled(true);
        }
    }

    private void showVerificationDialog(String email) {
        new AlertDialog.Builder(this)
                .setTitle("Verifikuj svoj email")
                .setMessage("Verifikacioni link je poslat na:\n" + email + "\n\n" +
                        "Molimo proveri svoj email i klikni na link za aktivaciju naloga.\n\n" +
                        "VAŽNO: Link ističe za 1 minut. Ako ne aktiviraš nalog u tom periodu, moraćeš ponovo da se registruješ.")
                .setPositiveButton("U redu", (dialog, which) -> {
                    // Sign out user until they verify email
                    firebaseAuth.signOut();
                    finish();
                })
                .setCancelable(false)
                .show();
    }
}
