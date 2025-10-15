package rs.ac.uns.ftn.mobileapp.services;

import android.content.Context;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.models.OneTimeTask;
import rs.ac.uns.ftn.mobileapp.models.RepeatingTask;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.repositories.TaskRepository;

/**
 * Service layer for Task-related business logic.
 * This layer sits between UI (Fragments/Activities) and Repository (Database).
 */
public class TaskService {
    private TaskRepository taskRepository;

    public TaskService(Context context) {
        this.taskRepository = new TaskRepository(context);
    }

    /**
     * Create a new one-time task
     * @param task OneTimeTask to create
     * @return ID of created task, or -1 if failed
     */
    public long createOneTimeTask(OneTimeTask task) {
        // Business logic: Validate before creating
        if (!isValidTask(task)) {
            return -1;
        }

        return taskRepository.insert(task);
    }

    /**
     * Create a new repeating task
     * @param task RepeatingTask to create
     * @return ID of created task, or -1 if failed
     */
    public long createRepeatingTask(RepeatingTask task) {
        // Business logic: Validate before creating
        if (!isValidTask(task)) {
            return -1;
        }

        // Additional validation for repeating tasks
        if (task.getRepeatInterval() <= 0) {
            return -1;
        }

        if (task.getStartDate() == null || task.getEndDate() == null) {
            return -1;
        }

        if (task.getStartDate().isAfter(task.getEndDate())) {
            return -1; // Start date must be before end date
        }

        return taskRepository.insert(task);
    }

    /**
     * Update an existing task
     * @param task Task to update
     * @return Number of rows affected
     */
    public int updateTask(Task task) {
        if (!isValidTask(task)) {
            return 0;
        }

        return taskRepository.update(task);
    }

    /**
     * Delete a task
     * @param id Task ID to delete
     * @return Number of rows deleted
     */
    public int deleteTask(int id) {
        return taskRepository.delete(id);
    }

    /**
     * Get all tasks
     * @return List of all tasks
     */
    public List<Task> getAllTasks() {
        return taskRepository.getAll();
    }

    /**
     * Get task by ID
     * @param id Task ID
     * @return Task or null if not found
     */
    public Task getTaskById(int id) {
        return taskRepository.getById(id);
    }

    /**
     * Get all tasks for a specific user
     * @param userId User ID
     * @return List of tasks for the user
     */
    public List<Task> getTasksByUserId(int userId) {
        return taskRepository.getByUserId(userId);
    }

    /**
     * Get all tasks in a specific category
     * @param categoryId Category ID
     * @return List of tasks in the category
     */
    public List<Task> getTasksByCategoryId(int categoryId) {
        return taskRepository.getByCategoryId(categoryId);
    }

    /**
     * Get completed tasks for a user
     * @param userId User ID
     * @return List of completed tasks
     */
    public List<Task> getCompletedTasks(int userId) {
        return taskRepository.getCompletedTasksByUserId(userId);
    }

    /**
     * Get pending (not completed) tasks for a user
     * @param userId User ID
     * @return List of pending tasks
     */
    public List<Task> getPendingTasks(int userId) {
        return taskRepository.getPendingTasksByUserId(userId);
    }

    /**
     * Mark a task as completed
     * @param id Task ID
     * @return Number of rows affected
     */
    public int markTaskAsCompleted(int id) {
        return taskRepository.markAsCompleted(id);
    }

    /**
     * Calculate total XP earned by a user
     * @param userId User ID
     * @return Total XP from completed tasks
     */
    public int calculateTotalXP(int userId) {
        List<Task> completedTasks = getCompletedTasks(userId);
        int totalXP = 0;

        for (Task task : completedTasks) {
            totalXP += task.getTotalXP();
        }

        return totalXP;
    }

    /**
     * Validate task data
     * @param task Task to validate
     * @return true if valid, false otherwise
     */
    private boolean isValidTask(Task task) {
        if (task.getName() == null || task.getName().trim().isEmpty()) {
            return false;
        }

        if (task.getCategoryId() <= 0) {
            return false;
        }

        if (task.getUserId() <= 0) {
            return false;
        }

        if (task.getDifficulty() == null || task.getImportance() == null) {
            return false;
        }

        if (task.getExecutionTime() == null) {
            return false;
        }

        return true;
    }
}
