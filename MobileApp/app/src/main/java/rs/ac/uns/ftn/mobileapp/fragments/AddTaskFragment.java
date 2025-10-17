package rs.ac.uns.ftn.mobileapp.fragments;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.activities.TaskManagementActivity;
import rs.ac.uns.ftn.mobileapp.enums.RepeatUnit;
import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.OneTimeTask;
import rs.ac.uns.ftn.mobileapp.models.RepeatingTask;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;
import rs.ac.uns.ftn.mobileapp.services.TaskService;

public class AddTaskFragment extends Fragment {

    private EditText editTaskName, editTaskDescription, editRepeatInterval;
    private Spinner spinnerCategory, spinnerDifficulty, spinnerImportance, spinnerRepeatUnit;
    private RadioGroup radioGroupFrequency;
    private RadioButton radioOneTime, radioRepeating;
    private LinearLayout layoutRepeatingOptions;
    private Button btnStartDate, btnEndDate, btnExecutionTime, btnSave, btnCancel;

    private CategoryService categoryService;
    private TaskService taskService;

    private List<Category> categories;
    private LocalDate startDate, endDate;
    private LocalTime executionTime;
    private FirebaseAuth firebaseAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_task, container, false);

        // Initialize services
        categoryService = new CategoryService(getContext());
        taskService = new TaskService(getContext());
        firebaseAuth = FirebaseAuth.getInstance();

        // Initialize views
        initializeViews(view);

        // Setup spinners
        setupCategorySpinner();
        setupDifficultySpinner();
        setupImportanceSpinner();
        setupRepeatUnitSpinner();

        // Setup listeners
        setupListeners();

        return view;
    }

    private void initializeViews(View view) {
        editTaskName = view.findViewById(R.id.edit_task_name);
        editTaskDescription = view.findViewById(R.id.edit_task_description);
        editRepeatInterval = view.findViewById(R.id.edit_repeat_interval);

        spinnerCategory = view.findViewById(R.id.spinner_category);
        spinnerDifficulty = view.findViewById(R.id.spinner_difficulty);
        spinnerImportance = view.findViewById(R.id.spinner_importance);
        spinnerRepeatUnit = view.findViewById(R.id.spinner_repeat_unit);

        radioGroupFrequency = view.findViewById(R.id.radio_group_frequency);
        radioOneTime = view.findViewById(R.id.radio_one_time);
        radioRepeating = view.findViewById(R.id.radio_repeating);

        layoutRepeatingOptions = view.findViewById(R.id.layout_repeating_options);

        btnStartDate = view.findViewById(R.id.btn_start_date);
        btnEndDate = view.findViewById(R.id.btn_end_date);
        btnExecutionTime = view.findViewById(R.id.btn_execution_time);
        btnSave = view.findViewById(R.id.btn_save_task);
        btnCancel = view.findViewById(R.id.btn_cancel);
    }

    private void setupCategorySpinner() {
        categories = categoryService.getAllCategories();

        if (categories.isEmpty()) {
            Toast.makeText(getContext(), "Please create at least one category first", Toast.LENGTH_LONG).show();
            ((TaskManagementActivity) getActivity()).finishActivity();
            return;
        }

        List<String> categoryNames = new ArrayList<>();
        for (Category category : categories) {
            categoryNames.add(category.getName());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_spinner_item, categoryNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    private void setupDifficultySpinner() {
        List<String> difficulties = new ArrayList<>();
        for (TaskDifficulty difficulty : TaskDifficulty.values()) {
            difficulties.add(difficulty.name() + " (" + difficulty.getXp() + " XP)");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_spinner_item, difficulties);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDifficulty.setAdapter(adapter);
    }

    private void setupImportanceSpinner() {
        List<String> importances = new ArrayList<>();
        for (TaskImportance importance : TaskImportance.values()) {
            importances.add(importance.name() + " (" + importance.getXp() + " XP)");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_spinner_item, importances);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerImportance.setAdapter(adapter);
    }

    private void setupRepeatUnitSpinner() {
        List<String> units = new ArrayList<>();
        for (RepeatUnit unit : RepeatUnit.values()) {
            units.add(unit.getDisplayName());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_spinner_item, units);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerRepeatUnit.setAdapter(adapter);
    }

    private void setupListeners() {
        // Frequency radio group listener
        radioGroupFrequency.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radio_repeating) {
                layoutRepeatingOptions.setVisibility(View.VISIBLE);
            } else {
                layoutRepeatingOptions.setVisibility(View.GONE);
            }
        });

        // Date pickers
        btnStartDate.setOnClickListener(v -> showDatePicker(true));
        btnEndDate.setOnClickListener(v -> showDatePicker(false));

        // Time picker
        btnExecutionTime.setOnClickListener(v -> showTimePicker());

        // Save button
        btnSave.setOnClickListener(v -> saveTask());

        // Cancel button
        btnCancel.setOnClickListener(v -> ((TaskManagementActivity) getActivity()).finishActivity());
    }

    private void showDatePicker(boolean isStartDate) {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                getContext(),
                (view, year, month, dayOfMonth) -> {
                    LocalDate selectedDate = LocalDate.of(year, month + 1, dayOfMonth);
                    if (isStartDate) {
                        startDate = selectedDate;
                        btnStartDate.setText("Start: " + startDate.toString());
                    } else {
                        endDate = selectedDate;
                        btnEndDate.setText("End: " + endDate.toString());
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                getContext(),
                (view, hourOfDay, minute) -> {
                    executionTime = LocalTime.of(hourOfDay, minute);
                    btnExecutionTime.setText("Time: " + executionTime.toString());
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
        );
        timePickerDialog.show();
    }

    private void saveTask() {
        // Validate inputs
        String name = editTaskName.getText().toString().trim();
        if (name.isEmpty()) {
            editTaskName.setError("Task name is required");
            return;
        }

        String description = editTaskDescription.getText().toString().trim();

        // Get selected category
        int categoryPosition = spinnerCategory.getSelectedItemPosition();
        Category selectedCategory = categories.get(categoryPosition);

        // Get selected difficulty and importance
        TaskDifficulty difficulty = TaskDifficulty.values()[spinnerDifficulty.getSelectedItemPosition()];
        TaskImportance importance = TaskImportance.values()[spinnerImportance.getSelectedItemPosition()];

        // Check execution time
        if (executionTime == null) {
            Toast.makeText(getContext(), "Please select execution time", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if repeating or one-time
        boolean isRepeating = radioRepeating.isChecked();

        long taskId;

        if (isRepeating) {
            // Validate repeating task fields
            String intervalStr = editRepeatInterval.getText().toString().trim();
            if (intervalStr.isEmpty()) {
                editRepeatInterval.setError("Interval is required");
                return;
            }

            int interval = Integer.parseInt(intervalStr);
            RepeatUnit unit = RepeatUnit.values()[spinnerRepeatUnit.getSelectedItemPosition()];

            if (startDate == null || endDate == null) {
                Toast.makeText(getContext(), "Please select start and end dates", Toast.LENGTH_SHORT).show();
                return;
            }

            if (startDate.isAfter(endDate)) {
                Toast.makeText(getContext(), "Start date must be before end date", Toast.LENGTH_SHORT).show();
                return;
            }

            // Get current user's Firebase UID
            String firebaseUid = firebaseAuth.getCurrentUser().getUid();

            // Create repeating task
            RepeatingTask task = new RepeatingTask(name, selectedCategory.getId(), firebaseUid, description,
                    difficulty, importance, executionTime, interval, unit, startDate, endDate);

            taskId = taskService.createRepeatingTask(task);
        } else {
            // Get current user's Firebase UID
            String firebaseUid = firebaseAuth.getCurrentUser().getUid();

            // Create one-time task
            OneTimeTask task = new OneTimeTask(name, selectedCategory.getId(), firebaseUid, description,
                    difficulty, importance, executionTime);

            taskId = taskService.createOneTimeTask(task);
        }

        if (taskId > 0) {
            Toast.makeText(getContext(), "Task created successfully", Toast.LENGTH_SHORT).show();
            ((TaskManagementActivity) getActivity()).finishActivity();
        } else {
            Toast.makeText(getContext(), "Failed to create task", Toast.LENGTH_SHORT).show();
        }
    }
}
