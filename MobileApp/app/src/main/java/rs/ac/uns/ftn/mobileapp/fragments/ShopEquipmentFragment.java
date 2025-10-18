package rs.ac.uns.ftn.mobileapp.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.ShopEquipmentAdapter;
import rs.ac.uns.ftn.mobileapp.models.Equipment;

public class ShopEquipmentFragment extends Fragment {

    private static final String ARG_EQUIPMENT_LIST = "equipment_list";
    private static final String ARG_USER_LEVEL = "user_level";
    private static final String ARG_USER_COINS = "user_coins";

    private RecyclerView recyclerView;
    private ShopEquipmentAdapter adapter;
    private ShopEquipmentAdapter.OnEquipmentPurchaseListener purchaseListener;

    public static ShopEquipmentFragment newInstance(List<Equipment> equipmentList, int userLevel, int userCoins) {
        ShopEquipmentFragment fragment = new ShopEquipmentFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_EQUIPMENT_LIST, (java.io.Serializable) equipmentList);
        args.putInt(ARG_USER_LEVEL, userLevel);
        args.putInt(ARG_USER_COINS, userCoins);
        fragment.setArguments(args);
        return fragment;
    }

    public void setPurchaseListener(ShopEquipmentAdapter.OnEquipmentPurchaseListener listener) {
        this.purchaseListener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_shop_equipment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.equipmentRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        if (getArguments() != null) {
            List<Equipment> equipmentList = (List<Equipment>) getArguments().getSerializable(ARG_EQUIPMENT_LIST);
            int userLevel = getArguments().getInt(ARG_USER_LEVEL);
            int userCoins = getArguments().getInt(ARG_USER_COINS);

            adapter = new ShopEquipmentAdapter(equipmentList, userLevel, userCoins, purchaseListener);
            recyclerView.setAdapter(adapter);
        }
    }

    public void updateUserCoins(int coins) {
        if (adapter != null) {
            adapter.updateUserCoins(coins);
        }
    }
}
