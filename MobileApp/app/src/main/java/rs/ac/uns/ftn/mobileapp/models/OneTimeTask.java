package rs.ac.uns.ftn.mobileapp.models;

import java.time.LocalTime;

import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;

public class OneTimeTask extends Task {

    public OneTimeTask(String name, int categoryId, String firebaseUid, String description,
                       TaskDifficulty difficulty, TaskImportance importance,
                       LocalTime executionTime) {
        super(name, categoryId, firebaseUid, description, difficulty, importance, executionTime);
    }
}
