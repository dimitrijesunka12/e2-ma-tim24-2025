package rs.ac.uns.ftn.mobileapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.FriendRequest;
import rs.ac.uns.ftn.mobileapp.models.User;

public class FriendRequestAdapter extends RecyclerView.Adapter<FriendRequestAdapter.FriendRequestViewHolder> {

    private List<FriendRequest> friendRequests;
    private List<User> users; // Corresponding users for each request
    private OnFriendRequestActionListener listener;

    public interface OnFriendRequestActionListener {
        void onAccept(FriendRequest request, User user);
        void onReject(FriendRequest request, User user);
    }

    public FriendRequestAdapter(List<FriendRequest> friendRequests, List<User> users, OnFriendRequestActionListener listener) {
        this.friendRequests = friendRequests;
        this.users = users;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FriendRequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_friend_request, parent, false);
        return new FriendRequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FriendRequestViewHolder holder, int position) {
        FriendRequest request = friendRequests.get(position);
        User user = users.get(position);
        holder.bind(request, user, listener);
    }

    @Override
    public int getItemCount() {
        return friendRequests.size();
    }

    public void updateRequests(List<FriendRequest> newRequests, List<User> newUsers) {
        this.friendRequests = newRequests;
        this.users = newUsers;
        notifyDataSetChanged();
    }

    static class FriendRequestViewHolder extends RecyclerView.ViewHolder {
        private TextView tvAvatar;
        private TextView tvUsername;
        private TextView tvLevelTitle;
        private TextView tvRequestDate;
        private Button btnAccept;
        private Button btnReject;

        public FriendRequestViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tv_avatar);
            tvUsername = itemView.findViewById(R.id.tv_username);
            tvLevelTitle = itemView.findViewById(R.id.tv_level_title);
            tvRequestDate = itemView.findViewById(R.id.tv_request_date);
            btnAccept = itemView.findViewById(R.id.btn_accept);
            btnReject = itemView.findViewById(R.id.btn_reject);
        }

        public void bind(FriendRequest request, User user, OnFriendRequestActionListener listener) {
            // Set username
            tvUsername.setText(user.getUsername());

            // Set level and title
            tvLevelTitle.setText("Level " + user.getLevel() + " - " + user.getTitle());

            // Set avatar (just first letter for now)
            if (user.getUsername() != null && !user.getUsername().isEmpty()) {
                tvAvatar.setText(String.valueOf(user.getUsername().charAt(0)).toUpperCase());
            }

            // Set request date
            if (request.getCreatedAt() != null) {
                String timeAgo = getTimeAgo(request.getCreatedAt());
                tvRequestDate.setText("Poslato " + timeAgo);
            }

            // Set button listeners
            btnAccept.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAccept(request, user);
                }
            });

            btnReject.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onReject(request, user);
                }
            });
        }

        private String getTimeAgo(Long timestamp) {
            long now = System.currentTimeMillis();
            long diff = now - timestamp;

            long seconds = TimeUnit.MILLISECONDS.toSeconds(diff);
            long minutes = TimeUnit.MILLISECONDS.toMinutes(diff);
            long hours = TimeUnit.MILLISECONDS.toHours(diff);
            long days = TimeUnit.MILLISECONDS.toDays(diff);

            if (days > 0) {
                return "pre " + days + " " + (days == 1 ? "dan" : "dana");
            } else if (hours > 0) {
                return "pre " + hours + " " + (hours == 1 ? "sat" : "sati");
            } else if (minutes > 0) {
                return "pre " + minutes + " " + (minutes == 1 ? "minut" : "minuta");
            } else {
                return "maloprе";
            }
        }
    }
}
