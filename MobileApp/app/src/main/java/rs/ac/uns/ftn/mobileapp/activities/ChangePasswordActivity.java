package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import rs.ac.uns.ftn.mobileapp.R;

public class ChangePasswordActivity extends AppCompatActivity {

    private TextInputEditText oldPasswordEditText, newPasswordEditText, confirmPasswordEditText;
    private TextInputLayout oldPasswordInputLayout, newPasswordInputLayout, confirmPasswordInputLayout;
    private MaterialButton changePasswordButton, cancelButton;
    private ProgressBar progressBar;

    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        initializeViews();
        firebaseAuth = FirebaseAuth.getInstance();

        setupClickListeners();
    }

    private void initializeViews() {
        oldPasswordEditText = findViewById(R.id.oldPasswordEditText);
        newPasswordEditText = findViewById(R.id.newPasswordEditText);
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);
        oldPasswordInputLayout = findViewById(R.id.oldPasswordInputLayout);
        newPasswordInputLayout = findViewById(R.id.newPasswordInputLayout);
        confirmPasswordInputLayout = findViewById(R.id.confirmPasswordInputLayout);
        changePasswordButton = findViewById(R.id.changePasswordButton);
        cancelButton = findViewById(R.id.cancelButton);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupClickListeners() {
        changePasswordButton.setOnClickListener(v -> changePassword());
        cancelButton.setOnClickListener(v -> finish());
    }

    private void changePassword() {
        // Clear previous errors
        oldPasswordInputLayout.setError(null);
        newPasswordInputLayout.setError(null);
        confirmPasswordInputLayout.setError(null);

        String oldPassword = oldPasswordEditText.getText().toString();
        String newPassword = newPasswordEditText.getText().toString();
        String confirmPassword = confirmPasswordEditText.getText().toString();

        // Validate inputs
        if (!validateInputs(oldPassword, newPassword, confirmPassword)) {
            return;
        }

        setLoading(true);

        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            setLoading(false);
            Toast.makeText(this, "Greška: Korisnik nije prijavljen", Toast.LENGTH_SHORT).show();
            return;
        }

        // Re-authenticate user with old password
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), oldPassword);

        user.reauthenticate(credential)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Old password is correct, now update to new password
                        user.updatePassword(newPassword)
                                .addOnCompleteListener(updateTask -> {
                                    setLoading(false);
                                    if (updateTask.isSuccessful()) {
                                        Toast.makeText(ChangePasswordActivity.this,
                                                "Lozinka uspešno promenjena",
                                                Toast.LENGTH_SHORT).show();
                                        finish(); // Return to ProfileActivity
                                    } else {
                                        String errorMessage = "Greška pri promeni lozinke";
                                        if (updateTask.getException() != null) {
                                            errorMessage += ": " + updateTask.getException().getMessage();
                                        }
                                        Toast.makeText(ChangePasswordActivity.this,
                                                errorMessage,
                                                Toast.LENGTH_LONG).show();
                                    }
                                });
                    } else {
                        setLoading(false);
                        oldPasswordInputLayout.setError("Stara lozinka nije tačna");
                        Toast.makeText(ChangePasswordActivity.this,
                                "Stara lozinka nije tačna",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private boolean validateInputs(String oldPassword, String newPassword, String confirmPassword) {
        boolean isValid = true;

        if (TextUtils.isEmpty(oldPassword)) {
            oldPasswordInputLayout.setError("Stara lozinka je obavezna");
            isValid = false;
        }

        if (TextUtils.isEmpty(newPassword)) {
            newPasswordInputLayout.setError("Nova lozinka je obavezna");
            isValid = false;
        } else if (newPassword.length() < 6) {
            newPasswordInputLayout.setError("Lozinka mora imati najmanje 6 karaktera");
            isValid = false;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordInputLayout.setError("Potvrda lozinke je obavezna");
            isValid = false;
        } else if (!newPassword.equals(confirmPassword)) {
            confirmPasswordInputLayout.setError("Lozinke se ne poklapaju");
            isValid = false;
        }

        return isValid;
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            changePasswordButton.setEnabled(false);
            cancelButton.setEnabled(false);
            oldPasswordEditText.setEnabled(false);
            newPasswordEditText.setEnabled(false);
            confirmPasswordEditText.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            changePasswordButton.setEnabled(true);
            cancelButton.setEnabled(true);
            oldPasswordEditText.setEnabled(true);
            newPasswordEditText.setEnabled(true);
            confirmPasswordEditText.setEnabled(true);
        }
    }
}
