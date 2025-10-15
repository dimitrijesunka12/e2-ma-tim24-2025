package rs.ac.uns.ftn.mobileapp.repositories;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.database.DatabaseHelper;
import rs.ac.uns.ftn.mobileapp.models.Category;

public class CategoryRepository {
    private DatabaseHelper dbHelper;

    public CategoryRepository(Context context) {
        this.dbHelper = new DatabaseHelper(context);
    }

    // Create
    public long insert(Category category) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_NAME, category.getName());
        values.put(DatabaseHelper.COLUMN_COLOUR, category.getColour());

        long id = db.insert(DatabaseHelper.TABLE_CATEGORIES, null, values);
        db.close();
        return id;
    }

    // Read all
    public List<Category> getAll() {
        List<Category> categories = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_CATEGORIES,
                null,
                null,
                null,
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_NAME));
                String colour = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_COLOUR));

                categories.add(new Category(id, name, colour));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return categories;
    }

    // Read by ID
    public Category getById(int id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Category category = null;

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_CATEGORIES,
                null,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null
        );

        if (cursor.moveToFirst()) {
            String name = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_NAME));
            String colour = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_COLOUR));
            category = new Category(id, name, colour);
        }

        cursor.close();
        db.close();
        return category;
    }

    // Update
    public int update(Category category) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_NAME, category.getName());
        values.put(DatabaseHelper.COLUMN_COLOUR, category.getColour());

        int rowsAffected = db.update(
                DatabaseHelper.TABLE_CATEGORIES,
                values,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(category.getId())}
        );

        db.close();
        return rowsAffected;
    }

    // Delete
    public int delete(int id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_CATEGORIES,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
        db.close();
        return rowsDeleted;
    }
}
