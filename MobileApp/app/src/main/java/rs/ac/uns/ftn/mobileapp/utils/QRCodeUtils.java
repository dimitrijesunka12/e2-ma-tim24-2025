package rs.ac.uns.ftn.mobileapp.utils;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

public class QRCodeUtils {

    /**
     * Generates a QR code bitmap from user ID
     * @param userId The user's Firebase UID
     * @param width Width of the QR code in pixels
     * @param height Height of the QR code in pixels
     * @return Bitmap of the QR code
     */
    public static Bitmap generateQRCode(String userId, int width, int height) {
        if (userId == null || userId.isEmpty()) {
            return null;
        }

        try {
            // Create QR code content with a prefix to identify it as a friend request
            String qrContent = "FRIEND_REQUEST:" + userId;

            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(
                    qrContent,
                    BarcodeFormat.QR_CODE,
                    width,
                    height
            );

            // Create bitmap from bit matrix
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    bitmap.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }

            return bitmap;
        } catch (WriterException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Validates if the scanned QR code is a valid friend request
     * @param qrContent The content scanned from QR code
     * @return true if valid friend request format
     */
    public static boolean isValidFriendRequestQR(String qrContent) {
        return qrContent != null && qrContent.startsWith("FRIEND_REQUEST:");
    }

    /**
     * Extracts user ID from friend request QR code
     * @param qrContent The content scanned from QR code
     * @return User ID or null if invalid
     */
    public static String extractUserIdFromQR(String qrContent) {
        if (isValidFriendRequestQR(qrContent)) {
            return qrContent.substring("FRIEND_REQUEST:".length());
        }
        return null;
    }
}
