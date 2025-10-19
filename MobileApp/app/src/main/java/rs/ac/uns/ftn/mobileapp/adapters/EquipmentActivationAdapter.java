package rs.ac.uns.ftn.mobileapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

public class EquipmentActivationAdapter extends RecyclerView.Adapter<EquipmentActivationAdapter.EquipmentViewHolder> {

    private List<UserEquipment> equipmentList;
    private OnEquipmentActionListener listener;
    private boolean showEquipped; // true for equipped items, false for unequipped

    public interface OnEquipmentActionListener {
        void onEquipClicked(UserEquipment userEquipment);
        void onUnequipClicked(UserEquipment userEquipment);
    }

    public EquipmentActivationAdapter(List<UserEquipment> equipmentList, boolean showEquipped, OnEquipmentActionListener listener) {
        this.equipmentList = equipmentList;
        this.showEquipped = showEquipped;
        this.listener = listener;
    }

    @NonNull
    @Override
    public EquipmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_equipment_activation, parent, false);
        return new EquipmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EquipmentViewHolder holder, int position) {
        UserEquipment userEquipment = equipmentList.get(position);
        Equipment equipment = EquipmentFactory.getEquipmentById(userEquipment.getEquipmentId());

        if (equipment != null) {
            // Set equipment image
            holder.equipmentImageView.setImageResource(equipment.getDrawableResId());

            // Set equipment name
            holder.equipmentNameTextView.setText(equipment.getName());

            // Set equipment details (type and bonus)
            String typeText = getEquipmentTypeText(equipment);
            String bonusText = String.format(Locale.getDefault(), "+%d%% %s",
                    equipment.getBonusValue(),
                    getBonusTypeText(equipment));
            holder.equipmentDetailsTextView.setText(String.format("%s • %s", typeText, bonusText));

            // Set remaining uses
            if (userEquipment.getRemainingUses() > 0) {
                String usesText;
                if (equipment.isPermanent()) {
                    usesText = "Trajno";
                } else {
                    usesText = String.format(Locale.getDefault(), "Preostalo: %d korišćenja",
                            userEquipment.getRemainingUses());
                }
                holder.remainingUsesTextView.setText(usesText);
                holder.remainingUsesTextView.setVisibility(View.VISIBLE);
            } else {
                holder.remainingUsesTextView.setVisibility(View.GONE);
            }

            // Configure buttons based on equipped status
            if (userEquipment.isEquipped()) {
                // Show red "Ukloni" button for equipped items
                holder.equipButton.setVisibility(View.GONE);
                holder.unequipButton.setVisibility(View.VISIBLE);
                holder.unequipButton.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onUnequipClicked(userEquipment);
                    }
                });
            } else {
                // Show green "Aktiviraj" button for unequipped items
                holder.equipButton.setVisibility(View.VISIBLE);
                holder.unequipButton.setVisibility(View.GONE);
                holder.equipButton.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onEquipClicked(userEquipment);
                    }
                });
            }
        }
    }

    @Override
    public int getItemCount() {
        return equipmentList.size();
    }

    public void updateEquipmentList(List<UserEquipment> newList) {
        this.equipmentList = newList;
        notifyDataSetChanged();
    }

    private String getEquipmentTypeText(Equipment equipment) {
        switch (equipment.getType()) {
            case POTION:
                return "Napitak";
            case CLOTHING:
                return "Odeća";
            case WEAPON:
                return "Oružje";
            default:
                return "Oprema";
        }
    }

    private String getBonusTypeText(Equipment equipment) {
        switch (equipment.getBonusType()) {
            case PP_BOOST:
                return "PP";
            case ATTACK_CHANCE:
                return "Šansa za napad";
            case EXTRA_ATTACK:
                return "Dodatni napad";
            case COIN_BOOST:
                return "Novčići";
            default:
                return "Bonus";
        }
    }

    static class EquipmentViewHolder extends RecyclerView.ViewHolder {
        ImageView equipmentImageView;
        TextView equipmentNameTextView;
        TextView equipmentDetailsTextView;
        TextView remainingUsesTextView;
        Button equipButton;
        Button unequipButton;

        public EquipmentViewHolder(@NonNull View itemView) {
            super(itemView);
            equipmentImageView = itemView.findViewById(R.id.equipmentImageView);
            equipmentNameTextView = itemView.findViewById(R.id.equipmentNameTextView);
            equipmentDetailsTextView = itemView.findViewById(R.id.equipmentDetailsTextView);
            remainingUsesTextView = itemView.findViewById(R.id.remainingUsesTextView);
            equipButton = itemView.findViewById(R.id.equipButton);
            unequipButton = itemView.findViewById(R.id.unequipButton);
        }
    }
}
