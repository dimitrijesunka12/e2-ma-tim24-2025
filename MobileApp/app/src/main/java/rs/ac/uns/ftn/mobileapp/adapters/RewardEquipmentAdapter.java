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
import rs.ac.uns.ftn.mobileapp.models.Equipment;

/**
 * Adapter za prikaz equipment nagrada u MissionRewardDialog
 */
public class RewardEquipmentAdapter extends RecyclerView.Adapter<RewardEquipmentAdapter.ViewHolder> {

    private List<Equipment> equipmentList;

    public RewardEquipmentAdapter(List<Equipment> equipmentList) {
        this.equipmentList = equipmentList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reward_equipment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Equipment equipment = equipmentList.get(position);
        holder.bind(equipment);
    }

    @Override
    public int getItemCount() {
        return equipmentList != null ? equipmentList.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private ImageView equipmentIcon;
        private TextView equipmentName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            equipmentIcon = itemView.findViewById(R.id.equipmentIcon);
            equipmentName = itemView.findViewById(R.id.equipmentName);
        }

        public void bind(Equipment equipment) {
            equipmentName.setText(equipment.getName());

            // Koristi drawableResId koji je već u Equipment objektu
            int iconRes = equipment.getDrawableResId();
            if (iconRes != 0) {
                equipmentIcon.setImageResource(iconRes);
            } else {
                equipmentIcon.setImageResource(R.drawable.ic_equipment_placeholder);
            }
        }
    }
}
