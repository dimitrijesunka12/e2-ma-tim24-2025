package rs.ac.uns.ftn.mobileapp.models;

import java.time.LocalDate;
import java.time.LocalTime;

import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;

public abstract class Task {
    protected int id;
    protected int categoryId;
    protected String firebaseUid;  // Changed from userId (int)

    protected String name;
    protected String description;
    protected TaskDifficulty difficulty;
    protected TaskImportance importance;
    protected int totalXP;
    protected LocalTime executionTime;
    protected LocalDate deletedDate;  // Date when task was logically deleted

    public Task(String name, int categoryId, String firebaseUid, String description,
                TaskDifficulty difficulty, TaskImportance importance,
                LocalTime executionTime) {
        this.name = name;
        this.description = description;
        this.categoryId = categoryId;
        this.firebaseUid = firebaseUid;
        this.difficulty = difficulty;
        this.importance = importance;
        this.totalXP = difficulty.getXp() + importance.getXp();
        this.executionTime = executionTime;
    }

    public String getFirebaseUid() {
        return firebaseUid;
    }

    public void setFirebaseUid(String firebaseUid) {
        this.firebaseUid = firebaseUid;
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

    public LocalDate getDeletedDate() {
        return deletedDate;
    }

    public void setDeletedDate(LocalDate deletedDate) {
        this.deletedDate = deletedDate;
    }
}
