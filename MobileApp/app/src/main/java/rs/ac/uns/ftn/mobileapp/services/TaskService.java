package rs.ac.uns.ftn.mobileapp.services;

import android.content.Context;

import java.time.LocalDate;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.OneTimeTask;
import rs.ac.uns.ftn.mobileapp.models.RepeatingTask;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.models.TaskOccurrence;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.repositories.TaskOccurrenceRepository;
import rs.ac.uns.ftn.mobileapp.repositories.TaskRepository;

/**
 * Service layer for Task-related business logic.
 * This layer sits between UI (Fragments/Activities) and Repository (Database).
 */
public class TaskService {
    private TaskRepository taskRepository;
    private TaskOccurrenceRepository occurrenceRepository;
    private FirestoreUserRepository firestoreUserRepository;
    private AllianceMissionService allianceMissionService;

    public TaskService(Context context) {
        this.taskRepository = new TaskRepository(context);
        this.occurrenceRepository = new TaskOccurrenceRepository(context);
        this.firestoreUserRepository = new FirestoreUserRepository();
        this.allianceMissionService = new AllianceMissionService();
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

        long taskId = taskRepository.insert(task);
        if (taskId > 0) {
            // Fetch user to get current level for etapa tracking
            firestoreUserRepository.getUserByFirebaseUid(task.getFirebaseUid(), new FirestoreUserRepository.OnUserFetchedListener() {
                @Override
                public void onSuccess(User user) {
                    // Create a single occurrence for today with user level
                    TaskOccurrence occurrence = new TaskOccurrence((int) taskId, LocalDate.now());
                    occurrence.setUserLevelWhenCreated(user.getLevel()); // Set user level for etapa tracking
                    occurrenceRepository.insert(occurrence);
                }

                @Override
                public void onFailure(Exception e) {
                    android.util.Log.e("TaskService", "Failed to fetch user for level tracking, using default level 1", e);
                    // Fallback: use default level 1
                    TaskOccurrence occurrence = new TaskOccurrence((int) taskId, LocalDate.now());
                    occurrence.setUserLevelWhenCreated(1);
                    occurrenceRepository.insert(occurrence);
                }
            });
        }

        return taskId;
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

        long taskId = taskRepository.insert(task);
        if (taskId > 0) {
            // Fetch user to get current level for etapa tracking
            firestoreUserRepository.getUserByFirebaseUid(task.getFirebaseUid(), new FirestoreUserRepository.OnUserFetchedListener() {
                @Override
                public void onSuccess(User user) {
                    // Generate occurrences for the repeating task with user level
                    generateOccurrences((int) taskId, task, user.getLevel());
                }

                @Override
                public void onFailure(Exception e) {
                    android.util.Log.e("TaskService", "Failed to fetch user for level tracking, using default level 1", e);
                    // Fallback: use default level 1
                    generateOccurrences((int) taskId, task, 1);
                }
            });
        }

        return taskId;
    }

