package rs.ac.uns.ftn.mobileapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.User;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    private List<User> users;
    private OnUserActionListener listener;
    private ActionType actionType;

    public enum ActionType {
        ADD_FRIEND,      // "Dodaj" button - for search results
        VIEW_PROFILE,    // "Profil" button - for friends list
        PENDING          // "Poslato" button - disabled, for sent requests
    }

    public interface OnUserActionListener {
        void onActionClick(User user, ActionType actionType);
    }

    public UserAdapter(List<User> users, OnUserActionListener listener, ActionType actionType) {
        this.users = users;
        this.listener = listener;
        this.actionType = actionType;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = users.get(position);
        holder.bind(user, listener, actionType);
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    public void updateUsers(List<User> newUsers) {
        this.users = newUsers;
        notifyDataSetChanged();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        private TextView tvAvatar;
        private TextView tvUsername;
        private TextView tvLevelTitle;
        private Button btnAction;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tv_avatar);
            tvUsername = itemView.findViewById(R.id.tv_username);
            tvLevelTitle = itemView.findViewById(R.id.tv_level_title);
            btnAction = itemView.findViewById(R.id.btn_action);
        }

        public void bind(User user, OnUserActionListener listener, ActionType actionType) {
            // Set username
            tvUsername.setText(user.getUsername());

            // Set level and title
            tvLevelTitle.setText("Level " + user.getLevel() + " - " + user.getTitle());

            // Set avatar (just first letter for now)
            if (user.getUsername() != null && !user.getUsername().isEmpty()) {
                tvAvatar.setText(String.valueOf(user.getUsername().charAt(0)).toUpperCase());
            }

            // Configure button based on action type
            switch (actionType) {
                case ADD_FRIEND:
                    btnAction.setText("Dodaj");
                    btnAction.setEnabled(true);
                    btnAction.setBackgroundTintList(null); // Default color
                    break;
                case VIEW_PROFILE:
                    btnAction.setText("Profil");
                    btnAction.setEnabled(true);
                    btnAction.setBackgroundTintList(null);
                    break;
                case PENDING:
                    btnAction.setText("Poslato");
                    btnAction.setEnabled(false);
                    // Gray out the button
                    btnAction.setBackgroundTintList(
                        itemView.getContext().getResources().getColorStateList(android.R.color.darker_gray, null)
                    );
                    break;
            }

            // Set click listener
            btnAction.setOnClickListener(v -> {
                if (listener != null && btnAction.isEnabled()) {
                    listener.onActionClick(user, actionType);
                }
            });

            // Optional: make the whole item clickable to view profile
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onActionClick(user, ActionType.VIEW_PROFILE);
                }
            });
        }
    }
}
