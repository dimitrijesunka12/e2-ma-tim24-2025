package rs.ac.uns.ftn.mobileapp.repositories;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.models.AllianceMessage;

public class AllianceMessageRepository {
    private static final String TAG = "AllianceMessageRepo";
    private static final String COLLECTION_MESSAGES = "alliance_messages";

    private FirebaseFirestore db;

    public AllianceMessageRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    // Listener interfaces
    public interface OnMessageSentListener {
        void onSuccess(String messageId);
        void onFailure(Exception e);
    }

    public interface OnMessagesLoadedListener {
        void onSuccess(List<AllianceMessage> messages);
        void onFailure(Exception e);
    }

    // Send a message to alliance
    public void sendMessage(AllianceMessage message, OnMessageSentListener listener) {
        Map<String, Object> messageData = new HashMap<>();
        messageData.put("allianceId", message.getAllianceId());
        messageData.put("senderUserId", message.getSenderUserId());
        messageData.put("senderUsername", message.getSenderUsername());
        messageData.put("messageText", message.getMessageText());
        messageData.put("timestamp", message.getTimestamp());

        db.collection(COLLECTION_MESSAGES)
                .add(messageData)
                .addOnSuccessListener(documentReference -> {
                    String messageId = documentReference.getId();
                    message.setFirebaseUid(messageId);
                    Log.d(TAG, "Message sent with ID: " + messageId);
                    listener.onSuccess(messageId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error sending message", e);
                    listener.onFailure(e);
                });
    }

    // Get all messages for an alliance (ordered by timestamp)
    public void getMessagesForAlliance(String allianceId, OnMessagesLoadedListener listener) {
        db.collection(COLLECTION_MESSAGES)
                .whereEqualTo("allianceId", allianceId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<AllianceMessage> messages = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        AllianceMessage message = documentToMessage(doc);
                        messages.add(message);
                    }

                    // Sort messages by timestamp on client side
                    messages.sort((m1, m2) -> Long.compare(m1.getTimestamp(), m2.getTimestamp()));

                    Log.d(TAG, "Loaded " + messages.size() + " messages for alliance");
                    listener.onSuccess(messages);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading messages", e);
                    listener.onFailure(e);
                });
    }

    // Listen to real-time messages for an alliance
    public void listenToMessages(String allianceId, OnMessagesLoadedListener listener) {
        db.collection(COLLECTION_MESSAGES)
                .whereEqualTo("allianceId", allianceId)
                .addSnapshotListener((queryDocumentSnapshots, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Error listening to messages", error);
                        listener.onFailure(error);
                        return;
                    }

                    if (queryDocumentSnapshots != null) {
                        List<AllianceMessage> messages = new ArrayList<>();
                        for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                            AllianceMessage message = documentToMessage(doc);
                            messages.add(message);
                        }

                        // Sort messages by timestamp on client side
                        messages.sort((m1, m2) -> Long.compare(m1.getTimestamp(), m2.getTimestamp()));

                        Log.d(TAG, "Real-time update: " + messages.size() + " messages");
                        listener.onSuccess(messages);
                    }
                });
    }

    // Delete all messages for an alliance (used when alliance is deleted)
    public void deleteMessagesForAlliance(String allianceId) {
        db.collection(COLLECTION_MESSAGES)
                .whereEqualTo("allianceId", allianceId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        doc.getReference().delete();
                    }
                    Log.d(TAG, "Deleted messages for alliance: " + allianceId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting messages for alliance", e);
                });
    }

    // Helper method to convert Firestore document to AllianceMessage object
    private AllianceMessage documentToMessage(DocumentSnapshot doc) {
        String firebaseUid = doc.getId();
        String allianceId = doc.getString("allianceId");
        String senderUserId = doc.getString("senderUserId");
        String senderUsername = doc.getString("senderUsername");
        String messageText = doc.getString("messageText");
        Long timestamp = doc.getLong("timestamp");

        return new AllianceMessage(firebaseUid, allianceId, senderUserId,
                senderUsername, messageText, timestamp != null ? timestamp : 0L);
    }
}
