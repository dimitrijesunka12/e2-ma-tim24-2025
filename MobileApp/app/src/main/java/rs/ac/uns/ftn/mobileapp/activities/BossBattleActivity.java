package rs.ac.uns.ftn.mobileapp.activities;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.mobileapp.R;
import rs.ac.uns.ftn.mobileapp.models.Boss;
import rs.ac.uns.ftn.mobileapp.models.BossBattle;
import rs.ac.uns.ftn.mobileapp.models.User;
import rs.ac.uns.ftn.mobileapp.models.UserEquipment;
import rs.ac.uns.ftn.mobileapp.repositories.BossRepository;
import rs.ac.uns.ftn.mobileapp.repositories.FirestoreUserRepository;
import rs.ac.uns.ftn.mobileapp.services.BossService;
import rs.ac.uns.ftn.mobileapp.services.BossBattleService;
import rs.ac.uns.ftn.mobileapp.utils.EquipmentFactory;

/**
 * Activity za Boss Battle prikaz i logiku
 * Prikazuje borbu sa bosom, HP barove, attack dugme, battle log i nagrade
 */
public class BossBattleActivity extends AppCompatActivity implements SensorEventListener {
    private static final String TAG = "BossBattleActivity";

    // UI elementi
    private LinearLayout layoutIntro;
    private Button btnStartBattle;
    private View layoutBattleContainer;
    private ImageView imgBoss;
    private View viewBossHpBar;
    private TextView txtBossHp;
    private TextView txtPlayerPp;
    private ImageView imgActiveEquipment;
    private TextView txtActiveEquipmentName;
    private TextView txtSuccessRate;
    private TextView txtAttacksRemaining;
    private Button btnAttack;
    private TextView txtBattleLog;
    private ScrollView scrollBattleLog;

    // Rewards UI
    private LinearLayout layoutRewards;
    private ImageView imgChest;
    private TextView txtShakeInstruction;
    private LinearLayout layoutRewardsDisplay;
    private TextView txtCoinsEarned;
    private LinearLayout layoutEquipmentDropped;
    private ImageView imgEquipmentReward;
    private TextView txtEquipmentName;
    private Button btnContinue;

    // Services & Repositories
    private BossService bossService;
    private BossBattleService bossBattleService;
    private BossRepository bossRepository;
    private FirestoreUserRepository userRepository;

    // Battle state
    private Boss currentBoss;
    private BossBattle currentBattle;
    private User currentUser;
    private int bossMaxHP;
    private List<String> equippedEquipmentIds;

    // Shake sensor
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private static final float SHAKE_THRESHOLD = 15.0f;
    private boolean chestOpened = false;

    public static Intent newIntent(Context context) {
        return new Intent(context, BossBattleActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_boss_battle);

        // Inicijalizuj servise
        bossService = new BossService(this);
        bossBattleService = new BossBattleService(this);
        bossRepository = new BossRepository();
        userRepository = new FirestoreUserRepository();

        // Inicijalizuj UI
        initializeViews();

        // Inicijalizuj shake senzor
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        // Učitaj level i equipped equipment IDs iz Intent-a
        equippedEquipmentIds = getIntent().getStringArrayListExtra("EQUIPPED_EQUIPMENT_IDS");
        if (equippedEquipmentIds == null) {
            equippedEquipmentIds = new ArrayList<>();
        }

        // Učitaj podatke i pokreni borbu
        loadBattleData();

        // Setup button listeners
        btnStartBattle.setOnClickListener(v -> startBattle());
        btnAttack.setOnClickListener(v -> performAttack());
        btnContinue.setOnClickListener(v -> finish());
    }

