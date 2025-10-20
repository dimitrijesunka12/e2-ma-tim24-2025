package rs.ac.uns.ftn.mobileapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.AllianceMessage;

public class AllianceMessageAdapter extends RecyclerView.Adapter<AllianceMessageAdapter.MessageViewHolder> {

    private List<AllianceMessage> messages;
    private String currentUserId;

    public AllianceMessageAdapter(List<AllianceMessage> messages, String currentUserId) {
        this.messages = messages;
        this.currentUserId = currentUserId;
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_alliance_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        AllianceMessage message = messages.get(position);
        holder.bind(message, currentUserId);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public void updateMessages(List<AllianceMessage> newMessages) {
        this.messages = newMessages;
        notifyDataSetChanged();
    }

    public void addMessage(AllianceMessage message) {
        this.messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        private LinearLayout layoutMessageLeft;
        private LinearLayout layoutMessageRight;

        private TextView tvSenderNameLeft;
        private TextView tvMessageTextLeft;
        private TextView tvTimestampLeft;

        private TextView tvMessageTextRight;
        private TextView tvTimestampRight;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);

            layoutMessageLeft = itemView.findViewById(R.id.layout_message_left);
            layoutMessageRight = itemView.findViewById(R.id.layout_message_right);

            tvSenderNameLeft = itemView.findViewById(R.id.tv_sender_name_left);
            tvMessageTextLeft = itemView.findViewById(R.id.tv_message_text_left);
            tvTimestampLeft = itemView.findViewById(R.id.tv_timestamp_left);

            tvMessageTextRight = itemView.findViewById(R.id.tv_message_text_right);
            tvTimestampRight = itemView.findViewById(R.id.tv_timestamp_right);
        }

        public void bind(AllianceMessage message, String currentUserId) {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
            String timeStr = sdf.format(new Date(message.getTimestamp()));

            if (message.isSentByUser(currentUserId)) {
                // Current user's message (right side)
                layoutMessageLeft.setVisibility(View.GONE);
                layoutMessageRight.setVisibility(View.VISIBLE);

                tvMessageTextRight.setText(message.getMessageText());
                tvTimestampRight.setText(timeStr);
            } else {
                // Other user's message (left side)
                layoutMessageLeft.setVisibility(View.VISIBLE);
                layoutMessageRight.setVisibility(View.GONE);

                tvSenderNameLeft.setText(message.getSenderUsername());
                tvMessageTextLeft.setText(message.getMessageText());
                tvTimestampLeft.setText(timeStr);
            }
        }
    }
}
