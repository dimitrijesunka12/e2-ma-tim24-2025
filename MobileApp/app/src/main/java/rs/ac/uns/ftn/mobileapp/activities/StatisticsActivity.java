package rs.ac.uns.ftn.mobileapp.activities;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.enums.TaskStatus;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.repositories.TaskOccurrenceRepository;

/**
 * Activity for displaying user statistics according to specification section 1.4
 *
 * Currently displays (directly from User model):
 * - Active days count (without interruption)
 * - Current task streak
 * - Longest task streak
 * - Total XP earned
 *
 * Future implementation (will query from database when Student 2 implements tasks/missions):
 * - Total tasks created/completed/incomplete/canceled
 * - Completed tasks by category
 * - Average task difficulty
 * - Missions started/completed
 */
public class StatisticsActivity extends AppCompatActivity {

    // UI Components
    private TextView activeDaysTextView;
    private TextView currentStreakTextView;
    private TextView longestStreakTextView;
    private TextView totalXpTextView;
    private BarChart categoryBarChart;
    private PieChart taskStatusPieChart;

    // Firebase and Repositories
    private FirebaseAuth firebaseAuth;
    private FirestoreUserRepository firestoreUserRepository;
    private TaskOccurrenceRepository taskOccurrenceRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        initializeViews();
        firebaseAuth = FirebaseAuth.getInstance();
        firestoreUserRepository = new FirestoreUserRepository();
        taskOccurrenceRepository = new TaskOccurrenceRepository(this);