    /**
     * Generate TaskOccurrence records for a repeating task
     * @param taskId Task ID
     * @param task RepeatingTask
     * @param userLevel User's current level (for etapa tracking)
     */
    private void generateOccurrences(int taskId, RepeatingTask task, int userLevel) {
        LocalDate currentDate = task.getStartDate();
        LocalDate endDate = task.getEndDate();
        int interval = task.getRepeatInterval();

        int count = 0;
        while (!currentDate.isAfter(endDate)) {
            TaskOccurrence occurrence = new TaskOccurrence(taskId, currentDate);
            occurrence.setUserLevelWhenCreated(userLevel); // Set user level for etapa tracking
            occurrenceRepository.insert(occurrence);
            count++;
            android.util.Log.d("TaskService", "Created occurrence #" + count + " for date: " + currentDate);

            // Calculate next occurrence date based on repeat unit
            switch (task.getRepeatUnit()) {
                case DAY:
                    currentDate = currentDate.plusDays(interval);
                    break;
                case WEEK:
                    currentDate = currentDate.plusWeeks(interval);
                    break;
                case MONTH:
                    currentDate = currentDate.plusMonths(interval);
                    break;
            }
        }
        android.util.Log.d("TaskService", "Total occurrences created: " + count + " for task ID: " + taskId);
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
     * Delete a task from a specific date onwards
     *
     * Rules for ONE-TIME tasks:
     * - Cannot delete if status is DONE/NOT_DONE/CANCELED
     * - Can delete if status is ACTIVE or PAUSED
     *
     * Rules for REPEATING tasks:
     * - Deletes occurrences from fromDate onwards that are ACTIVE or PAUSED
     * - Keeps ALL occurrences before fromDate (any status)
     * - Keeps ALL occurrences with status DONE/NOT_DONE/CANCELED (past or future)
     * - If no occurrences remain, deletes the task itself
     * - If occurrences remain (past completed ones), keeps the task
     *
     * @param id Task ID to delete
     * @param fromDate Reference date (occurrences from this date onwards will be deleted if ACTIVE/PAUSED)
     * @return Number of rows affected, or -1 if cannot delete (protected status)
     */
    public int deleteTask(int id, LocalDate fromDate) {
        Task task = taskRepository.getById(id);
        if (task == null) {
            return 0; // Task not found
        }

        if (task instanceof OneTimeTask) {
            // For one-time task, check if occurrence has protected status
            List<TaskOccurrence> occurrences = occurrenceRepository.getByTaskId(id);
            if (occurrences.isEmpty()) {
                // No occurrences, just delete the task
                return taskRepository.delete(id);
            }

            TaskOccurrence occurrence = occurrences.get(0);

            // Cannot delete if status is DONE, NOT_DONE, or CANCELED
            if (occurrence.getStatus() == TaskStatus.DONE ||
                occurrence.getStatus() == TaskStatus.NOT_DONE ||
                occurrence.getStatus() == TaskStatus.CANCELED) {
                // Cannot delete - occurrence is completed/missed/canceled
                return -1;
            }

            // Occurrence can be deleted
            occurrenceRepository.deleteByTaskId(id);
            return taskRepository.delete(id);

        } else if (task instanceof RepeatingTask) {
            // For repeating task, delete occurrences from fromDate onwards that are ACTIVE or PAUSED
            // Keeps all completed (DONE/NOT_DONE/CANCELED) occurrences and all before fromDate
            int deletedOccurrences = occurrenceRepository.deleteDeletableOccurrencesByTaskId(id, fromDate);

            // Check if there are any remaining occurrences
            List<TaskOccurrence> remainingOccurrences = occurrenceRepository.getByTaskId(id);
            if (remainingOccurrences.isEmpty()) {
                // No remaining occurrences, delete the task
                return taskRepository.delete(id);
            }

            // Task still has some occurrences (completed ones or past ones), keep the task
            return deletedOccurrences;
        }

        return 0;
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
    public List<Task> getTasksByUserId(String userId) {
        return taskRepository.getByFirebaseUid(userId);
    }

    /**
     * Update occurrence status
     * @param occurrenceId Occurrence ID
     * @param status New status
     * @return Number of rows affected
     */
    public int updateOccurrenceStatus(int occurrenceId, TaskStatus status) {
        return occurrenceRepository.updateStatus(occurrenceId, status);
    }

    /**
     * Update occurrence status and update user's task streak if marking as DONE
     * @param occurrenceId Occurrence ID
     * @param status New status
     * @param firebaseUid User's Firebase UID (required for streak update)
     */
    public int updateOccurrenceStatusAndStreak(int occurrenceId, TaskStatus status, String firebaseUid) {
        // Update the occurrence status
        int result = occurrenceRepository.updateStatus(occurrenceId, status);

        if (result > 0 && status == TaskStatus.DONE) {
            // If successfully marked as DONE, update user's task streak
            updateUserTaskStreak(firebaseUid);

            // Track for special mission (if user is in alliance with active mission)
            trackTaskCompletionForSpecialMission(occurrenceId, firebaseUid);
        }

        return result;
    }

    /**
     * Updates user's task streak in Firestore when a task is completed
     * @param firebaseUid User's Firebase UID
     */
    private void updateUserTaskStreak(String firebaseUid) {
        // Fetch user from Firestore
        firestoreUserRepository.getUserByFirebaseUid(firebaseUid, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                // Update the streak using User's built-in logic
                user.updateTaskStreak();

                // Save updated streak back to Firestore
                firestoreUserRepository.updateUserTaskStreak(
                        firebaseUid,
                        user.getCurrentTaskStreak(),
                        user.getLongestTaskStreak(),
                        user.getLastTaskCompletedDate(),
                        new FirestoreUserRepository.OnUserUpdatedListener() {
                            @Override
                            public void onSuccess() {
                                android.util.Log.d("TaskService", "Task streak updated successfully - Current: " + user.getCurrentTaskStreak() + ", Longest: " + user.getLongestTaskStreak());
                            }

                            @Override
                            public void onFailure(Exception e) {
                                android.util.Log.e("TaskService", "Failed to update task streak", e);
                            }
                        }
                );
            }

            @Override
            public void onFailure(Exception e) {
                android.util.Log.e("TaskService", "Failed to fetch user for streak update", e);
            }
        });
    }

