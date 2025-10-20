package rs.ac.uns.ftn.mobileapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.User;

public class AllianceMemberAdapter extends RecyclerView.Adapter<AllianceMemberAdapter.MemberViewHolder> {

    private List<User> members;
    private String currentUserId;
    private String leaderId;

    // Avatar drawable resources
    private static final int[] AVATAR_DRAWABLES = {
            R.drawable.avatar_1,
            R.drawable.avatar_2,
            R.drawable.avatar_3,
            R.drawable.avatar_4,
            R.drawable.avatar_5
    };

    public AllianceMemberAdapter(List<User> members, String currentUserId) {
        this.members = members;
        this.currentUserId = currentUserId;
    }

    public void updateMembers(List<User> members, String leaderId) {
        this.members = members;
        this.leaderId = leaderId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_alliance_member, parent, false);
        return new MemberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        User member = members.get(position);

        // Set avatar
        int avatarId = member.getAvatarId();
        if (avatarId >= 0 && avatarId < AVATAR_DRAWABLES.length) {
            holder.ivAvatar.setImageResource(AVATAR_DRAWABLES[avatarId]);
        }

        // Set username
        holder.tvUsername.setText(member.getUsername());

        // Set level and title
        holder.tvLevelTitle.setText("Nivo " + member.getLevel() + " - " + member.getTitle());

        // Show leader badge if this member is the leader
        if (member.getFirebaseUid().equals(leaderId)) {
            holder.tvLeaderBadge.setVisibility(View.VISIBLE);
        } else {
            holder.tvLeaderBadge.setVisibility(View.GONE);
        }

        // Highlight current user
        if (member.getFirebaseUid().equals(currentUserId)) {
            holder.itemView.setBackgroundColor(holder.itemView.getContext().getResources().getColor(android.R.color.holo_blue_light, null));
        } else {
            holder.itemView.setBackgroundColor(holder.itemView.getContext().getResources().getColor(android.R.color.white, null));
        }
    }

    @Override
    public int getItemCount() {
        return members.size();
    }

    static class MemberViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAvatar;
        TextView tvUsername, tvLevelTitle, tvLeaderBadge;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_avatar);
            tvUsername = itemView.findViewById(R.id.tv_username);
            tvLevelTitle = itemView.findViewById(R.id.tv_level_title);
            tvLeaderBadge = itemView.findViewById(R.id.tv_leader_badge);
        }
    }
}
