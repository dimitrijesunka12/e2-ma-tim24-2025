package rs.ac.uns.ftn.mobileapp.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.activities.TaskDetailActivity;
import rs.ac.uns.ftn.mobileapp.adapters.TaskCalendarAdapter;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.OneTimeTask;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;
import rs.ac.uns.ftn.mobileapp.services.TaskService;

public class OneTimeTasksFragment extends Fragment {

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
        List<Task> oneTimeTasks = new ArrayList<>();

        // Filter: Show only current and future tasks (not DONE or CANCELED)
        for (Task task : allTasks) {
            if (task instanceof OneTimeTask) {
                TaskStatus status = task.getStatus();
                // Include only ACTIVE, NOT_DONE, and PAUSED tasks
                if (status == TaskStatus.ACTIVE || status == TaskStatus.NOT_DONE || status == TaskStatus.PAUSED) {
                    oneTimeTasks.add(task);
                }
            }
        }

        if (oneTimeTasks.isEmpty()) {
            recyclerViewTasks.setVisibility(View.GONE);
            textNoTasks.setVisibility(View.VISIBLE);
            textNoTasks.setText("No current one-time tasks");
        } else {
            recyclerViewTasks.setVisibility(View.VISIBLE);
            textNoTasks.setVisibility(View.GONE);
            adapter.updateTasks(oneTimeTasks);
        }
    }

    private void showTaskDetails(Task task) {
        // Navigate to TaskDetailActivity
        Intent intent = new Intent(getContext(), TaskDetailActivity.class);
        intent.putExtra("TASK_ID", task.getId());
        startActivity(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTasks();
    }
}