    private void initializeViews() {
        // Intro screen
        layoutIntro = findViewById(R.id.layout_intro);
        btnStartBattle = findViewById(R.id.btn_start_battle);
        layoutBattleContainer = findViewById(R.id.layout_battle_container);

        // Battle UI
        imgBoss = findViewById(R.id.img_boss);
        viewBossHpBar = findViewById(R.id.view_boss_hp_bar);
        txtBossHp = findViewById(R.id.txt_boss_hp);
        txtPlayerPp = findViewById(R.id.txt_player_pp);
        imgActiveEquipment = findViewById(R.id.img_active_equipment);
        txtActiveEquipmentName = findViewById(R.id.txt_active_equipment_name);
        txtSuccessRate = findViewById(R.id.txt_success_rate);
        txtAttacksRemaining = findViewById(R.id.txt_attacks_remaining);
        btnAttack = findViewById(R.id.btn_attack);
        txtBattleLog = findViewById(R.id.txt_battle_log);
        scrollBattleLog = findViewById(R.id.scroll_battle_log);

        // Rewards
        layoutRewards = findViewById(R.id.layout_rewards);
        imgChest = findViewById(R.id.img_chest);
        txtShakeInstruction = findViewById(R.id.txt_shake_instruction);
        layoutRewardsDisplay = findViewById(R.id.layout_rewards_display);
        txtCoinsEarned = findViewById(R.id.txt_coins_earned);
        layoutEquipmentDropped = findViewById(R.id.layout_equipment_dropped);
        imgEquipmentReward = findViewById(R.id.img_equipment_reward);
        txtEquipmentName = findViewById(R.id.txt_equipment_name);
        btnContinue = findViewById(R.id.btn_continue);
    }

    private void startBattle() {
        // Sakrij intro screen
        layoutIntro.setVisibility(View.GONE);

        // Prikaži battle UI
        layoutBattleContainer.setVisibility(View.VISIBLE);

        // Učitaj podatke i pokreni borbu
        loadBattleData();
    }

