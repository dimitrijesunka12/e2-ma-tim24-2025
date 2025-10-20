package rs.ac.uns.ftn.mobileapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.UserMissionContribution;
import rs.ac.uns.ftn.mobileapp.services.AllianceMissionService;

public class ContributorAdapter extends RecyclerView.Adapter<ContributorAdapter.ContributorViewHolder> {

    private List<UserMissionContribution> contributions;
    private AllianceMission mission;
    private AllianceMissionService missionService;
    private Map<String, String> userNames; // userId -> username mapping

    public ContributorAdapter(AllianceMission mission) {
        this.contributions = new ArrayList<>();
        this.mission = mission;
        this.missionService = new AllianceMissionService();
        this.userNames = new HashMap<>();
    }

    public void setContributions(List<UserMissionContribution> contributions) {
        this.contributions = contributions;
        notifyDataSetChanged();
    }

    public void setUserNames(Map<String, String> userNames) {
        this.userNames = userNames;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ContributorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contributor, parent, false);
        return new ContributorViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContributorViewHolder holder, int position) {
        UserMissionContribution contribution = contributions.get(position);

        // Rank
        holder.rankText.setText("#" + (position + 1));

        // User name (iz mape ili fallback na UID)
        String userId = contribution.getUserId();
        String displayName = userNames.getOrDefault(userId, "Loading...");
        holder.userNameText.setText(displayName);

        // Damage
        holder.damageText.setText(contribution.getTotalDamageDealt() + " HP");

        // Percentage
        double percentage = missionService.getUserContributionPercentage(contribution, mission);
        holder.percentText.setText(String.format("%.1f%% of total damage", percentage));

        // Progress bar
        holder.contributionProgressBar.setProgress((int) percentage);
    }

    @Override
    public int getItemCount() {
        return contributions.size();
    }

    static class ContributorViewHolder extends RecyclerView.ViewHolder {
        TextView rankText;
        TextView userNameText;
        TextView damageText;
        TextView percentText;
        ProgressBar contributionProgressBar;

        public ContributorViewHolder(@NonNull View itemView) {
            super(itemView);
            rankText = itemView.findViewById(R.id.rankText);
            userNameText = itemView.findViewById(R.id.userNameText);
            damageText = itemView.findViewById(R.id.damageText);
            percentText = itemView.findViewById(R.id.percentText);
            contributionProgressBar = itemView.findViewById(R.id.contributionProgressBar);
        }
    }
}
