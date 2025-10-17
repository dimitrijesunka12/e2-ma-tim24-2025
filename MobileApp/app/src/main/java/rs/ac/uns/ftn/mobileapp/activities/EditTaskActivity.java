package rs.ac.uns.ftn.mobileapp.activities;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.RepeatingTask;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;
import rs.ac.uns.ftn.mobileapp.services.TaskService;

public class EditTaskActivity extends AppCompatActivity {

    private TaskService taskService;
    private CategoryService categoryService;
    private Task task;
    private Integer occurrenceId; // ID of the occurrence that triggered the edit (if any)

    // Read-only info views
    private TextView textTaskType;
    private TextView textTaskCategory;
    private TextView textTaskStatus;
    private TextView textRepeatingWarning;

    // Editable fields
    private EditText editTaskName;
    private EditText editTaskDescription;
    private Button btnExecutionTime;
    private Spinner spinnerDifficulty;
    private Spinner spinnerImportance;

    // Buttons
    private Button buttonSave;
    private Button buttonDelete;
    private Button buttonCancel;

    // Selected values
    private LocalTime selectedExecutionTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_task);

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

        // Get occurrence ID from intent (if coming from TaskOccurrenceDetailActivity)
        occurrenceId = getIntent().getIntExtra("OCCURRENCE_ID", -1);
        if (occurrenceId == -1) {
            occurrenceId = null; // No specific occurrence
        }

        // Load task
        task = taskService.getTaskById(taskId);
        if (task == null) {
            Toast.makeText(this, "Error: Task not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Check if task can be edited
        if (!canEditTask()) {
            showTaskNotEditableDialog();
            return;
        }

        // Initialize form
        setupSpinners();
        loadTaskData();
        setupButtonListeners();
    }

    private void initializeViews() {
        // Read-only info
        textTaskType = findViewById(R.id.text_task_type);
        textTaskCategory = findViewById(R.id.text_task_category);
        textTaskStatus = findViewById(R.id.text_task_status);
        textRepeatingWarning = findViewById(R.id.text_repeating_warning);

        // Editable fields
        editTaskName = findViewById(R.id.edit_task_name);
        editTaskDescription = findViewById(R.id.edit_task_description);
        btnExecutionTime = findViewById(R.id.btn_execution_time);
        spinnerDifficulty = findViewById(R.id.spinner_difficulty);
        spinnerImportance = findViewById(R.id.spinner_importance);

        // Buttons
        buttonSave = findViewById(R.id.button_save);
        buttonDelete = findViewById(R.id.button_delete);
        buttonCancel = findViewById(R.id.button_cancel);
    }

    private boolean canEditTask() {
        // For repeating tasks, check if there are future occurrences
        if (task instanceof RepeatingTask) {
            RepeatingTask repeatingTask = (RepeatingTask) task;
            LocalDate today = LocalDate.now();

            // Cannot edit if end date is in the past
            if (repeatingTask.getEndDate().isBefore(today)) {
                return false;
            }
        } else {
            // For one-time tasks, check if the task occurrence is completed
            List<rs.ac.uns.ftn.mobileapp.models.TaskOccurrence> occurrences =
                    taskService.getOccurrencesByTaskId(task.getId());

            // Check if the single occurrence is DONE
            if (!occurrences.isEmpty()) {
                for (rs.ac.uns.ftn.mobileapp.models.TaskOccurrence occurrence : occurrences) {
                    if (occurrence.getStatus() == TaskStatus.DONE) {
                        return false; // Cannot edit completed one-time task
                    }
                }
            }
        }

        return true;
    }

    private void showTaskNotEditableDialog() {
        String message;
        if (task instanceof RepeatingTask) {
            message = "This repeating task has no future occurrences and cannot be edited.";
        } else {
            // Check if one-time task is completed
            List<rs.ac.uns.ftn.mobileapp.models.TaskOccurrence> occurrences =
                    taskService.getOccurrencesByTaskId(task.getId());
            boolean isCompleted = false;
            if (!occurrences.isEmpty()) {
                for (rs.ac.uns.ftn.mobileapp.models.TaskOccurrence occurrence : occurrences) {
                    if (occurrence.getStatus() == TaskStatus.DONE) {
                        isCompleted = true;
                        break;
                    }
                }
            }
            message = isCompleted ? "This task has been completed and cannot be edited."
                                  : "This task cannot be edited.";
        }

        new AlertDialog.Builder(this)
                .setTitle("Cannot Edit Task")
                .setMessage(message)
                .setPositiveButton("OK", (dialog, which) -> finish())
                .setCancelable(false)
                .show();

        // Disable all editable fields
        editTaskName.setEnabled(false);
        editTaskDescription.setEnabled(false);
        btnExecutionTime.setEnabled(false);
        spinnerDifficulty.setEnabled(false);
        spinnerImportance.setEnabled(false);
        buttonSave.setEnabled(false);
    }

    private void setupSpinners() {
        // Setup Difficulty Spinner
        ArrayAdapter<TaskDifficulty> difficultyAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                TaskDifficulty.values()
        );
        difficultyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDifficulty.setAdapter(difficultyAdapter);

        // Setup Importance Spinner
        ArrayAdapter<TaskImportance> importanceAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                TaskImportance.values()
        );
        importanceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerImportance.setAdapter(importanceAdapter);
    }

    private void loadTaskData() {
        // Load read-only information
        String taskType = (task instanceof RepeatingTask) ? "Repeating Task" : "One-Time Task";
        textTaskType.setText("Type: " + taskType);

        Category category = categoryService.getCategoryById(task.getCategoryId());
        String categoryName = (category != null) ? category.getName() : "Unknown";
        textTaskCategory.setText("Category: " + categoryName);

        // Show status
        textTaskStatus.setText("Status: Active");

        // Show warning for repeating tasks
        if (task instanceof RepeatingTask) {
            textRepeatingWarning.setVisibility(View.VISIBLE);
        } else {
            textRepeatingWarning.setVisibility(View.GONE);
        }

        // Load editable fields
        editTaskName.setText(task.getName());
        editTaskDescription.setText(task.getDescription() != null ? task.getDescription() : "");

        // Set execution time
        selectedExecutionTime = task.getExecutionTime();
        updateExecutionTimeButton();

        // Set difficulty
        spinnerDifficulty.setSelection(getPositionInArray(TaskDifficulty.values(), task.getDifficulty()));

        // Set importance
        spinnerImportance.setSelection(getPositionInArray(TaskImportance.values(), task.getImportance()));
    }

    private <T> int getPositionInArray(T[] array, T value) {
        for (int i = 0; i < array.length; i++) {
            if (array[i].equals(value)) {
                return i;
            }
        }
        return 0;
    }

    private void setupButtonListeners() {
        // Execution Time button
        btnExecutionTime.setOnClickListener(v -> showTimePickerDialog());

        // Save button
        buttonSave.setOnClickListener(v -> saveTask());

        // Delete button
        buttonDelete.setOnClickListener(v -> showDeleteConfirmationDialog());

        // Cancel button
        buttonCancel.setOnClickListener(v -> finish());
    }

    private void showTimePickerDialog() {
        // Use current selected time or task's execution time
        LocalTime timeToShow = (selectedExecutionTime != null) ? selectedExecutionTime : task.getExecutionTime();
        int hour = timeToShow.getHour();
        int minute = timeToShow.getMinute();

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minuteOfHour) -> {
                    selectedExecutionTime = LocalTime.of(hourOfDay, minuteOfHour);
                    updateExecutionTimeButton();
                },
                hour,
                minute,
                true // 24-hour format
        );

        timePickerDialog.show();
    }

    private void updateExecutionTimeButton() {
        if (selectedExecutionTime != null) {
            btnExecutionTime.setText(String.format("Execution Time: %02d:%02d",
                    selectedExecutionTime.getHour(),
                    selectedExecutionTime.getMinute()));
        }
    }

    private void saveTask() {
        // Validate inputs
        String name = editTaskName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Task name is required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedExecutionTime == null) {
            Toast.makeText(this, "Execution time is required", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get selected values
        String description = editTaskDescription.getText().toString().trim();
        TaskDifficulty difficulty = (TaskDifficulty) spinnerDifficulty.getSelectedItem();
        TaskImportance importance = (TaskImportance) spinnerImportance.getSelectedItem();

        // Update task properties
        task.setName(name);
        task.setDescription(description.isEmpty() ? null : description);
        task.setExecutionTime(selectedExecutionTime);
        task.setDifficulty(difficulty);
        task.setImportance(importance);

        // Recalculate total XP
        int totalXP = difficulty.getXp() + importance.getXp();
        task.setTotalXP(totalXP);

        // Update task in database
        int result = taskService.updateTask(task);

        if (result > 0) {
            Toast.makeText(this, "Task updated successfully!", Toast.LENGTH_SHORT).show();
            // Set result to notify calling activity to refresh
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Failed to update task", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDeleteConfirmationDialog() {
        // Prepare deletion message
        String message;
        if (task instanceof RepeatingTask) {
            message = "Are you sure you want to delete this repeating task?\n\n" +
                      "Task: " + task.getName() + "\n\n" +
                      "This will stop all future occurrences of this task. " +
                      "Past completed occurrences will still be visible in the calendar.\n\n" +
                      "This action cannot be undone.";
        } else {
            message = "Are you sure you want to delete this task?\n\n" +
                      "Task: " + task.getName() + "\n\n" +
                      "This action cannot be undone.";
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete Task")
                .setMessage(message)
                .setPositiveButton("Delete", (dialog, which) -> deleteTask())
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void deleteTask() {
        // Determine the "from date" for deletion
        LocalDate fromDate = LocalDate.now();
        if (occurrenceId != null) {
            // Get the scheduled date of the occurrence that was clicked
            rs.ac.uns.ftn.mobileapp.models.TaskOccurrence occurrence =
                    taskService.getOccurrenceById(occurrenceId);
            if (occurrence != null) {
                fromDate = occurrence.getOccurrenceDate();
            }
        }

        int result = taskService.deleteTask(task.getId(), fromDate);
        if (result == -1) {
            Toast.makeText(this, "Cannot delete tasks where all occurrences are completed", Toast.LENGTH_SHORT).show();
        } else if (result > 0) {
            String message;
            if (task instanceof RepeatingTask) {
                message = "Repeating task deleted! Future occurrences will no longer appear.";
            } else {
                message = "Task deleted successfully!";
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

            // Close both this activity and the detail activity
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Failed to delete task", Toast.LENGTH_SHORT).show();
        }
    }
}