    private void loadBattleData() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Učitaj user-a
        userRepository.getUserByFirebaseUid(userId, new FirestoreUserRepository.OnUserFetchedListener() {
            @Override
            public void onSuccess(User user) {
                currentUser = user;

                // Dohvati trenutnog bossa (query po userId iz bosses collection)
                bossService.getCurrentBoss(userId, new BossService.OnBossFetchedListener() {
                    @Override
                    public void onSuccess(Boss boss) {
                        currentBoss = boss;
                        bossMaxHP = boss.getMaxHealthPoints();

                        // Kreiraj BossBattle sa equipped equipment IDs (koristi BossBattleService)
                        currentBattle = bossBattleService.createBossBattle(user, boss, equippedEquipmentIds);

                        // Ažuriraj UI
                        updateUI();
                        loadBossImage(true); // Učitaj idle sprite
                    }

                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(BossBattleActivity.this, "Failed to load boss: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(BossBattleActivity.this, "Failed to load user: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void updateUI() {
        // Boss HP
        int currentHP = currentBattle.getBossCurrentHP();
        txtBossHp.setText(currentHP + " / " + bossMaxHP);
        updateBossHpBar();

        // Player PP
        int playerPP = currentBattle.getPlayerPP();
        txtPlayerPp.setText(playerPP + " PP");

        // Active Equipment (TODO: kolega radi equipment system)
        txtActiveEquipmentName.setText("None");

        // Success Rate
        int successRatePercent = (int) (currentBattle.getSuccessRate() * 100);
        txtSuccessRate.setText("Attack Success Rate: " + successRatePercent + "%");

        // Attacks Remaining
        int attacksRemaining = currentBattle.getAttacksRemaining();
        txtAttacksRemaining.setText("Attacks Remaining: " + attacksRemaining + " / 5");

        // Disable attack button if no attacks left
        btnAttack.setEnabled(currentBattle.hasAttacksRemaining());
    }

    private void updateBossHpBar() {
        int currentHP = currentBattle.getBossCurrentHP();
        float hpPercentage = (float) currentHP / bossMaxHP;

        // Animiraj promenu širine HP bara
        ValueAnimator animator = ValueAnimator.ofFloat(1.0f, hpPercentage);
        animator.setDuration(500);
        animator.addUpdateListener(animation -> {
            float value = (float) animation.getAnimatedValue();
            ViewGroup.LayoutParams params = viewBossHpBar.getLayoutParams();

            // Kalkuliši širinu na osnovu parent width-a
            View parent = (View) viewBossHpBar.getParent();
            int parentWidth = parent.getWidth();
            params.width = (int) (parentWidth * value);
            viewBossHpBar.setLayoutParams(params);
        });
        animator.start();
    }

    /**
     * Učitava PNG sliku bossa (idle ili hit sprite)
     * Koristi fiksne slike: boss_idle.png i boss_hit.png
     */
    private void loadBossImage(boolean isIdle) {
        String spriteName = isIdle ? "boss_idle" : "boss_hit";
        int resId = getResources().getIdentifier(spriteName, "drawable", getPackageName());

        if (resId != 0) {
            imgBoss.setImageResource(resId);
        } else {
            // Fallback na placeholder
            imgBoss.setImageResource(R.drawable.boss_placeholder);
            android.util.Log.w(TAG, "Boss sprite not found: " + spriteName);
        }

        if (isIdle) {
            // Jednostavna "breathe" animacija za idle
            ScaleAnimation scaleAnimation = new ScaleAnimation(
                    1.0f, 1.05f,  // X scale
                    1.0f, 1.05f,  // Y scale
                    Animation.RELATIVE_TO_SELF, 0.5f,
                    Animation.RELATIVE_TO_SELF, 0.5f
            );
            scaleAnimation.setDuration(1500);
            scaleAnimation.setRepeatCount(Animation.INFINITE);
            scaleAnimation.setRepeatMode(Animation.REVERSE);
            imgBoss.startAnimation(scaleAnimation);
        }
    }

    private void performAttack() {
        if (!currentBattle.hasAttacksRemaining()) {
            return;
        }

        // Disable attack button tokom animacije
        btnAttack.setEnabled(false);

        // Izvrši napad
        boolean attackHit = bossService.executeAttack(currentBattle);

        // Animiraj bossa (hit or miss)
        if (attackHit) {
            loadBossImage(false); // Učitaj hit sprite
            playBossHitAnimation();
            int damageDealt = currentBattle.getPlayerPP();
            addToBattleLog("⚔️ Attack HIT! Dealt " + damageDealt + " damage!");
        } else {
            playBossMissAnimation();
            addToBattleLog("💨 Attack MISSED!");
        }

        // Delay za animaciju, pa update UI
        new Handler().postDelayed(() -> {
            updateUI();

            // Proveri da li je borba završena
            boolean battleEnded = bossService.checkBattleEnd(currentBattle, currentBoss);
            if (battleEnded) {
                endBattle();
            } else {
                // Vrati idle sprite
                loadBossImage(true);
            }
        }, 800);
    }

    private void playBossHitAnimation() {
        imgBoss.clearAnimation();

        // Shake animacija za hit
        ObjectAnimator shakeX = ObjectAnimator.ofFloat(imgBoss, "translationX", 0, -25, 25, -25, 25, -15, 15, -5, 5, 0);
        shakeX.setDuration(500);
        shakeX.setInterpolator(new AccelerateDecelerateInterpolator());

        // Flash crveno (alpha animacija)
        imgBoss.setAlpha(0.5f);
        ObjectAnimator alphaAnimator = ObjectAnimator.ofFloat(imgBoss, "alpha", 0.5f, 1.0f);
        alphaAnimator.setDuration(500);

        shakeX.start();
        alphaAnimator.start();
    }

    private void playBossMissAnimation() {
        imgBoss.clearAnimation();

        // Blagi dodge animacija
        ObjectAnimator dodgeX = ObjectAnimator.ofFloat(imgBoss, "translationX", 0, 15, 0);
        dodgeX.setDuration(400);
        dodgeX.start();
    }

    private void addToBattleLog(String message) {
        txtBattleLog.append(message + "\n");

        // Auto-scroll do dna
        scrollBattleLog.post(() -> scrollBattleLog.fullScroll(View.FOCUS_DOWN));
    }

    private void endBattle() {
        if (currentBattle.getStatus() == BossBattle.BattleStatus.WON) {
            if (currentBattle.isBossDefeated()) {
                addToBattleLog("\n🎉 VICTORY! Boss defeated!");
            } else {
                addToBattleLog("\n⭐ PARTIAL VICTORY! 50%+ HP reduced!");
            }
        } else {
            addToBattleLog("\n💀 DEFEAT! Boss survived...");
        }

        // Disable attack button
        btnAttack.setEnabled(false);

        // Delay pa prikaži nagrade
        new Handler().postDelayed(() -> {
            if (currentBattle.getStatus() == BossBattle.BattleStatus.WON) {
                showRewards();
            } else {
                // Samo finish ako je izgubio
                new Handler().postDelayed(this::finish, 2000);
            }
        }, 1500);
    }

    private void showRewards() {
        layoutRewards.setVisibility(View.VISIBLE);

        // Učitaj chest_closed.png sliku
        int chestResId = getResources().getIdentifier("chest_closed", "drawable", getPackageName());
        if (chestResId != 0) {
            imgChest.setImageResource(chestResId);
        } else {
            imgChest.setImageResource(R.drawable.boss_placeholder); // Fallback
            android.util.Log.w(TAG, "chest_closed.png not found");
        }

        // Startuj shake senzor listener
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    private void openChest() {
        if (chestOpened) return;
        chestOpened = true;

        // Stop shake senzor
        sensorManager.unregisterListener(this);

        // Promeni na chest_open.png sliku
        int chestOpenResId = getResources().getIdentifier("chest_open", "drawable", getPackageName());
        if (chestOpenResId != 0) {
            imgChest.setImageResource(chestOpenResId);
        } else {
            android.util.Log.w(TAG, "chest_open.png not found");
        }

        // Chest animacija
        ScaleAnimation openAnimation = new ScaleAnimation(
                1.0f, 1.2f,
                1.0f, 1.2f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f
        );
        openAnimation.setDuration(500);
        openAnimation.setFillAfter(true);
        imgChest.startAnimation(openAnimation);

        // Sakrij shake instruction
        txtShakeInstruction.setVisibility(View.GONE);

        // Prikaži nagrade nakon animacije
        new Handler().postDelayed(() -> {
            displayRewards();

            // Ažuriraj bossa u Firestore - označi kao pobeđenog (isDefeated = true)
            if (currentBattle.isBossDefeated()) {
                bossRepository.markBossAsDefeated(
                        currentBoss.getId(),
                        new BossRepository.OnBossUpdatedListener() {
                            @Override
                            public void onSuccess() {
                                android.util.Log.d(TAG, "Boss marked as defeated");
                            }

                            @Override
                            public void onFailure(Exception e) {
                                Toast.makeText(BossBattleActivity.this, "Failed to update boss", Toast.LENGTH_SHORT).show();
                            }
                        }
                );
            }

            // Ažuriraj user coins u Firestore
            currentUser.setCoins(currentUser.getCoins() + currentBattle.getCoinsEarned());
            userRepository.updateUser(currentUser, new FirestoreUserRepository.OnUserUpdatedListener() {
                @Override
                public void onSuccess() {
                    android.util.Log.d(TAG, "User coins updated");
                }

                @Override
                public void onFailure(Exception e) {
                    Toast.makeText(BossBattleActivity.this, "Failed to update coins", Toast.LENGTH_SHORT).show();
                }
            });
        }, 500);
    }

    private void displayRewards() {
        imgChest.setVisibility(View.GONE);
        layoutRewardsDisplay.setVisibility(View.VISIBLE);

        // Prikaži coins
        int coinsEarned = currentBattle.getCoinsEarned();
        txtCoinsEarned.setText("💰 +" + coinsEarned + " Coins");

        // Prikaži equipment ako je dropovan
        String equipmentId = currentBattle.getEquipmentDropped();
        if (equipmentId != null) {
            layoutEquipmentDropped.setVisibility(View.VISIBLE);

            // TODO: Prikazati pravu sliku i naziv opreme kada kolega završi equipment system
            txtEquipmentName.setText(equipmentId);
        }
    }

    // Shake senzor callback
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            float acceleration = (float) Math.sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH;

            if (acceleration > SHAKE_THRESHOLD) {
                openChest();
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Ne treba nam
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Unregister shake senzor
        sensorManager.unregisterListener(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-register shake senzor ako je chest vidljiv
        if (layoutRewards.getVisibility() == View.VISIBLE && !chestOpened && accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }
}
