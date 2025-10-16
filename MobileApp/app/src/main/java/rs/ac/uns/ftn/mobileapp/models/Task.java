package rs.ac.uns.ftn.mobileapp.models;

import java.time.LocalTime;

import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;

public abstract class Task {
    protected int id;
    protected int categoryId;
    protected int userId;

    protected String name;
    protected String description;
    protected TaskDifficulty difficulty;
    protected TaskImportance importance;
    protected int totalXP;
    protected LocalTime executionTime;
    protected TaskStatus status;

    public Task(String name, int categoryId, int userId, String description,
                TaskDifficulty difficulty, TaskImportance importance,
                LocalTime executionTime) {
        this.name = name;
        this.description = description;
        this.categoryId = categoryId;
        this.userId = userId;
        this.difficulty = difficulty;
        this.importance = importance;
        this.totalXP = difficulty.getXp() + importance.getXp();
        this.executionTime = executionTime;
        this.status = TaskStatus.ACTIVE;  // Newly created tasks are automatically active
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TaskDifficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(TaskDifficulty difficulty) {
        this.difficulty = difficulty;
    }

    public TaskImportance getImportance() {
        return importance;
    }

    public void setImportance(TaskImportance importance) {
        this.importance = importance;
    }

    public int getTotalXP() {
        return totalXP;
    }

    public void setTotalXP(int totalXP) {
        this.totalXP = totalXP;
    }

    public LocalTime getExecutionTime() {
        return executionTime;
    }

    public void setExecutionTime(LocalTime executionTime) {
        this.executionTime = executionTime;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    // Backward compatibility helper methods
    public boolean isCompleted() {
        return status == TaskStatus.DONE;
    }

    public void setCompleted(boolean completed) {
        this.status = completed ? TaskStatus.DONE : TaskStatus.ACTIVE;
    }
}
