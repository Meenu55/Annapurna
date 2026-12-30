// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;

import com.example.annapurna.databinding.ActivityRecipeDetailBinding;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class RecipeDetailActivity extends BaseActivity {

    public static final String EXTRA_RECIPE_ID = "RECIPE_ID";
    public static final int RESULT_RECIPE_DELETED = 2001;
    private static final String TAG = "RecipeDetail";

    // Saved-instance state for the cooking session, so activity recreation
    // (theme/language change, process death) resumes where the user left off.
    private static final String STATE_COOKING_MODE_OPEN = "state_cooking_mode_open";
    private static final String STATE_KEEP_SCREEN_ON = "state_keep_screen_on";
    private static final String STATE_STEP_INDEX = "state_step_index";
    private static final String STATE_SERVING_COUNT = "state_serving_count";
    private static final String STATE_LAST_BASE_SERVINGS = "state_last_base_servings";
    private static final String STATE_USE_METRIC_UNITS = "state_use_metric_units";
    private static final String STATE_ASKED_NOTIFICATION_PERMISSION =
            "state_asked_notification_permission";
    private static final String STATE_TIMER_COUNTDOWN_MODE = "state_timer_countdown_mode";
    private static final String STATE_TIMER_RUNNING = "state_timer_running";
    private static final String STATE_TIMER_SECONDS_ELAPSED = "state_timer_seconds_elapsed";
    private static final String STATE_TIMER_COUNTDOWN_REMAINING =
            "state_timer_countdown_remaining";
    private static final String STATE_TIMER_LAST_TICK_MS = "state_timer_last_tick_ms";

    /** Older extra key some callers still use for the recipe id. */
    private static final String EXTRA_RECIPE_ID_LEGACY = "EXTRA_RECIPE_ID";
    private static final String MIME_TEXT_PLAIN = "text/plain";
    private static final String TTS_STEP_UTTERANCE_PREFIX = "RecipeStep_";

    private ActivityRecipeDetailBinding binding;
    private RecipeViewModel recipeViewModel;
    private LiveData<RecipeEntity> observedRecipeLiveData;
    private int recipeId = -1;
    private RecipeEntity currentRecipe;
    private TextToSpeech textToSpeech;
    private boolean isTtsReady = false;
    private Locale ttsLocale = Locale.getDefault();
    private boolean ttsUsedFallbackLanguage = false;
    private boolean isTtsPlayingAll = false;
    private final List<String> instructionSteps = new ArrayList<>();
    private int currentStepIndex = 0;

    private int servingCount = RecipeScalerUtil.DEFAULT_BASE_SERVINGS;
    private int lastBaseServings = -1;
    private boolean useMetricUnits = false;
    private boolean askedNotificationPermissionThisSession = false;
    private int detectedStepTimerMinutes = 0;
    private boolean pendingCookingModeOpen = false;
    private boolean pendingKeepScreenOn = true;

    private CookingTimerController timerController;
    private RecipeMediaController mediaController;
    private android.hardware.SensorManager sensorManager;
    private android.hardware.Sensor proximitySensor;
    private final KitchenSensorsAndMotionUtil.ProximityWaveDetector proximityDetector =
            new KitchenSensorsAndMotionUtil.ProximityWaveDetector(3.0f, 900L);
    private final android.hardware.SensorEventListener proximityListener =
            new android.hardware.SensorEventListener() {
                @Override
                public void onSensorChanged(android.hardware.SensorEvent event) {
                    boolean cookingOpen = binding != null
                            && binding.cookingMode.layoutCookingOverlay.getVisibility() == View.VISIBLE;
                    if (!cookingOpen || event == null || event.values == null || event.values.length == 0) {
                        return;
                    }
                    if (proximityDetector.onDistanceReading(event.values[0], System.currentTimeMillis())) {
                        if (currentStepIndex + 1 < instructionSteps.size()) {
                            currentStepIndex++;
                            updateStepIndicator();
                            renderCookingOverlayStep();
                        }
                    }
                }

                @Override
                public void onAccuracyChanged(android.hardware.Sensor sensor, int accuracy) {
                }
            };

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                NotificationPermissionHelper.onPermissionResult(
                        this, Boolean.TRUE.equals(isGranted));
                // Notification permission is optional; foreground chimes and in-app dialog still work if denied.
            });

    private final ActivityResultLauncher<String> createMarkdownLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/markdown"), uri -> {
                if (uri != null && currentRecipe != null) {
                    writeRecipeExportToUri(uri,
                            RecipeScalerUtil.formatRecipeMarkdown(currentRecipe, servingCount, useMetricUnits));
                }
            });

    private final ActivityResultLauncher<String> createHtmlLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/html"), uri -> {
                if (uri != null && currentRecipe != null) {
                    writeRecipeExportToUri(uri,
                            RecipeScalerUtil.formatRecipeHtml(currentRecipe, servingCount, useMetricUnits));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecipeDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getIntent() != null) {
            recipeId = getIntent().getIntExtra(EXTRA_RECIPE_ID, -1);
            if (recipeId == -1) {
                recipeId = getIntent().getIntExtra(EXTRA_RECIPE_ID_LEGACY, -1);
            }
        }

        if (recipeId == -1) {
            Toast.makeText(this, R.string.toast_recipe_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        restoreSessionFields(savedInstanceState);

        timerController = new CookingTimerController(
                this,
                binding.txtTimerDisplay,
                binding.btnStartTimer,
                binding.cookingMode.txtCookingTimerDisplay,
                binding.cookingMode.btnCookingTimerToggle,
                new CookingTimerController.HostCallbacks() {
                    @Override
                    public int getRecipeId() {
                        return recipeId;
                    }

                    @Override
                    public String getRecipeName() {
                        return currentRecipe != null ? currentRecipe.getName() : getString(R.string.app_name);
                    }

                    @Override
                    public void onRequestNotificationPermissionIfNeeded() {
                        requestNotificationPermissionIfNeeded();
                    }

                    @Override
                    public void onCountdownCompletedInForeground(String recipeName) {
                        if (!isFinishing() && !isDestroyed()) {
                            new MaterialAlertDialogBuilder(RecipeDetailActivity.this)
                                    .setTitle(R.string.timer_finished_title)
                                    .setMessage(getString(R.string.timer_finished_toast, recipeName))
                                    .setPositiveButton(R.string.action_ok, null)
                                    .show();
                        }
                    }
                }
        );

        mediaController = new RecipeMediaController(
                this,
                binding,
                new RecipeMediaController.HostCallbacks() {
                    @Override
                    public void onApplyKeepScreenOn() {
                        applyCurrentKeepScreenOnState();
                    }

                    @Override
                    public void onSavePlaybackPosition(long newPosition) {
                        if (currentRecipe != null) {
                            currentRecipe.setVideoPlaybackPosition(newPosition);
                            recipeViewModel.updateRecipe(currentRecipe);
                        }
                    }
                }
        );

        setupOnBackPressedDispatcher();
        initViews();
        applyRestoredSessionState(savedInstanceState);
        setupViewModel();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_COOKING_MODE_OPEN,
                binding != null
                        && binding.cookingMode.layoutCookingOverlay.getVisibility() == View.VISIBLE);
        outState.putBoolean(STATE_KEEP_SCREEN_ON,
                binding != null && binding.cookingMode.switchCookingKeepScreenOn.isChecked());
        outState.putInt(STATE_STEP_INDEX, currentStepIndex);
        outState.putInt(STATE_SERVING_COUNT, servingCount);
        outState.putInt(STATE_LAST_BASE_SERVINGS, lastBaseServings);
        outState.putBoolean(STATE_USE_METRIC_UNITS, useMetricUnits);
        outState.putBoolean(STATE_ASKED_NOTIFICATION_PERMISSION,
                askedNotificationPermissionThisSession);
        if (timerController != null) {
            outState.putBoolean(STATE_TIMER_COUNTDOWN_MODE, timerController.isCountdownMode());
            outState.putBoolean(STATE_TIMER_RUNNING, timerController.isRunning());
            outState.putLong(STATE_TIMER_SECONDS_ELAPSED, timerController.getSecondsElapsed());
            outState.putLong(STATE_TIMER_COUNTDOWN_REMAINING,
                    timerController.getCountdownRemainingSeconds());
            outState.putLong(STATE_TIMER_LAST_TICK_MS, timerController.getLastTickElapsedMs());
        }
    }

    private void restoreSessionFields(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            return;
        }
        pendingCookingModeOpen = savedInstanceState.getBoolean(STATE_COOKING_MODE_OPEN, false);
        pendingKeepScreenOn = savedInstanceState.getBoolean(STATE_KEEP_SCREEN_ON, true);
        currentStepIndex = Math.max(0, savedInstanceState.getInt(STATE_STEP_INDEX, 0));
        servingCount = RecipeDetailHelper.clampServingCount(savedInstanceState.getInt(
                STATE_SERVING_COUNT, RecipeScalerUtil.DEFAULT_BASE_SERVINGS));
        // Restoring the base servings keeps the recipe observer from overwriting
        // the restored serving count with the recipe's default on first load.
        lastBaseServings = savedInstanceState.getInt(STATE_LAST_BASE_SERVINGS, -1);
        useMetricUnits = savedInstanceState.getBoolean(STATE_USE_METRIC_UNITS, false);
        askedNotificationPermissionThisSession = savedInstanceState.getBoolean(
                STATE_ASKED_NOTIFICATION_PERMISSION, false);
    }

    private void applyRestoredSessionState(Bundle savedInstanceState) {
        updateUnitToggleLabel();
        if (savedInstanceState == null) {
            return;
        }
        if (timerController != null && savedInstanceState.containsKey(STATE_TIMER_RUNNING)) {
            // Restores mode/running state against the original timer anchor;
            // the pending background alert is left exactly as scheduled.
            timerController.restoreTimerState(
                    savedInstanceState.getBoolean(STATE_TIMER_COUNTDOWN_MODE, false),
                    savedInstanceState.getBoolean(STATE_TIMER_RUNNING, false),
                    savedInstanceState.getLong(STATE_TIMER_SECONDS_ELAPSED, 0L),
                    savedInstanceState.getLong(STATE_TIMER_COUNTDOWN_REMAINING, 0L),
                    savedInstanceState.getLong(STATE_TIMER_LAST_TICK_MS, 0L));
        }
        if (pendingCookingModeOpen) {
            showCookingOverlay(pendingKeepScreenOn);
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (askedNotificationPermissionThisSession) {
            return;
        }
        if (NotificationPermissionHelper.requestIfNeeded(this, notificationPermissionLauncher)) {
            askedNotificationPermissionThisSession = true;
        }
    }

    private void setupOnBackPressedDispatcher() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mediaController != null && mediaController.handleBackPressed()) {
                    return;
                }
                if (binding != null && binding.cookingMode.layoutCookingOverlay.getVisibility() == View.VISIBLE) {
                    closeCookingMode();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (mediaController != null) {
            mediaController.onStart(currentRecipe);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (getWindow() != null) {
            getWindow().getDecorView().post(this::applyCurrentKeepScreenOnState);
        }
        if (mediaController != null) {
            mediaController.onResume();
        }
        if (timerController != null) {
            timerController.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterProximitySensor();
        if (mediaController != null) {
            mediaController.onPause();
        }
    }

    private void applyCurrentKeepScreenOnState() {
        boolean keepOn = (binding != null && binding.cookingMode.layoutCookingOverlay.getVisibility() == View.VISIBLE)
                ? binding.cookingMode.switchCookingKeepScreenOn.isChecked()
                : ThemeHelper.isCookingModeEnabled(this);
        updateCookingMode(keepOn);
    }

    /**
     * Calculates dynamic serving multiplier for continuous serving slider adjustments.
     */
    public static float calculateDynamicServingMultiplier(int baseServings, float sliderValue) {
        int base = Math.max(1, baseServings);
        float target = Math.max(0.5f, sliderValue);
        return target / (float) base;
    }

    /**
     * Formats on-device local LLM culinary assistant prompt context.
     */
    public static String generateOnDeviceCulinaryAiPrompt(RecipeEntity recipe, String userQuery) {
        if (recipe == null) return "System: Offline Chef Assistant\nQuery: " + (userQuery != null ? userQuery : "");
        String recipeName = recipe.getName() != null ? recipe.getName() : "Recipe";
        String ingredients = recipe.getIngredients() != null ? recipe.getIngredients() : "";
        return "Context: Recipe '" + recipeName + "' with ingredients [" + ingredients + "]\nUser Query: " + (userQuery != null ? userQuery : "Suggest ingredient substitution.");
    }

    private void updateCookingMode(boolean enabled) {
        if (enabled) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            getWindow().getDecorView().setKeepScreenOn(true);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setTurnScreenOn(true);
            }
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            getWindow().getDecorView().setKeepScreenOn(false);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setTurnScreenOn(false);
            }
        }
    }

    private void initViews() {
        AccessibilityUtils.setHeading(binding.txtDetailTitle);
        AccessibilityUtils.setHeading(binding.lblIngredients);
        AccessibilityUtils.setHeading(binding.lblInstructions);
        AccessibilityUtils.setHeading(binding.cookingMode.txtCookingModeTitle);
        AccessibilityUtils.setPaneTitle(
                binding.cookingMode.layoutCookingOverlay, getString(R.string.cooking_mode_title));
        binding.btnTimer5m.setContentDescription(
                getResources().getQuantityString(R.plurals.desc_timer_preset_plurals, 5, 5));
        binding.btnTimer10m.setContentDescription(
                getResources().getQuantityString(R.plurals.desc_timer_preset_plurals, 10, 10));
        binding.btnTimer15m.setContentDescription(
                getResources().getQuantityString(R.plurals.desc_timer_preset_plurals, 15, 15));
        updateServingDisplay();
        mediaController.setupWebView();
        initTextToSpeech();
        setupListeners();
    }

    private int getBaseServings() {
        return currentRecipe != null ? currentRecipe.getServings() : RecipeScalerUtil.DEFAULT_BASE_SERVINGS;
    }

    private void updateServingDisplay() {
        binding.txtServingCount.setText(getResources().getQuantityString(
                R.plurals.servings_count_plurals, servingCount, servingCount));
        if (currentRecipe != null) {
            KitchenFeatureHelpers.savePreferredServings(this, currentRecipe.getId(), servingCount);
            populateNutrition(currentRecipe);
            populateIngredientsChecklist(currentRecipe.getIngredients());
        }
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnDecreaseServings.setOnClickListener(v -> {
            if (servingCount > RecipeDetailHelper.MIN_SERVINGS) {
                servingCount--;
                updateServingDisplay();
            } else {
                AccessibilityUtils.announce(
                        binding.txtServingCount, binding.txtServingCount.getText());
            }
        });

        binding.btnIncreaseServings.setOnClickListener(v -> {
            if (servingCount < RecipeDetailHelper.MAX_SERVINGS) {
                servingCount++;
                updateServingDisplay();
            } else {
                AccessibilityUtils.announce(
                        binding.txtServingCount, binding.txtServingCount.getText());
            }
        });

        binding.btnCopyIngredients.setOnClickListener(v -> copyIngredientsToClipboard());

        binding.btnToggleUnits.setOnClickListener(v -> {
            useMetricUnits = !useMetricUnits;
            updateUnitToggleLabel();
            if (currentRecipe != null) {
                populateIngredientsChecklist(currentRecipe.getIngredients());
            }
            AccessibilityUtils.announce(
                    binding.btnToggleUnits, binding.btnToggleUnits.getText());
        });

        binding.btnDetailFavorite.setOnClickListener(v -> {
            if (currentRecipe != null) {
                recipeViewModel.toggleFavorite(currentRecipe.getId(), currentRecipe.isFavorite());
                AccessibilityUtils.announce(binding.getRoot(), getString(
                        currentRecipe.isFavorite()
                                ? R.string.announce_favorite_removed
                                : R.string.announce_favorite_added,
                        currentRecipe.getName()));
            }
        });

        binding.btnDetailDuplicate.setOnClickListener(v -> {
            if (currentRecipe != null) duplicateCurrentRecipe();
        });

        binding.btnDetailShare.setOnClickListener(v -> {
            if (currentRecipe != null) shareRecipe(currentRecipe);
        });
        binding.btnDetailShare.setOnLongClickListener(v -> {
            if (currentRecipe != null) {
                RecipePrintHelper.printRecipe(this, currentRecipe, servingCount);
                return true;
            }
            return false;
        });

        binding.btnStartTimer.setOnClickListener(v -> timerController.toggleTimerRunning());
        binding.cookingMode.btnCookingTimerToggle.setOnClickListener(v -> timerController.toggleTimerRunning());
        binding.btnResetTimer.setOnClickListener(v -> timerController.resetTimer());

        binding.btnTimer5m.setOnClickListener(v -> timerController.startCountdownMinutes(5));
        binding.btnTimer10m.setOnClickListener(v -> timerController.startCountdownMinutes(10));
        binding.btnTimer15m.setOnClickListener(v -> timerController.startCountdownMinutes(15));
        binding.btnTimer20m.setOnClickListener(v -> timerController.startCountdownMinutes(20));
        binding.btnTimer30m.setOnClickListener(v -> timerController.startCountdownMinutes(30));
        binding.btnTimerCustom.setOnClickListener(v -> timerController.showCustomTimerDialog(this));

        binding.btnEditRecipe.setOnClickListener(v -> {
            if (currentRecipe != null) {
                Intent intent = new Intent(this, AddRecipeActivity.class);
                intent.putExtra(EXTRA_RECIPE_ID, currentRecipe.getId());
                startActivity(intent);
            }
        });

        binding.btnOpenExternal.setOnClickListener(v -> mediaController.openExternalVideoLink(currentRecipe));
        binding.btnMediaOpenApp.setOnClickListener(v -> mediaController.openExternalVideoLink(currentRecipe));
        binding.layoutVideoPlayOverlay.setOnClickListener(v -> {
            if (!mediaController.isInlineWebPlayerActive()) {
                mediaController.toggleInlineWebPlayer(currentRecipe);
                AccessibilityUtils.requestAccessibilityFocus(binding.btnMediaPlayToggle);
                AccessibilityUtils.announce(
                        binding.btnMediaPlayToggle, binding.btnMediaPlayToggle.getText());
            }
        });
        binding.btnMediaPlayToggle.setOnClickListener(v -> {
            mediaController.toggleInlineWebPlayer(currentRecipe);
            AccessibilityUtils.announce(
                    binding.btnMediaPlayToggle, binding.btnMediaPlayToggle.getText());
        });

        binding.btnDeleteRecipe.setOnClickListener(v -> confirmDeletion());

        binding.btnAddToGroceryList.setOnClickListener(v -> addIngredientsToGroceryList());
        binding.btnAddToMealPlan.setOnClickListener(v -> showAddToMealPlanDialog());

        binding.btnSpeakInstructions.setOnClickListener(v -> toggleSpeakInstructions());
        binding.btnPrevStep.setOnClickListener(v -> speakStepAt(currentStepIndex - 1));
        binding.btnNextStep.setOnClickListener(v -> speakStepAt(currentStepIndex + 1));

        // Step-by-Step Cooking Mode Overlay
        binding.btnCookingMode.setOnClickListener(v -> openCookingMode());
        binding.btnCookingMode.setOnLongClickListener(v -> {
            if (currentRecipe != null) {
                KitchenToolsDialogHelper.showMenu(this, currentRecipe, servingCount, currentStepIndex);
                return true;
            }
            return false;
        });
        binding.btnStickyCookNow.setOnClickListener(v -> {
            UiPolishHelper.performGentleHaptic(v);
            openCookingMode();
        });
        binding.btnStickyAddGrocery.setOnClickListener(v -> binding.btnAddToGroceryList.performClick());
        binding.scrollDetailContent.setOnScrollChangeListener(
                (androidx.core.widget.NestedScrollView.OnScrollChangeListener) (v, scrollX, scrollY, oldX, oldY) -> {
                    float thresholdPx = UiPolishHelper.dpToPx(this, 160);
                    float alpha = Math.max(0f, Math.min(1f, (scrollY - thresholdPx * 0.4f) / thresholdPx));
                    binding.txtTopBarRecipeTitle.setAlpha(alpha);
                });
        binding.cookingMode.btnCookingIngredients.setOnClickListener(v -> showCookingIngredientsSheet());
        binding.cookingMode.btnCookingStepTimer.setOnClickListener(v -> {
            UiPolishHelper.performGentleHaptic(v);
            if (detectedStepTimerMinutes > 0 && timerController != null) {
                timerController.startCountdownMinutes(detectedStepTimerMinutes);
            }
        });
        binding.cookingMode.btnExitCookingMode.setOnClickListener(v -> closeCookingMode());
        binding.cookingMode.switchCookingKeepScreenOn.setOnCheckedChangeListener((btn, isChecked) -> {
            if (binding.cookingMode.layoutCookingOverlay.getVisibility() == View.VISIBLE) {
                updateCookingMode(isChecked);
            }
        });
        binding.cookingMode.btnCookingPrev.setOnClickListener(v -> {
            if (currentStepIndex > 0) {
                UiPolishHelper.performGentleHaptic(v);
                currentStepIndex--;
                updateStepIndicator();
                renderCookingOverlayStep();
            }
        });
        binding.cookingMode.btnCookingNext.setOnClickListener(v -> {
            if (currentStepIndex + 1 < instructionSteps.size()) {
                UiPolishHelper.performGentleHaptic(v);
                currentStepIndex++;
                updateStepIndicator();
                renderCookingOverlayStep();
            }
        });
        binding.cookingMode.btnCookingSpeak.setOnClickListener(v -> {
            UiPolishHelper.performGentleHaptic(v);
            isTtsPlayingAll = false;
            speakStepAt(currentStepIndex);
        });
    }

    private void duplicateCurrentRecipe() {
        if (currentRecipe == null) return;
        String copyName = getString(R.string.duplicate_recipe_name_format, currentRecipe.getName());
        RecipeEntity copy = RecipeDetailHelper.duplicateOf(currentRecipe, copyName);

        ((AnnapurnaApp) getApplication()).getDiskIOExecutor().execute(() -> {
            AppDatabase database = AppDatabase.getInstance(getApplicationContext());
            long newId = database.recipeDao().insertRecipe(copy);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || newId <= 0) return;
                recipeId = (int) newId;
                lastBaseServings = -1;
                if (mediaController != null) {
                    mediaController.resetMediaState();
                }
                observeCurrentRecipe();
                Toast.makeText(this, getString(R.string.toast_recipe_duplicated, copyName), Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void updateUnitToggleLabel() {
        binding.btnToggleUnits.setText(useMetricUnits
                ? R.string.unit_toggle_metric
                : R.string.unit_toggle_original);
    }

    private void openCookingMode() {
        renderCookingOverlayStep();
        showCookingOverlay(true);
    }

    private void showCookingOverlay(boolean keepScreenOn) {
        binding.topBar.setVisibility(View.GONE);
        binding.scrollDetailContent.setVisibility(View.GONE);
        binding.layoutStickyActionBar.setVisibility(View.GONE);
        // Set the switch before showing the overlay so its listener stays a no-op here.
        binding.cookingMode.switchCookingKeepScreenOn.setChecked(keepScreenOn);
        binding.cookingMode.layoutCookingOverlay.setVisibility(View.VISIBLE);
        registerProximitySensor();
        updateCookingMode(keepScreenOn);
        timerController.renderTimerText();
        AccessibilityUtils.requestAccessibilityFocus(binding.cookingMode.txtCookingStepBody);
    }

    private void closeCookingMode() {
        unregisterProximitySensor();
        binding.cookingMode.layoutCookingOverlay.setVisibility(View.GONE);
        binding.topBar.setVisibility(View.VISIBLE);
        binding.scrollDetailContent.setVisibility(View.VISIBLE);
        binding.layoutStickyActionBar.setVisibility(View.VISIBLE);
        updateCookingMode(ThemeHelper.isCookingModeEnabled(this));
        AccessibilityUtils.requestAccessibilityFocus(binding.btnCookingMode);
        AccessibilityUtils.announce(
                binding.getRoot(), getString(R.string.announce_cooking_mode_closed));
    }

    private void registerProximitySensor() {
        if (sensorManager == null) {
            sensorManager = (android.hardware.SensorManager) getSystemService(Context.SENSOR_SERVICE);
        }
        if (sensorManager != null && proximitySensor == null) {
            proximitySensor = sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_PROXIMITY);
        }
        if (sensorManager != null && proximitySensor != null) {
            sensorManager.registerListener(
                    proximityListener, proximitySensor, android.hardware.SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    private void unregisterProximitySensor() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(proximityListener);
        }
    }

    private void showCookingIngredientsSheet() {
        if (currentRecipe == null) return;
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * density);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad, pad, pad);

        TextView header = new TextView(this);
        String servingsLabel = getResources().getQuantityString(
                R.plurals.servings_count_plurals, servingCount, servingCount);
        header.setText(getString(
                R.string.cooking_ingredients_header_format,
                getString(R.string.label_ingredients_checklist),
                servingsLabel));
        header.setTextSize(18f);
        AccessibilityUtils.setHeading(header);
        header.setTypeface(header.getTypeface(), android.graphics.Typeface.BOLD);
        header.setTextColor(ThemeHelper.resolveColorAttr(this, R.attr.kitchenTextMain));
        container.addView(header);

        CharSequence liveTimerText = binding.cookingMode.txtCookingTimerDisplay.getText();
        String timerStr = liveTimerText != null ? liveTimerText.toString().trim() : "";
        String defaultTimer = getString(R.string.timer_initial);
        if (!timerStr.isEmpty() && !timerStr.equals(defaultTimer)) {
            TextView timerPill = new TextView(this);
            timerPill.setText(getString(R.string.cooking_timer_live_pill, timerStr));
            timerPill.setTextSize(12f);
            timerPill.setTextColor(ThemeHelper.resolveColorAttr(this, R.attr.kitchenOnPrimaryContainer));
            timerPill.setBackgroundResource(R.drawable.bg_pill);
            timerPill.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ThemeHelper.resolveColorAttr(this, R.attr.kitchenPrimaryContainer)));
            int padH = Math.round(12 * density);
            int padV = Math.round(4 * density);
            timerPill.setPadding(padH, padV, padH, padV);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tp.topMargin = Math.round(6 * density);
            timerPill.setLayoutParams(tp);
            container.addView(timerPill);
        }

        ScrollView scrollView = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        scrollParams.topMargin = (int) (12 * density);
        scrollView.setLayoutParams(scrollParams);

        LinearLayout listLayout = new LinearLayout(this);
        listLayout.setOrientation(LinearLayout.VERTICAL);

        List<String> lines = RecipeScalerUtil.parseIngredientLines(currentRecipe.getIngredients());
        int mainColor = ThemeHelper.resolveColorAttr(this, R.attr.kitchenTextMain);
        int secondaryColor = ThemeHelper.resolveColorAttr(this, R.attr.kitchenTextSecondary);
        if (lines.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.cooking_ingredients_empty);
            empty.setTextColor(secondaryColor);
            empty.setTextSize(15f);
            listLayout.addView(empty);
        } else {
            int baseServings = getBaseServings();
            for (String line : lines) {
                String scaled = RecipeScalerUtil.scaleAndConvertIngredientLine(
                        line, baseServings, servingCount, useMetricUnits);
                CheckBox cb = new CheckBox(this);
                cb.setText(scaled);
                cb.setTextSize(16f);
                cb.setTextColor(mainColor);
                cb.setPadding(8, 12, 8, 12);
                cb.setMinHeight((int) (48 * density));
                cb.setOnCheckedChangeListener((btn, isChecked) -> {
                    if (isChecked) {
                        cb.setPaintFlags(cb.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                    } else {
                        cb.setPaintFlags(cb.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                    }
                });
                listLayout.addView(cb);
            }
        }

        scrollView.addView(listLayout);
        container.addView(scrollView);

        sheet.setContentView(container);
        sheet.show();
    }

    private void renderCookingOverlayStep() {
        if (instructionSteps.isEmpty()) {
            binding.cookingMode.txtCookingStepBadge.setText(R.string.cooking_mode_title);
            binding.cookingMode.txtCookingStepBody.setText(R.string.cooking_mode_no_steps);
            binding.cookingMode.txtCookingStepBody.setContentDescription(
                    getString(R.string.cooking_mode_no_steps));
            binding.cookingMode.btnCookingPrev.setEnabled(false);
            binding.cookingMode.btnCookingNext.setEnabled(false);
            binding.cookingMode.btnCookingSpeak.setEnabled(false);
            binding.cookingMode.pbCookingProgress.setProgress(0);
            binding.cookingMode.txtCookingNextStepPreview.setVisibility(View.GONE);
            binding.cookingMode.scrollCookingSmartCues.setVisibility(View.GONE);
            binding.cookingMode.txtCookingStepCueNote.setVisibility(View.GONE);
            detectedStepTimerMinutes = 0;
            binding.cookingMode.btnCookingStepTimer.setVisibility(View.GONE);
            return;
        }
        currentStepIndex = RecipeDetailHelper.clampStepIndex(
                currentStepIndex, instructionSteps.size());
        String activeStep = instructionSteps.get(currentStepIndex);
        binding.cookingMode.txtCookingStepBadge.setText(getString(
                R.string.tts_step_indicator, currentStepIndex + 1, instructionSteps.size()));
        int progressPct = Math.round(((currentStepIndex + 1) * 100f) / instructionSteps.size());
        binding.cookingMode.pbCookingProgress.setProgressCompat(progressPct, true);
        int accent = ThemeHelper.resolveColorAttr(this, R.attr.kitchenAccent);
        binding.cookingMode.txtCookingStepBody.setText(
                UiPolishHelper.highlightTimersAndTemps(activeStep, accent));
        binding.cookingMode.txtCookingStepBody.setContentDescription(getString(
                R.string.desc_cooking_step,
                binding.cookingMode.txtCookingStepBadge.getText(),
                activeStep));
        renderCookingSmartCues(activeStep);
        if (currentStepIndex + 1 < instructionSteps.size()) {
            String preview = UiPolishHelper.buildNextStepPreview(instructionSteps.get(currentStepIndex + 1));
            binding.cookingMode.txtCookingNextStepPreview.setText(
                    getString(R.string.cooking_next_step_prefix, preview));
            binding.cookingMode.txtCookingNextStepPreview.setVisibility(View.VISIBLE);
        } else {
            binding.cookingMode.txtCookingNextStepPreview.setVisibility(View.GONE);
        }
        binding.cookingMode.btnCookingPrev.setEnabled(currentStepIndex > 0);
        binding.cookingMode.btnCookingNext.setEnabled(currentStepIndex + 1 < instructionSteps.size());
        binding.cookingMode.btnCookingSpeak.setEnabled(true);

        detectedStepTimerMinutes = CookingTimerController.extractStepDurationMinutes(activeStep);
        if (detectedStepTimerMinutes > 0) {
            binding.cookingMode.btnCookingStepTimer.setText(
                    getString(R.string.action_start_step_timer, detectedStepTimerMinutes));
            binding.cookingMode.btnCookingStepTimer.setVisibility(View.VISIBLE);
        } else {
            binding.cookingMode.btnCookingStepTimer.setVisibility(View.GONE);
        }
    }

    private void renderCookingSmartCues(String activeStep) {
        if (binding == null) return;
        binding.cookingMode.layoutCookingSmartCues.removeAllViews();
        int count = 0;

        AdaptiveGuidanceAndCookingEngine.HeatZoneAdvice heat =
                AdaptiveGuidanceAndCookingEngine.suggestHeatZone(activeStep);
        if (!"Off".equals(heat.flameLevel)) {
            addCookingCueChip(getString(R.string.smart_lab_cue_heat, heat.shortBadge()), v ->
                    new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.smart_lab_heat_doneness)
                            .setMessage(heat.shortBadge() + "\n\n" + heat.reason)
                            .setPositiveButton(android.R.string.ok, null)
                            .show());
            count++;
        }

        List<AdaptiveGuidanceAndCookingEngine.DonenessCue> doneness =
                AdaptiveGuidanceAndCookingEngine.detectDonenessCues(activeStep);
        if (!doneness.isEmpty()) {
            AdaptiveGuidanceAndCookingEngine.DonenessCue first = doneness.get(0);
            binding.cookingMode.txtCookingStepCueNote.setText(
                    getString(R.string.smart_lab_doneness_format, first.cueTitle, first.visualTest));
            binding.cookingMode.txtCookingStepCueNote.setVisibility(View.VISIBLE);
        } else {
            binding.cookingMode.txtCookingStepCueNote.setVisibility(View.GONE);
        }

        List<AdaptiveGuidanceAndCookingEngine.CookingChapter> chapters =
                AdaptiveGuidanceAndCookingEngine.buildCookingModeChapters(currentRecipe, instructionSteps);
        if (chapters.size() > 1) {
            addCookingCueChip(getString(R.string.smart_lab_cue_chapter, chapters.size()), v -> {
                CharSequence[] labels = new CharSequence[chapters.size()];
                for (int i = 0; i < chapters.size(); i++) {
                    AdaptiveGuidanceAndCookingEngine.CookingChapter ch = chapters.get(i);
                    labels[i] = ch.timestampText + "  " + ch.label;
                }
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.smart_lab_chapters_title)
                        .setItems(labels, (d, idx) -> {
                            currentStepIndex = chapters.get(idx).stepIndex;
                            updateStepIndicator();
                            renderCookingOverlayStep();
                        })
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            });
            count++;
        }

        List<SmartVaultQualityAndGlossaryEngine.GlossaryEntry> glossary =
                SmartVaultQualityAndGlossaryEngine.findGlossaryTerms(activeStep);
        if (!glossary.isEmpty()) {
            SmartVaultQualityAndGlossaryEngine.GlossaryEntry first = glossary.get(0);
            String lang = getResources().getConfiguration().getLocales().get(0).getLanguage();
            addCookingCueChip(getString(R.string.smart_lab_cue_glossary, first.labelForLocale(lang)), v ->
                    new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.smart_lab_glossary)
                            .setMessage(first.fullCardText())
                            .setPositiveButton(android.R.string.ok, null)
                            .show());
            count++;
        }

        UiPolishHelper.applyHorizontalFadeEdge(binding.cookingMode.scrollCookingSmartCues);
        binding.cookingMode.scrollCookingSmartCues.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    }

    private void addCookingCueChip(String text, View.OnClickListener listener) {
        com.google.android.material.button.MaterialButton chip =
                new com.google.android.material.button.MaterialButton(
                        this, null, com.google.android.material.R.attr.materialButtonTonalStyle);
        chip.setText(text);
        chip.setTextSize(11f);
        chip.setAllCaps(false);
        chip.setMinHeight(0);
        chip.setMinimumHeight(0);
        chip.setInsetTop(0);
        chip.setInsetBottom(0);
        int padH = Math.round(UiPolishHelper.dpToPx(this, 10));
        int padV = Math.round(UiPolishHelper.dpToPx(this, 6));
        chip.setPadding(padH, padV, padH, padV);
        chip.setCornerRadius(Math.round(UiPolishHelper.dpToPx(this, 10)));
        chip.setOnClickListener(listener);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Math.round(UiPolishHelper.dpToPx(this, 8)));
        binding.cookingMode.layoutCookingSmartCues.addView(chip, lp);
    }

    private void initTextToSpeech() {
        textToSpeech = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS && textToSpeech != null) {
                // Read aloud follows the selected app language. Hindi uses a
                // Hindi India voice when one is installed, with a clear
                // message instead of silent English sounding Hindi text.
                Locale wanted = TtsLanguageHelper.resolveLocale(
                        TtsLanguageHelper.getSelectedLanguage(this), Locale.getDefault());
                ttsLocale = wanted;
                ttsUsedFallbackLanguage = false;
                android.speech.tts.Voice voice =
                        TtsLanguageHelper.pickVoice(textToSpeech.getVoices(), wanted);
                if (voice != null) {
                    textToSpeech.setVoice(voice);
                }
                int langResult = TextToSpeech.LANG_NOT_SUPPORTED;
                for (Locale candidate : TtsLanguageHelper.fallbackChain(wanted)) {
                    langResult = textToSpeech.setLanguage(candidate);
                    if (TtsLanguageHelper.isLanguageUsable(langResult)) {
                        ttsLocale = candidate;
                        ttsUsedFallbackLanguage =
                                !candidate.getLanguage().equals(wanted.getLanguage());
                        break;
                    }
                }
                isTtsReady = TtsLanguageHelper.isLanguageUsable(langResult);
                String selectedLang = TtsLanguageHelper.getSelectedLanguage(this);
                if (isTtsReady && ttsUsedFallbackLanguage) {
                    if (TtsLanguageHelper.LANGUAGE_HINDI.equals(selectedLang)) {
                        Toast.makeText(this, R.string.toast_tts_hindi_voice_missing,
                                Toast.LENGTH_LONG).show();
                    } else if (TtsLanguageHelper.LANGUAGE_MARATHI.equals(selectedLang)) {
                        Toast.makeText(this, R.string.toast_tts_marathi_voice_missing,
                                Toast.LENGTH_LONG).show();
                    }
                }
                textToSpeech.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String utteranceId) {}

                    @Override
                    public void onDone(String utteranceId) {
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (isTtsPlayingAll && currentStepIndex + 1 < instructionSteps.size()) {
                                speakStepAt(currentStepIndex + 1);
                            } else {
                                isTtsPlayingAll = false;
                                binding.btnSpeakInstructions.setText(R.string.action_read_aloud);
                            }
                        });
                    }

                    @Override
                    public void onError(String utteranceId) {
                        runOnUiThread(() -> {
                            isTtsPlayingAll = false;
                            binding.btnSpeakInstructions.setText(R.string.action_read_aloud);
                        });
                    }
                });
            }
        });
    }

    private void refreshInstructionSteps(RecipeEntity recipe) {
        instructionSteps.clear();
        instructionSteps.addAll(RecipeScalerUtil.parseInstructionSteps(
                recipe.getInstructions(), recipe.getCookingNotes()));
        if (!instructionSteps.isEmpty()) {
            // Keep a restored step, clamped if the recipe now has fewer steps.
            currentStepIndex = RecipeDetailHelper.clampStepIndex(
                    currentStepIndex, instructionSteps.size());
        }
        binding.layoutTtsStepControls.setVisibility(instructionSteps.size() > 1 ? View.VISIBLE : View.GONE);
        updateStepIndicator();
        if (binding.cookingMode.layoutCookingOverlay.getVisibility() == View.VISIBLE) {
            renderCookingOverlayStep();
        }
    }

    private void updateStepIndicator() {
        if (!instructionSteps.isEmpty()) {
            currentStepIndex = RecipeDetailHelper.clampStepIndex(
                    currentStepIndex, instructionSteps.size());
            binding.txtTtsStepIndicator.setText(
                    getString(R.string.tts_step_indicator, currentStepIndex + 1, instructionSteps.size()));
            binding.txtTtsActiveStep.setText(instructionSteps.get(currentStepIndex));
            binding.txtTtsActiveStep.setContentDescription(getString(
                    R.string.desc_cooking_step,
                    binding.txtTtsStepIndicator.getText(),
                    instructionSteps.get(currentStepIndex)));
        }
    }

    private void speakStepAt(int index) {
        if (instructionSteps.isEmpty() || textToSpeech == null || !isTtsReady) {
            Toast.makeText(this,
                    instructionSteps.isEmpty() ? R.string.toast_no_instructions_tts : R.string.toast_tts_not_ready,
                    Toast.LENGTH_LONG).show();
            return;
        }
        currentStepIndex = RecipeDetailHelper.clampStepIndex(index, instructionSteps.size());
        updateStepIndicator();
        if (binding.cookingMode.layoutCookingOverlay.getVisibility() == View.VISIBLE) {
            renderCookingOverlayStep();
        }
        String stepText = TtsLanguageHelper.spokenStep(
                getString(R.string.tts_step_indicator,
                        currentStepIndex + 1, instructionSteps.size()),
                instructionSteps.get(currentStepIndex), ttsLocale);
        textToSpeech.speak(stepText, TextToSpeech.QUEUE_FLUSH, null,
                TTS_STEP_UTTERANCE_PREFIX + currentStepIndex);
        binding.btnSpeakInstructions.setText(R.string.action_stop_reading);
    }

    private void toggleSpeakInstructions() {
        if (textToSpeech == null || !isTtsReady) {
            Toast.makeText(this, R.string.toast_tts_not_ready, Toast.LENGTH_LONG).show();
            return;
        }
        if (textToSpeech.isSpeaking() || isTtsPlayingAll) {
            isTtsPlayingAll = false;
            textToSpeech.stop();
            binding.btnSpeakInstructions.setText(R.string.action_read_aloud);
        } else if (!instructionSteps.isEmpty()) {
            isTtsPlayingAll = true;
            speakStepAt(currentStepIndex);
        } else {
            Toast.makeText(this, R.string.toast_no_instructions_tts, Toast.LENGTH_SHORT).show();
        }
    }

    private void copyIngredientsToClipboard() {
        if (currentRecipe == null) {
            Toast.makeText(this, R.string.toast_no_valid_ingredients, Toast.LENGTH_SHORT).show();
            return;
        }
        String clipboardText = RecipeScalerUtil.formatIngredientsForClipboard(
                currentRecipe.getIngredients(), getBaseServings(), servingCount, useMetricUnits);
        if (clipboardText.isEmpty()) {
            Toast.makeText(this, R.string.toast_no_valid_ingredients, Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            Toast.makeText(this, R.string.toast_ingredients_copy_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(
                getString(R.string.action_copy_ingredients), clipboardText));
        Toast.makeText(this, R.string.toast_ingredients_copied, Toast.LENGTH_SHORT).show();
    }

    private void addIngredientsToGroceryList() {
        if (currentRecipe == null || !RecipeDetailHelper.hasText(currentRecipe.getIngredients())) {
            Toast.makeText(this, R.string.toast_no_ingredients_to_add, Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> candidateNames = RecipeDetailHelper.scaledIngredientLines(
                currentRecipe.getIngredients(), getBaseServings(), servingCount, useMetricUnits);

        if (candidateNames.isEmpty()) {
            Toast.makeText(this, R.string.toast_no_valid_ingredients, Toast.LENGTH_SHORT).show();
            return;
        }

        final String recipeName = currentRecipe.getName();
        ((AnnapurnaApp) getApplication()).getDiskIOExecutor().execute(() -> {
            AppDatabase database = AppDatabase.getInstance(getApplicationContext());
            Set<String> existingKeys = RecipeDetailHelper.unpurchasedGroceryKeys(
                    database.groceryDao().getAllGroceryItemsList());
            List<PantryItemEntity> pantryItems = database.pantryDao().getAllPantryItemsList();
            List<RecipeDetailHelper.GroceryCandidateState> states =
                    RecipeDetailHelper.classifyGroceryCandidates(
                            candidateNames, existingKeys, pantryItems);

            CharSequence[] labels = new CharSequence[candidateNames.size()];
            boolean[] checked = new boolean[candidateNames.size()];
            for (int i = 0; i < candidateNames.size(); i++) {
                String candidate = candidateNames.get(i);
                RecipeDetailHelper.GroceryCandidateState state = states.get(i);
                if (state == RecipeDetailHelper.GroceryCandidateState.ON_LIST) {
                    labels[i] = getString(R.string.label_ingredient_on_grocery_format, candidate);
                } else if (state == RecipeDetailHelper.GroceryCandidateState.IN_PANTRY) {
                    labels[i] = getString(R.string.label_ingredient_in_pantry_format, candidate);
                } else {
                    labels[i] = candidate;
                }
                checked[i] = state == RecipeDetailHelper.GroceryCandidateState.NEW;
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.dialog_select_grocery_ingredients_title)
                        .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) ->
                                checked[which] = isChecked)
                        .setPositiveButton(R.string.action_add_selected, (dialog, which) -> {
                            List<String> selectedNames = new ArrayList<>();
                            for (int i = 0; i < checked.length; i++) {
                                if (checked[i]) {
                                    selectedNames.add(candidateNames.get(i));
                                }
                            }
                            if (selectedNames.isEmpty()) {
                                Toast.makeText(this, R.string.toast_no_ingredients_selected, Toast.LENGTH_SHORT).show();
                                return;
                            }
                            insertSelectedIngredientsToGrocery(selectedNames, recipeName);
                        })
                        .setNegativeButton(R.string.action_cancel, null)
                        .show();
            });
        });
    }

    private void insertSelectedIngredientsToGrocery(List<String> selectedNames, String recipeName) {
        ((AnnapurnaApp) getApplication()).getDiskIOExecutor().execute(() -> {
            AppDatabase database = AppDatabase.getInstance(getApplicationContext());
            Set<String> existingKeys = RecipeDetailHelper.unpurchasedGroceryKeys(
                    database.groceryDao().getAllGroceryItemsList());
            RecipeDetailHelper.GroceryInsertPlan plan =
                    RecipeDetailHelper.planGroceryInsert(selectedNames, existingKeys, recipeName);

            if (!plan.itemsToAdd.isEmpty()) {
                database.groceryDao().insertGroceryItems(plan.itemsToAdd);
            }

            final int added = plan.itemsToAdd.size();
            final int dupSkipped = plan.skippedDuplicates;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    if (dupSkipped > 0) {
                        String msg = getResources().getQuantityString(
                                R.plurals.toast_grocery_skipped_duplicates_plurals, added, added, dupSkipped);
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    } else {
                        String msg = getResources().getQuantityString(
                                R.plurals.toast_added_ingredients_grocery_plurals, added, added, recipeName);
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    }
                }
            });
        });
    }

    private void showAddToMealPlanDialog() {
        if (currentRecipe == null) return;

        String[] localizedDays = new String[]{
                getString(R.string.day_monday), getString(R.string.day_tuesday),
                getString(R.string.day_wednesday), getString(R.string.day_thursday),
                getString(R.string.day_friday), getString(R.string.day_saturday),
                getString(R.string.day_sunday)
        };
        String[] localizedMeals = new String[]{
                getString(R.string.meal_breakfast), getString(R.string.meal_lunch),
                getString(R.string.meal_snacks), getString(R.string.meal_dinner)
        };

        final int[] selectedDayIdx = {0};
        final int[] selectedMealIdx = {0};

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_select_day_title)
                .setSingleChoiceItems(localizedDays, 0, (dialog, which) -> selectedDayIdx[0] = which)
                .setPositiveButton(R.string.action_next, (dialog, which) -> {
                    String canonicalDay = RecipeDetailHelper.CANONICAL_DAYS[selectedDayIdx[0]];
                    String displayDay = localizedDays[selectedDayIdx[0]];
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(getString(R.string.dialog_select_meal_type_title, displayDay))
                            .setSingleChoiceItems(localizedMeals, 0, (d2, w2) -> selectedMealIdx[0] = w2)
                            .setPositiveButton(R.string.action_save, (d2, w2) -> {
                                String canonicalMeal = MealPlanFormatterUtil.CANONICAL_MEAL_TYPES[selectedMealIdx[0]];
                                String displayMeal = localizedMeals[selectedMealIdx[0]];
                                saveMealPlan(canonicalDay, canonicalMeal, displayDay, displayMeal);
                            })
                            .setNegativeButton(R.string.action_cancel, null)
                            .show();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void saveMealPlan(String day, String mealType, String displayDay, String displayMeal) {
        if (currentRecipe == null) return;
        final int rId = currentRecipe.getId();
        final String rName = currentRecipe.getName();
        ((AnnapurnaApp) getApplication()).getDiskIOExecutor().execute(() -> {
            AppDatabase database = AppDatabase.getInstance(getApplicationContext());
            MealPlanEntity plan = new MealPlanEntity(day, mealType, rId, rName);
            database.mealPlanDao().insertOrUpdateMealPlan(plan);
            TodayMealWidgetProvider.sendRefreshBroadcast(getApplicationContext());
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(this, getString(R.string.toast_meal_planned, rName, displayDay, displayMeal), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void confirmDeletion() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_recipe_title)
                .setMessage(R.string.dialog_delete_recipe_message)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    if (currentRecipe != null) {
                        if (getCallingActivity() != null) {
                            Intent resultIntent = new Intent();
                            resultIntent.putExtra(EXTRA_RECIPE_ID, currentRecipe.getId());
                            setResult(RESULT_RECIPE_DELETED, resultIntent);
                            finish();
                        } else {
                            recipeViewModel.deleteRecipe(currentRecipe);
                            Toast.makeText(this, R.string.toast_recipe_deleted, Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void setupViewModel() {
        recipeViewModel = new ViewModelProvider(this).get(RecipeViewModel.class);
        observeCurrentRecipe();
    }

    private void observeCurrentRecipe() {
        if (observedRecipeLiveData != null) {
            observedRecipeLiveData.removeObservers(this);
        }
        observedRecipeLiveData = recipeViewModel.getRecipeById(recipeId);
        observedRecipeLiveData.observe(this, recipe -> {
            if (recipe != null) {
                currentRecipe = recipe;
                if (recipe.getServings() != lastBaseServings) {
                    lastBaseServings = recipe.getServings();
                    servingCount = KitchenFeatureHelpers.getPreferredServings(
                            this, recipe.getId(), recipe.getServings());
                }
                populateRecipeDetails(recipe);
            }
        });
    }

    private void populateRecipeDetails(RecipeEntity recipe) {
        setTitle(recipe.getName());
        binding.txtDetailTitle.setText(recipe.getName());
        binding.imgRecipeHero.setContentDescription(
                getString(R.string.desc_recipe_photo_for, recipe.getName()));
        binding.layoutVideoPlayOverlay.setContentDescription(
                getString(R.string.desc_play_recipe_video, recipe.getName()));
        binding.btnDetailShare.setContentDescription(
                getString(R.string.desc_share_recipe, recipe.getName()));
        binding.btnDetailDuplicate.setContentDescription(
                getString(R.string.desc_duplicate_recipe, recipe.getName()));
        binding.txtDetailChef.setText(getString(R.string.label_chef_prefix, recipe.getChef()));
        binding.txtDetailCategory.setText(RecipeAdapter.localizeCategory(this, recipe.getCategory()));

        List<String> metaParts = new ArrayList<>();
        if (recipe.getPrepTimeMinutes() > 0) {
            metaParts.add(getString(R.string.meta_prep_mins, recipe.getPrepTimeMinutes()));
        }
        if (recipe.getCookTimeMinutes() > 0) {
            metaParts.add(getString(R.string.meta_cook_mins, recipe.getCookTimeMinutes()));
        }
        if (RecipeDetailHelper.hasText(recipe.getDifficulty())) {
            metaParts.add(RecipeAdapter.localizeDifficulty(this, recipe.getDifficulty()));
        }
        if (RecipeDetailHelper.hasText(recipe.getOccasion())) {
            metaParts.add(getString(R.string.meta_occasion, recipe.getOccasion().trim()));
        }
        metaParts.add(getString(R.string.meta_servings, recipe.getServings()));

        binding.txtDetailMeta.setText(RecipeDetailHelper.joinMetaParts(metaParts));
        binding.txtDetailMeta.setVisibility(View.VISIBLE);

        binding.btnDetailFavorite.setImageResource(
                recipe.isFavorite() ? R.drawable.ic_star_filled : R.drawable.ic_star_outline
        );
        binding.btnDetailFavorite.setContentDescription(getString(
                recipe.isFavorite()
                        ? R.string.desc_remove_from_favorites
                        : R.string.desc_add_to_favorites,
                recipe.getName()));
        AccessibilityUtils.setStateDescription(binding.btnDetailFavorite, getString(
                recipe.isFavorite() ? R.string.a11y_favorite : R.string.a11y_not_favorite));

        if (RecipeDetailHelper.hasText(recipe.getSecretTip())) {
            binding.cardSecretTip.setVisibility(View.VISIBLE);
            binding.txtDetailSecretTip.setText(recipe.getSecretTip());
        } else {
            binding.cardSecretTip.setVisibility(View.GONE);
        }

        updateServingDisplay();

        if (RecipeDetailHelper.hasText(recipe.getCookingNotes())) {
            binding.cardNotes.setVisibility(View.VISIBLE);
            binding.txtDetailNotes.setText(recipe.getCookingNotes());
        } else {
            binding.cardNotes.setVisibility(View.GONE);
        }

        binding.txtTopBarRecipeTitle.setText(recipe.getName());
        String srcBadge = UiPolishHelper.formatSourceBadgeLabel(recipe.getVideoSource(), recipe.getVideoPath());
        if (!"Manual".equalsIgnoreCase(srcBadge)) {
            binding.txtHeroSourceBadge.setText(srcBadge);
            binding.txtHeroSourceBadge.setVisibility(View.VISIBLE);
        } else {
            binding.txtHeroSourceBadge.setVisibility(View.GONE);
        }
        if (RecipeDetailHelper.hasText(recipe.getInstructions())) {
            int accentHighlight = ThemeHelper.resolveColorAttr(this, R.attr.kitchenPrimary);
            binding.txtDetailInstructions.setText(
                    UiPolishHelper.highlightTimersAndTemps(recipe.getInstructions(), accentHighlight));
        } else {
            binding.txtDetailInstructions.setText(R.string.empty_instructions_placeholder);
        }
        refreshInstructionSteps(recipe);

        String vp = LinkParserUtil.normalizeWebUrl(recipe.getVideoPath());
        boolean isWebUrl = vp.startsWith("http://") || vp.startsWith("https://");
        binding.btnOpenExternal.setVisibility(isWebUrl ? View.VISIBLE : View.GONE);
        if (isWebUrl) {
            String src = LinkParserUtil.detectSource(vp);
            binding.btnOpenExternal.setText(RecipeMediaController.openActionResForSource(src));
        }

        mediaController.handleVideoPlayback(recipe);
    }

    private void populateNutrition(RecipeEntity recipe) {
        int baseServings = recipe.getServings();
        List<String> parts = new ArrayList<>();
        if (RecipeDetailHelper.hasText(recipe.getCalories())) {
            String cal = RecipeScalerUtil.scaleNutritionValue(recipe.getCalories(), baseServings, servingCount);
            parts.add(getString(R.string.nut_calories_format, cal));
        }
        if (RecipeDetailHelper.hasText(recipe.getProtein())) {
            String prot = RecipeScalerUtil.scaleNutritionValue(recipe.getProtein(), baseServings, servingCount);
            parts.add(getString(R.string.nut_protein_format, prot));
        }
        if (RecipeDetailHelper.hasText(recipe.getCarbs())) {
            String carbs = RecipeScalerUtil.scaleNutritionValue(recipe.getCarbs(), baseServings, servingCount);
            parts.add(getString(R.string.nut_carbs_format, carbs));
        }
        if (RecipeDetailHelper.hasText(recipe.getFats())) {
            String fats = RecipeScalerUtil.scaleNutritionValue(recipe.getFats(), baseServings, servingCount);
            parts.add(getString(R.string.nut_fats_format, fats));
        }

        if (RecipeDetailHelper.hasText(recipe.getFiber())) {
            String fiber = RecipeScalerUtil.scaleNutritionValue(recipe.getFiber(), baseServings, servingCount);
            parts.add(getString(R.string.nut_fiber_format, fiber));
        }
        if (RecipeDetailHelper.hasText(recipe.getSodium())) {
            String sodium = RecipeScalerUtil.scaleNutritionValue(recipe.getSodium(), baseServings, servingCount);
            parts.add(getString(R.string.nut_sodium_format, sodium));
        }

        if (!parts.isEmpty()) {
            binding.cardNutrition.setVisibility(View.VISIBLE);
            StringBuilder display = new StringBuilder(RecipeDetailHelper.joinNutritionParts(parts));
            if (RecipeDetailHelper.hasText(recipe.getNutritionSource())) {
                String sourceLabel = recipe.getNutritionSource().replace('_', ' ');
                display.append("\n").append(getString(R.string.nut_source_format, sourceLabel));
            }
            float[] radar = MacroNutritionalChartHelper.calculateRadarChartAngles(
                    parseMacroDouble(recipe.getProtein()),
                    parseMacroDouble(recipe.getCarbs()),
                    parseMacroDouble(recipe.getFats()),
                    parseMacroDouble(recipe.getFiber()),
                    parseMacroDouble(recipe.getSodium()));
            if (radar[0] > 0f || radar[1] > 0f || radar[2] > 0f) {
                display.append("\n").append(getString(
                        R.string.nut_rdi_radar_format,
                        Math.round(radar[0] * 100),
                        Math.round(radar[1] * 100),
                        Math.round(radar[2] * 100),
                        Math.round(radar[3] * 100),
                        Math.round(radar[4] * 100)));
            }
            List<String> allergens = KitchenFeatureHelpers.detectAllergens(recipe.getIngredients());
            if (!allergens.isEmpty()) {
                display.append("\nAllergens: ").append(android.text.TextUtils.join(", ", allergens));
            }
            SmartPairingAndSwapUtil.RestaurantComparison comp =
                    SmartPairingAndSwapUtil.loadComparison(
                            this, recipe.getId(), Math.max(1, recipe.getCookCount()));
            if (comp != null) {
                SmartPairingAndSwapUtil.ComparisonSummary cs =
                        SmartPairingAndSwapUtil.computeComparisonSummary(
                                (int) Math.round(parseMacroDouble(recipe.getCalories())), comp);
                if (cs.hasData) {
                    display.append("\n").append(getString(
                            R.string.restaurant_compare_inline_badge,
                            cs.caloriesSavedPerServing,
                            String.format(Locale.ROOT, "%.0f", cs.moneySavedPerServing)));
                }
            }
            binding.macroRadarChart.setRatios(radar);
            binding.txtDetailNutrition.setText(display.toString());
            binding.txtNutritionBreakdownTable.setText(getString(
                    R.string.detail_nutrition_breakdown_format,
                    Math.round(parseMacroDouble(recipe.getCalories())),
                    RecipeDetailHelper.hasText(recipe.getProtein()) ? RecipeScalerUtil.scaleNutritionValue(recipe.getProtein(), baseServings, servingCount) : "0",
                    RecipeDetailHelper.hasText(recipe.getCarbs()) ? RecipeScalerUtil.scaleNutritionValue(recipe.getCarbs(), baseServings, servingCount) : "0",
                    RecipeDetailHelper.hasText(recipe.getFats()) ? RecipeScalerUtil.scaleNutritionValue(recipe.getFats(), baseServings, servingCount) : "0",
                    RecipeDetailHelper.hasText(recipe.getFiber()) ? RecipeScalerUtil.scaleNutritionValue(recipe.getFiber(), baseServings, servingCount) : "0",
                    RecipeDetailHelper.hasText(recipe.getSodium()) ? RecipeScalerUtil.scaleNutritionValue(recipe.getSodium(), baseServings, servingCount) : "0"));
            binding.cardNutrition.setOnClickListener(v -> {
                boolean show = binding.txtNutritionBreakdownTable.getVisibility() != View.VISIBLE;
                binding.txtNutritionBreakdownTable.setVisibility(show ? View.VISIBLE : View.GONE);
            });
            binding.cardNutrition.setOnLongClickListener(v -> {
                KitchenToolsDialogHelper.showRestaurantComparisonDialog(
                        this, recipe, () -> populateNutrition(recipe));
                return true;
            });
            binding.txtDetailNutrition.setOnClickListener(v ->
                    RecipeDetailDialogHelper.showOriginalTranslationDialogIfAvailable(this, recipe));
            updateCookLogUi(recipe);
        } else {
            binding.macroRadarChart.setVisibility(View.GONE);
            binding.cardNutrition.setVisibility(View.GONE);
        }
    }

    private void updateCookLogUi(RecipeEntity recipe) {
        int count = recipe.getCookCount();
        if (count > 0) {
            binding.txtCookLogBadge.setVisibility(View.VISIBLE);
            binding.txtCookLogBadge.setText(getResources().getQuantityString(
                    R.plurals.cook_log_badge_plurals, count, count));
        } else {
            binding.txtCookLogBadge.setVisibility(View.GONE);
        }
        binding.btnMarkCooked.setOnClickListener(v -> markRecipeCookedAndOfferPantryUpdate(recipe));
    }

    private void markRecipeCookedAndOfferPantryUpdate(RecipeEntity recipe) {
        if (recipe == null) return;
        int nextCount = recipe.getCookCount() + 1;
        long now = System.currentTimeMillis();
        recipe.setCookCount(nextCount);
        recipe.setLastCookedAtMillis(now);
        updateCookLogUi(recipe);

        ((AnnapurnaApp) getApplication()).getDiskIOExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(getApplicationContext());
            db.recipeDao().updateRecipe(recipe);
            List<PantryItemEntity> available = db.pantryDao().getAvailablePantryItemsList();
            List<PantryItemEntity> matched = new ArrayList<>();
            String rawIng = recipe.getIngredients() != null
                    ? recipe.getIngredients().toLowerCase(java.util.Locale.ROOT) : "";
            for (PantryItemEntity item : available) {
                String name = item.getName() != null
                        ? item.getName().trim().toLowerCase(java.util.Locale.ROOT) : "";
                if (!name.isEmpty() && rawIng.contains(name)) {
                    matched.add(item);
                }
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(this,
                        getResources().getQuantityString(
                                R.plurals.cook_log_updated_toast_plurals, nextCount, nextCount),
                        Toast.LENGTH_SHORT).show();
                if (!matched.isEmpty()) {
                    RecipeDetailDialogHelper.showPantryDeductionDialog(this, matched, selected -> {
                        if (selected.isEmpty()) return;
                        ((AnnapurnaApp) getApplication()).getDiskIOExecutor().execute(() -> {
                            for (PantryItemEntity used : selected) {
                                used.setAvailable(false);
                                db.pantryDao().updatePantryItem(used);
                            }
                            int usedCount = selected.size();
                            runOnUiThread(() -> {
                                PantryStockAlerts alerts = new PantryStockAlerts(getApplicationContext());
                                selected.forEach(alerts::check);
                                if (!isFinishing() && !isDestroyed()) {
                                    Toast.makeText(this,
                                            getResources().getQuantityString(
                                                    R.plurals.cook_log_deducted_toast_plurals,
                                                    usedCount, usedCount),
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                        });
                    });
                }
            });
        });
    }

    private double parseMacroDouble(String raw) {
        if (raw == null || raw.trim().isEmpty()) return 0.0;
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private void populateIngredientsChecklist(String rawIngredients) {
        binding.layoutIngredientsContainer.removeAllViews();

        int mainTextColor = ThemeHelper.resolveColorAttr(this, R.attr.kitchenTextMain);
        int secondaryTextColor = ThemeHelper.resolveColorAttr(this, R.attr.kitchenTextSecondary);

        if (!RecipeDetailHelper.hasText(rawIngredients)) {
            binding.layoutIngredientsProgress.setVisibility(View.GONE);
            TextView emptyText = new TextView(this);
            emptyText.setText(R.string.empty_ingredients_placeholder);
            emptyText.setTextColor(secondaryTextColor);
            binding.layoutIngredientsContainer.addView(emptyText);
            return;
        }

        int baseServings = getBaseServings();
        int recipeId = currentRecipe != null ? currentRecipe.getId() : -1;
        java.util.Set<Integer> savedChecks = KitchenFeatureHelpers.loadCheckedIngredients(this, recipeId);
        List<String> items = RecipeScalerUtil.parseIngredientLines(rawIngredients);
        int checkableTotal = 0;
        for (String line : items) {
            if (!UiPolishHelper.isIngredientGroupHeading(line)) {
                checkableTotal++;
            }
        }
        final int totalFinal = checkableTotal;
        Runnable updateProgress = () -> {
            if (totalFinal <= 0) {
                binding.layoutIngredientsProgress.setVisibility(View.GONE);
                return;
            }
            int done = 0;
            for (int k = 0; k < items.size(); k++) {
                if (!UiPolishHelper.isIngredientGroupHeading(items.get(k)) && savedChecks.contains(k)) {
                    done++;
                }
            }
            binding.layoutIngredientsProgress.setVisibility(View.VISIBLE);
            binding.pbIngredientsProgress.setProgressCompat(Math.round((done * 100f) / totalFinal), true);
            binding.txtIngredientsProgress.setText(UiPolishHelper.formatChecklistProgress(this, done, totalFinal));
        };
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < items.size(); i++) {
            String trimmed = items.get(i);
            if (UiPolishHelper.isIngredientGroupHeading(trimmed)) {
                TextView headerPill = new TextView(this);
                headerPill.setText(UiPolishHelper.formatIngredientGroupHeader(trimmed));
                headerPill.setTextSize(12f);
                headerPill.setTypeface(headerPill.getTypeface(), android.graphics.Typeface.BOLD);
                headerPill.setTextColor(ThemeHelper.resolveColorAttr(this, R.attr.kitchenOnPrimaryContainer));
                headerPill.setBackgroundResource(R.drawable.bg_pill);
                headerPill.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        ThemeHelper.resolveColorAttr(this, R.attr.kitchenPrimaryContainer)));
                int ph = Math.round(12 * density);
                int pv = Math.round(4 * density);
                headerPill.setPadding(ph, pv, ph, pv);
                LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                hp.topMargin = Math.round((i == 0 ? 4 : 12) * density);
                hp.bottomMargin = Math.round(4 * density);
                headerPill.setLayoutParams(hp);
                binding.layoutIngredientsContainer.addView(headerPill);
                continue;
            }
            final int index = i;
            String scaledText = RecipeScalerUtil.scaleAndConvertIngredientLine(
                    trimmed, baseServings, servingCount, useMetricUnits);

            CheckBox checkBox = new CheckBox(this);
            checkBox.setText(scaledText);
            checkBox.setTextColor(mainTextColor);
            checkBox.setPadding(8, 8, 8, 8);
            checkBox.setMinHeight((int) (48 * density));

            boolean initiallyChecked = savedChecks.contains(index);
            checkBox.setChecked(initiallyChecked);
            if (initiallyChecked) {
                checkBox.setPaintFlags(checkBox.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            }

            checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    checkBox.setPaintFlags(checkBox.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                    savedChecks.add(index);
                } else {
                    checkBox.setPaintFlags(checkBox.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                    savedChecks.remove(index);
                }
                KitchenFeatureHelpers.saveCheckedIngredients(this, recipeId, savedChecks);
                updateProgress.run();
            });

            binding.layoutIngredientsContainer.addView(checkBox);
        }
        updateProgress.run();
    }

    private void shareRecipe(RecipeEntity recipe) {
        String[] options = new String[]{
                getString(R.string.option_share_plain_text),
                getString(R.string.option_share_markdown),
                getString(R.string.option_share_zip_bundle),
                getString(R.string.option_export_markdown),
                getString(R.string.option_export_html)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_share_export_title)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        sharePlainTextRecipe(recipe);
                    } else if (which == 1) {
                        String md = RecipeScalerUtil.formatRecipeMarkdown(recipe, servingCount, useMetricUnits);
                        Intent shareIntent = new Intent(Intent.ACTION_SEND);
                        shareIntent.setType(MIME_TEXT_PLAIN);
                        shareIntent.putExtra(Intent.EXTRA_SUBJECT, recipe.getName());
                        shareIntent.putExtra(Intent.EXTRA_TEXT, md);
                        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_recipe_chooser)));
                    } else if (which == 2) {
                        shareRecipeZipBundle(recipe);
                    } else if (which == 3) {
                        createMarkdownLauncher.launch(
                                RecipeScalerUtil.suggestSafeExportFilename(recipe.getName(), "md"));
                    } else if (which == 4) {
                        createHtmlLauncher.launch(
                                RecipeScalerUtil.suggestSafeExportFilename(recipe.getName(), "html"));
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void shareRecipeZipBundle(RecipeEntity recipe) {
        ((AnnapurnaApp) getApplication()).getDiskIOExecutor().execute(() -> {
            File bundleFile = BackupHelper.exportSingleRecipeBundleToCache(getApplicationContext(), recipe, true);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (bundleFile == null || !bundleFile.exists()) {
                    Toast.makeText(this, R.string.toast_share_bundle_failed, Toast.LENGTH_SHORT).show();
                    return;
                }
                Uri contentUri = FileProvider.getUriForFile(
                        this,
                        getPackageName() + ".fileprovider",
                        bundleFile
                );
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("application/zip");
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, recipe.getName());
                shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(shareIntent, getString(R.string.share_recipe_chooser)));
            });
        });
    }

    private void sharePlainTextRecipe(RecipeEntity recipe) {
        RecipeDetailHelper.ShareLabels labels = new RecipeDetailHelper.ShareLabels(
                getString(R.string.label_chef_prefix, recipe.getChef()),
                getString(R.string.label_ingredients_checklist),
                getString(R.string.label_instructions),
                RecipeDetailHelper.hasText(recipe.getOccasion())
                        ? getString(R.string.meta_occasion, recipe.getOccasion().trim())
                        : null,
                getString(R.string.label_moms_secret_tip),
                getString(R.string.label_additional_notes),
                getString(R.string.share_footer));
        String shareText = RecipeDetailHelper.buildPlainTextShare(recipe, labels,
                RecipeDetailHelper.scaledIngredientLines(
                        recipe.getIngredients(), getBaseServings(), servingCount, useMetricUnits),
                ThemeHelper.isIncludeSourceLinkInTextShareEnabled(this));

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType(MIME_TEXT_PLAIN);
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_recipe_chooser)));
    }

    private void writeRecipeExportToUri(Uri uri, String content) {
        ((AnnapurnaApp) getApplication()).getDiskIOExecutor().execute(() -> {
            boolean success = false;
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out != null) {
                    out.write(content.getBytes(StandardCharsets.UTF_8));
                    success = true;
                }
            } catch (Exception e) {
                Log.e(TAG, "Error exporting recipe: " + e.getMessage());
            }
            final boolean ok = success;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(this,
                            ok ? R.string.toast_recipe_exported : R.string.toast_recipe_export_failed,
                            Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        boolean cookingOpen = binding != null
                && binding.cookingMode.layoutCookingOverlay.getVisibility() == View.VISIBLE;
        KitchenSensorsAndMotionUtil.VolumeStepAction action =
                KitchenSensorsAndMotionUtil.resolveVolumeStepAction(keyCode, cookingOpen);
        if (action == KitchenSensorsAndMotionUtil.VolumeStepAction.NEXT_STEP) {
            if (currentStepIndex + 1 < instructionSteps.size()) {
                currentStepIndex++;
                updateStepIndicator();
                renderCookingOverlayStep();
            }
            return true;
        } else if (action == KitchenSensorsAndMotionUtil.VolumeStepAction.PREV_STEP) {
            if (currentStepIndex > 0) {
                currentStepIndex--;
                updateStepIndicator();
                renderCookingOverlayStep();
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mediaController != null) {
            mediaController.onStop(currentRecipe);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timerController != null) {
            timerController.destroy();
        }
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
        if (mediaController != null) {
            mediaController.destroy();
        }
    }
}