    /**
     * Tracks task completion for special alliance mission (if active)
     * @param occurrenceId Occurrence ID
     * @param firebaseUid User's Firebase UID
     */
    private void trackTaskCompletionForSpecialMission(int occurrenceId, String firebaseUid) {
        // Get task info from occurrence
        TaskOccurrence occurrence = occurrenceRepository.getById(occurrenceId);
        if (occurrence == null) return;

        Task task = taskRepository.getById(occurrence.getTaskId());
        if (task == null) return;

        // Fetch user to get alliance info
        firestoreUserRepository.getUserByFirebaseUid(firebaseUid, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                if (user.getAllianceId() == null || user.getAllianceId().isEmpty()) {
                    // User not in alliance, skip
                    return;
                }

                // Check if alliance has active mission
                allianceMissionService.getActiveMission(user.getAllianceId(), new AllianceMissionService.OnMissionFetchedListener() {
                    @Override
                    public void onSuccess(AllianceMission mission) {
                        if (mission == null || !mission.isActive()) {
                            // No active mission, skip
                            return;
                        }

                        // Track task completion
                        allianceMissionService.trackTaskCompleted(
                                firebaseUid,
                                mission.getFirebaseUid(),
                                task.getDifficulty(),
                                task.getImportance(),
                                new AllianceMissionService.OnProgressUpdatedListener() {
                                    @Override
                                    public void onSuccess(int damageDealt) {
                                        if (damageDealt > 0) {
                                            android.util.Log.d("TaskService", "Special mission: Task completion dealt " + damageDealt + " damage");
                                        }
                                    }

                                    @Override
                                    public void onFailure(Exception e) {
                                        android.util.Log.e("TaskService", "Failed to track task for special mission", e);
                                    }
                                }
                        );
                    }

                    @Override
                    public void onFailure(Exception e) {
                        android.util.Log.e("TaskService", "Failed to check for active mission", e);
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                android.util.Log.e("TaskService", "Failed to fetch user for mission tracking", e);
            }
        });
    }

    /**
     * Get all occurrences for a specific date
     * @param date Date to get occurrences for
     * @return List of TaskOccurrence for the date
     */
    public List<TaskOccurrence> getOccurrencesByDate(LocalDate date) {
        return occurrenceRepository.getByDate(date);
    }

    /**
     * Get all occurrences for a specific task
     * @param taskId Task ID
     * @return List of TaskOccurrence for the task
     */
    public List<TaskOccurrence> getOccurrencesByTaskId(int taskId) {
        return occurrenceRepository.getByTaskId(taskId);
    }

    /**
     * Get occurrence by ID
     * @param occurrenceId Occurrence ID
     * @return TaskOccurrence or null if not found
     */
    public TaskOccurrence getOccurrenceById(int occurrenceId) {
        return occurrenceRepository.getById(occurrenceId);
    }

    /**
     * Check if occurrence is older than 3 days and auto-mark as NOT_DONE if still ACTIVE
     * @param occurrence TaskOccurrence to check
     * @return true if was auto-marked, false otherwise
     */
    public boolean autoMarkOldOccurrence(TaskOccurrence occurrence) {
        LocalDate today = LocalDate.now();
        LocalDate occurrenceDate = occurrence.getOccurrenceDate();

        // Calculate days difference
        long daysDifference = java.time.temporal.ChronoUnit.DAYS.between(occurrenceDate, today);

        // If more than 3 days old and still ACTIVE, mark as NOT_DONE
        if (daysDifference > 3 && occurrence.getStatus() == TaskStatus.ACTIVE) {
            occurrenceRepository.updateStatus(occurrence.getOccurrenceId(), TaskStatus.NOT_DONE);
            occurrence.setStatus(TaskStatus.NOT_DONE);
            android.util.Log.d("TaskService", "Auto-marked occurrence " + occurrence.getOccurrenceId() + " as NOT_DONE (age: " + daysDifference + " days)");
            return true;
        }

        return false;
    }

    /**
     * Check and auto-mark all old active occurrences as NOT_DONE
     * Should be called when loading occurrences
     * @param occurrences List of occurrences to check
     */
    public void autoMarkOldOccurrences(List<TaskOccurrence> occurrences) {
        for (TaskOccurrence occurrence : occurrences) {
            autoMarkOldOccurrence(occurrence);
        }
    }

    /**
     * Calculate total XP earned by a user from completed occurrences
     * @param firebaseUid Firebase UID of the user
     * @return Total XP from completed task occurrences
     */
    public int calculateTotalXP(String firebaseUid) {
        // Get all completed occurrences
        List<TaskOccurrence> completedOccurrences = occurrenceRepository.getByStatus(TaskStatus.DONE);
        int totalXP = 0;

        // Filter by user and sum XP
        for (TaskOccurrence occurrence : completedOccurrences) {
            Task task = taskRepository.getById(occurrence.getTaskId());
            if (task != null && task.getFirebaseUid().equals(firebaseUid)) {
                totalXP += task.getTotalXP();
            }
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

        if (task.getFirebaseUid() == null || task.getFirebaseUid().trim().isEmpty()) {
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
