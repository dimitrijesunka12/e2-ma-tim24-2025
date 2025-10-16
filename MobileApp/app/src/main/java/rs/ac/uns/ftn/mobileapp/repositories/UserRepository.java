package rs.ac.uns.ftn.mobileapp.repositories;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import rs.ac.uns.ftn.mobileapp.database.DatabaseHelper;
import rs.ac.uns.ftn.mobileapp.models.User;

public class UserRepository {
    private DatabaseHelper dbHelper;
    private static final String TAG = "UserRepository";

    public UserRepository(Context context) {
        this.dbHelper = new DatabaseHelper(context);
    }

    public long createUser(User user) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_FIREBASE_UID, user.getFirebaseUid());
        values.put(DatabaseHelper.COLUMN_EMAIL, user.getEmail());
        values.put(DatabaseHelper.COLUMN_USERNAME, user.getUsername());
        values.put(DatabaseHelper.COLUMN_AVATAR_ID, user.getAvatarId());

        long id = db.insert(DatabaseHelper.TABLE_USERS, null, values);
        db.close();

        if (id != -1) {
            Log.d(TAG, "User created successfully with ID: " + id);
        } else {
            Log.e(TAG, "Failed to create user");
        }

        return id;
    }

    public User getUserByFirebaseUid(String firebaseUid) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        User user = null;

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_USERS,
                null,
                DatabaseHelper.COLUMN_FIREBASE_UID + " = ?",
                new String[]{firebaseUid},
                null,
                null,
                null
        );

        if (cursor != null && cursor.moveToFirst()) {
            user = new User();
            user.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ID)));
            user.setFirebaseUid(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_FIREBASE_UID)));
            user.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_EMAIL)));
            user.setUsername(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_USERNAME)));
            user.setAvatarId(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_AVATAR_ID)));
            cursor.close();
        }

        db.close();
        return user;
    }

    public User getUserByUsername(String username) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        User user = null;

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_USERS,
                null,
                DatabaseHelper.COLUMN_USERNAME + " = ?",
                new String[]{username},
                null,
                null,
                null
        );

        if (cursor != null && cursor.moveToFirst()) {
            user = new User();
            user.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ID)));
            user.setFirebaseUid(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_FIREBASE_UID)));
            user.setEmail(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_EMAIL)));
            user.setUsername(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_USERNAME)));
            user.setAvatarId(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_AVATAR_ID)));
            cursor.close();
        }

        db.close();
        return user;
    }

    public boolean isUsernameAvailable(String username) {
        return getUserByUsername(username) == null;
    }

    public boolean deleteUser(String firebaseUid) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_USERS,
                DatabaseHelper.COLUMN_FIREBASE_UID + " = ?",
                new String[]{firebaseUid}
        );
        db.close();

        return rowsDeleted > 0;
    }
}
