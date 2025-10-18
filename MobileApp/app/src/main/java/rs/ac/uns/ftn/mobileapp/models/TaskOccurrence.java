package rs.ac.uns.ftn.mobileapp.models;

import java.time.LocalDate;
import java.time.LocalDateTime;

import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;

public class TaskOccurrence {
    private int occurrenceId;
    private int taskId;
    private LocalDate occurrenceDate;
    private TaskStatus status;
    private LocalDateTime completedAt;
    private boolean isIncludedInUserXp; // Da li je task uračunat u XP (prošao quota check)
    private int userLevelWhenCreated; // User level kada je task kreiran (za etapu)

    // Reference to the parent task (for easy access to task details)
    private Task task;

    public TaskOccurrence(int taskId, LocalDate occurrenceDate) {
        this.taskId = taskId;
        this.occurrenceDate = occurrenceDate;
        this.status = TaskStatus.ACTIVE;
        this.completedAt = null;
        this.isIncludedInUserXp = false; // Default false
        this.userLevelWhenCreated = 1; // Default level 1 (biće setovan kasnije)
    }

    public TaskOccurrence(int taskId, LocalDate occurrenceDate, TaskStatus status) {
        this.taskId = taskId;
        this.occurrenceDate = occurrenceDate;
        this.status = status;
        this.completedAt = null;
        this.isIncludedInUserXp = false; // Default false
        this.userLevelWhenCreated = 1; // Default level 1 (biće setovan kasnije)
    }

    public int getOccurrenceId() {
        return occurrenceId;
    }

    public void setOccurrenceId(int occurrenceId) {
        this.occurrenceId = occurrenceId;
    }

    public int getTaskId() {
        return taskId;
    }

    public void setTaskId(int taskId) {
        this.taskId = taskId;
    }

    public LocalDate getOccurrenceDate() {
        return occurrenceDate;
    }

    public void setOccurrenceDate(LocalDate occurrenceDate) {
        this.occurrenceDate = occurrenceDate;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public boolean isIncludedInUserXp() {
        return isIncludedInUserXp;
    }

    public void setIncludedInUserXp(boolean includedInUserXp) {
        isIncludedInUserXp = includedInUserXp;
    }

    public int getUserLevelWhenCreated() {
        return userLevelWhenCreated;
    }

    public void setUserLevelWhenCreated(int userLevelWhenCreated) {
        this.userLevelWhenCreated = userLevelWhenCreated;
    }

    public Task getTask() {
        return task;
    }

    public void setTask(Task task) {
        this.task = task;
    }
}
