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

import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.activities.TaskOccurrenceDetailActivity;
import rs.ac.uns.ftn.mobileapp.adapters.TaskOccurrenceAdapter;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.OneTimeTask;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.models.TaskOccurrence;
import rs.ac.uns.ftn.mobileapp.services.CategoryService;
import rs.ac.uns.ftn.mobileapp.services.TaskService;

public class OneTimeTasksFragment extends Fragment {

    private RecyclerView recyclerViewTasks;
    private TextView textNoTasks;
    private TaskOccurrenceAdapter adapter;
    private TaskService taskService;
    private CategoryService categoryService;
    private List<Category> categories;
    private FirebaseAuth firebaseAuth;
    private static final int USER_ID = 1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_task_list, container, false);

        recyclerViewTasks = view.findViewById(R.id.recycler_view_tasks);
        textNoTasks = view.findViewById(R.id.text_no_tasks);

        taskService = new TaskService(getContext());
        categoryService = new CategoryService(getContext());
        firebaseAuth = FirebaseAuth.getInstance();
        categories = categoryService.getAllCategories();

        setupRecyclerView();
        loadTasks();

        return view;
    }

    private void setupRecyclerView() {
        recyclerViewTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TaskOccurrenceAdapter(new ArrayList<>(), new ArrayList<>(), categories, this::showOccurrenceDetails);
        recyclerViewTasks.setAdapter(adapter);
    }

    private void loadTasks() {
        String uid = firebaseAuth.getCurrentUser().getUid();
        List<Task> allTasks = taskService.getTasksByUserId(uid);
        List<Task> oneTimeTasks = new ArrayList<>();
        List<TaskOccurrence> occurrences = new ArrayList<>();

        // Filter: Show only one-time tasks that are not deleted
        for (Task task : allTasks) {
            if (task instanceof OneTimeTask) {
                // Include only tasks that haven't been deleted
                if (task.getDeletedDate() == null) {
                    oneTimeTasks.add(task);

                    // Get the single occurrence for this one-time task
                    List<TaskOccurrence> taskOccurrences = taskService.getOccurrencesByTaskId(task.getId());

                    // Auto-mark old occurrences
                    taskService.autoMarkOldOccurrences(taskOccurrences);

                    occurrences.addAll(taskOccurrences);
                }
            }
        }

        if (occurrences.isEmpty()) {
            recyclerViewTasks.setVisibility(View.GONE);
            textNoTasks.setVisibility(View.VISIBLE);
            textNoTasks.setText("No current one-time tasks");
        } else {
            recyclerViewTasks.setVisibility(View.VISIBLE);
            textNoTasks.setVisibility(View.GONE);
            adapter.updateOccurrences(occurrences, oneTimeTasks);
        }
    }

    private void showOccurrenceDetails(TaskOccurrence occurrence) {
        // Navigate to TaskOccurrenceDetailActivity
        Intent intent = new Intent(getContext(), TaskOccurrenceDetailActivity.class);
        intent.putExtra("OCCURRENCE_ID", occurrence.getOccurrenceId());
        startActivity(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTasks();
    }
}
