package rs.ac.uns.ftn.mobileapp.activities;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.time.format.DateTimeFormatter;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.RepeatingTask;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;
import rs.ac.uns.ftn.mobileapp.services.TaskService;

public class TaskDetailActivity extends AppCompatActivity {

    private TaskService taskService;
    private CategoryService categoryService;
    private Task task;

    // Views
    private TextView textTaskName;
    private TextView textTaskStatus;
    private TextView textCategory;
    private TextView textDescription;
    private TextView textTaskType;
    private TextView textExecutionTime;
    private TextView textDifficulty;
    private TextView textImportance;
    private TextView textTotalXP;
    private View colorIndicator;
    private LinearLayout layoutRepeatingDetails;
    private TextView textRepeatInfo;
    private TextView textDateRange;

    // Buttons
    private Button buttonMarkDone;
    private Button buttonMarkPaused;
    private Button buttonMarkCanceled;
    private Button buttonEditTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_detail);

        // Initialize services
        taskService = new TaskService(this);
        categoryService = new CategoryService(this);

        // Initialize views
        initializeViews();

        // Get task ID from intent
        int taskId = getIntent().getIntExtra("TASK_ID", -1);
        if (taskId == -1) {
            Toast.makeText(this, "Error: Task ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load task
        loadTask(taskId);

        // Set up button listeners
        setupButtonListeners();
    }

    private void initializeViews() {
        textTaskName = findViewById(R.id.text_task_name);
        textTaskStatus = findViewById(R.id.text_task_status);
        textCategory = findViewById(R.id.text_category);
        textDescription = findViewById(R.id.text_description);
        textTaskType = findViewById(R.id.text_task_type);
        textExecutionTime = findViewById(R.id.text_execution_time);
        textDifficulty = findViewById(R.id.text_difficulty);
        textImportance = findViewById(R.id.text_importance);
        textTotalXP = findViewById(R.id.text_total_xp);
        colorIndicator = findViewById(R.id.color_indicator);
        layoutRepeatingDetails = findViewById(R.id.layout_repeating_details);
        textRepeatInfo = findViewById(R.id.text_repeat_info);
        textDateRange = findViewById(R.id.text_date_range);

        buttonMarkDone = findViewById(R.id.button_mark_done);
        buttonMarkPaused = findViewById(R.id.button_mark_paused);
        buttonMarkCanceled = findViewById(R.id.button_mark_canceled);
        buttonEditTask = findViewById(R.id.button_edit_task);
    }

    private void loadTask(int taskId) {
        task = taskService.getTaskById(taskId);

        if (task == null) {
            Toast.makeText(this, "Error: Task not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        displayTaskDetails();
    }

    private void displayTaskDetails() {
        // Basic information
        textTaskName.setText(task.getName());
        textTaskStatus.setText("Status: " + task.getStatus().getDisplayName());
        updateStatusColor();

        // Description
        if (task.getDescription() != null && !task.getDescription().isEmpty()) {
            textDescription.setText(task.getDescription());
        } else {
            textDescription.setText("No description");
        }

        // Category
        Category category = categoryService.getCategoryById(task.getCategoryId());
        if (category != null) {
            textCategory.setText(category.getName());
            try {
                colorIndicator.setBackgroundColor(Color.parseColor(category.getColour()));
            } catch (Exception e) {
                colorIndicator.setBackgroundColor(Color.GRAY);
            }
        } else {
            textCategory.setText("Unknown");
            colorIndicator.setBackgroundColor(Color.GRAY);
        }

        // Task type
        if (task instanceof RepeatingTask) {
            textTaskType.setText("Repeating Task");
            displayRepeatingTaskDetails((RepeatingTask) task);
        } else {
            textTaskType.setText("One-Time Task");
            layoutRepeatingDetails.setVisibility(View.GONE);
        }

        // Execution time
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        textExecutionTime.setText(task.getExecutionTime().format(timeFormatter));

        // Difficulty and Importance
        textDifficulty.setText(task.getDifficulty().name() + " (" + task.getDifficulty().getXp() + " XP)");
        textImportance.setText(task.getImportance().name() + " (" + task.getImportance().getXp() + " XP)");

        // Total XP
        textTotalXP.setText(task.getTotalXP() + " XP");

        // Update button states based on current status
        updateButtonStates();
    }

    private void displayRepeatingTaskDetails(RepeatingTask repeatingTask) {
        layoutRepeatingDetails.setVisibility(View.VISIBLE);

        // Repeat info
        String repeatInfo = "Every " + repeatingTask.getRepeatInterval() + " " +
                            repeatingTask.getRepeatUnit().getDisplayName();
        if (repeatingTask.getRepeatInterval() > 1) {
            repeatInfo += "s";
        }
        textRepeatInfo.setText(repeatInfo);

        // Date range
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String dateRange = "From: " + repeatingTask.getStartDate().format(dateFormatter) +
                          " To: " + repeatingTask.getEndDate().format(dateFormatter);
        textDateRange.setText(dateRange);
    }

    private void updateStatusColor() {
        int color;
        switch (task.getStatus()) {
            case ACTIVE:
                color = Color.parseColor("#FF9800"); // Orange
                break;
            case DONE:
                color = Color.parseColor("#4CAF50"); // Green
                break;
            case PAUSED:
                color = Color.parseColor("#FFC107"); // Amber
                break;
            case CANCELED:
                color = Color.parseColor("#F44336"); // Red
                break;
            case NOT_DONE:
                color = Color.parseColor("#9E9E9E"); // Gray
                break;
            default:
                color = Color.parseColor("#2196F3"); // Blue
                break;
        }
        textTaskStatus.setTextColor(color);
    }

    private void updateButtonStates() {
        // Disable buttons based on current status
        switch (task.getStatus()) {
            case DONE:
                buttonMarkDone.setEnabled(false);
                buttonMarkPaused.setEnabled(false);
                buttonMarkCanceled.setEnabled(false);
                break;
            case CANCELED:
                buttonMarkDone.setEnabled(false);
                buttonMarkPaused.setEnabled(false);
                buttonMarkCanceled.setEnabled(false);
                break;
            default:
                buttonMarkDone.setEnabled(true);
                buttonMarkCanceled.setEnabled(true);

                // Pause button only enabled for repeating tasks
                if (task instanceof RepeatingTask) {
                    buttonMarkPaused.setEnabled(true);
                } else {
                    buttonMarkPaused.setEnabled(false);
                    buttonMarkPaused.setAlpha(0.5f);
                }
                break;
        }
    }

    private void setupButtonListeners() {
        // Mark as Done
        buttonMarkDone.setOnClickListener(v -> {
            int result = taskService.markTaskAsDone(task.getId());
            if (result > 0) {
                task.setStatus(TaskStatus.DONE);
                displayTaskDetails();
                Toast.makeText(this, "Task marked as done!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Failed to update task status", Toast.LENGTH_SHORT).show();
            }
        });

        // Mark as Paused
        buttonMarkPaused.setOnClickListener(v -> {
            if (!(task instanceof RepeatingTask)) {
                Toast.makeText(this, "Only repeating tasks can be paused", Toast.LENGTH_SHORT).show();
                return;
            }

            int result = taskService.markTaskAsPaused(task.getId());
            if (result > 0) {
                task.setStatus(TaskStatus.PAUSED);
                displayTaskDetails();
                Toast.makeText(this, "Task paused!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Failed to update task status", Toast.LENGTH_SHORT).show();
            }
        });

        // Mark as Canceled
        buttonMarkCanceled.setOnClickListener(v -> {
            int result = taskService.markTaskAsCanceled(task.getId());
            if (result > 0) {
                task.setStatus(TaskStatus.CANCELED);
                displayTaskDetails();
                Toast.makeText(this, "Task canceled!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Failed to update task status", Toast.LENGTH_SHORT).show();
            }
        });

        // Edit/Delete Task
        buttonEditTask.setOnClickListener(v -> {
            Intent intent = new Intent(TaskDetailActivity.this, EditTaskActivity.class);
            intent.putExtra("TASK_ID", task.getId());
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload task in case it was edited
        if (task != null) {
            loadTask(task.getId());
        }
    }
}
