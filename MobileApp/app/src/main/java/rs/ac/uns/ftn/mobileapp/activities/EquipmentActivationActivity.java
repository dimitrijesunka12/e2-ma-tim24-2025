package rs.ac.uns.ftn.mobileapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.adapters.EquipmentActivationAdapter;
import rs.ac.uns.ftn.mobileapp.models.Equipment;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

public class EquipmentActivationActivity extends AppCompatActivity
        implements EquipmentActivationAdapter.OnEquipmentActionListener {

    private RecyclerView equippedRecyclerView;
    private RecyclerView unequippedRecyclerView;
    private TextView emptyEquippedTextView;
    private TextView emptyUnequippedTextView;
    private Button backButton;
    private Button startBattleButton;

    private EquipmentActivationAdapter equippedAdapter;
    private EquipmentActivationAdapter unequippedAdapter;

    private FirestoreUserRepository firestoreUserRepository;
    private FirebaseAuth firebaseAuth;
    private User currentUser;

    private List<UserEquipment> equippedList;
    private List<UserEquipment> unequippedList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_equipment_activation);

        initializeViews();
        firebaseAuth = FirebaseAuth.getInstance();
        firestoreUserRepository = new FirestoreUserRepository();

        setupClickListeners();
        loadUserData();
    }

    private void initializeViews() {
        equippedRecyclerView = findViewById(R.id.equippedRecyclerView);
        unequippedRecyclerView = findViewById(R.id.unequippedRecyclerView);
        emptyEquippedTextView = findViewById(R.id.emptyEquippedTextView);
        emptyUnequippedTextView = findViewById(R.id.emptyUnequippedTextView);
        backButton = findViewById(R.id.backButton);
        startBattleButton = findViewById(R.id.startBattleButton);

        // Setup RecyclerViews
        equippedRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        unequippedRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Initialize empty lists
        equippedList = new ArrayList<>();
        unequippedList = new ArrayList<>();

        // Setup adapters
        equippedAdapter = new EquipmentActivationAdapter(equippedList, true, this);
        unequippedAdapter = new EquipmentActivationAdapter(unequippedList, false, this);

        equippedRecyclerView.setAdapter(equippedAdapter);
        unequippedRecyclerView.setAdapter(unequippedAdapter);
    }

    private void setupClickListeners() {
        backButton.setOnClickListener(v -> finish());

        startBattleButton.setOnClickListener(v -> startBattle());
    }

    private void loadUserData() {
        String uid = firebaseAuth.getCurrentUser().getUid();

        firestoreUserRepository.getUserByFirebaseUid(uid,
                new FirestoreUserRepository.OnUserFetchedListener() {
                    @Override
                    public void onSuccess(User user) {
                        currentUser = user;
                        updateEquipmentLists();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(EquipmentActivationActivity.this,
                                "Greška pri učitavanju opreme",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void updateEquipmentLists() {
        if (currentUser == null || currentUser.getInventory() == null) {
            showEmptyStates(true, true);
            return;
        }

        List<UserEquipment> inventory = currentUser.getInventory();

        // Separate equipped and unequipped items
        equippedList.clear();
        unequippedList.clear();

        for (UserEquipment equipment : inventory) {
            if (equipment.isEquipped()) {
                equippedList.add(equipment);
            } else {
                unequippedList.add(equipment);
            }
        }

        // Update adapters
        equippedAdapter.updateEquipmentList(equippedList);
        unequippedAdapter.updateEquipmentList(unequippedList);

        // Show/hide empty states
        showEmptyStates(equippedList.isEmpty(), unequippedList.isEmpty());
    }

    private void showEmptyStates(boolean showEquippedEmpty, boolean showUnequippedEmpty) {
        if (showEquippedEmpty) {
            emptyEquippedTextView.setVisibility(View.VISIBLE);
            equippedRecyclerView.setVisibility(View.GONE);
        } else {
            emptyEquippedTextView.setVisibility(View.GONE);
            equippedRecyclerView.setVisibility(View.VISIBLE);
        }

        if (showUnequippedEmpty) {
            emptyUnequippedTextView.setVisibility(View.VISIBLE);
            unequippedRecyclerView.setVisibility(View.GONE);
        } else {
            emptyUnequippedTextView.setVisibility(View.GONE);
            unequippedRecyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onEquipClicked(UserEquipment userEquipment) {
        // Mark equipment as equipped
        userEquipment.setEquipped(true);

        // Update local lists
        updateEquipmentLists();

        // Save to Firestore
        saveInventoryToFirestore();

        Toast.makeText(this, "Oprema aktivirana!", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onUnequipClicked(UserEquipment userEquipment) {
        // Mark equipment as unequipped
        userEquipment.setEquipped(false);

        // Update local lists
        updateEquipmentLists();

        // Save to Firestore
        saveInventoryToFirestore();

        Toast.makeText(this, "Oprema deaktivirana!", Toast.LENGTH_SHORT).show();
    }

    private void saveInventoryToFirestore() {
        if (currentUser == null) {
            return;
        }

        String uid = firebaseAuth.getCurrentUser().getUid();

        firestoreUserRepository.updateInventory(uid, currentUser.getInventory(),
                new FirestoreUserRepository.OnUserUpdatedListener() {
                    @Override
                    public void onSuccess() {
                        // Inventory saved successfully
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(EquipmentActivationActivity.this,
                                "Greška pri čuvanju opreme",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void startBattle() {
        if (currentUser == null) {
            Toast.makeText(this, "Greška pri učitavanju korisnika", Toast.LENGTH_SHORT).show();
            return;
        }

        List<UserEquipment> inventory = currentUser.getInventory();
        if (inventory == null) {
            // No equipment, just navigate back
            finish();
            return;
        }

        // FIRST: Collect equipped equipment IDs to pass to BossBattleActivity
        // This must be done BEFORE removing items from inventory
        List<String> equippedEquipmentIds = new ArrayList<>();
        for (UserEquipment equipment : inventory) {
            if (equipment.isEquipped()) {
                equippedEquipmentIds.add(equipment.getEquipmentId());
            }
        }

        // THEN: Process all equipped items and mark depleted ones for removal
        List<UserEquipment> itemsToRemove = new ArrayList<>();

        for (UserEquipment userEquipment : inventory) {
            if (userEquipment.isEquipped()) {
                // Get equipment template to check if it's permanent
                Equipment equipment = EquipmentFactory.getEquipmentById(userEquipment.getEquipmentId());

                if (equipment != null) {
                    // Don't decrement uses for:
                    // 1. Permanent items (isPermanent = true)
                    // 2. Weapons (remainingUses = -1, unlimited uses)
                    if (!equipment.isPermanent() && userEquipment.getRemainingUses() != -1) {
                        // Decrement remaining uses for regular potions and clothing
                        boolean stillUsable = userEquipment.decrementUses();

                        // If item is depleted (remainingUses = 0), mark for removal
                        if (!stillUsable) {
                            itemsToRemove.add(userEquipment);
                        }
                    }
                    // Permanent items and weapons stay in inventory forever
                }
            }
        }

        // Remove depleted items from inventory
        for (UserEquipment item : itemsToRemove) {
            currentUser.removeFromInventory(item.getId());
        }

        // Save updated inventory to Firestore
        String uid = firebaseAuth.getCurrentUser().getUid();
        firestoreUserRepository.updateInventory(uid, currentUser.getInventory(),
                new FirestoreUserRepository.OnUserUpdatedListener() {
                    @Override
                    public void onSuccess() {
                        // Show message about consumed equipment
                        if (!itemsToRemove.isEmpty()) {
                            Toast.makeText(EquipmentActivationActivity.this,
                                    "Potrošena oprema je uklonjena iz inventara",
                                    Toast.LENGTH_SHORT).show();
                        }

                        // Navigate to BossBattleActivity with equipped items
                        Intent intent = new Intent(EquipmentActivationActivity.this, BossBattleActivity.class);
                        intent.putExtra("BOSS_LEVEL", currentUser.getLevel());
                        intent.putStringArrayListExtra("EQUIPPED_EQUIPMENT_IDS",
                                new ArrayList<>(equippedEquipmentIds));
                        startActivity(intent);
                        finish();
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(EquipmentActivationActivity.this,
                                "Greška pri čuvanju opreme. Pokušajte ponovo.",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
