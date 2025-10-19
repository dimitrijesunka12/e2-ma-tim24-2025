package rs.ac.uns.ftn.mobileapp.services;

import android.content.Context;
import android.util.Log;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoField;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.enums.TaskDifficulty;
import rs.ac.uns.ftn.mobileapp.enums.TaskImportance;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.Task;
import rs.ac.uns.ftn.mobileapp.models.TaskOccurrence;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.repositories.TaskOccurrenceRepository;
import rs.ac.uns.ftn.mobileapp.repositories.TaskRepository;

/**
 * Service for managing XP rewards with daily/weekly/monthly quotas
 */
public class XPService {
    private static final String TAG = "XPService";

    private TaskOccurrenceRepository occurrenceRepository;
    private TaskRepository taskRepository;
    private FirestoreUserRepository userRepository;

    // Quota limits
    private static final int VERY_EASY_NORMAL_DAILY_LIMIT = 5;
    private static final int EASY_IMPORTANT_DAILY_LIMIT = 5;
    private static final int HARD_EXTREMELY_IMPORTANT_DAILY_LIMIT = 2;
    private static final int EXTREMELY_HARD_WEEKLY_LIMIT = 1;
    private static final int SPECIAL_MONTHLY_LIMIT = 1;

    public XPService(Context context) {
        this.occurrenceRepository = new TaskOccurrenceRepository(context);
        this.taskRepository = new TaskRepository(context);
        this.userRepository = new FirestoreUserRepository();
    }

    public interface OnXpAwardedListener {
        void onSuccess(int xpAwarded, boolean leveledUp);
        void onQuotaExceeded(String message);
        void onFailure(Exception e);
    }

