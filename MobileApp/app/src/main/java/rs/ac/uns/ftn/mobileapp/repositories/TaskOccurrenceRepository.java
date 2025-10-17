package rs.ac.uns.ftn.mobileapp.repositories;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.database.DatabaseHelper;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.TaskOccurrence;

public class TaskOccurrenceRepository {
    private DatabaseHelper dbHelper;

    public TaskOccurrenceRepository(Context context) {
        this.dbHelper = new DatabaseHelper(context);
    }

    // Create
    public long insert(TaskOccurrence occurrence) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_TASK_ID, occurrence.getTaskId());
        values.put(DatabaseHelper.COLUMN_OCCURRENCE_DATE, occurrence.getOccurrenceDate().toString());
        values.put(DatabaseHelper.COLUMN_STATUS, occurrence.getStatus().name());

        if (occurrence.getCompletedAt() != null) {
            values.put(DatabaseHelper.COLUMN_COMPLETED_AT, occurrence.getCompletedAt().toString());
        }

        long id = db.insert(DatabaseHelper.TABLE_TASK_OCCURRENCES, null, values);
        db.close();
        return id;
    }

    // Read all occurrences
    public List<TaskOccurrence> getAll() {
        List<TaskOccurrence> occurrences = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                null,
                null,
                null,
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            do {
                occurrences.add(cursorToOccurrence(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return occurrences;
    }

    // Read by occurrence ID
    public TaskOccurrence getById(int occurrenceId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        TaskOccurrence occurrence = null;

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                null,
                DatabaseHelper.COLUMN_OCCURRENCE_ID + " = ?",
                new String[]{String.valueOf(occurrenceId)},
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            occurrence = cursorToOccurrence(cursor);
        }

        cursor.close();
        db.close();
        return occurrence;
    }

    // Read all occurrences for a specific task
    public List<TaskOccurrence> getByTaskId(int taskId) {
        List<TaskOccurrence> occurrences = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                null,
                DatabaseHelper.COLUMN_TASK_ID + " = ?",
                new String[]{String.valueOf(taskId)},
                null,
                null,
                DatabaseHelper.COLUMN_OCCURRENCE_DATE + " ASC"
        );

        if (cursor.moveToFirst()) {
            do {
                occurrences.add(cursorToOccurrence(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return occurrences;
    }

    // Read occurrences for a specific date
    public List<TaskOccurrence> getByDate(LocalDate date) {
        List<TaskOccurrence> occurrences = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                null,
                DatabaseHelper.COLUMN_OCCURRENCE_DATE + " = ?",
                new String[]{date.toString()},
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            do {
                occurrences.add(cursorToOccurrence(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return occurrences;
    }

    // Read specific occurrence by task ID and date
    public TaskOccurrence getByTaskIdAndDate(int taskId, LocalDate date) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        TaskOccurrence occurrence = null;

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                null,
                DatabaseHelper.COLUMN_TASK_ID + " = ? AND " + DatabaseHelper.COLUMN_OCCURRENCE_DATE + " = ?",
                new String[]{String.valueOf(taskId), date.toString()},
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            occurrence = cursorToOccurrence(cursor);
        }

        cursor.close();
        db.close();
        return occurrence;
    }

    // Get occurrences by status
    public List<TaskOccurrence> getByStatus(TaskStatus status) {
        List<TaskOccurrence> occurrences = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                null,
                DatabaseHelper.COLUMN_STATUS + " = ?",
                new String[]{status.name()},
                null,
                null,
                DatabaseHelper.COLUMN_OCCURRENCE_DATE + " ASC"
        );

        if (cursor.moveToFirst()) {
            do {
                occurrences.add(cursorToOccurrence(cursor));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return occurrences;
    }

    // Update
    public int update(TaskOccurrence occurrence) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_TASK_ID, occurrence.getTaskId());
        values.put(DatabaseHelper.COLUMN_OCCURRENCE_DATE, occurrence.getOccurrenceDate().toString());
        values.put(DatabaseHelper.COLUMN_STATUS, occurrence.getStatus().name());

        if (occurrence.getCompletedAt() != null) {
            values.put(DatabaseHelper.COLUMN_COMPLETED_AT, occurrence.getCompletedAt().toString());
        } else {
            values.putNull(DatabaseHelper.COLUMN_COMPLETED_AT);
        }

        int rowsAffected = db.update(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                values,
                DatabaseHelper.COLUMN_OCCURRENCE_ID + " = ?",
                new String[]{String.valueOf(occurrence.getOccurrenceId())}
        );

        db.close();
        return rowsAffected;
    }

    // Update status only
    public int updateStatus(int occurrenceId, TaskStatus status) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_STATUS, status.name());

        // If marking as done, set completed_at timestamp
        if (status == TaskStatus.DONE) {
            values.put(DatabaseHelper.COLUMN_COMPLETED_AT, LocalDateTime.now().toString());
        }

        int rowsAffected = db.update(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                values,
                DatabaseHelper.COLUMN_OCCURRENCE_ID + " = ?",
                new String[]{String.valueOf(occurrenceId)}
        );

        db.close();
        return rowsAffected;
    }

    // Delete
    public int delete(int occurrenceId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                DatabaseHelper.COLUMN_OCCURRENCE_ID + " = ?",
                new String[]{String.valueOf(occurrenceId)}
        );
        db.close();
        return rowsDeleted;
    }

    // Delete all occurrences for a task
    public int deleteByTaskId(int taskId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                DatabaseHelper.COLUMN_TASK_ID + " = ?",
                new String[]{String.valueOf(taskId)}
        );
        db.close();
        return rowsDeleted;
    }

    // Helper method to convert Cursor to TaskOccurrence
    private TaskOccurrence cursorToOccurrence(Cursor cursor) {
        int occurrenceId = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_OCCURRENCE_ID));
        int taskId = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_TASK_ID));
        LocalDate occurrenceDate = LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_OCCURRENCE_DATE)));
        TaskStatus status = TaskStatus.fromString(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_STATUS)));

        TaskOccurrence occurrence = new TaskOccurrence(taskId, occurrenceDate, status);
        occurrence.setOccurrenceId(occurrenceId);

        // Parse completedAt if exists
        int completedAtIndex = cursor.getColumnIndex(DatabaseHelper.COLUMN_COMPLETED_AT);
        if (completedAtIndex != -1 && !cursor.isNull(completedAtIndex)) {
            String completedAtStr = cursor.getString(completedAtIndex);
            if (completedAtStr != null && !completedAtStr.isEmpty()) {
                occurrence.setCompletedAt(LocalDateTime.parse(completedAtStr));
            }
        }

        return occurrence;
    }
}
