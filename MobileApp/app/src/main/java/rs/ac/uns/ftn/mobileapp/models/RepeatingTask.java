package rs.ac.uns.ftn.mobileapp.models;

import java.time.LocalDate;
import java.time.LocalTime;

import rs.ac.uns.ftn.mobileapp.enums.RepeatUnit;
import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;

public class RepeatingTask extends Task {
    private int repeatInterval;
    private RepeatUnit repeatUnit;
    private LocalDate startDate;
    private LocalDate endDate;

    public RepeatingTask(String name, int categoryId, String firebaseUid, String description,
                         TaskDifficulty difficulty, TaskImportance importance,
                         LocalTime executionTime, int repeatInterval, RepeatUnit repeatUnit,
                         LocalDate startDate, LocalDate endDate) {
        super(name, categoryId, firebaseUid, description, difficulty, importance, executionTime);
        this.repeatInterval = repeatInterval;
        this.repeatUnit = repeatUnit;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public int getRepeatInterval() {
        return repeatInterval;
    }

    public void setRepeatInterval(int repeatInterval) {
        this.repeatInterval = repeatInterval;
    }

    public RepeatUnit getRepeatUnit() {
        return repeatUnit;
    }

    public void setRepeatUnit(RepeatUnit repeatUnit) {
        this.repeatUnit = repeatUnit;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
}
