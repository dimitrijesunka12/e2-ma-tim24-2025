package rs.ac.uns.ftn.mobileapp.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.RewardEquipmentAdapter;
import rs.ac.uns.ftn.mobileapp.models.Badge;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.MissionReward;
import rs.ac.uns.ftn.mobileapp.repositories.BadgeRepository;

/**
 * Dialog koji prikazuje nagrade iz završene specijalne misije
 * Prikazuje badge, coins i equipment nagrade
 */
public class MissionRewardDialog extends Dialog {

    private static final String TAG = "MissionRewardDialog";

    private MissionReward missionReward;
    private OnRewardClaimedListener listener;

    // Views
    private TextView badgeIcon;
    private TextView badgeLevel;
    private TextView tasksCompleted;
    private TextView coinsReward;
    private RecyclerView equipmentRecyclerView;
    private Button closeButton;

    // Repository
    private BadgeRepository badgeRepository;

    public interface OnRewardClaimedListener {
        void onClaimed();
    }

    public MissionRewardDialog(@NonNull Context context, MissionReward missionReward, OnRewardClaimedListener listener) {
        super(context);
        this.missionReward = missionReward;
        this.listener = listener;
        this.badgeRepository = new BadgeRepository();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_mission_reward);

        initViews();
        loadBadgeAndDisplay();
        setupClickListeners();

        setCancelable(false); // Korisnik mora kliknuti "POKUPI NAGRADE"
    }

    private void initViews() {
        badgeIcon = findViewById(R.id.badgeIcon);
        badgeLevel = findViewById(R.id.badgeLevel);
        tasksCompleted = findViewById(R.id.tasksCompleted);
        coinsReward = findViewById(R.id.coinsReward);
        equipmentRecyclerView = findViewById(R.id.equipmentRecyclerView);
        closeButton = findViewById(R.id.closeButton);

        equipmentRecyclerView.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
    }

    private void loadBadgeAndDisplay() {
        // Dohvati badge za ovu misiju
        badgeRepository.getBadgeForMission(
                missionReward.getUserId(),
                missionReward.getMissionId(),
                new BadgeRepository.OnBadgesFetchedListener() {
                    @Override
                    public void onSuccess(List<Badge> badges) {
                        Badge badge = badges.isEmpty() ? null : badges.get(0);
                        displayRewards(badge);
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Log.e(TAG, "Failed to load badge", e);
                        displayRewards(null);
                    }
                });
    }

    private void displayRewards(Badge badge) {
        // Badge
        if (badge != null) {
            int tasks = badge.getSpecialTasksCompleted();
            tasksCompleted.setText("Rešeno zadataka: " + tasks);

            // Odredi badge level
            if (tasks >= 30) {
                badgeIcon.setText("🥇");
                badgeLevel.setText("ZLATNI BEDŽ");
            } else if (tasks >= 15) {
                badgeIcon.setText("🥈");
                badgeLevel.setText("SREBRNI BEDŽ");
            } else {
                badgeIcon.setText("🥉");
                badgeLevel.setText("BRONZANI BEDŽ");
            }
        } else {
            badgeIcon.setText("🎖️");
            badgeLevel.setText("UČESNIK");
            tasksCompleted.setText("Rešeno zadataka: 0");
        }

        // Coins
        coinsReward.setText("+ " + missionReward.getCoinsEarned() + " Coins");

        // Equipment
        List<Equipment> equipment = missionReward.getEquipmentRewards();
        if (equipment != null && !equipment.isEmpty()) {
            RewardEquipmentAdapter adapter = new RewardEquipmentAdapter(equipment);
            equipmentRecyclerView.setAdapter(adapter);
        }
    }

    private void setupClickListeners() {
        closeButton.setOnClickListener(v -> {
            dismiss();
            if (listener != null) {
                listener.onClaimed();
            }
        });
    }
}
