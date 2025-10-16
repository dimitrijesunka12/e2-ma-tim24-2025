package rs.ac.uns.ftn.mobileapp.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.TaskCalendarAdapter;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.RepeatingTask;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;
import rs.ac.uns.ftn.mobileapp.services.TaskService;

public class RepeatingTasksFragment extends Fragment {

    private RecyclerView recyclerViewTasks;
    private TextView textNoTasks;
    private TaskCalendarAdapter adapter;

    private TaskService taskService;
    private CategoryService categoryService;
    private List<Category> categories;

    private static final int USER_ID = 1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_task_list, container, false);

        recyclerViewTasks = view.findViewById(R.id.recycler_view_tasks);
        textNoTasks = view.findViewById(R.id.text_no_tasks);

        taskService = new TaskService(getContext());
        categoryService = new CategoryService(getContext());

        categories = categoryService.getAllCategories();

        setupRecyclerView();
        loadTasks();

        return view;
    }

    private void setupRecyclerView() {
        recyclerViewTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TaskCalendarAdapter(new ArrayList<>(), categories, this::showTaskDetails);
        recyclerViewTasks.setAdapter(adapter);
    }

    private void loadTasks() {
        List<Task> allTasks = taskService.getTasksByUserId(USER_ID);
        List<Task> repeatingTasks = new ArrayList<>();

        for (Task task : allTasks) {
            if (task instanceof RepeatingTask) {
                repeatingTasks.add(task);
            }
        }

        if (repeatingTasks.isEmpty()) {
            recyclerViewTasks.setVisibility(View.GONE);
            textNoTasks.setVisibility(View.VISIBLE);
            textNoTasks.setText("No repeating tasks");
        } else {
            recyclerViewTasks.setVisibility(View.VISIBLE);
            textNoTasks.setVisibility(View.GONE);
            adapter.updateTasks(repeatingTasks);
        }
    }

    private void showTaskDetails(Task task) {
        Category category = null;
        for (Category cat : categories) {
            if (cat.getId() == task.getCategoryId()) {
                category = cat;
                break;
            }
        }

        RepeatingTask repeatingTask = (RepeatingTask) task;

        StringBuilder message = new StringBuilder();
        message.append("Name: ").append(task.getName()).append("\n\n");
        message.append("Category: ").append(category != null ? category.getName() : "Unknown").append("\n\n");
        message.append("Description: ").append(task.getDescription() != null ? task.getDescription() : "No description").append("\n\n");
        message.append("Difficulty: ").append(task.getDifficulty().name()).append(" (").append(task.getDifficulty().getXp()).append(" XP)\n\n");
        message.append("Importance: ").append(task.getImportance().name()).append(" (").append(task.getImportance().getXp()).append(" XP)\n\n");
        message.append("Total XP: ").append(task.getTotalXP()).append("\n\n");
        message.append("Execution Time: ").append(task.getExecutionTime().toString()).append("\n\n");
        message.append("Status: ").append(task.isCompleted() ? "Completed" : "Pending");
        message.append("\n\nType: Repeating Task");
        message.append("\nRepeats: Every ").append(repeatingTask.getRepeatInterval())
                .append(" ").append(repeatingTask.getRepeatUnit().getDisplayName());
        message.append("\nFrom: ").append(repeatingTask.getStartDate());
        message.append("\nTo: ").append(repeatingTask.getEndDate());

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Task Details");
        builder.setMessage(message.toString());

        builder.setPositiveButton("Mark as Done", (dialog, which) -> {
            Toast.makeText(getContext(), "Done functionality - To be implemented in section 2.4", Toast.LENGTH_SHORT).show();
        });

        builder.setNeutralButton("Pause", (dialog, which) -> {
            Toast.makeText(getContext(), "Pause functionality - To be implemented in section 2.4", Toast.LENGTH_SHORT).show();
        });

        builder.setNegativeButton("Cancel Task", (dialog, which) -> {
            Toast.makeText(getContext(), "Cancel functionality - To be implemented in section 2.4", Toast.LENGTH_SHORT).show();
        });

        builder.create().show();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTasks();
    }
}
