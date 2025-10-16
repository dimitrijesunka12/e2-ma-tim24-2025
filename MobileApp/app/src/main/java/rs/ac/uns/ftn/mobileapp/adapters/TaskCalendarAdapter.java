package rs.ac.uns.ftn.mobileapp.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.Task;

public class TaskCalendarAdapter extends RecyclerView.Adapter<TaskCalendarAdapter.TaskViewHolder> {

    private List<Task> tasks;
    private List<Category> categories;
    private OnTaskClickListener listener;

    public interface OnTaskClickListener {
        void onTaskClick(Task task);
    }

    public TaskCalendarAdapter(List<Task> tasks, List<Category> categories, OnTaskClickListener listener) {
        this.tasks = tasks;
        this.categories = categories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task_calendar, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = tasks.get(position);
        holder.bind(task, getCategoryForTask(task), listener);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    private Category getCategoryForTask(Task task) {
        for (Category category : categories) {
            if (category.getId() == task.getCategoryId()) {
                return category;
            }
        }
        return null;
    }

    public void updateTasks(List<Task> newTasks) {
        this.tasks = newTasks;
        notifyDataSetChanged();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        private View colorIndicator;
        private TextView textTaskName, textExecutionTime, textDifficultyImportance, textTotalXP;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            colorIndicator = itemView.findViewById(R.id.color_indicator);
            textTaskName = itemView.findViewById(R.id.text_task_name);
            textExecutionTime = itemView.findViewById(R.id.text_execution_time);
            textDifficultyImportance = itemView.findViewById(R.id.text_difficulty_importance);
            textTotalXP = itemView.findViewById(R.id.text_total_xp);
        }

        public void bind(Task task, Category category, OnTaskClickListener listener) {
            textTaskName.setText(task.getName());
            textExecutionTime.setText("Time: " + task.getExecutionTime().toString());
            textDifficultyImportance.setText("Difficulty: " + task.getDifficulty().name() +
                    " | Importance: " + task.getImportance().name());
            textTotalXP.setText("XP: " + task.getTotalXP());

            // Set category color
            if (category != null) {
                colorIndicator.setBackgroundColor(Color.parseColor(category.getColour()));
            }

            // Set click listener
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskClick(task);
                }
            });
        }
    }
}
