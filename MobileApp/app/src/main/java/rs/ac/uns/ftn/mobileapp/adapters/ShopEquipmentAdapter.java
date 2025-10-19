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

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

public class ShopEquipmentAdapter extends RecyclerView.Adapter<ShopEquipmentAdapter.EquipmentViewHolder> {

    private List<Equipment> equipmentList;
    private Integer bossLevel; // Nivo bossa (koristi se za računanje cena)
    private int userCoins;
    private OnEquipmentPurchaseListener purchaseListener;
    private boolean isUpgradeMode; // True ako je ovo upgrade oružja

    public interface OnEquipmentPurchaseListener {
        void onPurchase(Equipment equipment, int price);
    }

    public ShopEquipmentAdapter(List<Equipment> equipmentList, Integer bossLevel, int userCoins, OnEquipmentPurchaseListener listener) {
        this(equipmentList, bossLevel, userCoins, listener, false);
    }

    public ShopEquipmentAdapter(List<Equipment> equipmentList, Integer bossLevel, int userCoins, OnEquipmentPurchaseListener listener, boolean isUpgradeMode) {
        this.equipmentList = equipmentList;
        this.bossLevel = bossLevel;
        this.userCoins = userCoins;
        this.purchaseListener = listener;
        this.isUpgradeMode = isUpgradeMode;
    }

    @NonNull
    @Override
    public EquipmentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shop_equipment, parent, false);
        return new EquipmentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EquipmentViewHolder holder, int position) {
        Equipment equipment = equipmentList.get(position);
        int price = EquipmentFactory.calculatePrice(equipment.getId(), bossLevel);

        holder.nameTextView.setText(equipment.getName());
        holder.bonusTextView.setText(getBonusDescription(equipment));
        holder.priceTextView.setText(String.valueOf(price));
        holder.equipmentImageView.setImageResource(equipment.getDrawableResId());

        // Postavi tekst dugmeta
        holder.buyButton.setText(isUpgradeMode ? "Unapredi" : "Kupi");

        // Enable/disable buy button based on coins
        boolean canAfford = userCoins >= price;
        holder.buyButton.setEnabled(canAfford);
        holder.buyButton.setAlpha(canAfford ? 1.0f : 0.5f);

        holder.buyButton.setOnClickListener(v -> {
            if (purchaseListener != null && canAfford) {
                purchaseListener.onPurchase(equipment, price);
            }
        });
    }

    @Override
    public int getItemCount() {
        return equipmentList.size();
    }

    public void updateUserCoins(int coins) {
        this.userCoins = coins;
        notifyDataSetChanged();
    }

    private String getBonusDescription(Equipment equipment) {
        String bonus = "+" + equipment.getBonusValue() + "%";
        String type;

        switch (equipment.getBonusType()) {
            case PP_BOOST:
                type = " PP";
                break;
            case ATTACK_CHANCE:
                type = " šansa napada";
                break;
            case EXTRA_ATTACK:
                type = " šansa za ekstra napad";
                break;
            case COIN_BOOST:
                type = " novčići";
                break;
            default:
                type = "";
        }

        if (equipment.isPermanent()) {
            return bonus + type + " (trajno)";
        } else if (equipment.getType().name().equals("CLOTHING")) {
            return bonus + type + " (2 borbe)";
        } else {
            return bonus + type + " (jednokratno)";
        }
    }

    static class EquipmentViewHolder extends RecyclerView.ViewHolder {
        ImageView equipmentImageView;
        TextView nameTextView;
        TextView bonusTextView;
        TextView priceTextView;
        Button buyButton;

        public EquipmentViewHolder(@NonNull View itemView) {
            super(itemView);
            equipmentImageView = itemView.findViewById(R.id.equipmentImageView);
            nameTextView = itemView.findViewById(R.id.equipmentNameTextView);
            bonusTextView = itemView.findViewById(R.id.equipmentBonusTextView);
            priceTextView = itemView.findViewById(R.id.equipmentPriceTextView);
            buyButton = itemView.findViewById(R.id.buyButton);
        }
    }
}
