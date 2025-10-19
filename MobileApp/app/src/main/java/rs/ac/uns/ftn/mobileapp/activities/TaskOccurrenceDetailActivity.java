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
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.RepeatingTask;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.models.TaskOccurrence;
 import com.google.firebase.auth.FirebaseAuth;

import rs.ac.uns.ftn.mobileapp.services.CategoryService;
import rs.ac.uns.ftn.mobileapp.services.TaskService;
import rs.ac.uns.ftn.mobileapp.services.XPService;

public class TaskOccurrenceDetailActivity extends AppCompatActivity {

    private TaskService taskService;
    private CategoryService categoryService;
    private XPService xpService;
    private FirebaseAuth firebaseAuth;
    private Task task;
    private TaskOccurrence occurrence;

    // Views
    private TextView textTaskName;
    private TextView textOccurrenceDate;
    private TextView textOccurrenceStatus;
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
        xpService = new XPService(this);
        firebaseAuth = FirebaseAuth.getInstance();

        // Initialize views
        initializeViews();

        // Get occurrence ID from intent
        int occurrenceId = getIntent().getIntExtra("OCCURRENCE_ID", -1);
        if (occurrenceId == -1) {
            Toast.makeText(this, "Error: Occurrence ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load occurrence and task
        loadOccurrence(occurrenceId);

        // Set up button listeners
        setupButtonListeners();
    }

    private void initializeViews() {
        textTaskName = findViewById(R.id.text_task_name);
        textOccurrenceDate = findViewById(R.id.text_task_status); // Reusing this field for occurrence date
        textOccurrenceStatus = findViewById(R.id.text_category); // Will need to adjust layout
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

    private void loadOccurrence(int occurrenceId) {
        occurrence = taskService.getOccurrenceById(occurrenceId);

        if (occurrence == null) {
            Toast.makeText(this, "Error: Occurrence not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Auto-mark old occurrences (>3 days) as NOT_DONE
        taskService.autoMarkOldOccurrence(occurrence);

        task = taskService.getTaskById(occurrence.getTaskId());
        if (task == null) {
            Toast.makeText(this, "Error: Task not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        displayOccurrenceDetails();
    }

    private void displayOccurrenceDetails() {
        // Basic information
        textTaskName.setText(task.getName());

        // Show occurrence date and status
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        textOccurrenceDate.setText("Date: " + occurrence.getOccurrenceDate().format(dateFormatter));

        // Show occurrence status
        String statusText = "Status: " + occurrence.getStatus().name();
        int statusColor;
        switch (occurrence.getStatus()) {
            case DONE:
                statusColor = Color.parseColor("#4CAF50"); // Green
                break;
            case PAUSED:
                statusColor = Color.parseColor("#FF9800"); // Orange
                break;
            case CANCELED:
                statusColor = Color.parseColor("#F44336"); // Red
                break;
            case NOT_DONE:
                statusColor = Color.parseColor("#9E9E9E"); // Gray
                break;
            case ACTIVE:
            default:
                statusColor = Color.parseColor("#2196F3"); // Blue
                break;
        }
        textOccurrenceDate.setTextColor(statusColor);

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

        // Enable/disable status buttons based on current status
        updateStatusButtons();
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

    private void updateStatusButtons() {
        TaskStatus status = occurrence.getStatus();
        boolean isRepeatingTask = (task instanceof RepeatingTask);

        // Status transition rules:
        // - ACTIVE: can go to DONE, PAUSED (if repeating), or CANCELED
        // - PAUSED: can go back to ACTIVE only
        // - DONE, NOT_DONE, CANCELED: cannot change status

        switch (status) {
            case ACTIVE:
                // ACTIVE can be marked as DONE, PAUSED (repeating only), or CANCELED
                buttonMarkDone.setEnabled(true);
                buttonMarkDone.setAlpha(1.0f);
                buttonMarkDone.setText("Mark as Done");

                // PAUSED only for repeating tasks
                buttonMarkPaused.setEnabled(isRepeatingTask);
                buttonMarkPaused.setAlpha(isRepeatingTask ? 1.0f : 0.5f);
                buttonMarkPaused.setText("Pause Task");

                buttonMarkCanceled.setEnabled(true);
                buttonMarkCanceled.setAlpha(1.0f);
                break;

            case PAUSED:
                // PAUSED can only be reactivated to ACTIVE
                buttonMarkDone.setEnabled(false);
                buttonMarkDone.setAlpha(0.5f);

                buttonMarkPaused.setEnabled(true);
                buttonMarkPaused.setAlpha(1.0f);
                buttonMarkPaused.setText("Reactivate Task");

                buttonMarkCanceled.setEnabled(false);
                buttonMarkCanceled.setAlpha(0.5f);
                break;

            case DONE:
            case NOT_DONE:
            case CANCELED:
                // Cannot change status anymore
                buttonMarkDone.setEnabled(false);
                buttonMarkDone.setAlpha(0.5f);

                buttonMarkPaused.setEnabled(false);
                buttonMarkPaused.setAlpha(0.5f);

                buttonMarkCanceled.setEnabled(false);
                buttonMarkCanceled.setAlpha(0.5f);

                // Disable edit button for NOT_DONE and CANCELED
                if (status == TaskStatus.NOT_DONE || status == TaskStatus.CANCELED) {
                    buttonEditTask.setEnabled(false);
                    buttonEditTask.setAlpha(0.5f);
                }
                break;

            default:
                // Disable all buttons for unknown status
                buttonMarkDone.setEnabled(false);
                buttonMarkPaused.setEnabled(false);
                buttonMarkCanceled.setEnabled(false);
                buttonMarkDone.setAlpha(0.5f);
                buttonMarkPaused.setAlpha(0.5f);
                buttonMarkCanceled.setAlpha(0.5f);
                break;
        }
    }

    private void setupButtonListeners() {
        // Mark as Done
        buttonMarkDone.setOnClickListener(v -> {
            // First, update the status to DONE
            // Update occurrence status and user's task streak
            //int result = taskService.updateOccurrenceStatus(occurrence.getOccurrenceId(), TaskStatus.DONE);
            int result = taskService.updateOccurrenceStatusAndStreak(occurrence.getOccurrenceId(), TaskStatus.DONE, task.getFirebaseUid());
            if (result > 0) {
                occurrence.setStatus(TaskStatus.DONE);

                // Then, try to award XP (with quota check)
                String firebaseUid = firebaseAuth.getCurrentUser().getUid();
                xpService.awardXpForCompletedTask(firebaseUid, task.getId(), occurrence.getOccurrenceId(),
                        new XPService.OnXpAwardedListener() {
                            @Override
                            public void onSuccess(int xpAwarded, boolean leveledUp) {
                                String message = "Task marked as done! +" + xpAwarded + " XP";
                                if (leveledUp) {
                                    message += " 🎉 LEVEL UP!";
                                    // Pokreni Boss Battle preko Equipment Activation Activity
                                    Toast.makeText(TaskOccurrenceDetailActivity.this, message + "\nPrepare for Boss Battle!", Toast.LENGTH_LONG).show();

                                    // Pokreni EquipmentActivationActivity za pripremu boss battle-a
                                    Intent intent = new Intent(TaskOccurrenceDetailActivity.this, EquipmentActivationActivity.class);
                                    startActivity(intent);
                                } else {
                                    Toast.makeText(TaskOccurrenceDetailActivity.this, message, Toast.LENGTH_LONG).show();
                                }
                                displayOccurrenceDetails(); // Refresh display
                            }

                            @Override
                            public void onQuotaExceeded(String message) {
                                // Task is done but no XP awarded due to quota
                                Toast.makeText(TaskOccurrenceDetailActivity.this,
                                        "Task marked as done! (No XP: " + message + ")", Toast.LENGTH_LONG).show();
                                displayOccurrenceDetails(); // Refresh display
                            }

                            @Override
                            public void onFailure(Exception e) {
                                // Task is done but XP failed to award
                                Toast.makeText(TaskOccurrenceDetailActivity.this,
                                        "Task marked as done! (XP error: " + e.getMessage() + ")", Toast.LENGTH_SHORT).show();
                                displayOccurrenceDetails(); // Refresh display
                            }
                        });
            } else {
                Toast.makeText(this, "Failed to update status", Toast.LENGTH_SHORT).show();
            }
        });

        // Mark as Paused OR Reactivate (if already paused)
        // For repeating tasks, this pauses/reactivates ALL future occurrences
        buttonMarkPaused.setOnClickListener(v -> {
            TaskStatus newStatus;
            String message;
            int updatedCount = 0;

            if (occurrence.getStatus() == TaskStatus.PAUSED) {
                // Reactivate: PAUSED -> ACTIVE for this and all future occurrences
                newStatus = TaskStatus.ACTIVE;
                message = "Task reactivated!";
            } else {
                // Pause: ACTIVE -> PAUSED for this and all future occurrences
                newStatus = TaskStatus.PAUSED;
                message = "Task paused";
            }

            // Get all occurrences for this task
            List<TaskOccurrence> allOccurrences = taskService.getOccurrencesByTaskId(task.getId());

            // Update current occurrence and all future ones (same date or later)
            for (TaskOccurrence occ : allOccurrences) {
                // Only update if date is today or in the future
                if (!occ.getOccurrenceDate().isBefore(occurrence.getOccurrenceDate())) {
                    // Only update if currently in correct status
                    if ((newStatus == TaskStatus.ACTIVE && occ.getStatus() == TaskStatus.PAUSED) ||
                        (newStatus == TaskStatus.PAUSED && occ.getStatus() == TaskStatus.ACTIVE)) {
                        int result = taskService.updateOccurrenceStatus(occ.getOccurrenceId(), newStatus);
                        if (result > 0) {
                            updatedCount++;
                        }
                    }
                }
            }

            if (updatedCount > 0) {
                occurrence.setStatus(newStatus);
                Toast.makeText(this, message + " (" + updatedCount + " occurrences affected)", Toast.LENGTH_SHORT).show();
                displayOccurrenceDetails(); // Refresh display
            } else {
                Toast.makeText(this, "No occurrences to update", Toast.LENGTH_SHORT).show();
            }
        });

        // Mark as Canceled
        buttonMarkCanceled.setOnClickListener(v -> {
            int result = taskService.updateOccurrenceStatus(occurrence.getOccurrenceId(), TaskStatus.CANCELED);
            if (result > 0) {
                occurrence.setStatus(TaskStatus.CANCELED);
                Toast.makeText(this, "Task canceled", Toast.LENGTH_SHORT).show();
                displayOccurrenceDetails(); // Refresh display
            } else {
                Toast.makeText(this, "Failed to update status", Toast.LENGTH_SHORT).show();
            }
        });

        // Edit/Delete Task
        buttonEditTask.setOnClickListener(v -> {
            Intent intent = new Intent(TaskOccurrenceDetailActivity.this, EditTaskActivity.class);
            intent.putExtra("TASK_ID", task.getId());
            intent.putExtra("OCCURRENCE_ID", occurrence.getOccurrenceId());
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload occurrence in case it was edited
        if (occurrence != null) {
            loadOccurrence(occurrence.getOccurrenceId());
        }
    }
}