    /**
     * Awards XP for a completed task, checking quotas first
     *
     * @param firebaseUid User's Firebase UID
     * @param taskId Task ID that was completed
     * @param occurrenceId Occurrence ID that was marked as DONE
     * @param listener Callback listener
     */
    public void
    awardXpForCompletedTask(String firebaseUid, int taskId, int occurrenceId, OnXpAwardedListener listener) {
        // Get task details
        Task task = taskRepository.getById(taskId);
        if (task == null) {
            listener.onFailure(new Exception("Task not found"));
            return;
        }

        // Get occurrence details
        TaskOccurrence occurrence = occurrenceRepository.getById(occurrenceId);
        if (occurrence == null) {
            listener.onFailure(new Exception("Occurrence not found"));
            return;
        }

        // Only award XP if status is DONE (not PAUSED or CANCELED)
        if (occurrence.getStatus() != TaskStatus.DONE) {
            listener.onFailure(new Exception("Task must be marked as DONE to earn XP"));
            return;
        }

        // Check if quota allows XP for this task
        checkQuota(firebaseUid, task, occurrence, new QuotaCheckListener() {
            @Override
            public void onAllowed() {
                // Quota OK, mark task as included in user XP
                occurrenceRepository.markAsIncludedInUserXp(occurrenceId, true);

                // Proceed with awarding XP
                awardXp(firebaseUid, task, listener);
            }

            @Override
            public void onExceeded(String message) {
                // Quota exceeded, ensure flag is false (should already be default false)
                occurrenceRepository.markAsIncludedInUserXp(occurrenceId, false);
                listener.onQuotaExceeded(message);
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    private interface QuotaCheckListener {
        void onAllowed();
        void onExceeded(String message);
        void onFailure(Exception e);
    }

    /**
     * Checks if the task completion is within quota limits
     */
    private void checkQuota(String firebaseUid, Task task, TaskOccurrence occurrence, QuotaCheckListener listener) {
        TaskDifficulty difficulty = task.getDifficulty();
        TaskImportance importance = task.getImportance();

        // Get current user to calculate XP based on their level
        userRepository.getUserByFirebaseUid(firebaseUid, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                // Check quotas based on difficulty and importance combinations
                if (difficulty == TaskDifficulty.VERY_EASY && importance == TaskImportance.NORMAL) {
                    // Max 5 per day
                    checkDailyQuota(firebaseUid, TaskDifficulty.VERY_EASY, TaskImportance.NORMAL, VERY_EASY_NORMAL_DAILY_LIMIT, listener);
                } else if (difficulty == TaskDifficulty.EASY && importance == TaskImportance.IMPORTANT) {
                    // Max 5 per day
                    checkDailyQuota(firebaseUid, TaskDifficulty.EASY, TaskImportance.IMPORTANT, EASY_IMPORTANT_DAILY_LIMIT, listener);
                } else if (difficulty == TaskDifficulty.HARD && importance == TaskImportance.EXTREMLY_IMPORTANT) {
                    // Max 2 per day
                    checkDailyQuota(firebaseUid, TaskDifficulty.HARD, TaskImportance.EXTREMLY_IMPORTANT, HARD_EXTREMELY_IMPORTANT_DAILY_LIMIT, listener);
                } else if (difficulty == TaskDifficulty.EXTREMELY_HARD) {
                    // Max 1 per week (any importance)
                    checkWeeklyQuota(firebaseUid, TaskDifficulty.EXTREMELY_HARD, EXTREMELY_HARD_WEEKLY_LIMIT, listener);
                } else if (importance == TaskImportance.SPECIAL) {
                    // Max 1 per month (any difficulty)
                    checkMonthlyQuota(firebaseUid, TaskImportance.SPECIAL, SPECIAL_MONTHLY_LIMIT, listener);
                } else {
                    // No quota restriction for this combination
                    listener.onAllowed();
                }
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }

    /**
     * Checks daily quota for a specific difficulty-importance combination
     */
    private void checkDailyQuota(String firebaseUid, TaskDifficulty difficulty, TaskImportance importance, int limit, QuotaCheckListener listener) {
        LocalDate today = LocalDate.now();
        int count = countCompletedTasks(firebaseUid, difficulty, importance, today, today);

        if (count > limit) {
            listener.onExceeded("Daily quota exceeded for " + difficulty.name() + " + " + importance.name() + " (" + count + "/" + limit + ")");
        } else {
            listener.onAllowed();
        }
    }

    /**
     * Checks weekly quota for a specific difficulty (any importance)
     */
    private void checkWeeklyQuota(String firebaseUid, TaskDifficulty difficulty, int limit, QuotaCheckListener listener) {
        LocalDate today = LocalDate.now();
        LocalDate startOfWeek = today.with(ChronoField.DAY_OF_WEEK, 1); // Monday
        int count = countCompletedTasks(firebaseUid, difficulty, null, startOfWeek, today);

        if (count > limit) {
            listener.onExceeded("Weekly quota exceeded for " + difficulty.name() + " (" + count + "/" + limit + ")");
        } else {
            listener.onAllowed();
        }
    }

    /**
     * Checks monthly quota for a specific importance (any difficulty)
     */
    private void checkMonthlyQuota(String firebaseUid, TaskImportance importance, int limit, QuotaCheckListener listener) {
        LocalDate today = LocalDate.now();
        LocalDate startOfMonth = today.withDayOfMonth(1);
        int count = countCompletedTasks(firebaseUid, null, importance, startOfMonth, today);

        if (count > limit) {
            listener.onExceeded("Monthly quota exceeded for " + importance.name() + " (" + count + "/" + limit + ")");
        } else {
            listener.onAllowed();
        }
    }

    /**
     * Counts completed tasks for a user in a date range with specific difficulty/importance
     *
     * NOTE: Uses completedAt date (when user finished the task), not occurrenceDate (scheduled date)
     * This is important because users can complete tasks up to 3 days after the scheduled date.
     *
     * @param firebaseUid User's Firebase UID
     * @param difficulty Task difficulty (null to ignore)
     * @param importance Task importance (null to ignore)
     * @param startDate Start date (inclusive)
     * @param endDate End date (inclusive)
     * @return Count of completed tasks matching criteria
     */
    private int countCompletedTasks(String firebaseUid, TaskDifficulty difficulty, TaskImportance importance, LocalDate startDate, LocalDate endDate) {
        List<TaskOccurrence> completedOccurrences = occurrenceRepository.getByStatus(TaskStatus.DONE);
        int count = 0;

        for (TaskOccurrence occurrence : completedOccurrences) {
            // Skip if no completedAt timestamp (shouldn't happen for DONE tasks, but safety check)
            if (occurrence.getCompletedAt() == null) {
                continue;
            }

            // Check if completion date is in date range (using completedAt, not occurrenceDate!)
            LocalDate completionDate = occurrence.getCompletedAt().toLocalDate();
            if (completionDate.isBefore(startDate) || completionDate.isAfter(endDate)) {
                continue;
            }

            // Get task for this occurrence
            Task task = taskRepository.getById(occurrence.getTaskId());
            if (task == null || !task.getFirebaseUid().equals(firebaseUid)) {
                continue;
            }

            // Check difficulty match (if specified)
            if (difficulty != null && task.getDifficulty() != difficulty) {
                continue;
            }

            // Check importance match (if specified)
            if (importance != null && task.getImportance() != importance) {
                continue;
            }

            count++;
        }

        return count;
    }

    /**
     * Awards XP to the user and updates their profile in Firebase
     */
    private void awardXp(String firebaseUid, Task task, OnXpAwardedListener listener) {
        // Get user from Firebase to calculate XP based on their level
        userRepository.getUserByFirebaseUid(firebaseUid, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                // Calculate XP for this task based on user's level
                int xpAwarded = LevelProgressionManager.calculateTaskXp(
                        task.getDifficulty(),
                        task.getImportance(),
                        user.getLevel()
                );

                // Add XP to user
                user.setExperiencePoints(user.getExperiencePoints() + xpAwarded);
                user.setCurrentLevelXp(user.getCurrentLevelXp() + xpAwarded);

                // Sačuvaj stari level pre provere level up-a
                int oldLevel = user.getLevel();

                // Check for level up
                User updatedUser = LevelProgressionManager.checkAndProcessLevelUp(user);
                boolean leveledUp = (updatedUser.getLevel() > oldLevel);

                // Update user in Firebase
                userRepository.updateUser(updatedUser, new FirestoreUserRepository.OnUserUpdatedListener() {
                    @Override
                    public void onSuccess() {
                        Log.d(TAG, "XP awarded: " + xpAwarded + " to user " + firebaseUid + (leveledUp ? " (LEVEL UP!)" : ""));
                        listener.onSuccess(xpAwarded, leveledUp);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        listener.onFailure(e);
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                listener.onFailure(e);
            }
        });
    }
}
