package rs.ac.uns.ftn.mobileapp.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.CalendarView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.TaskCalendarAdapter;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.RepeatingTask;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;
import rs.ac.uns.ftn.mobileapp.services.TaskService;

public class CalendarActivity extends AppCompatActivity {

    private CalendarView calendarView;
    private RecyclerView recyclerViewTasks;
    private TextView textSelectedDate, textNoTasks;
    private TaskCalendarAdapter adapter;

    private TaskService taskService;
    private CategoryService categoryService;

    private LocalDate selectedDate;
    private List<Category> categories;

    // Hardcoded user ID for now
    private static final int USER_ID = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        // Initialize services
        taskService = new TaskService(this);
        categoryService = new CategoryService(this);

        // Initialize views
        calendarView = findViewById(R.id.calendar_view);
        recyclerViewTasks = findViewById(R.id.recycler_view_tasks);
        textSelectedDate = findViewById(R.id.text_selected_date);
        textNoTasks = findViewById(R.id.text_no_tasks);

        // Load categories
        categories = categoryService.getAllCategories();

        // Set today as default
        selectedDate = LocalDate.now();
        updateSelectedDateText();

        // Setup RecyclerView
        setupRecyclerView();

        // Load tasks for today
        loadTasksForDate(selectedDate);

        // Calendar date change listener
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            selectedDate = LocalDate.of(year, month + 1, dayOfMonth);
            updateSelectedDateText();
            loadTasksForDate(selectedDate);
        });
    }

    private void setupRecyclerView() {
        recyclerViewTasks.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskCalendarAdapter(new ArrayList<>(), categories, this::showTaskDetails);
        recyclerViewTasks.setAdapter(adapter);
    }

    private void updateSelectedDateText() {
        textSelectedDate.setText("Tasks for " + selectedDate.toString() + ":");
    }

    private void loadTasksForDate(LocalDate date) {
        // Get all tasks for the user
        List<Task> allTasks = taskService.getTasksByUserId(USER_ID);

        // Filter tasks for the selected date
        List<Task> tasksForDate = new ArrayList<>();
        for (Task task : allTasks) {
            if (isTaskOnDate(task, date)) {
                tasksForDate.add(task);
            }
        }

        // Update UI
        if (tasksForDate.isEmpty()) {
            recyclerViewTasks.setVisibility(View.GONE);
            textNoTasks.setVisibility(View.VISIBLE);
        } else {
            recyclerViewTasks.setVisibility(View.VISIBLE);
            textNoTasks.setVisibility(View.GONE);
            adapter.updateTasks(tasksForDate);
        }
    }

    private boolean isTaskOnDate(Task task, LocalDate date) {
        if (task instanceof RepeatingTask) {
            RepeatingTask repeatingTask = (RepeatingTask) task;
            LocalDate startDate = repeatingTask.getStartDate();
            LocalDate endDate = repeatingTask.getEndDate();

            // Check if date is within range
            if (date.isBefore(startDate) || date.isAfter(endDate)) {
                return false;
            }

            // For simplicity, we'll show repeating tasks on every day in their range
            // TODO: Implement proper interval checking (every N days/weeks)
            return true;
        } else {
            // One-time tasks don't have a specific date yet
            // TODO: Add execution date field to OneTimeTask
            // For now, show all one-time tasks on today's date
            return date.equals(LocalDate.now());
        }
    }

    private void showTaskDetails(Task task) {
        // Find category
        Category category = null;
        for (Category cat : categories) {
            if (cat.getId() == task.getCategoryId()) {
                category = cat;
                break;
            }
        }

        // Build dialog message
        StringBuilder message = new StringBuilder();
        message.append("Name: ").append(task.getName()).append("\n\n");
        message.append("Category: ").append(category != null ? category.getName() : "Unknown").append("\n\n");
        message.append("Description: ").append(task.getDescription() != null ? task.getDescription() : "No description").append("\n\n");
        message.append("Difficulty: ").append(task.getDifficulty().name()).append(" (").append(task.getDifficulty().getXp()).append(" XP)\n\n");
        message.append("Importance: ").append(task.getImportance().name()).append(" (").append(task.getImportance().getXp()).append(" XP)\n\n");
        message.append("Total XP: ").append(task.getTotalXP()).append("\n\n");
        message.append("Execution Time: ").append(task.getExecutionTime().toString()).append("\n\n");
        message.append("Status: ").append(task.isCompleted() ? "Completed" : "Pending");

        if (task instanceof RepeatingTask) {
            RepeatingTask repeatingTask = (RepeatingTask) task;
            message.append("\n\nRepeating: Every ").append(repeatingTask.getRepeatInterval())
                    .append(" ").append(repeatingTask.getRepeatUnit().getDisplayName())
                    .append("\nFrom: ").append(repeatingTask.getStartDate())
                    .append("\nTo: ").append(repeatingTask.getEndDate());
        }

        // Show dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Task Details");
        builder.setMessage(message.toString());

        // Add placeholder status buttons (logic to be implemented in section 2.4)
        builder.setPositiveButton("Mark as Done", (dialog, which) -> {
            Toast.makeText(this, "Done functionality - To be implemented in section 2.4", Toast.LENGTH_SHORT).show();
        });

        builder.setNeutralButton("Pause", (dialog, which) -> {
            Toast.makeText(this, "Pause functionality - To be implemented in section 2.4", Toast.LENGTH_SHORT).show();
        });

        builder.setNegativeButton("Cancel Task", (dialog, which) -> {
            Toast.makeText(this, "Cancel functionality - To be implemented in section 2.4", Toast.LENGTH_SHORT).show();
        });

        builder.create().show();
    }
}
