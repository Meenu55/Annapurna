// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Unified dialog hub wiring all 36 Gym and Fitness Companion features across
 * Recipe Detail, Meal Planner, and Grocery List screens.
 */
public final class GymCompanionDialogHelper {

    private GymCompanionDialogHelper() {
    }

    public static void showRecipeGymMenu(@NonNull Activity activity, @NonNull RecipeEntity recipe) {
        CharSequence[] items = new CharSequence[] {
                activity.getString(R.string.gym_opt_protein_efficiency),
                activity.getString(R.string.gym_opt_protein_upgrades),
                activity.getString(R.string.gym_opt_raw_cooked),
                activity.getString(R.string.gym_opt_brand_presets),
                activity.getString(R.string.gym_opt_oil_spray),
                activity.getString(R.string.gym_opt_batch_prep),
                activity.getString(R.string.gym_opt_pot_split),
                activity.getString(R.string.gym_opt_workout_windows),
                activity.getString(R.string.gym_opt_high_vol_reheat),
                activity.getString(R.string.gym_opt_veg_combo),
                activity.getString(R.string.gym_opt_protein_swaps),
                activity.getString(R.string.gym_opt_protein_cost),
                activity.getString(R.string.gym_opt_paneer_yield),
                activity.getString(R.string.gym_opt_travel_street)
        };
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.gym_hub_title)
                .setItems(items, (d, which) -> {
                    switch (which) {
                        case 0:
                            showProteinEfficiencyDialog(activity, recipe);
                            break;
                        case 1:
                            showProteinUpgradesDialog(activity, recipe);
                            break;
                        case 2:
                            showRawCookedDialog(activity);
                            break;
                        case 3:
                            showBrandPresetsDialog(activity);
                            break;
                        case 4:
                            showOilSprayDialog(activity, recipe);
                            break;
                        case 5:
                            showBatchPrepDialog(activity, recipe);
                            break;
                        case 6:
                            showPotSplitterDialog(activity, recipe);
                            break;
                        case 7:
                            showWorkoutWindowsDialog(activity);
                            break;
                        case 8:
                            showHighVolumeAndReheatDialog(activity);
                            break;
                        case 9:
                            showVegCombosDialog(activity, recipe);
                            break;
                        case 10:
                            show25gSwapsDialog(activity);
                            break;
                        case 11:
                            showProteinCostDialog(activity);
                            break;
                        case 12:
                            showPaneerYieldDialog(activity);
                            break;
                        case 13:
                            showTravelAndStreetFoodDialog(activity);
                            break;
                        default:
                            break;
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    public static void showPlannerGymMenu(
            @NonNull Activity activity,
            @Nullable List<MealPlanEntity> allPlans,
            @Nullable List<RecipeEntity> allRecipes) {
        CharSequence[] items = new CharSequence[] {
                activity.getString(R.string.gym_opt_goal_phase),
                activity.getString(R.string.gym_opt_carb_cycling),
                activity.getString(R.string.gym_opt_protein_spread),
                activity.getString(R.string.gym_opt_refeed_bulk_bank),
                activity.getString(R.string.gym_opt_fasted_electrolytes),
                activity.getString(R.string.gym_opt_prep_blocks),
                activity.getString(R.string.gym_opt_supplements),
                activity.getString(R.string.gym_opt_hydration),
                activity.getString(R.string.gym_opt_weight_tdee)
        };
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.gym_hub_title)
                .setItems(items, (d, which) -> {
                    switch (which) {
                        case 0:
                            showGoalPhaseAndRingsDialog(activity, allPlans, allRecipes);
                            break;
                        case 1:
                            showCarbCyclingDialog(activity);
                            break;
                        case 2:
                            showProteinSpreadDialog(activity, allPlans, allRecipes);
                            break;
                        case 3:
                            showRefeedBulkBankDialog(activity, allPlans, allRecipes);
                            break;
                        case 4:
                            showFastedAndElectrolyteDialog(activity);
                            break;
                        case 5:
                            showPrepBlocksDialog(activity);
                            break;
                        case 6:
                            showSupplementChecklistDialog(activity);
                            break;
                        case 7:
                            showWorkoutHydrationDialog(activity);
                            break;
                        case 8:
                            showBodyweightAndTdeeDialog(activity);
                            break;
                        default:
                            break;
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    public static void showGroceryGymMenu(@NonNull Context context) {
        CharSequence[] items = new CharSequence[] {
                context.getString(R.string.gym_opt_lifter_staples),
                context.getString(R.string.gym_opt_protein_cost),
                context.getString(R.string.gym_opt_protein_swaps)
        };
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_hub_title)
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        showAddLifterStaplesDialog(context);
                    } else if (which == 1) {
                        showProteinCostDialog(context);
                    } else {
                        show25gSwapsDialog(context);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showProteinEfficiencyDialog(Activity activity, RecipeEntity recipe) {
        GymProteinAndPhaseEngine.EfficiencyScore score =
                GymProteinAndPhaseEngine.computeProteinEfficiency(recipe);
        GymProteinAndPhaseEngine.LeucineEstimate leu =
                GymProteinAndPhaseEngine.estimateLeucineTrigger(recipe);
        String msg = String.format(Locale.ROOT,
                "%s: %.1f g protein / 100 kcal (%s)\n\nLeucine trigger: %s",
                safe(recipe.getName()), score.proteinPer100Kcal, score.tier, leu.note);
        showTextDialog(activity, R.string.gym_opt_protein_efficiency, msg);
    }

    private static void showProteinUpgradesDialog(Context context, RecipeEntity recipe) {
        List<String> ideas = GymProteinAndPhaseEngine.suggestProteinUpgrades(recipe);
        StringBuilder sb = new StringBuilder();
        for (String idea : ideas) {
            sb.append("* ").append(idea).append("\n");
        }
        showTextDialog(context, R.string.gym_opt_protein_upgrades, sb.toString().trim());
    }

    private static void showRawCookedDialog(Context context) {
        LinearLayout box = paddedBox(context);
        EditText edtItem = makeTextInput(context, R.string.gym_hint_item_name);
        EditText edtGrams = makeDecimalInput(context, R.string.gym_hint_grams);
        box.addView(edtItem);
        box.addView(edtGrams);
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_raw_cooked)
                .setView(box)
                .setPositiveButton(R.string.gym_btn_raw_to_cooked, (d, w) -> {
                    double g = parseDouble(edtGrams, 100.0);
                    GymProteinAndPhaseEngine.ScaledWeightResult res =
                            GymProteinAndPhaseEngine.convertRawCookedWeight(textOf(edtItem), g, true);
                    showTextDialog(context, R.string.gym_opt_raw_cooked,
                            String.format(Locale.ROOT, "%s: %.0f g raw ~ %.0f g cooked",
                                    res.itemType, res.rawGrams, res.cookedGrams));
                })
                .setNeutralButton(R.string.gym_btn_cooked_to_raw, (d, w) -> {
                    double g = parseDouble(edtGrams, 200.0);
                    GymProteinAndPhaseEngine.ScaledWeightResult res =
                            GymProteinAndPhaseEngine.convertRawCookedWeight(textOf(edtItem), g, false);
                    showTextDialog(context, R.string.gym_opt_raw_cooked,
                            String.format(Locale.ROOT, "%s: %.0f g cooked ~ %.0f g raw",
                                    res.itemType, res.cookedGrams, res.rawGrams));
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showBrandPresetsDialog(Context context) {
        List<GymProteinAndPhaseEngine.BrandPreset> presets =
                GymProteinAndPhaseEngine.loadBrandPresets(context);
        StringBuilder sb = new StringBuilder();
        if (presets.isEmpty()) {
            sb.append("No saved brand scoops yet. Save your whey, oats, or paneer below.");
        } else {
            for (GymProteinAndPhaseEngine.BrandPreset p : presets) {
                sb.append(String.format(Locale.ROOT, "* %s (%.0fg): %.0f kcal | %.1fg P | %.1fg C | %.1fg F\n",
                        p.label, p.servingGrams, p.calories, p.protein, p.carbs, p.fats));
            }
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_brand_presets)
                .setMessage(sb.toString().trim())
                .setPositiveButton(R.string.gym_btn_save, (d, w) -> {
                    LinearLayout box = paddedBox(context);
                    EditText edtName = makeTextInput(context, R.string.gym_hint_preset_label);
                    EditText edtKcal = makeDecimalInput(context, R.string.gym_hint_preset_kcal);
                    EditText edtProt = makeDecimalInput(context, R.string.gym_hint_preset_prot);
                    box.addView(edtName);
                    box.addView(edtKcal);
                    box.addView(edtProt);
                    new MaterialAlertDialogBuilder(context)
                            .setTitle(R.string.gym_opt_brand_presets)
                            .setView(box)
                            .setPositiveButton(R.string.gym_btn_save, (sd, sw) -> {
                                String label = textOf(edtName);
                                if (!label.isEmpty()) {
                                    GymProteinAndPhaseEngine.saveBrandPreset(context,
                                            new GymProteinAndPhaseEngine.BrandPreset(
                                                    label, 30.0,
                                                    parseDouble(edtKcal, 120.0),
                                                    parseDouble(edtProt, 24.0), 3.0, 1.5));
                                    Toast.makeText(context, R.string.gym_toast_saved, Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton(android.R.string.cancel, null)
                            .show();
                })
                .setNegativeButton(android.R.string.ok, null)
                .show();
    }

    private static void showOilSprayDialog(Context context, RecipeEntity recipe) {
        LinearLayout box = paddedBox(context);
        EditText edtTbsp = makeIntInput(context, R.string.gym_hint_oil_tbsp);
        box.addView(edtTbsp);
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_oil_spray)
                .setView(box)
                .setPositiveButton(R.string.gym_btn_calculate, (d, w) -> {
                    int tbsp = (int) parseDouble(edtTbsp, 2.0);
                    GymFuelingAndPrepEngine.OilSprayResult res =
                            GymFuelingAndPrepEngine.applyOilSprayMode(recipe, tbsp);
                    String msg = String.format(Locale.ROOT,
                            "Original: %d kcal / serving\nSpray mode: %d kcal / serving (saves %d kcal)\n\n%s",
                            res.originalKcal, res.sprayModeKcal, res.savedKcal, res.note);
                    showTextDialog(context, R.string.gym_opt_oil_spray, msg);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showBatchPrepDialog(Context context, RecipeEntity recipe) {
        LinearLayout box = paddedBox(context);
        EditText edtBoxes = makeIntInput(context, R.string.gym_hint_boxes);
        box.addView(edtBoxes);
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_batch_prep)
                .setView(box)
                .setPositiveButton(R.string.gym_btn_calculate, (d, w) -> {
                    int boxes = Math.max(1, Math.min(14, (int) parseDouble(edtBoxes, 5.0)));
                    GymFuelingAndPrepEngine.BatchBoxPlan plan =
                            GymFuelingAndPrepEngine.calculateBatchPrepBoxes(recipe, boxes);
                    String msg = String.format(Locale.ROOT,
                            "%d boxes | %d kcal/box (%.0fg P, %.0fg C, %.0fg F)\n\nScaled ingredients:\n%s",
                            plan.boxCount, plan.kcalPerBox,
                            plan.proteinPerBox, plan.carbsPerBox, plan.fatsPerBox,
                            plan.scaledIngredients);
                    new MaterialAlertDialogBuilder(context)
                            .setTitle(R.string.gym_opt_batch_prep)
                            .setMessage(msg)
                            .setPositiveButton(R.string.gym_btn_share_labels, (sd, sw) -> {
                                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
                                String html = GymFuelingAndPrepEngine.buildPrintableBoxLabelsHtml(
                                        safe(recipe.getName()), plan, today, today + " (+3d)");
                                Intent share = new Intent(Intent.ACTION_SEND);
                                share.setType("text/html");
                                share.putExtra(Intent.EXTRA_TEXT, html);
                                context.startActivity(Intent.createChooser(
                                        share, context.getString(R.string.gym_btn_share_labels)));
                            })
                            .setNegativeButton(android.R.string.ok, null)
                            .show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showPotSplitterDialog(Context context, RecipeEntity recipe) {
        LinearLayout box = paddedBox(context);
        EditText edtTotal = makeDecimalInput(context, R.string.gym_hint_pot_total_g);
        EditText edtPortion = makeDecimalInput(context, R.string.gym_hint_portion_g);
        box.addView(edtTotal);
        box.addView(edtPortion);
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_pot_split)
                .setView(box)
                .setPositiveButton(R.string.gym_btn_calculate, (d, w) -> {
                    int servings = Math.max(1, recipe.getServings());
                    double potK = parseRawNum(recipe.getCalories()) * servings;
                    double potP = parseRawNum(recipe.getProtein()) * servings;
                    double potC = parseRawNum(recipe.getCarbs()) * servings;
                    double potF = parseRawNum(recipe.getFats()) * servings;
                    GymFuelingAndPrepEngine.PortionMacros pm =
                            GymFuelingAndPrepEngine.splitCookedPotMacros(
                                    potK, potP, potC, potF,
                                    parseDouble(edtTotal, 1000.0),
                                    parseDouble(edtPortion, 250.0));
                    String msg = String.format(Locale.ROOT,
                            "%.0f g portion:\n%d kcal | %.1fg P | %.1fg C | %.1fg F",
                            pm.portionGrams, pm.calories, pm.protein, pm.carbs, pm.fats);
                    showTextDialog(context, R.string.gym_opt_pot_split, msg);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showWorkoutWindowsDialog(Activity activity) {
        runWithVault(activity, vault -> {
            List<RecipeEntity> pre = GymFuelingAndPrepEngine.findPreWorkoutMeals(vault, 60);
            List<RecipeEntity> post = GymFuelingAndPrepEngine.findPostWorkoutMeals(vault);
            List<RecipeEntity> bed = GymFuelingAndPrepEngine.findPreBedProteinMeals(vault);
            String msg = "Pre workout (60 min):\n" + formatTopNames(activity, pre)
                    + "\n\nPost workout recovery:\n" + formatTopNames(activity, post)
                    + "\n\nPre bed slow protein:\n" + formatTopNames(activity, bed);
            showTextDialog(activity, R.string.gym_opt_workout_windows, msg);
        });
    }

    private static void showHighVolumeAndReheatDialog(Activity activity) {
        runWithVault(activity, vault -> {
            List<RecipeEntity> vol = GymProteinAndPhaseEngine.filterHighVolumeLowCalorie(vault);
            List<RecipeEntity> reheat = GymFuelingAndPrepEngine.filterReheatFriendlyMeals(vault);
            List<GymProteinAndPhaseEngine.EfficiencyScore> topLean =
                    GymProteinAndPhaseEngine.rankByProteinEfficiency(vault);
            StringBuilder leanSb = new StringBuilder();
            for (int i = 0; i < Math.min(5, topLean.size()); i++) {
                GymProteinAndPhaseEngine.EfficiencyScore s = topLean.get(i);
                leanSb.append(String.format(Locale.ROOT, "* %s (%.1fg P/100 kcal)\n",
                        safe(s.recipe.getName()), s.proteinPer100Kcal));
            }
            String msg = "Top lean efficiency:\n" + (leanSb.length() == 0 ? activity.getString(R.string.gym_toast_no_matches) : leanSb.toString().trim())
                    + "\n\nHigh volume, low calorie:\n" + formatTopNames(activity, vol)
                    + "\n\nOffice & gym reheat friendly:\n" + formatTopNames(activity, reheat);
            showTextDialog(activity, R.string.gym_opt_high_vol_reheat, msg);
        });
    }

    private static void showVegCombosDialog(Context context, RecipeEntity recipe) {
        StringBuilder sb = new StringBuilder();
        sb.append(GymIndianAndTrackingEngine.suggestVegComboComplement(recipe)).append("\n\n");
        for (GymIndianAndTrackingEngine.VegProteinCombo c : GymIndianAndTrackingEngine.getVegProteinCombos()) {
            sb.append("* ").append(c.title).append(": ").append(c.aminoBenefit).append("\n");
        }
        showTextDialog(context, R.string.gym_opt_veg_combo, sb.toString().trim());
    }

    private static void show25gSwapsDialog(Context context) {
        StringBuilder sb = new StringBuilder();
        for (GymIndianAndTrackingEngine.ProteinEquivalent eq : GymIndianAndTrackingEngine.get25gProteinSwaps()) {
            sb.append(String.format(Locale.ROOT, "* %s: %s (~%d kcal)\n",
                    eq.item, eq.portionFor25g, eq.approxCalories));
        }
        showTextDialog(context, R.string.gym_opt_protein_swaps, sb.toString().trim());
    }

    private static void showProteinCostDialog(Context context) {
        StringBuilder sb = new StringBuilder();
        for (GymProteinAndPhaseEngine.ProteinCostEntry e : GymProteinAndPhaseEngine.getTypicalIndianProteinCosts()) {
            sb.append(String.format(Locale.ROOT, "* %s: Rs %.1f per 10 g protein\n",
                    e.itemName, e.costPer10gProtein));
        }
        showTextDialog(context, R.string.gym_opt_protein_cost, sb.toString().trim());
    }

    private static void showPaneerYieldDialog(Context context) {
        LinearLayout box = paddedBox(context);
        EditText edtLiters = makeDecimalInput(context, R.string.gym_hint_milk_liters);
        box.addView(edtLiters);
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_paneer_yield)
                .setView(box)
                .setPositiveButton(R.string.gym_btn_double_toned, (d, w) -> {
                    showPaneerResult(context, parseDouble(edtLiters, 1.0), true);
                })
                .setNeutralButton(R.string.gym_btn_full_cream, (d, w) -> {
                    showPaneerResult(context, parseDouble(edtLiters, 1.0), false);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showPaneerResult(Context context, double liters, boolean doubleToned) {
        GymIndianAndTrackingEngine.PaneerYieldResult r =
                GymIndianAndTrackingEngine.calculateHomemadePaneerYield(liters, doubleToned);
        String msg = String.format(Locale.ROOT,
                "%.2f L milk -> ~%d g paneer\n~%.1f g protein | ~%d kcal\nLemon juice / vinegar: %d tbsp",
                r.milkLiters, r.estimatedPaneerGrams, r.estimatedProteinGrams,
                r.estimatedCalories, r.lemonJuiceTbsp);
        showTextDialog(context, R.string.gym_opt_paneer_yield, msg);
    }

    private static void showTravelAndStreetFoodDialog(Context context) {
        StringBuilder sb = new StringBuilder("Travel & Festival Survival Kit:\n");
        for (String tip : GymIndianAndTrackingEngine.getTravelAndFestivalTips()) {
            sb.append("* ").append(tip).append("\n");
        }
        sb.append("\nStreet Food Damage Control:\n");
        for (GymIndianAndTrackingEngine.StreetFoodSwap s : GymIndianAndTrackingEngine.getStreetFoodSwaps()) {
            sb.append(String.format(Locale.ROOT, "* %s -> %s (saves ~%d kcal)\n",
                    s.craving, s.smarterOrder, s.estimatedKcalSaved));
        }
        showTextDialog(context, R.string.gym_opt_travel_street, sb.toString().trim());
    }

    private static void showGoalPhaseAndRingsDialog(
            Activity activity,
            @Nullable List<MealPlanEntity> allPlans,
            @Nullable List<RecipeEntity> allRecipes) {
        GymProteinAndPhaseEngine.GoalPhase activePhase = GymProteinAndPhaseEngine.loadGoalPhase(activity);
        double bw = GymProteinAndPhaseEngine.loadBodyweightTargetKg(activity);
        int maint = 2200;
        GymProteinAndPhaseEngine.PhaseTargets targets =
                GymProteinAndPhaseEngine.computePhaseTargets(activePhase, maint, bw);

        MealPlannerNutritionHelper.NutritionTotals totals = computeWeekTotals(allPlans, allRecipes);
        GymProteinAndPhaseEngine.MacroRingState ringState =
                GymProteinAndPhaseEngine.computeRingProgress(
                        totals.protein / 7.0, totals.carbs / 7.0, totals.fats / 7.0, targets);

        String safety = GymProteinAndPhaseEngine.evaluateDeficitSafety(maint, targets.calories, bw);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout container = paddedBox(activity);
        MacroTargetRingsView ringsView = new MacroTargetRingsView(activity);
        ringsView.setRingState(ringState);
        container.addView(ringsView);

        TextView summary = new TextView(activity);
        String summaryText = String.format(Locale.ROOT,
                "\nPhase: %s (%.0f kg)\nDaily target: %d kcal | %dg P | %dg C | %dg F\n\n%s",
                activePhase.name(), bw, targets.calories,
                targets.proteinG, targets.carbsG, targets.fatsG, safety);
        summary.setText(summaryText);
        container.addView(summary);

        android.widget.RadioGroup rg = new android.widget.RadioGroup(activity);
        rg.setOrientation(LinearLayout.VERTICAL);
        GymProteinAndPhaseEngine.GoalPhase[] phases = GymProteinAndPhaseEngine.GoalPhase.values();
        int[] phaseLabels = new int[] {
                R.string.gym_phase_cut,
                R.string.gym_phase_maintain,
                R.string.gym_phase_bulk,
                R.string.gym_phase_recomp
        };
        for (int i = 0; i < phases.length; i++) {
            android.widget.RadioButton rb = new android.widget.RadioButton(activity);
            rb.setId(100 + i);
            rb.setText(phaseLabels[i]);
            if (phases[i] == activePhase) {
                rb.setChecked(true);
            }
            rg.addView(rb);
        }
        container.addView(rg);
        scroll.addView(container);

        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.gym_opt_goal_phase)
                .setView(scroll)
                .setPositiveButton(R.string.gym_btn_save, (d, w) -> {
                    int checkedId = rg.getCheckedRadioButtonId();
                    int idx = (checkedId >= 100 && checkedId < 100 + phases.length)
                            ? (checkedId - 100) : activePhase.ordinal();
                    GymProteinAndPhaseEngine.saveGoalPhase(activity, phases[idx], bw);
                    Toast.makeText(activity, R.string.gym_toast_saved, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showCarbCyclingDialog(Context context) {
        GymProteinAndPhaseEngine.GoalPhase phase = GymProteinAndPhaseEngine.loadGoalPhase(context);
        double bw = GymProteinAndPhaseEngine.loadBodyweightTargetKg(context);
        GymProteinAndPhaseEngine.PhaseTargets base =
                GymProteinAndPhaseEngine.computePhaseTargets(phase, 2200, bw);
        String today = new SimpleDateFormat("EEEE", Locale.ROOT).format(new Date());
        GymFuelingAndPrepEngine.DayTrainingTag saved = GymFuelingAndPrepEngine.loadDayTrainingTag(context, today);

        GymFuelingAndPrepEngine.DayTrainingTag[] tags = GymFuelingAndPrepEngine.DayTrainingTag.values();
        CharSequence[] labels = new CharSequence[tags.length];
        for (int i = 0; i < tags.length; i++) {
            GymProteinAndPhaseEngine.PhaseTargets adj =
                    GymFuelingAndPrepEngine.adjustTargetsForTrainingDay(base, tags[i]);
            labels[i] = String.format(Locale.ROOT, "%s%s -> %d kcal (%dg P / %dg C / %dg F)",
                    tags[i].name(), tags[i] == saved ? " *" : "",
                    adj.calories, adj.proteinG, adj.carbsG, adj.fatsG);
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_carb_cycling)
                .setItems(labels, (d, idx) -> {
                    GymFuelingAndPrepEngine.saveDayTrainingTag(context, today, tags[idx]);
                    Toast.makeText(context, R.string.gym_toast_saved, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showProteinSpreadDialog(
            Context context,
            @Nullable List<MealPlanEntity> allPlans,
            @Nullable List<RecipeEntity> allRecipes) {
        MealPlannerNutritionHelper.NutritionTotals t = computeWeekTotals(allPlans, allRecipes);
        double dailyP = t.protein / 7.0;
        GymProteinAndPhaseEngine.DistributionReport rep =
                GymProteinAndPhaseEngine.auditProteinDistribution(
                        dailyP * 0.22, dailyP * 0.34, dailyP * 0.14, dailyP * 0.30);
        showTextDialog(context, R.string.gym_opt_protein_spread,
                String.format(Locale.ROOT, "Avg daily protein: %.1f g\nPeak meal share: %.0f%%\n\n%s",
                        dailyP, rep.maxMealSharePercent, rep.advice));
    }

    private static void showRefeedBulkBankDialog(
            Context context,
            @Nullable List<MealPlanEntity> allPlans,
            @Nullable List<RecipeEntity> allRecipes) {
        double bw = GymProteinAndPhaseEngine.loadBodyweightTargetKg(context);
        GymProteinAndPhaseEngine.PhaseTargets refeed =
                GymProteinAndPhaseEngine.buildRefeedDayTargets(2200, bw);
        MealPlannerNutritionHelper.NutritionTotals t = computeWeekTotals(allPlans, allRecipes);
        List<Integer> logged = Collections.singletonList((int) Math.round(t.calories / 7.0));
        GymProteinAndPhaseEngine.CalorieBankReport bank =
                GymProteinAndPhaseEngine.computeWeeklyCalorieBank(refeed.calories, logged);

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT,
                "Refeed day target: %d kcal (%dg P / %dg C / %dg F)\n\n",
                refeed.calories, refeed.proteinG, refeed.carbsG, refeed.fatsG));
        sb.append(String.format(Locale.ROOT,
                "Weekly calorie bank: %d / %d kcal left (~%d kcal per remaining day)\n\n",
                bank.remainingBudget, bank.weeklyBudget, bank.suggestedPerRemainingDay));
        sb.append("Clean bulk boosters:\n");
        for (String b : GymProteinAndPhaseEngine.getCleanBulkBoosters()) {
            sb.append("* ").append(b).append("\n");
        }
        showTextDialog(context, R.string.gym_opt_refeed_bulk_bank, sb.toString().trim());
    }

    private static void showFastedAndElectrolyteDialog(Context context) {
        double bw = GymProteinAndPhaseEngine.loadBodyweightTargetKg(context);
        String msg = "Fasted morning training:\n"
                + GymFuelingAndPrepEngine.buildFastedTrainingGuide(bw)
                + "\n\nElectrolytes (45 to 90 min):\n"
                + GymFuelingAndPrepEngine.buildEnduranceElectrolyteCard(60)
                + "\n\nElectrolytes (90+ min):\n"
                + GymFuelingAndPrepEngine.buildEnduranceElectrolyteCard(105);
        showTextDialog(context, R.string.gym_opt_fasted_electrolytes, msg);
    }

    private static void showPrepBlocksDialog(Context context) {
        List<GymFuelingAndPrepEngine.PrepBlock> blocks = GymFuelingAndPrepEngine.loadPrepBlocks(context);
        if (blocks.isEmpty()) {
            GymFuelingAndPrepEngine.PrepBlock rice = new GymFuelingAndPrepEngine.PrepBlock("Steamed rice", 130, 2.7, 28, 0.3);
            GymFuelingAndPrepEngine.PrepBlock dal = new GymFuelingAndPrepEngine.PrepBlock("Boiled moong dal", 105, 7.0, 19, 0.4);
            GymFuelingAndPrepEngine.PrepBlock soya = new GymFuelingAndPrepEngine.PrepBlock("Boiled soya chunks", 115, 17.5, 11, 0.2);
            blocks = Arrays.asList(rice, dal, soya);
        }
        List<Double> grams = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (GymFuelingAndPrepEngine.PrepBlock b : blocks) {
            grams.add(150.0);
            sb.append(String.format(Locale.ROOT, "* %s (150 g): %.0f kcal | %.1fg P\n",
                    b.name, b.kcalPer100g * 1.5, b.proteinPer100g * 1.5));
        }
        GymFuelingAndPrepEngine.PortionMacros bowl = GymFuelingAndPrepEngine.buildBowlMacros(blocks, grams);
        sb.append(String.format(Locale.ROOT, "\nCombined bowl (%.0f g): %d kcal | %.1fg P | %.1fg C | %.1fg F",
                bowl.portionGrams, bowl.calories, bowl.protein, bowl.carbs, bowl.fats));
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_prep_blocks)
                .setMessage(sb.toString().trim())
                .setPositiveButton(R.string.gym_btn_save, (d, w) -> {
                    LinearLayout box = paddedBox(context);
                    EditText edtName = makeTextInput(context, R.string.gym_hint_preset_label);
                    EditText edtKcal = makeDecimalInput(context, R.string.gym_hint_block_kcal_100);
                    EditText edtProt = makeDecimalInput(context, R.string.gym_hint_preset_prot);
                    box.addView(edtName);
                    box.addView(edtKcal);
                    box.addView(edtProt);
                    new MaterialAlertDialogBuilder(context)
                            .setTitle(R.string.gym_opt_prep_blocks)
                            .setView(box)
                            .setPositiveButton(R.string.gym_btn_save, (sd, sw) -> {
                                String n = textOf(edtName);
                                if (!n.isEmpty()) {
                                    GymFuelingAndPrepEngine.savePrepBlock(context,
                                            new GymFuelingAndPrepEngine.PrepBlock(
                                                    n, parseDouble(edtKcal, 130.0),
                                                    parseDouble(edtProt, 10.0), 15.0, 2.0));
                                    Toast.makeText(context, R.string.gym_toast_saved, Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton(android.R.string.cancel, null)
                            .show();
                })
                .setNegativeButton(android.R.string.ok, null)
                .show();
    }

    private static void showSupplementChecklistDialog(Context context) {
        String dateKey = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
        List<GymIndianAndTrackingEngine.SupplementItem> list =
                GymIndianAndTrackingEngine.getDefaultSupplements();
        CharSequence[] labels = new CharSequence[list.size()];
        boolean[] checked = new boolean[list.size()];
        for (int i = 0; i < list.size(); i++) {
            GymIndianAndTrackingEngine.SupplementItem item = list.get(i);
            labels[i] = item.label + "\n" + item.timingNote;
            checked[i] = GymIndianAndTrackingEngine.isSupplementDone(context, dateKey, item.id);
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_supplements)
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) ->
                        GymIndianAndTrackingEngine.setSupplementDone(
                                context, dateKey, list.get(which).id, isChecked))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static void showWorkoutHydrationDialog(Context context) {
        LinearLayout box = paddedBox(context);
        EditText edtBw = makeDecimalInput(context, R.string.gym_hint_bodyweight);
        EditText edtMins = makeIntInput(context, R.string.gym_hint_workout_mins);
        box.addView(edtBw);
        box.addView(edtMins);
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_hydration)
                .setView(box)
                .setPositiveButton(R.string.gym_btn_humid, (d, w) ->
                        showHydrationResult(context, parseDouble(edtBw, 70.0), (int) parseDouble(edtMins, 60.0), true))
                .setNeutralButton(R.string.gym_btn_normal, (d, w) ->
                        showHydrationResult(context, parseDouble(edtBw, 70.0), (int) parseDouble(edtMins, 60.0), false))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showHydrationResult(Context context, double bw, int mins, boolean humid) {
        GymIndianAndTrackingEngine.HydrationPlan plan =
                GymIndianAndTrackingEngine.calculateWorkoutHydration(bw, mins, humid);
        String msg = String.format(Locale.ROOT,
                "Daily total: %.2f L (%d glasses of 250 ml)\nBase: %.2f L | Training bonus: %.2f L",
                plan.totalLiters, plan.glasses250ml, plan.baseLiters, plan.trainingBonusLiters);
        showTextDialog(context, R.string.gym_opt_hydration, msg);
    }

    private static void showBodyweightAndTdeeDialog(Context context) {
        List<GymIndianAndTrackingEngine.WeightEntry> log =
                GymIndianAndTrackingEngine.loadBodyweightLog(context);
        double avg = GymIndianAndTrackingEngine.compute7DayMovingAverage(log);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, "7 day moving average: %.2f kg (%d entries)\n", avg, log.size()));
        int start = Math.max(0, log.size() - 7);
        for (int i = start; i < log.size(); i++) {
            GymIndianAndTrackingEngine.WeightEntry e = log.get(i);
            sb.append(String.format(Locale.ROOT, "* %s: %.1f kg\n", e.isoDate, e.weightKg));
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_weight_tdee)
                .setMessage(sb.toString().trim())
                .setPositiveButton(R.string.gym_btn_log_weight, (d, w) -> {
                    LinearLayout box = paddedBox(context);
                    EditText edtBw = makeDecimalInput(context, R.string.gym_hint_bodyweight);
                    box.addView(edtBw);
                    new MaterialAlertDialogBuilder(context)
                            .setTitle(R.string.gym_btn_log_weight)
                            .setView(box)
                            .setPositiveButton(R.string.gym_btn_save, (sd, sw) -> {
                                double kg = parseDouble(edtBw, 0.0);
                                if (kg >= 25.0) {
                                    String today = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
                                    GymIndianAndTrackingEngine.logBodyweight(context, today, kg);
                                    Toast.makeText(context, R.string.gym_toast_saved, Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton(android.R.string.cancel, null)
                            .show();
                })
                .setNeutralButton(R.string.gym_btn_estimate_tdee, (d, w) -> {
                    LinearLayout box = paddedBox(context);
                    EditText edtKcal = makeIntInput(context, R.string.gym_hint_maintenance_kcal);
                    EditText edtChange = makeSignedDecimalInput(context, R.string.gym_hint_weekly_change);
                    box.addView(edtKcal);
                    box.addView(edtChange);
                    new MaterialAlertDialogBuilder(context)
                            .setTitle(R.string.gym_btn_estimate_tdee)
                            .setView(box)
                            .setPositiveButton(R.string.gym_btn_calculate, (sd, sw) -> {
                                GymIndianAndTrackingEngine.AdaptiveTdeeResult res =
                                        GymIndianAndTrackingEngine.estimateAdaptiveTdee(
                                                parseDouble(edtKcal, 2200.0),
                                                parseDouble(edtChange, 0.0));
                                showTextDialog(context, R.string.gym_btn_estimate_tdee, res.summary);
                            })
                            .setNegativeButton(android.R.string.cancel, null)
                            .show();
                })
                .setNegativeButton(android.R.string.ok, null)
                .show();
    }

    private static void showAddLifterStaplesDialog(Context context) {
        List<String> staples = GymIndianAndTrackingEngine.getLifterGroceryStaples();
        StringBuilder sb = new StringBuilder();
        for (String s : staples) {
            sb.append("* ").append(s).append("\n");
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.gym_opt_lifter_staples)
                .setMessage(sb.toString().trim())
                .setPositiveButton(R.string.gym_btn_add_staples, (d, w) -> {
                    if (context instanceof Activity
                            && ((Activity) context).getApplication() instanceof AnnapurnaApp) {
                        Activity act = (Activity) context;
                        ((AnnapurnaApp) act.getApplication()).getDiskIOExecutor().execute(() -> {
                            List<GroceryItemEntity> batch = new ArrayList<>();
                            for (String name : staples) {
                                batch.add(new GroceryItemEntity(name, "Gym Staples"));
                            }
                            AppDatabase.getInstance(act.getApplicationContext())
                                    .groceryDao().insertGroceryItems(batch);
                            act.runOnUiThread(() -> Toast.makeText(
                                    act,
                                    act.getResources().getQuantityString(
                                            R.plurals.gym_toast_staples_added, batch.size(), batch.size()),
                                    Toast.LENGTH_SHORT).show());
                        });
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private interface VaultConsumer {
        void accept(List<RecipeEntity> vault);
    }

    private static void runWithVault(Activity activity, VaultConsumer consumer) {
        if (!(activity.getApplication() instanceof AnnapurnaApp)) return;
        ((AnnapurnaApp) activity.getApplication()).getDiskIOExecutor().execute(() -> {
            List<RecipeEntity> vault = AppDatabase.getInstance(activity.getApplicationContext())
                    .recipeDao().getAllRecipesList();
            activity.runOnUiThread(() -> consumer.accept(vault));
        });
    }

    private static MealPlannerNutritionHelper.NutritionTotals computeWeekTotals(
            @Nullable List<MealPlanEntity> allPlans, @Nullable List<RecipeEntity> allRecipes) {
        Map<Integer, RecipeEntity> byId = new HashMap<>();
        if (allRecipes != null) {
            for (RecipeEntity r : allRecipes) {
                if (r != null) byId.put(r.getId(), r);
            }
        }
        return MealPlannerNutritionHelper.computeTotals(allPlans, byId);
    }

    private static String formatTopNames(Context context, List<RecipeEntity> list) {
        if (list == null || list.isEmpty()) {
            return "* " + context.getString(R.string.gym_toast_no_matches);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(5, list.size()); i++) {
            sb.append("* ").append(safe(list.get(i).getName())).append("\n");
        }
        return sb.toString().trim();
    }

    private static void showTextDialog(Context context, int titleRes, String message) {
        int pad = (int) (16 * context.getResources().getDisplayMetrics().density);
        ScrollView sv = new ScrollView(context);
        TextView tv = new TextView(context);
        tv.setPadding(pad, pad / 2, pad, pad / 2);
        tv.setText(message);
        sv.addView(tv);
        new MaterialAlertDialogBuilder(context)
                .setTitle(titleRes)
                .setView(sv)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static LinearLayout paddedBox(Context context) {
        int pad = (int) (16 * context.getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, 0);
        return box;
    }

    private static EditText makeTextInput(Context context, int hintRes) {
        EditText edit = new EditText(context);
        edit.setInputType(InputType.TYPE_CLASS_TEXT);
        edit.setHint(hintRes);
        return edit;
    }

    private static EditText makeIntInput(Context context, int hintRes) {
        EditText edit = new EditText(context);
        edit.setInputType(InputType.TYPE_CLASS_NUMBER);
        edit.setHint(hintRes);
        return edit;
    }

    private static EditText makeDecimalInput(Context context, int hintRes) {
        EditText edit = new EditText(context);
        edit.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        edit.setHint(hintRes);
        return edit;
    }

    private static EditText makeSignedDecimalInput(Context context, int hintRes) {
        EditText edit = new EditText(context);
        edit.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL
                | InputType.TYPE_NUMBER_FLAG_SIGNED);
        edit.setHint(hintRes);
        return edit;
    }

    private static String textOf(EditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString().trim();
    }

    private static double parseDouble(EditText edit, double fallback) {
        String s = textOf(edit);
        if (s.isEmpty()) return fallback;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double parseRawNum(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) return 0;
        StringBuilder sb = new StringBuilder();
        boolean started = false;
        boolean dot = false;
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (Character.isDigit(ch)) {
                sb.append(ch);
                started = true;
            } else if (ch == '.' && started && !dot) {
                sb.append(ch);
                dot = true;
            } else if (started) {
                break;
            }
        }
        if (sb.length() == 0) return 0;
        try {
            return Double.parseDouble(sb.toString());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static String safe(@Nullable String s) {
        return s == null ? "" : s;
    }
}