        loadUserStatistics();
    }

    private void initializeViews() {
        activeDaysTextView = findViewById(R.id.activeDaysTextView);
        currentStreakTextView = findViewById(R.id.currentStreakTextView);
        longestStreakTextView = findViewById(R.id.longestStreakTextView);
        totalXpTextView = findViewById(R.id.totalXpTextView);
        categoryBarChart = findViewById(R.id.categoryBarChart);
        taskStatusPieChart = findViewById(R.id.taskStatusPieChart);
    }

    private void loadUserStatistics() {
        String uid = firebaseAuth.getCurrentUser().getUid();

        firestoreUserRepository.getUserByFirebaseUid(uid,
                new FirestoreUserRepository.OnUserFetchedListener() {
                    @Override
                    public void onSuccess(User user) {
                        displayStatistics(user);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(StatisticsActivity.this,
                                "Greška pri učitavanju statistike",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void displayStatistics(User user) {
        // Display statistics directly from User model
        activeDaysTextView.setText(String.valueOf(user.getActiveDaysCount()));
        currentStreakTextView.setText(String.valueOf(user.getCurrentTaskStreak()));
        longestStreakTextView.setText(String.valueOf(user.getLongestTaskStreak()));
        totalXpTextView.setText(String.valueOf(user.getExperiencePoints()));

        // Load and display completed tasks by category bar chart
        loadCategoryBarChart(user);

        // Load and display task status donut chart
        loadTaskStatusPieChart(user);
    }

    /**
     * Loads and displays bar chart showing completed tasks grouped by category
     * Implements specification section 1.4: "Broj završenih zadataka po kategoriji – prikazano bar grafom"
     */
    private void loadCategoryBarChart(User user) {
        // Get completed tasks count by category from database using firebase UID
        Map<String, Integer> categoryData = taskOccurrenceRepository.getCompletedTasksByCategory(user.getFirebaseUid());

        if (categoryData.isEmpty()) {
            // No data available - show empty chart with message
            categoryBarChart.setNoDataText("Nema završenih zadataka po kategorijama");
            categoryBarChart.setNoDataTextColor(Color.GRAY);
            categoryBarChart.invalidate();
            return;
        }

        // Prepare data for bar chart
        List<BarEntry> entries = new ArrayList<>();
        List<String> categoryLabels = new ArrayList<>();
        int index = 0;

        for (Map.Entry<String, Integer> entry : categoryData.entrySet()) {
            entries.add(new BarEntry(index, entry.getValue()));
            categoryLabels.add(entry.getKey());
            index++;
        }

        // Create bar data set
        BarDataSet dataSet = new BarDataSet(entries, "Broj završenih zadataka");

        // Customize bar colors - use different colors for visual appeal
        int[] colors = {
                Color.rgb(76, 175, 80),   // Green
                Color.rgb(33, 150, 243),  // Blue
                Color.rgb(255, 152, 0),   // Orange
                Color.rgb(156, 39, 176),  // Purple
                Color.rgb(244, 67, 54),   // Red
                Color.rgb(0, 188, 212),   // Cyan
                Color.rgb(255, 235, 59)   // Yellow
        };
        dataSet.setColors(colors);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.BLACK);

        // Format values to show integers only
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        });

        // Create bar data
        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.8f);

        // Configure chart
        categoryBarChart.setData(barData);
        categoryBarChart.getDescription().setEnabled(false);
        categoryBarChart.setFitBars(true);
        categoryBarChart.animateY(1000);
        categoryBarChart.getLegend().setEnabled(false);

        // Configure X axis (category labels)
        XAxis xAxis = categoryBarChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(categoryLabels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);
        xAxis.setDrawGridLines(false);
        xAxis.setTextSize(10f);
        xAxis.setLabelRotationAngle(-45f); // Rotate labels for better readability

        // Configure Y axis (task count)
        categoryBarChart.getAxisLeft().setAxisMinimum(0f);
        categoryBarChart.getAxisLeft().setGranularity(1f);
        categoryBarChart.getAxisLeft().setTextSize(10f);
        categoryBarChart.getAxisRight().setEnabled(false);

        // Refresh chart
        categoryBarChart.invalidate();
    }

    /**
     * Loads and displays donut chart showing task counts by status
     * Implements specification section 1.4: "Broj ukupno kreiranih, urađenih, neurađenih i otkazanih zadataka – prikazani u obliku donut grafikona"
     */
    private void loadTaskStatusPieChart(User user) {
        // Get task counts by status from database using firebase UID
        Map<TaskStatus, Integer> statusCounts = taskOccurrenceRepository.getTaskCountsByStatus(user.getFirebaseUid());

        // Calculate total tasks
        int totalTasks = 0;
        for (Integer count : statusCounts.values()) {
            totalTasks += count;
        }

        if (totalTasks == 0) {
            // No data available - show empty chart with message
            taskStatusPieChart.setNoDataText("Nema zadataka za prikaz");
            taskStatusPieChart.setNoDataTextColor(Color.GRAY);
            taskStatusPieChart.invalidate();
            return;
        }

        // Prepare data for pie chart - only include statuses with count > 0
        List<PieEntry> entries = new ArrayList<>();

        // Add entries for each status (only if count > 0)
        int doneCount = statusCounts.get(TaskStatus.DONE);
        int notDoneCount = statusCounts.get(TaskStatus.NOT_DONE);
        int canceledCount = statusCounts.get(TaskStatus.CANCELED);
        int activeCount = statusCounts.get(TaskStatus.ACTIVE);
        int pausedCount = statusCounts.get(TaskStatus.PAUSED);
        int deletedCount = statusCounts.get(TaskStatus.DELETED);

        if (doneCount > 0) {
            entries.add(new PieEntry(doneCount, "Urađeni"));
        }
        if (notDoneCount > 0) {
            entries.add(new PieEntry(notDoneCount, "Neurađeni"));
        }
        if (canceledCount > 0) {
            entries.add(new PieEntry(canceledCount, "Otkazani"));
        }
        if (activeCount > 0) {
            entries.add(new PieEntry(activeCount, "Aktivni"));
        }
        if (pausedCount > 0) {
            entries.add(new PieEntry(pausedCount, "Pauzirani"));
        }
        if (deletedCount > 0) {
            entries.add(new PieEntry(deletedCount, "Obrisani"));
        }

        // Create pie data set
        PieDataSet dataSet = new PieDataSet(entries, "");

        // Customize colors for each status
        int[] colors = {
                Color.rgb(76, 175, 80),    // Green for DONE
                Color.rgb(255, 193, 7),    // Amber for NOT_DONE
                Color.rgb(244, 67, 54),    // Red for CANCELED
                Color.rgb(33, 150, 243),   // Blue for ACTIVE
                Color.rgb(156, 39, 176),   // Purple for PAUSED
                Color.rgb(158, 158, 158)   // Gray for DELETED
        };
        dataSet.setColors(colors);
        dataSet.setValueTextSize(14f);
        dataSet.setValueTextColor(Color.WHITE);

        // Format values to show count and percentage
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        });

        // Create pie data
        PieData pieData = new PieData(dataSet);

        // Configure chart
        taskStatusPieChart.setData(pieData);
        taskStatusPieChart.getDescription().setEnabled(false);
        taskStatusPieChart.setDrawHoleEnabled(true);  // Enable hole for donut chart
        taskStatusPieChart.setHoleRadius(58f);        // Donut hole radius
        taskStatusPieChart.setTransparentCircleRadius(61f);
        taskStatusPieChart.setHoleColor(Color.WHITE);
        taskStatusPieChart.setDrawCenterText(true);
        taskStatusPieChart.setCenterText("Ukupno\n" + totalTasks + "\nzadataka");
        taskStatusPieChart.setCenterTextSize(16f);
        taskStatusPieChart.setCenterTextColor(Color.BLACK);
        taskStatusPieChart.setRotationEnabled(true);
        taskStatusPieChart.setHighlightPerTapEnabled(true);
        taskStatusPieChart.animateY(1000);

        // Configure legend
        Legend legend = taskStatusPieChart.getLegend();
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setTextSize(12f);
        legend.setFormSize(12f);
        legend.setFormToTextSpace(4f);
        legend.setXEntrySpace(12f);
        legend.setWordWrapEnabled(true);

        // Refresh chart
        taskStatusPieChart.invalidate();
    }
}
