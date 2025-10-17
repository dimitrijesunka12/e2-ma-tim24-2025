package rs.ac.uns.ftn.mobileapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CalendarView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.TaskOccurrenceAdapter;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.models.TaskOccurrence;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;
import rs.ac.uns.ftn.mobileapp.services.TaskService;

public class CalendarActivity extends AppCompatActivity {

    private CalendarView calendarView;
    private RecyclerView recyclerViewTasks;
    private TextView textSelectedDate, textNoTasks;
    private TaskOccurrenceAdapter adapter;

    private TaskService taskService;
    private CategoryService categoryService;
    private FirebaseAuth firebaseAuth;

    private LocalDate selectedDate;
    private List<Category> categories;
    private String currentUserFirebaseUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        // Initialize services
        taskService = new TaskService(this);
        categoryService = new CategoryService(this);
        firebaseAuth = FirebaseAuth.getInstance();
        currentUserFirebaseUid = firebaseAuth.getCurrentUser().getUid();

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
        adapter = new TaskOccurrenceAdapter(new ArrayList<>(), new ArrayList<>(), categories, this::showOccurrenceDetails);
        recyclerViewTasks.setAdapter(adapter);
    }

    private void updateSelectedDateText() {
        textSelectedDate.setText("Tasks for " + selectedDate.toString() + ":");
    }

    private void loadTasksForDate(LocalDate date) {
        // Get all occurrences for the selected date
        List<TaskOccurrence> occurrences = taskService.getOccurrencesByDate(date);

        // Auto-mark old occurrences
        taskService.autoMarkOldOccurrences(occurrences);

        // Get the tasks for each occurrence and filter
        List<TaskOccurrence> filteredOccurrences = new ArrayList<>();
        List<Task> tasksForDate = new ArrayList<>();

        for (TaskOccurrence occurrence : occurrences) {
            Task task = taskService.getTaskById(occurrence.getTaskId());
            if (task != null && task.getFirebaseUid().equals(currentUserFirebaseUid)) {
                // Check if task is deleted and filter accordingly
                if (task.getDeletedDate() != null) {
                    // For deleted tasks, only show occurrences before deletedDate
                    if (!date.isBefore(task.getDeletedDate())) {
                        continue; // Skip this occurrence
                    }
                }
                filteredOccurrences.add(occurrence);
                tasksForDate.add(task);
            }
        }

        // Update UI
        if (filteredOccurrences.isEmpty()) {
            recyclerViewTasks.setVisibility(View.GONE);
            textNoTasks.setVisibility(View.VISIBLE);
        } else {
            recyclerViewTasks.setVisibility(View.VISIBLE);
            textNoTasks.setVisibility(View.GONE);
            adapter.updateOccurrences(filteredOccurrences, tasksForDate);
        }
    }

    private void showOccurrenceDetails(TaskOccurrence occurrence) {
        // Navigate to TaskOccurrenceDetailActivity
        Intent intent = new Intent(this, TaskOccurrenceDetailActivity.class);
        intent.putExtra("OCCURRENCE_ID", occurrence.getOccurrenceId());
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload tasks when returning from detail activity (in case status changed)
        loadTasksForDate(selectedDate);
    }
}
