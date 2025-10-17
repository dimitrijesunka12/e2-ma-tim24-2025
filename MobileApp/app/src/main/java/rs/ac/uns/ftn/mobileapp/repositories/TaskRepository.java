package rs.ac.uns.ftn.mobileapp.repositories;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.database.DatabaseHelper;
import rs.ac.uns.ftn.mobileapp.enums.RepeatUnit;
import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;
import rs.ac.uns.ftn.mobileapp.models.OneTimeTask;
import rs.ac.uns.ftn.mobileapp.models.RepeatingTask;
import rs.ac.uns.ftn.mobileapp.models.Task;

public class TaskRepository {
    private DatabaseHelper dbHelper;
    private static final String TASK_TYPE_ONE_TIME = "ONE_TIME";
    private static final String TASK_TYPE_REPEATING = "REPEATING";

    public TaskRepository(Context context) {
        this.dbHelper = new DatabaseHelper(context);
    }

    // Create - for OneTimeTask
    public long insert(OneTimeTask task) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = createBaseContentValues(task);
        values.put(DatabaseHelper.COLUMN_TASK_TYPE, TASK_TYPE_ONE_TIME);

        long id = db.insert(DatabaseHelper.TABLE_TASKS, null, values);
        db.close();
        return id;
    }

    // Create - for RepeatingTask
    public long insert(RepeatingTask task) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = createBaseContentValues(task);
        values.put(DatabaseHelper.COLUMN_TASK_TYPE, TASK_TYPE_REPEATING);
        values.put(DatabaseHelper.COLUMN_REPEAT_INTERVAL, task.getRepeatInterval());
        values.put(DatabaseHelper.COLUMN_REPEAT_UNIT, task.getRepeatUnit().name());
        values.put(DatabaseHelper.COLUMN_START_DATE, task.getStartDate().toString());
        values.put(DatabaseHelper.COLUMN_END_DATE, task.getEndDate().toString());

        long id = db.insert(DatabaseHelper.TABLE_TASKS, null, values);
        db.close();
        return id;
    }

    // Helper method to create base ContentValues for both task types
    private ContentValues createBaseContentValues(Task task) {
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_CATEGORY_ID, task.getCategoryId());
        values.put(DatabaseHelper.COLUMN_FIREBASE_UID_TASK, task.getFirebaseUid());
        values.put(DatabaseHelper.COLUMN_NAME, task.getName());
        values.put(DatabaseHelper.COLUMN_DESCRIPTION, task.getDescription());
        values.put(DatabaseHelper.COLUMN_DIFFICULTY, task.getDifficulty().name());
        values.put(DatabaseHelper.COLUMN_IMPORTANCE, task.getImportance().name());
        values.put(DatabaseHelper.COLUMN_TOTAL_XP, task.getTotalXP());
        values.put(DatabaseHelper.COLUMN_EXECUTION_TIME, task.getExecutionTime().toString());

        // Handle deletedDate (nullable)
        if (task.getDeletedDate() != null) {
            values.put(DatabaseHelper.COLUMN_DELETED_DATE, task.getDeletedDate().toString());
        } else {
            values.putNull(DatabaseHelper.COLUMN_DELETED_DATE);
        }

        return values;
    }

    // Read all
    public List<Task> getAll() {
        List<Task> tasks = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASKS,
                null,
                null,
                null,
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            do {
                Task task = cursorToTask(cursor);
                if (task != null) {
                    tasks.add(task);
                }
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return tasks;
    }

    // Read by ID
    public Task getById(int id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Task task = null;

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASKS,
                null,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            task = cursorToTask(cursor);
        }

        cursor.close();
        db.close();
        return task;
    }

    // Read by firebase UID
    public List<Task> getByFirebaseUid(String firebaseUid) {
        List<Task> tasks = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASKS,
                null,
                DatabaseHelper.COLUMN_FIREBASE_UID_TASK + " = ?",
                new String[]{firebaseUid},
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            do {
                Task task = cursorToTask(cursor);
                if (task != null) {
                    tasks.add(task);
                }
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return tasks;
    }

    // Read by category ID
    public List<Task> getByCategoryId(int categoryId) {
        List<Task> tasks = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_TASKS,
                null,
                DatabaseHelper.COLUMN_CATEGORY_ID + " = ?",
                new String[]{String.valueOf(categoryId)},
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            do {
                Task task = cursorToTask(cursor);
                if (task != null) {
                    tasks.add(task);
                }
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return tasks;
    }

    // Helper method to convert Cursor to Task
    private Task cursorToTask(Cursor cursor) {
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ID));
        int categoryId = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_CATEGORY_ID));
        String firebaseUid = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_FIREBASE_UID_TASK));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_NAME));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DESCRIPTION));
        TaskDifficulty difficulty = TaskDifficulty.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DIFFICULTY)));
        TaskImportance importance = TaskImportance.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_IMPORTANCE)));
        LocalTime executionTime = LocalTime.parse(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_EXECUTION_TIME)));
        String taskType = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_TASK_TYPE));

        Task task;

        if (TASK_TYPE_ONE_TIME.equals(taskType)) {
            task = new OneTimeTask(name, categoryId, firebaseUid, description, difficulty, importance, executionTime);
        } else if (TASK_TYPE_REPEATING.equals(taskType)) {
            int repeatInterval = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_REPEAT_INTERVAL));
            RepeatUnit repeatUnit = RepeatUnit.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_REPEAT_UNIT)));
            LocalDate startDate = LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_START_DATE)));
            LocalDate endDate = LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_END_DATE)));

            task = new RepeatingTask(name, categoryId, firebaseUid, description, difficulty, importance, executionTime,
                    repeatInterval, repeatUnit, startDate, endDate);
        } else {
            return null; // Unknown task type
        }

        task.setId(id);

        // Read deletedDate (nullable)
        int deletedDateIndex = cursor.getColumnIndex(DatabaseHelper.COLUMN_DELETED_DATE);
        if (deletedDateIndex != -1 && !cursor.isNull(deletedDateIndex)) {
            String deletedDateStr = cursor.getString(deletedDateIndex);
            if (deletedDateStr != null && !deletedDateStr.isEmpty()) {
                task.setDeletedDate(LocalDate.parse(deletedDateStr));
            }
        }

        return task;
    }

    // Update
    public int update(Task task) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = createBaseContentValues(task);

        if (task instanceof RepeatingTask) {
            RepeatingTask repeatingTask = (RepeatingTask) task;
            values.put(DatabaseHelper.COLUMN_TASK_TYPE, TASK_TYPE_REPEATING);
            values.put(DatabaseHelper.COLUMN_REPEAT_INTERVAL, repeatingTask.getRepeatInterval());
            values.put(DatabaseHelper.COLUMN_REPEAT_UNIT, repeatingTask.getRepeatUnit().name());
            values.put(DatabaseHelper.COLUMN_START_DATE, repeatingTask.getStartDate().toString());
            values.put(DatabaseHelper.COLUMN_END_DATE, repeatingTask.getEndDate().toString());
        } else {
            values.put(DatabaseHelper.COLUMN_TASK_TYPE, TASK_TYPE_ONE_TIME);
        }

        int rowsAffected = db.update(
                DatabaseHelper.TABLE_TASKS,
                values,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(task.getId())}
        );

        db.close();
        return rowsAffected;
    }

    // Delete (physical deletion)
    public int delete(int id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_TASKS,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
        db.close();
        return rowsDeleted;
    }

    // Logical deletion - sets deletedDate to today
    public int logicalDelete(int id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_DELETED_DATE, LocalDate.now().toString());

        int rowsAffected = db.update(
                DatabaseHelper.TABLE_TASKS,
                values,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)}
        );

        db.close();
        return rowsAffected;
    }
}
