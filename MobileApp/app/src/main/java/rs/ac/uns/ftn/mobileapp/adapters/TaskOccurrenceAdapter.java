package rs.ac.uns.ftn.mobileapp.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.format.DateTimeFormatter;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.Category;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.models.TaskOccurrence;

public class TaskOccurrenceAdapter extends RecyclerView.Adapter<TaskOccurrenceAdapter.OccurrenceViewHolder> {

    private List<TaskOccurrence> occurrences;
    private List<Task> tasks;
    private List<Category> categories;
    private OnOccurrenceClickListener listener;

    public interface OnOccurrenceClickListener {
        void onOccurrenceClick(TaskOccurrence occurrence);
    }

    public TaskOccurrenceAdapter(List<TaskOccurrence> occurrences, List<Task> tasks, List<Category> categories, OnOccurrenceClickListener listener) {
        this.occurrences = occurrences;
        this.tasks = tasks;
        this.categories = categories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public OccurrenceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task_occurrence, parent, false);
        return new OccurrenceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OccurrenceViewHolder holder, int position) {
        TaskOccurrence occurrence = occurrences.get(position);
        Task task = getTaskForOccurrence(occurrence);
        Category category = task != null ? getCategoryForTask(task) : null;
        holder.bind(occurrence, task, category, listener);
    }

    @Override
    public int getItemCount() {
        return occurrences.size();
    }

    private Task getTaskForOccurrence(TaskOccurrence occurrence) {
        for (Task task : tasks) {
            if (task.getId() == occurrence.getTaskId()) {
                return task;
            }
        }
        return null;
    }

    private Category getCategoryForTask(Task task) {
        for (Category category : categories) {
            if (category.getId() == task.getCategoryId()) {
                return category;
            }
        }
        return null;
    }

    public void updateOccurrences(List<TaskOccurrence> newOccurrences, List<Task> newTasks) {
        this.occurrences = newOccurrences;
        this.tasks = newTasks;
        notifyDataSetChanged();
    }

    static class OccurrenceViewHolder extends RecyclerView.ViewHolder {
        private View colorIndicator;
        private TextView textTaskName, textOccurrenceDate, textExecutionTime, textStatus, textTotalXP;

        public OccurrenceViewHolder(@NonNull View itemView) {
            super(itemView);
            colorIndicator = itemView.findViewById(R.id.color_indicator);
            textTaskName = itemView.findViewById(R.id.text_task_name);
            textOccurrenceDate = itemView.findViewById(R.id.text_occurrence_date);
            textExecutionTime = itemView.findViewById(R.id.text_execution_time);
            textStatus = itemView.findViewById(R.id.text_status);
            textTotalXP = itemView.findViewById(R.id.text_total_xp);
        }

        public void bind(TaskOccurrence occurrence, Task task, Category category, OnOccurrenceClickListener listener) {
            if (task == null) {
                textTaskName.setText("Unknown Task");
                textExecutionTime.setText("");
                textTotalXP.setText("");
                return;
            }

            textTaskName.setText(task.getName());

            // Format and display occurrence date
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            textOccurrenceDate.setText("Date: " + occurrence.getOccurrenceDate().format(dateFormatter));

            // Display execution time
            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
            textExecutionTime.setText("Time: " + task.getExecutionTime().format(timeFormatter));

            // Display status with appropriate color
            textStatus.setText(occurrence.getStatus().name());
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
            textStatus.setBackgroundColor(statusColor);

            // Display total XP
            textTotalXP.setText("XP: " + task.getTotalXP());

            // Set category color
            if (category != null) {
                try {
                    colorIndicator.setBackgroundColor(Color.parseColor(category.getColour()));
                } catch (Exception e) {
                    colorIndicator.setBackgroundColor(Color.GRAY);
                }
            } else {
                colorIndicator.setBackgroundColor(Color.GRAY);
            }

            // Set click listener
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOccurrenceClick(occurrence);
                }
            });
        }
    }
}
