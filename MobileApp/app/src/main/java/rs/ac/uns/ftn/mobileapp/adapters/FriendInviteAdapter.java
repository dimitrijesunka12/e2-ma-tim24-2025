package rs.ac.uns.ftn.mobileapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.User;

public class FriendInviteAdapter extends RecyclerView.Adapter<FriendInviteAdapter.FriendViewHolder> {

    private List<User> friends;
    private Set<String> selectedFriendIds;
    private OnSelectionChangedListener selectionChangedListener;
    private static final int[] AVATAR_DRAWABLES = {
            R.drawable.avatar_1,
            R.drawable.avatar_2,
            R.drawable.avatar_3,
            R.drawable.avatar_4,
            R.drawable.avatar_5
    };

    public interface OnSelectionChangedListener {
        void onSelectionChanged(int selectedCount);
    }

    public FriendInviteAdapter(List<User> friends, OnSelectionChangedListener listener) {
        this.friends = friends;
        this.selectedFriendIds = new HashSet<>();
        this.selectionChangedListener = listener;
    }

    @NonNull
    @Override
    public FriendViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_friend_invite, parent, false);
        return new FriendViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FriendViewHolder holder, int position) {
        User friend = friends.get(position);
        // Set avatar
        int avatarId = friend.getAvatarId();
        if (avatarId >= 0 && avatarId < AVATAR_DRAWABLES.length) {
            holder.tvAvatar.setImageResource(AVATAR_DRAWABLES[avatarId]);
        }
        holder.bind(friend);
    }

    @Override
    public int getItemCount() {
        return friends.size();
    }

    public List<String> getSelectedFriendIds() {
        return new ArrayList<>(selectedFriendIds);
    }

    public void updateFriends(List<User> newFriends) {
        this.friends = newFriends;
        this.selectedFriendIds.clear();
        notifyDataSetChanged();
        if (selectionChangedListener != null) {
            selectionChangedListener.onSelectionChanged(0);
        }
    }

    class FriendViewHolder extends RecyclerView.ViewHolder {
        private CheckBox cbSelect;
        private ImageView tvAvatar;   // promeni tip ovde
        private TextView tvUsername;
        private TextView tvLevel;

        public FriendViewHolder(@NonNull View itemView) {
            super(itemView);
            cbSelect = itemView.findViewById(R.id.cb_select);
            tvAvatar = itemView.findViewById(R.id.tv_avatar);
            tvUsername = itemView.findViewById(R.id.tv_username);
            tvLevel = itemView.findViewById(R.id.tv_level);
        }

        public void bind(User friend) {
            tvUsername.setText(friend.getUsername());
            tvLevel.setText("Nivo " + friend.getLevel());

            // Set checkbox state
            cbSelect.setChecked(selectedFriendIds.contains(friend.getFirebaseUid()));

            // Handle checkbox clicks
            cbSelect.setOnCheckedChangeListener(null); // Remove old listener
            cbSelect.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedFriendIds.add(friend.getFirebaseUid());
                } else {
                    selectedFriendIds.remove(friend.getFirebaseUid());
                }

                if (selectionChangedListener != null) {
                    selectionChangedListener.onSelectionChanged(selectedFriendIds.size());
                }
            });

            // Handle row clicks
            itemView.setOnClickListener(v -> {
                cbSelect.setChecked(!cbSelect.isChecked());
            });
        }
    }
}
