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
import rs.ac.uns.ftn.mobileapp.models.AllianceMission;
import rs.ac.uns.ftn.mobileapp.models.Boss;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.repositories.BossRepository;
import rs.ac.uns.ftn.mobileapp.services.AllianceMissionService;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

public class ShopActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private TextView coinsTextView;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String userId;

    private User currentUser;
    private Integer currentBossLevel; // Nivo trenutnog bossa (null ako boss nije kreiran)
    private BossRepository bossRepository;
    private AllianceMissionService allianceMissionService;
    private List<ShopEquipmentFragment> fragments = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        userId = auth.getCurrentUser().getUid();
        bossRepository = new BossRepository();
        allianceMissionService = new AllianceMissionService();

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
                        // Učitaj boss level
                        loadBossLevel();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Greška pri učitavanju podataka", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadBossLevel() {
        bossRepository.getCurrentBoss(userId, new BossRepository.OnBossFetchedListener() {
            @Override
            public void onSuccess(Boss boss) {
                currentBossLevel =  boss.isDefeated() ? boss.getLevel() : boss.getLevel() -1;
                setupShop();
            }

            @Override
            public void onFailure(Exception e) {
                // Boss nije kreiran (user je level 1)
                currentBossLevel = null;
                setupShop();
            }
        });
    }

    private void setupShop() {
        // Update coins display
        coinsTextView.setText(String.valueOf(currentUser.getCoins()));

        // Get equipment lists
        List<Equipment> potions = EquipmentFactory.getAllPotions();
        List<Equipment> clothing = EquipmentFactory.getAllClothing();
        List<Equipment> userWeapons = EquipmentFactory.getUserWeapons(currentUser.getInventory());

        // Create fragments - koristi currentBossLevel umesto user level-a za računanje cena
        ShopEquipmentFragment potionsFragment = ShopEquipmentFragment.newInstance(
                potions, currentBossLevel, currentUser.getCoins());
        potionsFragment.setPurchaseListener(this::onEquipmentPurchase);

        ShopEquipmentFragment clothingFragment = ShopEquipmentFragment.newInstance(
                clothing, currentBossLevel, currentUser.getCoins());
        clothingFragment.setPurchaseListener(this::onEquipmentPurchase);

        fragments.add(potionsFragment);
        fragments.add(clothingFragment);

        // Dodaj tab za upgrade oružja samo ako korisnik ima oružja
        boolean hasWeapons = !userWeapons.isEmpty();
        if (hasWeapons) {
            ShopEquipmentFragment weaponsFragment = ShopEquipmentFragment.newInstance(
                    userWeapons, currentBossLevel, currentUser.getCoins(), true);
            weaponsFragment.setPurchaseListener(this::onWeaponUpgrade);
            fragments.add(weaponsFragment);
        }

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
                (tab, position) -> {
                    if (position == 0) {
                        tab.setText("Napici");
                    } else if (position == 1) {
                        tab.setText("Odeća");
                    } else {
                        tab.setText("Oružje");
                    }
                }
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

                    // Track purchase for special mission (if active)
                    trackShopPurchaseForSpecialMission();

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

    private void onWeaponUpgrade(Equipment equipment, int price) {
        // Check if user has enough coins
        if (currentUser.getCoins() < price) {
            Toast.makeText(this, "Nemate dovoljno novčića!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Deduct coins
        currentUser.setCoins(currentUser.getCoins() - price);

        // Update Firebase
        db.collection("users").document(userId)
                .update("coins", currentUser.getCoins())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Oružje \"" + equipment.getName() + "\" uspešno unapređeno!", Toast.LENGTH_SHORT).show();

                    // Track purchase for special mission (if active)
                    trackShopPurchaseForSpecialMission();

                    // Update UI
                    coinsTextView.setText(String.valueOf(currentUser.getCoins()));
                    for (ShopEquipmentFragment fragment : fragments) {
                        fragment.updateUserCoins(currentUser.getCoins());
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Greška pri unapređenju", Toast.LENGTH_SHORT).show();
                    // Rollback
                    currentUser.setCoins(currentUser.getCoins() + price);
                });
    }

    /**
     * Prati kupovinu u prodavnici za specijalnu misiju saveza
     */
    private void trackShopPurchaseForSpecialMission() {
        if (currentUser.getAllianceId() == null || currentUser.getAllianceId().isEmpty()) {
            // Korisnik nije u savezu, preskoči
            return;
        }

        // Proveri da li savez ima aktivnu specijalnu misiju
        allianceMissionService.getActiveMission(currentUser.getAllianceId(), new AllianceMissionService.OnMissionFetchedListener() {
            @Override
            public void onSuccess(AllianceMission mission) {
                if (mission == null || !mission.isActive()) {
                    // Nema aktivne misije, preskoči
                    return;
                }

                // Registruj kupovinu za specijalnu misiju
                allianceMissionService.trackShopPurchase(
                        userId,
                        mission.getFirebaseUid(),
                        new AllianceMissionService.OnProgressUpdatedListener() {
                            @Override
                            public void onSuccess(int damageDealt) {
                                if (damageDealt > 0) {
                                    android.util.Log.d("ShopActivity", "Special mission: Shop purchase dealt " + damageDealt + " damage");
                                }
                            }

                            @Override
                            public void onFailure(Exception e) {
                                android.util.Log.e("ShopActivity", "Failed to track shop purchase for special mission", e);
                            }
                        }
                );
            }

            @Override
            public void onFailure(Exception e) {
                android.util.Log.e("ShopActivity", "Failed to check for active mission", e);
            }
        });
    }
}
