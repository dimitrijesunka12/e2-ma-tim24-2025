package rs.ac.uns.ftn.mobileapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import rs.ac.uns.ftn.mobileapp.activities.CalendarActivity;
import rs.ac.uns.ftn.mobileapp.activities.CategoryManagementActivity;
import rs.ac.uns.ftn.mobileapp.activities.TaskListActivity;
import rs.ac.uns.ftn.mobileapp.activities.TaskManagementActivity;

public class MainActivity extends AppCompatActivity {

    private Button btnManageCategories, btnCreateTask, btnViewCalendar, btnViewTaskList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize buttons
        btnManageCategories = findViewById(R.id.btn_manage_categories);
        btnCreateTask = findViewById(R.id.btn_create_task);
        btnViewCalendar = findViewById(R.id.btn_view_calendar);
        btnViewTaskList = findViewById(R.id.btn_view_task_list);

        // Set click listener to launch CategoryManagementActivity
        btnManageCategories.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CategoryManagementActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch TaskManagementActivity
        btnCreateTask.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TaskManagementActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch CalendarActivity
        btnViewCalendar.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CalendarActivity.class);
            startActivity(intent);
        });

        // Set click listener to launch TaskListActivity
        btnViewTaskList.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TaskListActivity.class);
            startActivity(intent);
        });
    }

}