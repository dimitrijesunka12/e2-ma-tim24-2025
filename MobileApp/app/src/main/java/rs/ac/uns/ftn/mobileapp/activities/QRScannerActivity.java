package rs.ac.uns.ftn.mobileapp.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.zxing.ResultPoint;
import com.journeyapps.barcodescanner.BarcodeCallback;
import com.journeyapps.barcodescanner.BarcodeResult;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.enums.FriendRequestStatus;
import rs.ac.uns.ftn.mobileapp.models.FriendRequest;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FriendRequestRepository;
import rs.ac.uns.ftn.mobileapp.utils.QRCodeUtils;

public class QRScannerActivity extends AppCompatActivity {
    private static final String TAG = "QRScannerActivity";
    private static final int CAMERA_PERMISSION_REQUEST = 100;

    private DecoratedBarcodeView barcodeView;
    private FirestoreUserRepository userRepository;
    private FriendRequestRepository friendRequestRepository;
    private String currentUserId;
    private boolean scanCompleted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_scanner);

        barcodeView = findViewById(R.id.barcode_scanner);
        userRepository = new FirestoreUserRepository();
        friendRequestRepository = new FriendRequestRepository();

        // Get current user
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            currentUserId = firebaseUser.getUid();
        } else {
            Toast.makeText(this, "Niste prijavljeni", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Check camera permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_REQUEST);
        } else {
            startScanning();
        }
    }

    private void startScanning() {
        barcodeView.decodeContinuous(new BarcodeCallback() {
            @Override
            public void barcodeResult(BarcodeResult result) {
                if (result != null && !scanCompleted) {
                    scanCompleted = true;
                    handleScanResult(result.getText());
                }
            }

            @Override
            public void possibleResultPoints(List<ResultPoint> resultPoints) {
                // Optional: draw possible result points
            }
        });
    }

    private void handleScanResult(String qrContent) {
        Log.d(TAG, "QR Code scanned: " + qrContent);

        // Validate QR code format
        if (!QRCodeUtils.isValidFriendRequestQR(qrContent)) {
            Toast.makeText(this, "Neispravan QR kod", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Extract user ID
        String scannedUserId = QRCodeUtils.extractUserIdFromQR(qrContent);
        if (scannedUserId == null) {
            Toast.makeText(this, "Greška pri čitanju QR koda", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Check if scanning own QR code
        if (scannedUserId.equals(currentUserId)) {
            Toast.makeText(this, "Ne možete skenirati svoj QR kod", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load user and send friend request
        loadUserAndSendRequest(scannedUserId);
    }

    private void loadUserAndSendRequest(String userId) {
        userRepository.getUserByFirebaseUid(userId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                // Check if friend request already exists
                friendRequestRepository.checkExistingRequest(currentUserId, userId,
                    new FriendRequestRepository.OnFriendRequestStatusCheckListener() {
                        @Override
                        public void onResult(FriendRequest existingRequest) {
                            Toast.makeText(QRScannerActivity.this,
                                    "Zahtev već poslat korisniku: " + user.getUsername(),
                                    Toast.LENGTH_LONG).show();
                            finish();
                        }

                        @Override
                        public void onNoRequest() {
                            // Send friend request
                            sendFriendRequest(user);
                        }

                        @Override
                        public void onFailure(Exception e) {
                            Log.e(TAG, "Error checking existing request", e);
                            Toast.makeText(QRScannerActivity.this, "Greška", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Error loading user", e);
                Toast.makeText(QRScannerActivity.this,
                        "Korisnik nije pronađen", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void sendFriendRequest(User toUser) {
        FriendRequest request = new FriendRequest(currentUserId, toUser.getFirebaseUid());
        friendRequestRepository.createFriendRequest(request,
            new FriendRequestRepository.OnFriendRequestCreatedListener() {
                @Override
                public void onSuccess(String requestId) {
                    Toast.makeText(QRScannerActivity.this,
                            "Zahtev poslat korisniku: " + toUser.getUsername(),
                            Toast.LENGTH_LONG).show();
                    // Notification will be sent automatically by FriendRequestListenerService
                    finish();
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "Error sending friend request", e);
                    Toast.makeText(QRScannerActivity.this,
                            "Greška pri slanju zahteva", Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startScanning();
            } else {
                Toast.makeText(this, "Kamera dozvola je potrebna za skeniranje", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (barcodeView != null) {
            barcodeView.resume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (barcodeView != null) {
            barcodeView.pause();
        }
    }
}
