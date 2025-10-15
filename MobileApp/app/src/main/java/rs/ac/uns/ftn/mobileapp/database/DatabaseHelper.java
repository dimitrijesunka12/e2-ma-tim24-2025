package rs.ac.uns.ftn.mobileapp.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

public class DatabaseHelper extends SQLiteOpenHelper {

    // Database name and version
    public static final String DATABASE_NAME = "mobileapp.db";
    public static final int DATABASE_VERSION = 2;

    // Table names
    public static final String TABLE_CATEGORIES = "categories";
    public static final String TABLE_TASKS = "tasks";

    // Common columns
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_NAME = "name";

    // Categories table columns
    public static final String COLUMN_COLOUR = "colour";

    // Tasks table columns
    public static final String COLUMN_CATEGORY_ID = "category_id";
    public static final String COLUMN_USER_ID = "user_id";
    public static final String COLUMN_DESCRIPTION = "description";
    public static final String COLUMN_DIFFICULTY = "difficulty";
    public static final String COLUMN_IMPORTANCE = "importance";
    public static final String COLUMN_TOTAL_XP = "total_xp";
    public static final String COLUMN_EXECUTION_TIME = "execution_time";
    public static final String COLUMN_IS_COMPLETED = "is_completed";
    public static final String COLUMN_TASK_TYPE = "task_type";
    public static final String COLUMN_REPEAT_INTERVAL = "repeat_interval";
    public static final String COLUMN_REPEAT_UNIT = "repeat_unit";
    public static final String COLUMN_START_DATE = "start_date";
    public static final String COLUMN_END_DATE = "end_date";

    // SQL commands for creating tables
    private static final String CREATE_CATEGORIES_TABLE =
            "CREATE TABLE " + TABLE_CATEGORIES + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_NAME + " TEXT NOT NULL, " +
                    COLUMN_COLOUR + " TEXT NOT NULL" +
                    ");";

    private static final String CREATE_TASKS_TABLE =
            "CREATE TABLE " + TABLE_TASKS + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_CATEGORY_ID + " INTEGER NOT NULL, " +
                    COLUMN_USER_ID + " INTEGER NOT NULL, " +
                    COLUMN_NAME + " TEXT NOT NULL, " +
                    COLUMN_DESCRIPTION + " TEXT, " +
                    COLUMN_DIFFICULTY + " TEXT NOT NULL, " +
                    COLUMN_IMPORTANCE + " TEXT NOT NULL, " +
                    COLUMN_TOTAL_XP + " INTEGER NOT NULL, " +
                    COLUMN_EXECUTION_TIME + " TEXT NOT NULL, " +
                    COLUMN_IS_COMPLETED + " INTEGER NOT NULL DEFAULT 0, " +
                    COLUMN_TASK_TYPE + " TEXT NOT NULL, " +
                    COLUMN_REPEAT_INTERVAL + " INTEGER, " +
                    COLUMN_REPEAT_UNIT + " TEXT, " +
                    COLUMN_START_DATE + " TEXT, " +
                    COLUMN_END_DATE + " TEXT, " +
                    "FOREIGN KEY(" + COLUMN_CATEGORY_ID + ") REFERENCES " + TABLE_CATEGORIES + "(" + COLUMN_ID + ")" +
                    ");";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_CATEGORIES_TABLE);
        Log.d("SQLite", "Table 'categories' successfully created.");

        db.execSQL(CREATE_TASKS_TABLE);
        Log.d("SQLite", "Table 'tasks' successfully created.");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CATEGORIES);
        onCreate(db);
        Log.d("SQLite", "Database upgraded from version " + oldVersion + " to " + newVersion);
    }
}
