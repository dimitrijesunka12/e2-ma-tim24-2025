package rs.ac.uns.ftn.mobileapp.activities;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.ShopEquipmentAdapter;
import rs.ac.uns.ftn.mobileapp.fragments.ShopEquipmentFragment;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

public class ShopActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private TextView coinsTextView;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String userId;

    private User currentUser;
    private List<ShopEquipmentFragment> fragments = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        userId = auth.getCurrentUser().getUid();

        initViews();
        loadUserData();
    }

    private void initViews() {
        tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);
        coinsTextView = findViewById(R.id.coinsTextView);
    }

    private void loadUserData() {
        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    currentUser = documentSnapshot.toObject(User.class);
                    if (currentUser != null) {
                        setupShop();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Greška pri učitavanju podataka", Toast.LENGTH_SHORT).show();
                });
    }

    private void setupShop() {
        // Update coins display
        coinsTextView.setText(String.valueOf(currentUser.getCoins()));

        // Get equipment lists
        List<Equipment> potions = EquipmentFactory.getAllPotions();
        List<Equipment> clothing = EquipmentFactory.getAllClothing();

        // Create fragments
        ShopEquipmentFragment potionsFragment = ShopEquipmentFragment.newInstance(
                potions, currentUser.getLevel(), currentUser.getCoins());
        potionsFragment.setPurchaseListener(this::onEquipmentPurchase);

        ShopEquipmentFragment clothingFragment = ShopEquipmentFragment.newInstance(
                clothing, currentUser.getLevel(), currentUser.getCoins());
        clothingFragment.setPurchaseListener(this::onEquipmentPurchase);

        fragments.add(potionsFragment);
        fragments.add(clothingFragment);

        // Setup ViewPager
        viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                return fragments.get(position);
            }

            @Override
            public int getItemCount() {
                return fragments.size();
            }
        });

        // Setup TabLayout
        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> tab.setText(position == 0 ? "Napici" : "Odeća")
        ).attach();
    }

    private void onEquipmentPurchase(Equipment equipment, int price) {
        // Check if user has enough coins
        if (currentUser.getCoins() < price) {
            Toast.makeText(this, "Nemate dovoljno novčića!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create UserEquipment instance
        String userEquipmentId = UUID.randomUUID().toString();
        int initialUses = EquipmentFactory.getInitialUses(equipment.getId());
        UserEquipment userEquipment = new UserEquipment(
                userEquipmentId,
                equipment.getId(),
                initialUses
        );

        // Add to user's inventory
        currentUser.addToInventory(userEquipment);

        // Deduct coins
        currentUser.setCoins(currentUser.getCoins() - price);

        // Update Firebase
        db.collection("users").document(userId)
                .update(
                        "inventory", currentUser.getInventory(),
                        "coins", currentUser.getCoins()
                )
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Uspešno kupljeno: " + equipment.getName(), Toast.LENGTH_SHORT).show();

                    // Update UI
                    coinsTextView.setText(String.valueOf(currentUser.getCoins()));
                    for (ShopEquipmentFragment fragment : fragments) {
                        fragment.updateUserCoins(currentUser.getCoins());
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Greška pri kupovini", Toast.LENGTH_SHORT).show();
                    // Rollback
                    currentUser.removeFromInventory(userEquipmentId);
                    currentUser.setCoins(currentUser.getCoins() + price);
                });
    }
}
