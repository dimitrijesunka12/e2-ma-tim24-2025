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
import rs.ac.uns.ftn.mobileapp.models.EquipmentGroup;

public class ProfileEquipmentAdapter extends RecyclerView.Adapter<ProfileEquipmentAdapter.EquipmentViewHolder> {

    private List<EquipmentGroup> equipmentGroups;

    public ProfileEquipmentAdapter(List<EquipmentGroup> equipmentGroups) {
        this.equipmentGroups = equipmentGroups;
    }

    @NonNull
    @Override
    public EquipmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_profile_equipment, parent, false);
        return new EquipmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EquipmentViewHolder holder, int position) {
        EquipmentGroup group = equipmentGroups.get(position);

        // Set equipment image
        holder.equipmentImageView.setImageResource(group.getEquipment().getDrawableResId());

        // Set equipment name
        holder.equipmentNameTextView.setText(group.getEquipment().getName());

        // Set quantity badge (only show if quantity > 1)
        if (group.getQuantity() > 1) {
            holder.quantityBadgeTextView.setVisibility(View.VISIBLE);
            holder.quantityBadgeTextView.setText(String.valueOf(group.getQuantity()));
        } else {
            holder.quantityBadgeTextView.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return equipmentGroups.size();
    }

    static class EquipmentViewHolder extends RecyclerView.ViewHolder {
        ImageView equipmentImageView;
        TextView equipmentNameTextView;
        TextView quantityBadgeTextView;

        public EquipmentViewHolder(@NonNull View itemView) {
            super(itemView);
            equipmentImageView = itemView.findViewById(R.id.equipmentImageView);
            equipmentNameTextView = itemView.findViewById(R.id.equipmentNameTextView);
            quantityBadgeTextView = itemView.findViewById(R.id.quantityBadgeTextView);
        }
    }
}
