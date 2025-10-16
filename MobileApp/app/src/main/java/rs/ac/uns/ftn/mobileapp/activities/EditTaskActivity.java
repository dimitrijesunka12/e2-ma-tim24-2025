package rs.ac.uns.ftn.mobileapp.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.services.TaskService;

public class EditTaskActivity extends AppCompatActivity {

    private TaskService taskService;
    private Task task;

    private TextView textTaskInfo;
    private Button buttonEdit;
    private Button buttonDelete;
    private Button buttonCancel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_task);

        // Initialize service
        taskService = new TaskService(this);

        // Initialize views
        textTaskInfo = findViewById(R.id.text_task_info);
        buttonEdit = findViewById(R.id.button_edit);
        buttonDelete = findViewById(R.id.button_delete);
        buttonCancel = findViewById(R.id.button_cancel);

        // Get task ID from intent
        int taskId = getIntent().getIntExtra("TASK_ID", -1);
        if (taskId == -1) {
            Toast.makeText(this, "Error: Task ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load task
        task = taskService.getTaskById(taskId);
        if (task == null) {
            Toast.makeText(this, "Error: Task not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Display task info
        textTaskInfo.setText("Task: " + task.getName());

        // Set up button listeners
        setupButtonListeners();
    }

    private void setupButtonListeners() {
        // Edit button (disabled for now - to be implemented)
        buttonEdit.setOnClickListener(v -> {
            Toast.makeText(this, "Edit functionality coming soon!", Toast.LENGTH_SHORT).show();
        });

        // Delete button
        buttonDelete.setOnClickListener(v -> showDeleteConfirmationDialog());

        // Cancel button
        buttonCancel.setOnClickListener(v -> finish());
    }

    private void showDeleteConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Task")
                .setMessage("Are you sure you want to delete this task?\n\nTask: " + task.getName() + "\n\nThis action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> deleteTask())
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void deleteTask() {
        int result = taskService.deleteTask(task.getId());
        if (result > 0) {
            Toast.makeText(this, "Task deleted successfully!", Toast.LENGTH_SHORT).show();
            // Close both this activity and the detail activity
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Failed to delete task", Toast.LENGTH_SHORT).show();
        }
    }
}
