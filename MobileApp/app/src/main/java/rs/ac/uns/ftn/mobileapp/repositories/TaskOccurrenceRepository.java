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
        values.put(DatabaseHelper.COLUMN_IS_INCLUDED_IN_USER_XP, occurrence.isIncludedInUserXp() ? 1 : 0);
        values.put(DatabaseHelper.COLUMN_USER_LEVEL_WHEN_CREATED, occurrence.getUserLevelWhenCreated());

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
        values.put(DatabaseHelper.COLUMN_IS_INCLUDED_IN_USER_XP, occurrence.isIncludedInUserXp() ? 1 : 0);
        values.put(DatabaseHelper.COLUMN_USER_LEVEL_WHEN_CREATED, occurrence.getUserLevelWhenCreated());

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

    // Delete occurrences from fromDate onwards that are ACTIVE or PAUSED
    // Keeps:
    // - ALL occurrences before fromDate (any status)
    // - ALL occurrences with status DONE/NOT_DONE/CANCELED (past or future)
    public int deleteDeletableOccurrencesByTaskId(int taskId, LocalDate fromDate) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        // Delete occurrences that are:
        // - From fromDate onwards (>= fromDate) AND
        // - Status is NOT in DONE/NOT_DONE/CANCELED (i.e., ACTIVE or PAUSED)
        String whereClause = DatabaseHelper.COLUMN_TASK_ID + " = ? AND " +
                DatabaseHelper.COLUMN_OCCURRENCE_DATE + " >= ? AND " +
                DatabaseHelper.COLUMN_STATUS + " NOT IN (?, ?, ?)";

        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                whereClause,
                new String[]{
                    String.valueOf(taskId),
                    fromDate.toString(),
                    TaskStatus.DONE.name(),
                    TaskStatus.NOT_DONE.name(),
                    TaskStatus.CANCELED.name()
                }
        );
        db.close();
        return rowsDeleted;
    }

    // Get completed tasks count by category for a specific user (by firebase UID)
    public java.util.Map<String, Integer> getCompletedTasksByCategory(String firebaseUid) {
        java.util.Map<String, Integer> categoryTaskCounts = new java.util.HashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // SQL query to JOIN task_occurrences, tasks, and categories
        // Count only DONE occurrences for tasks belonging to the user
        String query = "SELECT c." + DatabaseHelper.COLUMN_NAME + ", COUNT(*) as count " +
                "FROM " + DatabaseHelper.TABLE_TASK_OCCURRENCES + " toc " +
                "INNER JOIN " + DatabaseHelper.TABLE_TASKS + " t ON toc." + DatabaseHelper.COLUMN_TASK_ID + " = t." + DatabaseHelper.COLUMN_ID +
                " INNER JOIN " + DatabaseHelper.TABLE_CATEGORIES + " c ON t." + DatabaseHelper.COLUMN_CATEGORY_ID + " = c." + DatabaseHelper.COLUMN_ID +
                " WHERE toc." + DatabaseHelper.COLUMN_STATUS + " = ? AND t." + DatabaseHelper.COLUMN_FIREBASE_UID_TASK + " = ?" +
                " GROUP BY c." + DatabaseHelper.COLUMN_NAME;

        Cursor cursor = db.rawQuery(query, new String[]{TaskStatus.DONE.name(), firebaseUid});

        if (cursor.moveToFirst()) {
            do {
                String categoryName = cursor.getString(0);
                int count = cursor.getInt(1);
                categoryTaskCounts.put(categoryName, count);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return categoryTaskCounts;
    }

    // Get task occurrence counts by status for a specific user (by firebase UID)
    // Returns counts for all task statuses
    public java.util.Map<TaskStatus, Integer> getTaskCountsByStatus(String firebaseUid) {
        java.util.Map<TaskStatus, Integer> statusCounts = new java.util.HashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Initialize all statuses with 0
        for (TaskStatus status : TaskStatus.values()) {
            statusCounts.put(status, 0);
        }

        // SQL query to count task occurrences by status for the user's tasks
        String query = "SELECT toc." + DatabaseHelper.COLUMN_STATUS + ", COUNT(*) as count " +
                "FROM " + DatabaseHelper.TABLE_TASK_OCCURRENCES + " toc " +
                "INNER JOIN " + DatabaseHelper.TABLE_TASKS + " t ON toc." + DatabaseHelper.COLUMN_TASK_ID + " = t." + DatabaseHelper.COLUMN_ID +
                " WHERE t." + DatabaseHelper.COLUMN_FIREBASE_UID_TASK + " = ?" +
                " GROUP BY toc." + DatabaseHelper.COLUMN_STATUS;

        Cursor cursor = db.rawQuery(query, new String[]{firebaseUid});

        if (cursor.moveToFirst()) {
            do {
                String statusStr = cursor.getString(0);
                int count = cursor.getInt(1);
                TaskStatus status = TaskStatus.fromString(statusStr);
                if (status != null) {
                    statusCounts.put(status, count);
                }
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return statusCounts;
    }

    // Get total number of created tasks for a specific user (by firebase UID)
    public int getTotalTasksCount(String firebaseUid) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int totalCount = 0;

        String query = "SELECT COUNT(DISTINCT toc." + DatabaseHelper.COLUMN_TASK_ID + ") as count " +
                "FROM " + DatabaseHelper.TABLE_TASK_OCCURRENCES + " toc " +
                "INNER JOIN " + DatabaseHelper.TABLE_TASKS + " t ON toc." + DatabaseHelper.COLUMN_TASK_ID + " = t." + DatabaseHelper.COLUMN_ID +
                " WHERE t." + DatabaseHelper.COLUMN_FIREBASE_UID_TASK + " = ?";

        Cursor cursor = db.rawQuery(query, new String[]{firebaseUid});

        if (cursor.moveToFirst()) {
            totalCount = cursor.getInt(0);
        }

        cursor.close();
        db.close();
        return totalCount;
    }

    /**
     * Get average difficulty XP for completed tasks on a specific date for a specific user
     * Returns 0.0 if no tasks were completed on that date
     *
     * @param date The date to calculate average for
     * @param firebaseUid User's Firebase UID
     * @return Average difficulty XP (0.0 if no completed tasks)
     */
    public float getAverageDifficultyXpForDate(LocalDate date, String firebaseUid) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        float averageXp = 0.0f;

        // Query to get all difficulty values for DONE occurrences on the specified date
        // We need to manually map difficulty enum names to XP values in the query
        String query = "SELECT t." + DatabaseHelper.COLUMN_DIFFICULTY + " " +
                "FROM " + DatabaseHelper.TABLE_TASK_OCCURRENCES + " toc " +
                "INNER JOIN " + DatabaseHelper.TABLE_TASKS + " t ON toc." + DatabaseHelper.COLUMN_TASK_ID + " = t." + DatabaseHelper.COLUMN_ID +
                " WHERE toc." + DatabaseHelper.COLUMN_STATUS + " = ? " +
                "   AND toc." + DatabaseHelper.COLUMN_OCCURRENCE_DATE + " = ? " +
                "   AND t." + DatabaseHelper.COLUMN_FIREBASE_UID_TASK + " = ?";

        Cursor cursor = db.rawQuery(query, new String[]{TaskStatus.DONE.name(), date.toString(), firebaseUid});

        int totalXp = 0;
        int count = 0;

        if (cursor.moveToFirst()) {
            do {
                String difficultyStr = cursor.getString(0);
                // Map difficulty enum to XP value
                int xp = getDifficultyXp(difficultyStr);
                totalXp += xp;
                count++;
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        // Calculate average
        if (count > 0) {
            averageXp = (float) totalXp / count;
        }

        return averageXp;
    }

    /**
     * Helper method to map difficulty enum name to XP value
     * This mirrors the Difficulty enum XP values
     */
    private int getDifficultyXp(String difficulty) {
        if (difficulty == null) {
            return 0;
        }

        switch (difficulty.toUpperCase()) {
            case "VERY_EASY":
                return 1;
            case "EASY":
                return 3;
            case "HARD":
                return 7;
            case "EXTREMELY_HARD":
                return 20;
            default:
                return 0;
        }
    }

    /**
     * Get total XP earned from completed tasks in the last 7 days
     * @param firebaseUid User's Firebase UID
     * @return Total XP from last 7 days
     */
    public int getXpFromLast7Days(String firebaseUid) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int totalXp = 0;

        // Calculate date 7 days ago
        LocalDate sevenDaysAgo = LocalDate.now().minusDays(7);

        // Query to get all DONE tasks from last 7 days
        String query = "SELECT t." + DatabaseHelper.COLUMN_DIFFICULTY + ", t." + DatabaseHelper.COLUMN_IMPORTANCE + " " +
                "FROM " + DatabaseHelper.TABLE_TASK_OCCURRENCES + " toc " +
                "INNER JOIN " + DatabaseHelper.TABLE_TASKS + " t ON toc." + DatabaseHelper.COLUMN_TASK_ID + " = t." + DatabaseHelper.COLUMN_ID +
                " WHERE toc." + DatabaseHelper.COLUMN_STATUS + " = ? " +
                "   AND toc." + DatabaseHelper.COLUMN_OCCURRENCE_DATE + " >= ? " +
                "   AND t." + DatabaseHelper.COLUMN_FIREBASE_UID_TASK + " = ?";

        Cursor cursor = db.rawQuery(query, new String[]{TaskStatus.DONE.name(), sevenDaysAgo.toString(), firebaseUid});

        if (cursor.moveToFirst()) {
            do {
                String difficultyStr = cursor.getString(0);
                String importanceStr = cursor.getString(1);

                // Calculate XP from difficulty and importance
                int difficultyXp = getDifficultyXp(difficultyStr);
                int importanceXp = getImportanceXp(importanceStr);

                totalXp += (difficultyXp + importanceXp);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return totalXp;
    }

    /**
     * Helper method to map importance enum name to XP value
     */
    private int getImportanceXp(String importance) {
        if (importance == null) {
            return 0;
        }

        switch (importance.toUpperCase()) {
            case "NORMAL":
                return 1;
            case "IMPORTANT":
                return 3;
            case "EXTREMLY_IMPORTANT":
                return 10;
            case "SPECIAL":
                return 100;
            default:
                return 0;
        }
    }

    /**
     * Označava task occurrence kao uključen u user XP (prošao quota check)
     */
    public int markAsIncludedInUserXp(int occurrenceId, boolean isIncluded) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_IS_INCLUDED_IN_USER_XP, isIncluded ? 1 : 0);

        int rowsAffected = db.update(
                DatabaseHelper.TABLE_TASK_OCCURRENCES,
                values,
                DatabaseHelper.COLUMN_OCCURRENCE_ID + " = ?",
                new String[]{String.valueOf(occurrenceId)}
        );

        db.close();
        return rowsAffected;
    }

    /**
     * Broji taskove koji su uključeni u user XP za success rate calculation
     * @param firebaseUid Firebase UID korisnika
     * @return Broj taskova sa isIncludedInUserXp = true
     */
    public int countTasksIncludedInUserXp(String firebaseUid) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int count = 0;

        String query = "SELECT COUNT(*) as count " +
                "FROM " + DatabaseHelper.TABLE_TASK_OCCURRENCES + " toc " +
                "INNER JOIN " + DatabaseHelper.TABLE_TASKS + " t ON toc." + DatabaseHelper.COLUMN_TASK_ID + " = t." + DatabaseHelper.COLUMN_ID +
                " WHERE t." + DatabaseHelper.COLUMN_FIREBASE_UID_TASK + " = ? " +
                "   AND toc." + DatabaseHelper.COLUMN_IS_INCLUDED_IN_USER_XP + " = 1";

        android.database.Cursor cursor = db.rawQuery(query, new String[]{firebaseUid});

        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        db.close();
        return count;
    }

    /**
     * Broji taskove za određenu etapu (period vremena) koji su uključeni u XP
     * @param firebaseUid Firebase UID korisnika
     * @param levelStartTimestamp Timestamp kada je user postao trenutni nivo (početak etape)
     * @return Broj DONE taskova sa isIncludedInUserXp=true završenih od levelStartTimestamp
     */
    public int countSuccessfulTasksForEtapa(String firebaseUid, Long levelStartTimestamp) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int count = 0;

        // Konvertuj timestamp u LocalDateTime string za poređenje
        LocalDateTime levelStartDateTime = LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(levelStartTimestamp),
                java.time.ZoneId.systemDefault()
        );

        String query = "SELECT COUNT(*) as count " +
                "FROM " + DatabaseHelper.TABLE_TASK_OCCURRENCES + " toc " +
                "INNER JOIN " + DatabaseHelper.TABLE_TASKS + " t ON toc." + DatabaseHelper.COLUMN_TASK_ID + " = t." + DatabaseHelper.COLUMN_ID +
                " WHERE t." + DatabaseHelper.COLUMN_FIREBASE_UID_TASK + " = ? " +
                "   AND toc." + DatabaseHelper.COLUMN_COMPLETED_AT + " >= ? " +
                "   AND toc." + DatabaseHelper.COLUMN_STATUS + " = ? " +
                "   AND toc." + DatabaseHelper.COLUMN_IS_INCLUDED_IN_USER_XP + " = 1";

        android.database.Cursor cursor = db.rawQuery(query,
                new String[]{firebaseUid, levelStartDateTime.toString(), TaskStatus.DONE.name()});

        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        db.close();
        return count;
    }

    /**
     * Broji ukupan broj taskova za određenu etapu (period vremena)
     * Računa DONE + NOT_DONE + ACTIVE (ignoriše PAUSED, CANCELED, DELETED)
     * @param firebaseUid Firebase UID korisnika
     * @param levelStartTimestamp Timestamp kada je user postao trenutni nivo (početak etape)
     * @return Ukupan broj relevantnih taskova završenih od levelStartTimestamp
     */
    public int countTotalTasksForEtapa(String firebaseUid, Long levelStartTimestamp) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int count = 0;

        // Konvertuj timestamp u LocalDateTime string za poređenje
        LocalDateTime levelStartDateTime = LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(levelStartTimestamp),
                java.time.ZoneId.systemDefault()
        );

        String query = "SELECT COUNT(*) as count " +
                "FROM " + DatabaseHelper.TABLE_TASK_OCCURRENCES + " toc " +
                "INNER JOIN " + DatabaseHelper.TABLE_TASKS + " t ON toc." + DatabaseHelper.COLUMN_TASK_ID + " = t." + DatabaseHelper.COLUMN_ID +
                " WHERE t." + DatabaseHelper.COLUMN_FIREBASE_UID_TASK + " = ? " +
                "   AND toc." + DatabaseHelper.COLUMN_COMPLETED_AT + " >= ? " +
                "   AND toc." + DatabaseHelper.COLUMN_STATUS + " IN (?, ?, ?)";

        android.database.Cursor cursor = db.rawQuery(query,
                new String[]{
                    firebaseUid,
                    levelStartDateTime.toString(),
                    TaskStatus.DONE.name(),
                    TaskStatus.NOT_DONE.name(),
                    TaskStatus.ACTIVE.name()
                });

        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        db.close();
        return count;
    }

    // Helper method to convert Cursor to TaskOccurrence
    private TaskOccurrence cursorToOccurrence(Cursor cursor) {
        int occurrenceId = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_OCCURRENCE_ID));
        int taskId = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_TASK_ID));
        LocalDate occurrenceDate = LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_OCCURRENCE_DATE)));
        TaskStatus status = TaskStatus.fromString(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_STATUS)));

        TaskOccurrence occurrence = new TaskOccurrence(taskId, occurrenceDate, status);
        occurrence.setOccurrenceId(occurrenceId);

        // Parse isIncludedInUserXp
        int isIncludedInUserXpIndex = cursor.getColumnIndex(DatabaseHelper.COLUMN_IS_INCLUDED_IN_USER_XP);
        if (isIncludedInUserXpIndex != -1) {
            occurrence.setIncludedInUserXp(cursor.getInt(isIncludedInUserXpIndex) == 1);
        }

        // Parse userLevelWhenCreated
        int userLevelWhenCreatedIndex = cursor.getColumnIndex(DatabaseHelper.COLUMN_USER_LEVEL_WHEN_CREATED);
        if (userLevelWhenCreatedIndex != -1) {
            occurrence.setUserLevelWhenCreated(cursor.getInt(userLevelWhenCreatedIndex));
        }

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
