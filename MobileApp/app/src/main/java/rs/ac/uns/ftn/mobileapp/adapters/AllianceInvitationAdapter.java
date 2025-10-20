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

import rs.ac.uns.ftn.mobileapp.R;

public class AllianceInvitationAdapter extends RecyclerView.Adapter<AllianceInvitationAdapter.InvitationViewHolder> {

    public static class InvitationItem {
        public String invitationId;
        public String allianceName;
        public String senderName;
        public long timestamp;
        public boolean userHasAlliance;

        public InvitationItem(String invitationId, String allianceName, String senderName, long timestamp, boolean userHasAlliance) {
            this.invitationId = invitationId;
            this.allianceName = allianceName;
            this.senderName = senderName;
            this.timestamp = timestamp;
            this.userHasAlliance = userHasAlliance;
        }
    }

    private List<InvitationItem> invitations;
    private OnInvitationActionListener actionListener;

    public interface OnInvitationActionListener {
        void onAccept(String invitationId, String allianceName);
        void onReject(String invitationId);
    }

    public AllianceInvitationAdapter(List<InvitationItem> invitations, OnInvitationActionListener listener) {
        this.invitations = invitations;
        this.actionListener = listener;
    }

    @NonNull
    @Override
    public InvitationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_alliance_invitation, parent, false);
        return new InvitationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull InvitationViewHolder holder, int position) {
        InvitationItem item = invitations.get(position);
        holder.bind(item);
    }

    @Override
    public int getItemCount() {
        return invitations.size();
    }

    public void updateInvitations(List<InvitationItem> newInvitations) {
        this.invitations = newInvitations;
        notifyDataSetChanged();
    }

    public void removeInvitation(String invitationId) {
        for (int i = 0; i < invitations.size(); i++) {
            if (invitations.get(i).invitationId.equals(invitationId)) {
                invitations.remove(i);
                notifyItemRemoved(i);
                break;
            }
        }
    }

    class InvitationViewHolder extends RecyclerView.ViewHolder {
        private TextView tvAllianceName;
        private TextView tvSenderInfo;
        private TextView tvTime;
        private TextView tvWarning;
        private Button btnReject;
        private Button btnAccept;

        public InvitationViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAllianceName = itemView.findViewById(R.id.tv_alliance_name);
            tvSenderInfo = itemView.findViewById(R.id.tv_sender_info);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvWarning = itemView.findViewById(R.id.tv_warning);
            btnReject = itemView.findViewById(R.id.btn_reject);
            btnAccept = itemView.findViewById(R.id.btn_accept);
        }

        public void bind(InvitationItem item) {
            tvAllianceName.setText(item.allianceName);
            tvSenderInfo.setText("Poziv od: " + item.senderName);

            // Format timestamp
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
            String timeStr = sdf.format(new Date(item.timestamp));
            tvTime.setText("Primljeno: " + timeStr);

            // Show warning if user already has an alliance
            if (item.userHasAlliance) {
                tvWarning.setVisibility(View.VISIBLE);
            } else {
                tvWarning.setVisibility(View.GONE);
            }

            // Handle button clicks
            btnReject.setOnClickListener(v -> {
                if (actionListener != null) {
                    actionListener.onReject(item.invitationId);
                }
            });

            btnAccept.setOnClickListener(v -> {
                if (actionListener != null) {
                    actionListener.onAccept(item.invitationId, item.allianceName);
                }
            });
        }
    }
}
