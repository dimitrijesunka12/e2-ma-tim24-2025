package rs.ac.uns.ftn.mobileapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.Badge;
import rs.ac.uns.ftn.mobileapp.utils.BadgeHelper;

/**
 * Adapter za prikaz badge-eva u RecyclerView
 */
public class BadgeAdapter extends RecyclerView.Adapter<BadgeAdapter.BadgeViewHolder> {

    private List<Badge> badges;

    public BadgeAdapter() {
        this.badges = new ArrayList<>();
    }

    public BadgeAdapter(List<Badge> badges) {
        this.badges = badges != null ? badges : new ArrayList<>();
    }

    @NonNull
    @Override
    public BadgeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_badge, parent, false);
        return new BadgeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BadgeViewHolder holder, int position) {
        Badge badge = badges.get(position);
        holder.bind(badge);
    }

    @Override
    public int getItemCount() {
        return badges.size();
    }

    /**
     * Ažurira listu badge-eva
     */
    public void setBadges(List<Badge> badges) {
        this.badges = badges != null ? badges : new ArrayList<>();
        notifyDataSetChanged();
    }

    static class BadgeViewHolder extends RecyclerView.ViewHolder {

        private ImageView badgeImageView;
        private TextView tasksCompletedTextView;

        public BadgeViewHolder(@NonNull View itemView) {
            super(itemView);
            badgeImageView = itemView.findViewById(R.id.badgeImageView);
            tasksCompletedTextView = itemView.findViewById(R.id.tasksCompletedTextView);
        }

        public void bind(Badge badge) {
            // Postavi sliku badge-a na osnovu broja zadataka
            int badgeDrawable = BadgeHelper.getBadgeDrawable(badge.getSpecialTasksCompleted());
            badgeImageView.setImageResource(badgeDrawable);

            // Postavi broj zadataka
            String tasksText = badge.getSpecialTasksCompleted() + " zadataka";
            tasksCompletedTextView.setText(tasksText);
        }
    }
}
