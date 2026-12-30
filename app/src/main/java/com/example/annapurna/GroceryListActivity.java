// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.annapurna.databinding.ActivityGroceryListBinding;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;

public class GroceryListActivity extends BaseActivity {

    static final int SORT_DEFAULT = GroceryGroupingHelper.SORT_DEFAULT;
    static final int SORT_AZ = GroceryGroupingHelper.SORT_AZ;
    static final int SORT_CATEGORY = GroceryGroupingHelper.SORT_CATEGORY;
    private static final String MIME_TEXT_PLAIN = "text/plain";
    private static final String STATE_SORT_MODE = "state_sort_mode";

    private ActivityGroceryListBinding binding;
    private GroceryAdapter groceryAdapter;
    private List<GroceryItemEntity> currentGroceryItems = new ArrayList<>();
    private int currentSortMode = SORT_DEFAULT;
    private AppDatabase db;
    private PantryStockAlerts stockAlerts;
    private ExecutorService diskExecutor;
    private boolean askedNotificationPermissionThisSession = false;

    private Runnable pendingBillAddedCallback;
    private android.net.Uri pendingReceiptCameraUri;
    private java.io.File pendingReceiptCameraFile;
    private android.net.Uri lastReceiptSourceUri;
    private boolean pendingReceiptIsPdf = false;
    private boolean pendingAddPageMode = false;
    private List<BillTextParserUtil.ParsedBillItem> stitchedBillItems;

    private final ActivityResultLauncher<String> groceryCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri == null) return;
                int sortMode = currentSortMode;
                diskExecutor.execute(() -> {
                    List<GroceryItemEntity> items = db.groceryDao().getAllGroceryItemsList();
                    String csv = CookingCraftAndPantryUtil.toGroceryCsv(sortGroceryItems(items, sortMode));
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        if (out == null) throw new IOException("Cannot open grocery export");
                        out.write(csv.getBytes(StandardCharsets.UTF_8));
                    } catch (IOException | SecurityException e) {
                        runOnUiThread(() -> Toast.makeText(getApplicationContext(),
                                R.string.toast_export_failed, Toast.LENGTH_SHORT).show());
                    }
                });
            });

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                boolean granted = Boolean.TRUE.equals(isGranted);
                NotificationPermissionHelper.onPermissionResult(this, granted);
                if (granted && diskExecutor != null) {
                    diskExecutor.execute(() -> {
                        PantryExpiryNotifier.checkAndNotify(getApplicationContext());
                        List<PantryItemEntity> items = db.pantryDao().getAllPantryItemsList();
                        runOnUiThread(() -> items.forEach(stockAlerts::check));
                    });
                }
            });

    private final ActivityResultLauncher<androidx.activity.result.PickVisualMediaRequest>
            receiptPhotoPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    lastReceiptSourceUri = uri;
                    pendingReceiptIsPdf = false;
                    runReceiptOcrOnUri(uri, false, new ReceiptPhotoOcrHelper.ScanOptions(), pendingBillAddedCallback);
                }
            });

    private final ActivityResultLauncher<String[]> receiptPdfPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    lastReceiptSourceUri = uri;
                    pendingReceiptIsPdf = true;
                    runReceiptOcrOnUri(uri, true, new ReceiptPhotoOcrHelper.ScanOptions(), pendingBillAddedCallback);
                }
            });

    private final ActivityResultLauncher<android.net.Uri> receiptCameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (Boolean.TRUE.equals(success) && pendingReceiptCameraUri != null) {
                    lastReceiptSourceUri = pendingReceiptCameraUri;
                    pendingReceiptIsPdf = false;
                    runReceiptOcrOnUri(pendingReceiptCameraUri, false,
                            new ReceiptPhotoOcrHelper.ScanOptions(), pendingBillAddedCallback);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int savedSort = getPreferences(MODE_PRIVATE).getInt(STATE_SORT_MODE, SORT_DEFAULT);
        currentSortMode = savedInstanceState == null ? savedSort
                : savedInstanceState.getInt(STATE_SORT_MODE, savedSort);
        if (currentSortMode != SORT_AZ && currentSortMode != SORT_CATEGORY) {
            currentSortMode = SORT_DEFAULT;
        }
        binding = ActivityGroceryListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        stockAlerts = new PantryStockAlerts(this);
        db = AppDatabase.getInstance(getApplicationContext());
        diskExecutor = ((AnnapurnaApp) getApplication()).getDiskIOExecutor();

        binding.btnGroceryBack.setOnClickListener(v -> finish());
        AccessibilityUtils.setHeading(binding.tvProgressTitle);
        updateSortDescription();

        binding.rvGroceryList.setLayoutManager(new LinearLayoutManager(this));
        groceryAdapter = new GroceryAdapter(new GroceryAdapter.OnGroceryItemClickListener() {
            @Override
            public void onItemCheckChanged(GroceryItemEntity item, boolean isChecked) {
                diskExecutor.execute(() -> db.groceryDao().updatePurchasedStatus(item.getId(), isChecked));
                AccessibilityUtils.announce(binding.getRoot(), getString(
                        isChecked
                                ? R.string.announce_grocery_purchased
                                : R.string.announce_grocery_not_purchased,
                        item.getName()));
            }

            @Override
            public void onItemDeleted(GroceryItemEntity item) {
                deleteGroceryItemWithUndo(item);
            }
        });
        binding.rvGroceryList.setAdapter(groceryAdapter);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                0,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT
        ) {
            @Override
            public boolean onMove(
                    @NonNull RecyclerView recyclerView,
                    @NonNull RecyclerView.ViewHolder viewHolder,
                    @NonNull RecyclerView.ViewHolder target
            ) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    List<GroceryGroupingHelper.Row> items = groceryAdapter.getCurrentList();
                    if (pos < items.size()) {
                        deleteGroceryItemWithUndo(items.get(pos).item);
                    }
                }
            }
        }).attachToRecyclerView(binding.rvGroceryList);

        binding.btnAddGroceryItem.setOnClickListener(v -> addManualGroceryItem());
        binding.etAddGroceryItem.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addManualGroceryItem();
                return true;
            }
            return false;
        });
        binding.btnSortGrocery.setOnClickListener(this::showSortMenu);
        binding.btnGroceryOverflow.setOnClickListener(this::showGroceryOverflow);
        binding.btnCopyGrocery.setOnClickListener(v -> copyGroceryList());
        binding.btnShareGrocery.setOnClickListener(v -> shareGroceryList());
        binding.btnShareGrocery.setOnLongClickListener(v -> {
            GroceryToolsDialogHelper.showMenu(this, currentGroceryItems,
                    () -> showImportBillToPantryDialog(() -> {}));
            return true;
        });
        binding.btnGroceryMore.setOnClickListener(v ->
                GroceryToolsDialogHelper.showMenu(this, currentGroceryItems,
                        () -> showImportBillToPantryDialog(() -> {})));
        binding.btnScanBillToPantry.setOnClickListener(v ->
                showImportBillToPantryDialog(() -> {}));
        handleIncomingReceiptShareIntent(getIntent());
        UiPolishHelper.applyHorizontalFadeEdge(binding.scrollQuickStaples);
        wireQuickStapleChip(binding.chipStapleMilk, getString(R.string.grocery_staple_milk));
        wireQuickStapleChip(binding.chipStapleOnions, getString(R.string.grocery_staple_onions));
        wireQuickStapleChip(binding.chipStapleCoriander, getString(R.string.grocery_staple_coriander));
        wireQuickStapleChip(binding.chipStapleCurd, getString(R.string.grocery_staple_curd));
        wireQuickStapleChip(binding.chipStapleEggs, getString(R.string.grocery_staple_eggs));
        binding.rvGroceryList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                updateStickyAisleHeader();
            }
        });
        binding.btnClearAll.setOnClickListener(v -> clearAllItems());
        binding.btnCheckPantry.setOnClickListener(v -> checkPantryItems());
        binding.btnManagePantry.setOnClickListener(v -> showManagePantryDialog());

        observeGroceryItems();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SORT_MODE, currentSortMode);
    }

    private void wireQuickStapleChip(com.google.android.material.chip.Chip chip, String label) {
        chip.setOnClickListener(v -> {
            GroceryItemEntity item = new GroceryItemEntity(label, "Manual");
            diskExecutor.execute(() -> db.groceryDao().insertGroceryItem(item));
            UiPolishHelper.performGentleHaptic(v);
        });
    }

    private void updateStickyAisleHeader() {
        RecyclerView.LayoutManager lm = binding.rvGroceryList.getLayoutManager();
        if (!(lm instanceof LinearLayoutManager)) {
            binding.txtStickyAisleHeader.setVisibility(View.GONE);
            return;
        }
        int first = ((LinearLayoutManager) lm).findFirstVisibleItemPosition();
        List<GroceryGroupingHelper.Row> rows = groceryAdapter.getCurrentList();
        if (first >= 0 && first < rows.size() && currentSortMode == SORT_CATEGORY) {
            GroceryGroupingHelper.Row row = rows.get(first);
            String header = row.heading != null
                    ? row.heading
                    : (row.item != null ? GroceryGroupingHelper.classifyAisleCategory(row.item.getName()) : "");
            if (!header.trim().isEmpty()) {
                binding.txtStickyAisleHeader.setText(header.trim());
                binding.txtStickyAisleHeader.setVisibility(View.VISIBLE);
                return;
            }
        }
        binding.txtStickyAisleHeader.setVisibility(View.GONE);
    }

    private void deleteGroceryItemWithUndo(GroceryItemEntity item) {
        diskExecutor.execute(() -> db.groceryDao().deleteGroceryItem(item));
        Snackbar snackbar = UiPolishHelper.showAnchoredSnackbar(
                binding.getRoot(),
                null,
                getString(R.string.toast_grocery_item_removed, item.getName()),
                Snackbar.LENGTH_LONG
        );
        snackbar.setAction(R.string.action_undo, v ->
                diskExecutor.execute(() -> db.groceryDao().insertGroceryItem(item)));
        snackbar.show();
    }

    private void observeGroceryItems() {
        db.groceryDao().getAllGroceryItems().observe(this, items -> {
            currentGroceryItems = items != null ? items : new ArrayList<>();
            applySortAndSubmitList();

            int total = currentGroceryItems.size();
            int purchased = GroceryGroupingHelper.countPurchased(currentGroceryItems);

            String progressText = getResources().getQuantityString(
                    R.plurals.grocery_progress_count_plurals, total, purchased, total);
            binding.tvProgressCount.setText(progressText);
            binding.tvProgressCount.setContentDescription(
                    getString(R.string.desc_grocery_progress, progressText));
            binding.pbGroceryProgress.setMax(total > 0 ? total : 1);
            binding.pbGroceryProgress.setProgressCompat(purchased, true);
            boolean allDone = total > 0 && purchased == total;
            binding.pbGroceryProgress.setIndicatorColor(allDone
                    ? androidx.core.content.ContextCompat.getColor(this, R.color.success)
                    : ThemeHelper.resolveColorAttr(this, R.attr.kitchenPrimary));
            binding.tvGroceryAllDoneBanner.setVisibility(allDone ? View.VISIBLE : View.GONE);
            updateStickyAisleHeader();

            if (total == 0) {
                binding.rvGroceryList.setVisibility(View.GONE);
                binding.layoutGroceryEmpty.setVisibility(View.VISIBLE);
                binding.txtStickyAisleHeader.setVisibility(View.GONE);
            } else {
                binding.rvGroceryList.setVisibility(View.VISIBLE);
                binding.layoutGroceryEmpty.setVisibility(View.GONE);
            }
        });
    }

    private void showGroceryOverflow(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        Menu menu = popup.getMenu();
        menu.add(R.string.grocery_tools_opt_export_csv).setOnMenuItemClickListener(item -> {
            groceryCsvLauncher.launch("grocery_list.csv");
            return true;
        });
        menu.add(R.string.desc_clear_purchased).setOnMenuItemClickListener(item -> {
            clearPurchasedItems();
            return true;
        });
        menu.add(R.string.action_clear_expired_pantry).setOnMenuItemClickListener(item -> {
            clearExpiredPantryItems();
            return true;
        });
        popup.show();
    }

    private void showSortMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        Menu menu = popup.getMenu();
        menu.add(0, SORT_DEFAULT, 0, R.string.sort_grocery_default);
        menu.add(0, SORT_AZ, 1, R.string.sort_az);
        menu.add(0, SORT_CATEGORY, 2, R.string.sort_grocery_category);
        menu.setGroupCheckable(0, true, true);
        MenuItem selectedItem = menu.findItem(currentSortMode);
        if (selectedItem == null) {
            selectedItem = menu.findItem(SORT_DEFAULT);
        }
        if (selectedItem != null) {
            selectedItem.setChecked(true);
        }
        popup.setOnMenuItemClickListener(item -> {
            currentSortMode = item.getItemId();
            getPreferences(MODE_PRIVATE).edit().putInt(STATE_SORT_MODE, currentSortMode).apply();
            item.setChecked(true);
            updateSortDescription();
            applySortAndSubmitList();
            AccessibilityUtils.announce(binding.getRoot(), getString(
                    R.string.announce_sort_changed, getString(sortLabelRes(currentSortMode))));
            return true;
        });
        popup.show();
    }

    private int sortLabelRes(int sortMode) {
        if (sortMode == SORT_CATEGORY) return R.string.sort_grocery_category;
        return sortMode == SORT_AZ ? R.string.sort_az : R.string.sort_grocery_default;
    }

    private void updateSortDescription() {
        binding.btnSortGrocery.setContentDescription(getString(
                R.string.desc_sort_grocery_current, getString(sortLabelRes(currentSortMode))));
    }

    private void applySortAndSubmitList() {
        groceryAdapter.submitList(GroceryGroupingHelper.displayRows(currentGroceryItems, currentSortMode));
    }

    static List<GroceryItemEntity> sortGroceryItems(List<GroceryItemEntity> items, int sortMode) {
        return GroceryGroupingHelper.sortGroceryItems(items, sortMode);
    }

    private void addManualGroceryItem() {
        String name = binding.etAddGroceryItem.getText() != null
                ? binding.etAddGroceryItem.getText().toString().trim()
                : "";
        if (name.isEmpty()) {
            Toast.makeText(this, R.string.toast_enter_item_name, Toast.LENGTH_SHORT).show();
            return;
        }

        diskExecutor.execute(() -> {
            if (GroceryGroupingHelper.hasUnpurchasedDuplicate(
                    db.groceryDao().getAllGroceryItemsList(), name)) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(GroceryListActivity.this, R.string.toast_item_already_in_list, Toast.LENGTH_SHORT).show();
                    }
                });
                return;
            }

            GroceryItemEntity newItem = new GroceryItemEntity(name, getString(R.string.source_manual_add));
            db.groceryDao().insertGroceryItem(newItem);
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    binding.etAddGroceryItem.setText("");
                    Toast.makeText(GroceryListActivity.this, R.string.toast_item_added, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void clearPurchasedItems() {
        diskExecutor.execute(() -> {
            List<GroceryItemEntity> clearedItems =
                    snapshotPurchasedItems(db.groceryDao().getAllGroceryItemsList());
            if (!clearedItems.isEmpty()) {
                db.groceryDao().deletePurchasedItems();
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (clearedItems.isEmpty()) {
                    Toast.makeText(GroceryListActivity.this, R.string.toast_cleared_purchased, Toast.LENGTH_SHORT).show();
                    return;
                }
                Snackbar.make(
                        binding.getRoot(),
                        R.string.toast_cleared_purchased,
                        Snackbar.LENGTH_LONG
                )
                        .setAction(R.string.action_undo, v ->
                                diskExecutor.execute(() ->
                                        db.groceryDao().insertGroceryItems(clearedItems)))
                        .show();
            });
        });
    }

    /** Issue #223: Removes pantry items whose expiry day has passed, with Undo. */
    private void clearExpiredPantryItems() {
        diskExecutor.execute(() -> {
            long now = System.currentTimeMillis();
            List<PantryItemEntity> expiredItems = PantryExpiryUtil.selectExpiredItems(
                    db.pantryDao().getAllPantryItemsList(), now);
            if (!expiredItems.isEmpty()) {
                db.pantryDao().deleteExpiredItems(PantryExpiryUtil.startOfDayMillis(now));
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (expiredItems.isEmpty()) {
                    Toast.makeText(this, R.string.toast_no_expired_pantry_items, Toast.LENGTH_SHORT).show();
                    return;
                }
                int count = expiredItems.size();
                Snackbar.make(
                        binding.getRoot(),
                        getResources().getQuantityString(
                                R.plurals.toast_cleared_expired_pantry_plurals, count, count),
                        Snackbar.LENGTH_LONG
                )
                        .setAction(R.string.action_undo, v ->
                                diskExecutor.execute(() -> {
                                    db.pantryDao().insertPantryItems(expiredItems);
                                    onPantryExpiryChanged();
                                }))
                        .show();
            });
        });
    }

    static List<GroceryItemEntity> snapshotPurchasedItems(List<GroceryItemEntity> items) {
        return GroceryGroupingHelper.snapshotPurchasedItems(items);
    }

    private void clearAllItems() {
        if (currentGroceryItems.isEmpty()) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_clear_grocery_title)
                .setMessage(R.string.dialog_clear_grocery_message)
                .setPositiveButton(R.string.action_clear_all, (dialog, which) -> diskExecutor.execute(() -> {
                    db.groceryDao().deleteAllGroceryItems();
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(GroceryListActivity.this, R.string.toast_shopping_list_cleared, Toast.LENGTH_SHORT).show();
                        }
                    });
                }))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void checkPantryItems() {
        diskExecutor.execute(() -> {
            List<PantryItemEntity> pantryItems = db.pantryDao().getAvailablePantryItemsList();
            if (pantryItems.isEmpty()) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(this, R.string.toast_no_pantry_items, Toast.LENGTH_SHORT).show();
                    }
                });
                return;
            }

            List<Integer> matchedIds = GroceryGroupingHelper.pantryMatchIds(
                    db.groceryDao().getAllGroceryItemsList(), pantryItems);
            for (int matchedId : matchedIds) {
                db.groceryDao().updatePurchasedStatus(matchedId, true);
            }
            int matched = matchedIds.size();

            final int count = matched;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    String msg = getResources().getQuantityString(
                            R.plurals.toast_matched_pantry_plurals, count, count);
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private String buildGroceryListBody() {
        return RecipeScalerUtil.formatGroceryShareBody(
                GroceryGroupingHelper.unpurchasedNames(
                        sortGroceryItems(currentGroceryItems, currentSortMode)),
                getString(R.string.title_grocery_list),
                getString(R.string.share_footer)
        );
    }

    static String formatGroceryShareJson(List<GroceryItemEntity> items, int sortMode) {
        List<String> names = GroceryGroupingHelper.unpurchasedNames(
                sortGroceryItems(items, sortMode));
        JSONArray jsonArray = new JSONArray();
        for (String name : names) {
            if (name != null) {
                String trimmed = name.trim();
                if (!trimmed.isEmpty()) {
                    jsonArray.put(trimmed);
                }
            }
        }
        if (jsonArray.length() == 0) {
            return "";
        }
        try {
            return jsonArray.toString(2);
        } catch (JSONException e) {
            return jsonArray.toString();
        }
    }

    private void copyGroceryList() {
        String body = buildGroceryListBody();
        if (body.isEmpty()) {
            Toast.makeText(this, R.string.toast_no_unpurchased_grocery, Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            Toast.makeText(this, R.string.toast_grocery_copy_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(
                getString(R.string.title_grocery_list), body));
        Toast.makeText(this, R.string.toast_grocery_copied, Toast.LENGTH_SHORT).show();
    }

    private void shareGroceryList() {
        if (GroceryGroupingHelper.unpurchasedNames(
                sortGroceryItems(currentGroceryItems, currentSortMode)).isEmpty()) {
            Toast.makeText(this, R.string.toast_no_unpurchased_grocery, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] options = new String[]{
                getString(R.string.option_share_plain_text),
                getString(R.string.option_share_json)
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_share_grocery_title)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        shareGroceryListAsPlainText();
                    } else if (which == 1) {
                        shareGroceryListAsJson();
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void shareGroceryListAsPlainText() {
        String body = buildGroceryListBody();
        if (body.isEmpty()) {
            Toast.makeText(this, R.string.toast_no_unpurchased_grocery, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType(MIME_TEXT_PLAIN);
        shareIntent.putExtra(Intent.EXTRA_TEXT, body);
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_grocery_chooser)));
    }

    private void shareGroceryListAsJson() {
        String json = formatGroceryShareJson(currentGroceryItems, currentSortMode);
        if (json.isEmpty()) {
            Toast.makeText(this, R.string.toast_no_unpurchased_grocery, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType(MIME_TEXT_PLAIN);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.title_grocery_list));
        shareIntent.putExtra(Intent.EXTRA_TEXT, json);
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_grocery_chooser)));
    }

    private EditText stockField(LinearLayout form, int label, String value) {
        TextInputLayout field = new TextInputLayout(this);
        field.setHint(getString(label));
        TextInputEditText input = new TextInputEditText(field.getContext());
        input.setSingleLine(true);
        input.setText(value);
        field.addView(input);
        form.addView(field);
        return input;
    }

    private void editPantryStock(PantryItemEntity item, Runnable refresh) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        form.setPadding(pad, pad, pad, 0);
        String original = item.getQuantity();
        EditText quantity = stockField(form, R.string.pantry_stock_quantity,
                GroceryGroupingHelper.PANTRY_IN_STOCK.equals(original) ? "" : original);
        EditText threshold = stockField(form, R.string.pantry_stock_threshold,
                stockAlerts.threshold(item.getId()));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(item.getName())
                .setMessage(R.string.pantry_stock_help)
                .setView(scroll)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, null)
                .show();
        View save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setOnClickListener(v -> {
            String amount = quantity.getText().toString().trim();
            String limit = threshold.getText().toString().trim();
            boolean changeAmount = PantryStock.changesQuantity(original, amount);
            if (changeAmount && PantryStock.parseQuantity(amount) == null) {
                quantity.setError(getString(R.string.pantry_stock_quantity));
                return;
            }
            if (!limit.isEmpty() && PantryStock.parseLimit(limit) == null) {
                threshold.setError(getString(R.string.pantry_stock_threshold));
                return;
            }
            save.setEnabled(false);
            diskExecutor.execute(() -> {
                if (changeAmount) db.pantryDao().updateQuantity(item.getId(), amount);
                PantryItemEntity current = db.pantryDao().findPantryItem(item.getId());
                runOnUiThread(() -> {
                    if (current != null) {
                        stockAlerts.setThreshold(current.getId(), limit);
                        stockAlerts.check(current);
                    }
                    if (isFinishing() || isDestroyed()) return;
                    dialog.dismiss();
                    refresh.run();
                    if (current != null && !limit.isEmpty()) requestNotificationPermissionIfNeeded();
                });
            });
        });
    }

    private void showManagePantryDialog() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText etPantryName = new EditText(this);
        etPantryName.setHint(R.string.hint_pantry_item);
        etPantryName.setSingleLine(true);
        etPantryName.setImeOptions(EditorInfo.IME_ACTION_DONE);
        LinearLayout.LayoutParams etParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        etPantryName.setLayoutParams(etParams);

        MaterialButton btnAdd = new MaterialButton(this);
        btnAdd.setText(R.string.action_add);
        btnAdd.setContentDescription(getString(R.string.desc_add_pantry_item));
        btnAdd.setMinHeight((int) (48 * density));

        inputRow.addView(etPantryName);
        inputRow.addView(btnAdd);
        root.addView(inputRow);

        Long[] selectedExpiryMillis = new Long[1];
        LinearLayout expiryRow = new LinearLayout(this);
        expiryRow.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton btnExpiryDate = new MaterialButton(
                this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnExpiryDate.setText(R.string.pantry_expiry_date_optional);
        btnExpiryDate.setMinHeight((int) (48 * density));
        btnExpiryDate.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        MaterialButton btnClearExpiry = new MaterialButton(
                this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnClearExpiry.setText(R.string.pantry_expiry_clear_date);
        btnClearExpiry.setMinHeight((int) (48 * density));
        btnClearExpiry.setVisibility(View.GONE);
        Runnable updateExpiryButtons = () -> {
            if (selectedExpiryMillis[0] == null) {
                btnExpiryDate.setText(R.string.pantry_expiry_date_optional);
                btnClearExpiry.setVisibility(View.GONE);
            } else {
                btnExpiryDate.setText(getString(R.string.pantry_expiry_date_format,
                        DateFormat.getDateInstance(DateFormat.MEDIUM, LanguageHelper.effectiveLocale(this))
                                .format(new Date(selectedExpiryMillis[0]))));
                btnClearExpiry.setVisibility(View.VISIBLE);
            }
        };
        btnExpiryDate.setOnClickListener(v -> showExpiryDatePicker(selectedExpiryMillis[0], picked -> {
            selectedExpiryMillis[0] = picked;
            updateExpiryButtons.run();
        }));
        btnClearExpiry.setOnClickListener(v -> {
            selectedExpiryMillis[0] = null;
            updateExpiryButtons.run();
        });
        expiryRow.addView(btnExpiryDate);
        expiryRow.addView(btnClearExpiry);
        root.addView(expiryRow);

        TextView txtHelp = new TextView(this);
        txtHelp.setText(R.string.pantry_dialog_hint);
        txtHelp.setTextSize(12f);
        txtHelp.setPadding(0, pad / 2, 0, 0);
        root.addView(txtHelp);

        TextView txtExpiryHelp = new TextView(this);
        txtExpiryHelp.setText(R.string.pantry_expiry_dialog_hint);
        txtExpiryHelp.setTextSize(12f);
        txtExpiryHelp.setPadding(0, 0, 0, pad / 2);
        root.addView(txtExpiryHelp);

        Runnable[] refreshRef = new Runnable[1];
        // Last removed pantry item, kept so the inline Undo row can restore it (with its expiry date).
        PantryItemEntity[] lastRemoved = new PantryItemEntity[1];

        LinearLayout undoRow = new LinearLayout(this);
        undoRow.setOrientation(LinearLayout.HORIZONTAL);
        undoRow.setGravity(Gravity.CENTER_VERTICAL);
        undoRow.setVisibility(View.GONE);
        TextView txtUndo = new TextView(this);
        txtUndo.setTextSize(14f);
        txtUndo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        MaterialButton btnUndo = new MaterialButton(
                this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnUndo.setText(R.string.action_undo);
        btnUndo.setMinHeight((int) (48 * density));
        btnUndo.setOnClickListener(v -> {
            PantryItemEntity restored = lastRemoved[0];
            if (restored == null) return;
            lastRemoved[0] = null;
            undoRow.setVisibility(View.GONE);
            diskExecutor.execute(() -> {
                db.pantryDao().insertPantryItem(restored);
                if (restored.getExpiryDateMillis() != null) onPantryExpiryChanged();
                refreshRef[0].run();
            });
        });
        undoRow.addView(txtUndo);
        undoRow.addView(btnUndo);
        root.addView(undoRow);

        ScrollView scrollView = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (int) (260 * density)
        );
        scrollView.setLayoutParams(scrollParams);

        LinearLayout listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(listContainer);
        root.addView(scrollView);

        refreshRef[0] = () -> diskExecutor.execute(() -> {
            List<PantryItemEntity> items = db.pantryDao().getAvailablePantryItemsList();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                listContainer.removeAllViews();
                if (items.isEmpty()) {
                    TextView empty = new TextView(this);
                    empty.setText(R.string.pantry_empty_hint);
                    listContainer.addView(empty);
                } else {
                    for (PantryItemEntity item : items) {
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(LinearLayout.VERTICAL);

                        LinearLayout nameRow = new LinearLayout(this);
                        nameRow.setOrientation(LinearLayout.HORIZONTAL);
                        TextView name = new TextView(this);
                        name.setText(getString(R.string.bullet_item_format, item.getName()));
                        name.setTextSize(15f);
                        name.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        MaterialButton btnRemove = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
                        btnRemove.setText(R.string.action_remove);
                        btnRemove.setContentDescription(
                                getString(R.string.desc_remove_pantry_item, item.getName()));
                        btnRemove.setMinHeight((int) (48 * density));
                        btnRemove.setOnClickListener(v -> diskExecutor.execute(() -> {
                            PantryItemEntity removed = GroceryGroupingHelper.copyPantryItem(item);
                            db.pantryDao().deletePantryItem(item);
                            runOnUiThread(() -> {
                                if (isFinishing() || isDestroyed() || !root.isAttachedToWindow()) {
                                    stockAlerts.forget(removed.getId());
                                    return;
                                }
                                if (lastRemoved[0] != null) stockAlerts.forget(lastRemoved[0].getId());
                                stockAlerts.cancel(removed.getId());
                                lastRemoved[0] = removed;
                                txtUndo.setText(getString(R.string.pantry_item_removed, removed.getName()));
                                undoRow.setVisibility(View.VISIBLE);
                            });
                            if (refreshRef[0] != null) refreshRef[0].run();
                        }));
                        nameRow.addView(name);
                        nameRow.addView(btnRemove);
                        row.addView(nameRow);

                        stockAlerts.check(item);
                        String limit = stockAlerts.threshold(item.getId());
                        if (PantryStock.isLow(item.getQuantity(), limit)) {
                            Chip badge = new Chip(this);
                            badge.setText(R.string.pantry_stock_low);
                            badge.setClickable(false);
                            badge.setCheckable(false);
                            row.addView(badge);
                        }
                        MaterialButton stock = new MaterialButton(this, null,
                                com.google.android.material.R.attr.materialButtonOutlinedStyle);
                        stock.setText(limit.isEmpty() ? getString(R.string.pantry_stock_edit)
                                : getString(R.string.pantry_stock_values, item.getQuantity(), limit));
                        stock.setOnClickListener(v -> editPantryStock(item, refreshRef[0]));
                        row.addView(stock);

                        LinearLayout expiryItemRow = new LinearLayout(this);
                        expiryItemRow.setOrientation(LinearLayout.HORIZONTAL);
                        TextView expiryLabel = new TextView(this);
                        expiryLabel.setTextSize(13f);
                        expiryLabel.setLayoutParams(new LinearLayout.LayoutParams(
                                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        if (item.getExpiryDateMillis() == null) {
                            expiryLabel.setText(R.string.pantry_expiry_date_optional);
                        } else {
                            int formatRes = PantryExpiryUtil.isExpired(
                                    item, System.currentTimeMillis())
                                    ? R.string.pantry_expiry_expired_format
                                    : R.string.pantry_expiry_date_format;
                            expiryLabel.setText(getString(formatRes,
                                    DateFormat.getDateInstance(DateFormat.MEDIUM, LanguageHelper.effectiveLocale(this))
                                            .format(new Date(item.getExpiryDateMillis()))));
                        }
                        MaterialButton btnSetExpiry = new MaterialButton(this, null,
                                com.google.android.material.R.attr.materialButtonOutlinedStyle);
                        btnSetExpiry.setText(R.string.pantry_expiry_set_date);
                        btnSetExpiry.setContentDescription(
                                getString(R.string.desc_set_pantry_expiry, item.getName()));
                        btnSetExpiry.setMinHeight((int) (48 * density));
                        btnSetExpiry.setOnClickListener(v -> showExpiryDatePicker(
                                item.getExpiryDateMillis(), picked -> diskExecutor.execute(() -> {
                                    item.setExpiryDateMillis(picked);
                                    db.pantryDao().updatePantryItem(item);
                                    runOnUiThread(() -> {
                                        if (refreshRef[0] != null) refreshRef[0].run();
                                    });
                                    onPantryExpiryChanged();
                                })));
                        expiryItemRow.addView(expiryLabel);
                        expiryItemRow.addView(btnSetExpiry);
                        if (item.getExpiryDateMillis() != null) {
                            MaterialButton btnClearItemExpiry = new MaterialButton(this, null,
                                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
                            btnClearItemExpiry.setText(R.string.pantry_expiry_clear_date);
                            btnClearItemExpiry.setMinHeight((int) (48 * density));
                            btnClearItemExpiry.setOnClickListener(v -> diskExecutor.execute(() -> {
                                item.setExpiryDateMillis(null);
                                db.pantryDao().updatePantryItem(item);
                                runOnUiThread(() -> {
                                    if (refreshRef[0] != null) refreshRef[0].run();
                                });
                            }));
                            expiryItemRow.addView(btnClearItemExpiry);
                        }
                        row.addView(expiryItemRow);
                        listContainer.addView(row);
                    }
                }
            });
        });

        Runnable addAction = () -> {
            String itemName = etPantryName.getText() != null ? etPantryName.getText().toString().trim() : "";
            if (itemName.isEmpty()) return;
            diskExecutor.execute(() -> {
                if (GroceryGroupingHelper.hasPantryDuplicate(
                        db.pantryDao().getAllPantryItemsList(), itemName)) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(this, R.string.toast_pantry_already_exists, Toast.LENGTH_SHORT).show();
                        }
                    });
                    return;
                }
                Long expiryMillis = selectedExpiryMillis[0];
                db.pantryDao().insertPantryItem(
                        new PantryItemEntity(itemName, GroceryGroupingHelper.PANTRY_IN_STOCK, expiryMillis));
                if (expiryMillis != null) onPantryExpiryChanged();
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        etPantryName.setText("");
                        selectedExpiryMillis[0] = null;
                        updateExpiryButtons.run();
                        refreshRef[0].run();
                    }
                });
            });
        };

        btnAdd.setOnClickListener(v -> addAction.run());
        etPantryName.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addAction.run();
                return true;
            }
            return false;
        });

        LinearLayout toolsRow = new LinearLayout(this);
        toolsRow.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton btnImportBill = new MaterialButton(
                this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnImportBill.setText(R.string.action_import_from_bill);
        btnImportBill.setMinHeight((int) (48 * density));
        btnImportBill.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        MaterialButton btnWhatCanICook = new MaterialButton(
                this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnWhatCanICook.setText(R.string.action_what_can_i_cook);
        btnWhatCanICook.setMinHeight((int) (48 * density));
        btnWhatCanICook.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnImportBill.setOnClickListener(v -> showImportBillToPantryDialog(() -> refreshRef[0].run()));
        btnWhatCanICook.setOnClickListener(v -> showPantryRecipeSuggestionsDialog());
        toolsRow.addView(btnImportBill);
        toolsRow.addView(btnWhatCanICook);
        root.addView(toolsRow);

        refreshRef[0].run();

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_manage_pantry_title)
                .setOnDismissListener(d -> {
                    if (lastRemoved[0] != null) stockAlerts.forget(lastRemoved[0].getId());
                })
                .setView(root)
                .setPositiveButton(R.string.action_check_pantry, (d, w) -> checkPantryItems())
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    /** Parses pasted, photo scanned, PDF, or QR receipt text and adds selected items to pantry. */
    private void showImportBillToPantryDialog(Runnable onAdded) {
        pendingBillAddedCallback = onAdded;
        pendingAddPageMode = false;
        stitchedBillItems = null;
        ReceiptScannerDialogHelper.showEntryDialog(
                this, null, null, null, null, false, db, diskExecutor, buildScanActions(onAdded));
    }

    private void handleIncomingReceiptShareIntent(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
        String mime = intent.getType();
        if (mime == null) return;
        android.net.Uri sharedUri = androidx.core.content.IntentCompat.getParcelableExtra(
                intent, Intent.EXTRA_STREAM, android.net.Uri.class);
        if (sharedUri == null) return;
        intent.setAction(Intent.ACTION_VIEW);
        pendingBillAddedCallback = () -> {};
        lastReceiptSourceUri = sharedUri;
        boolean isPdf = mime.toLowerCase(java.util.Locale.ROOT).contains("pdf");
        pendingReceiptIsPdf = isPdf;
        runReceiptOcrOnUri(sharedUri, isPdf, new ReceiptPhotoOcrHelper.ScanOptions(), pendingBillAddedCallback);
    }

    private ReceiptScannerDialogHelper.ScanActions buildScanActions(Runnable onAdded) {
        return new ReceiptScannerDialogHelper.ScanActions() {
            @Override
            public void onPickPhoto() {
                receiptPhotoPickerLauncher.launch(
                        new androidx.activity.result.PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
            }

            @Override
            public void onTakePhoto() {
                launchReceiptCamera();
            }

            @Override
            public void onPickPdf() {
                receiptPdfPickerLauncher.launch(new String[] {"application/pdf"});
            }

            @Override
            public void onAddPage() {
                pendingAddPageMode = true;
                receiptPhotoPickerLauncher.launch(
                        new androidx.activity.result.PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
            }

            @Override
            public void onRescanWithOptions(ReceiptPhotoOcrHelper.ScanOptions options) {
                if (lastReceiptSourceUri != null) {
                    runReceiptOcrOnUri(lastReceiptSourceUri, pendingReceiptIsPdf, options, onAdded);
                }
            }

            @Override
            public void onPantryUpdated() {
                if (onAdded != null) onAdded.run();
                onPantryExpiryChanged();
            }
        };
    }

    private void launchReceiptCamera() {
        try {
            java.io.File dir = new java.io.File(getCacheDir(), "shared_bundles");
            if (!dir.exists() && !dir.mkdirs()) {
                Toast.makeText(this, R.string.bill_import_ocr_failed, Toast.LENGTH_SHORT).show();
                return;
            }
            cleanupPendingReceiptCameraFile();
            java.io.File photoFile = new java.io.File(
                    dir, "receipt_scan_" + System.currentTimeMillis() + ".jpg");
            pendingReceiptCameraFile = photoFile;
            pendingReceiptCameraUri = androidx.core.content.FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", photoFile);
            receiptCameraLauncher.launch(pendingReceiptCameraUri);
        } catch (Exception e) {
            AppLog.warn("ReceiptOcr", "Failed launching receipt camera capture", e);
            Toast.makeText(this, R.string.bill_import_ocr_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void cleanupPendingReceiptCameraFile() {
        if (pendingReceiptCameraFile != null && pendingReceiptCameraFile.exists()) {
            // Keep camera file while user may rotate/crop; delete old file when new scan starts.
            if (lastReceiptSourceUri == null
                    || !pendingReceiptCameraFile.getName().equals(lastReceiptSourceUri.getLastPathSegment())) {
                //noinspection ResultOfMethodCallIgnored
                pendingReceiptCameraFile.delete();
            }
        }
    }

    private void runReceiptOcrOnUri(
            android.net.Uri uri,
            boolean isPdf,
            ReceiptPhotoOcrHelper.ScanOptions rawOptions,
            Runnable onAdded) {
        java.util.concurrent.atomic.AtomicBoolean cancelToken =
                rawOptions != null && rawOptions.cancelled != null
                        ? rawOptions.cancelled : new java.util.concurrent.atomic.AtomicBoolean(false);
        ReceiptPhotoOcrHelper.ScanOptions options = new ReceiptPhotoOcrHelper.ScanOptions(
                rawOptions != null ? rawOptions.extraRotationDegrees : 0,
                rawOptions != null ? rawOptions.contrastPreset : ReceiptImageProcessorUtil.ContrastPreset.MEDIUM,
                rawOptions != null && rawOptions.removeShadows,
                rawOptions != null ? rawOptions.cropRect : null,
                cancelToken);

        androidx.appcompat.app.AlertDialog progressDlg =
                ReceiptScannerDialogHelper.showScanningProgressDialog(this, cancelToken);
        ReceiptScannerDialogHelper.ScanActions actions = buildScanActions(onAdded);
        ReceiptPhotoOcrHelper.Callback cb = new ReceiptPhotoOcrHelper.Callback() {
            @Override
            public void onTextRecognized(String rawText) {
                onScanCompleted(new ReceiptPhotoOcrHelper.OcrScanResult(rawText, 0, 0, false, null));
            }

            @Override
            public void onScanCompleted(ReceiptPhotoOcrHelper.OcrScanResult result) {
                runOnUiThread(() -> {
                    if (progressDlg.isShowing()) {
                        progressDlg.dismiss();
                    }
                    if (cancelToken.get() || isFinishing() || isDestroyed()) return;
                    List<BillTextParserUtil.ParsedBillItem> base =
                            pendingAddPageMode ? stitchedBillItems : null;
                    pendingAddPageMode = false;
                    List<BillTextParserUtil.ParsedBillItem> now = BillTextParserUtil.parseBillText(
                            result.text, false, ReceiptAdvancedParserUtil.loadLearnedAliases(GroceryListActivity.this));
                    stitchedBillItems = base != null
                            ? ReceiptAdvancedParserUtil.mergeMultiPhotoBillItems(base, now)
                            : now;
                    ReceiptScannerDialogHelper.handleOcrResult(
                            GroceryListActivity.this, result, base, db, diskExecutor, actions);
                });
            }

            @Override
            public void onError(Exception error) {
                runOnUiThread(() -> {
                    cleanupPendingReceiptCameraFile();
                    if (progressDlg.isShowing()) {
                        progressDlg.dismiss();
                    }
                    if (!cancelToken.get() && !isFinishing() && !isDestroyed()) {
                        Toast.makeText(GroceryListActivity.this,
                                R.string.bill_import_ocr_failed, Toast.LENGTH_SHORT).show();
                        ReceiptScannerDialogHelper.showEntryDialog(
                                GroceryListActivity.this, null, null, null, null, true,
                                db, diskExecutor, actions);
                    }
                });
            }
        };
        if (isPdf) {
            ReceiptPhotoOcrHelper.recognizePdfFromUri(this, uri, options, diskExecutor, cb);
        } else {
            ReceiptPhotoOcrHelper.recognizeTextFromUri(this, uri, options, diskExecutor, cb);
        }
    }

    /** Issue #392: Reverse-matches available pantry items against vault recipes. */
    private void showPantryRecipeSuggestionsDialog() {
        diskExecutor.execute(() -> {
            List<PantryItemEntity> pantry = db.pantryDao().getAvailablePantryItemsList();
            List<RecipeEntity> recipes = db.recipeDao().getAllRecipesList();
            List<PantryRecipeMatcherUtil.RecipeMatch> matches =
                    PantryRecipeMatcherUtil.matchRecipes(recipes, pantry);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (pantry.isEmpty()) {
                    Toast.makeText(this, R.string.toast_no_pantry_items, Toast.LENGTH_SHORT).show();
                    return;
                }
                if (matches.isEmpty()) {
                    Toast.makeText(this, R.string.pantry_match_none_found,
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                int limit = Math.min(matches.size(), 15);
                String[] labels = new String[limit];
                for (int i = 0; i < limit; i++) {
                    PantryRecipeMatcherUtil.RecipeMatch m = matches.get(i);
                    String status = m.isReadyToCook()
                            ? getString(R.string.pantry_match_ready_label)
                            : m.matchedIngredients.size() + "/" + m.totalCountableIngredients
                                    + " (" + m.matchPercentage + "%)";
                    labels[i] = m.recipe.getName() + " \u2022 " + status;
                }
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.pantry_match_dialog_title)
                        .setItems(labels, (d, idx) -> {
                            PantryRecipeMatcherUtil.RecipeMatch selected = matches.get(idx);
                            if (selected.isReadyToCook()) {
                                openRecipeDetail(selected.recipe.getId());
                            } else {
                                showMissingIngredientsDialog(selected);
                            }
                        })
                        .setNegativeButton(R.string.action_close, null)
                        .show();
            });
        });
    }

    private void showMissingIngredientsDialog(PantryRecipeMatcherUtil.RecipeMatch match) {
        StringBuilder msg = new StringBuilder();
        msg.append(getString(R.string.pantry_match_missing_header_format,
                match.matchedIngredients.size(), match.totalCountableIngredients));
        for (String miss : match.missingIngredients) {
            msg.append("* ").append(miss).append('\n');
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(match.recipe.getName())
                .setMessage(msg.toString().trim())
                .setPositiveButton(R.string.pantry_match_open_recipe, (d, w) -> openRecipeDetail(match.recipe.getId()))
                .setNeutralButton(R.string.pantry_match_add_missing, (d, w) ->
                        diskExecutor.execute(() -> {
                            for (String miss : match.missingIngredients) {
                                db.groceryDao().insertGroceryItem(
                                        new GroceryItemEntity(miss, match.recipe.getName()));
                            }
                            runOnUiThread(() -> {
                                if (!isFinishing() && !isDestroyed()) {
                                    Toast.makeText(this, R.string.pantry_match_added_missing,
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                        }))
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    private void openRecipeDetail(int recipeId) {
        android.content.Intent intent = new android.content.Intent(this, RecipeDetailActivity.class);
        intent.putExtra(RecipeDetailActivity.EXTRA_RECIPE_ID, recipeId);
        startActivity(intent);
    }

    private void showExpiryDatePicker(Long currentMillis, java.util.function.Consumer<Long> onPicked) {
        Calendar calendar = Calendar.getInstance();
        if (currentMillis != null) calendar.setTimeInMillis(currentMillis);
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, dayOfMonth, 0, 0, 0);
            picked.set(Calendar.MILLISECOND, 0);
            onPicked.accept(picked.getTimeInMillis());
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    /** After an expiry date is set: keep the daily check scheduled and run one now. */
    private void onPantryExpiryChanged() {
        if (!ThemeHelper.isPantryExpiryNotificationsEnabled(this)) return;
        PantryExpiryNotifier.schedulePeriodicCheck(this);
        runOnUiThread(this::requestNotificationPermissionIfNeeded);
        diskExecutor.execute(() -> PantryExpiryNotifier.checkAndNotify(getApplicationContext()));
    }

    private void requestNotificationPermissionIfNeeded() {
        if (askedNotificationPermissionThisSession) {
            return;
        }
        if (NotificationPermissionHelper.requestIfNeeded(this, notificationPermissionLauncher)) {
            askedNotificationPermissionThisSession = true;
        }
    }

    private static class GroceryAdapter extends ListAdapter<GroceryGroupingHelper.Row, GroceryAdapter.ViewHolder> {

        interface OnGroceryItemClickListener {
            void onItemCheckChanged(GroceryItemEntity item, boolean isChecked);
            void onItemDeleted(GroceryItemEntity item);
        }

        private static final DiffUtil.ItemCallback<GroceryGroupingHelper.Row> DIFF_CALLBACK =
                new DiffUtil.ItemCallback<GroceryGroupingHelper.Row>() {
                    @Override
                    public boolean areItemsTheSame(@NonNull GroceryGroupingHelper.Row oldItem,
                                                    @NonNull GroceryGroupingHelper.Row newItem) {
                        return oldItem.item.getId() == newItem.item.getId();
                    }

                    @Override
                    public boolean areContentsTheSame(@NonNull GroceryGroupingHelper.Row oldItem,
                                                    @NonNull GroceryGroupingHelper.Row newItem) {
                        return Objects.equals(oldItem.heading, newItem.heading)
                                && GroceryGroupingHelper.sameItemContents(oldItem.item, newItem.item);
                    }
                };

        private final OnGroceryItemClickListener listener;

        GroceryAdapter(OnGroceryItemClickListener listener) {
            super(DIFF_CALLBACK);
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_grocery, parent, false);
            return new ViewHolder(view);
        }

        private static int categoryLabel(String category) {
            switch (category) {
                case "Produce": return R.string.grocery_category_produce;
                case "Dairy": return R.string.grocery_category_dairy;
                case "Spices": return R.string.grocery_category_spices;
                case "Grains & Pulses": return R.string.grocery_category_grains;
                default: return R.string.grocery_category_general;
            }
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            GroceryGroupingHelper.Row row = getItem(position);
            GroceryItemEntity item = row.item;
            holder.heading.setVisibility(row.heading == null ? View.GONE : View.VISIBLE);
            if (row.heading != null) {
                Context context = holder.itemView.getContext();
                String label = context.getString(categoryLabel(row.heading));
                holder.heading.setText(item.isPurchased()
                        ? context.getString(R.string.grocery_category_purchased, label) : label);
            }

            holder.tvGroceryName.setText(item.getName());
            if (item.getSource() != null && !item.getSource().isEmpty()) {
                holder.tvGrocerySource.setText(
                        holder.itemView.getContext().getString(R.string.label_source_prefix, item.getSource()));
                holder.tvGrocerySource.setVisibility(View.VISIBLE);
            } else {
                holder.tvGrocerySource.setVisibility(View.GONE);
            }

            android.content.Context ctx = holder.itemView.getContext();
            String source = item.getSource() != null && !item.getSource().isEmpty()
                    ? ctx.getString(R.string.label_source_prefix, item.getSource())
                    : "";
            holder.cbItem.setContentDescription(source.isEmpty()
                    ? item.getName()
                    : ctx.getString(R.string.desc_grocery_item_with_source, item.getName(), source));
            AccessibilityUtils.setStateDescription(holder.cbItem, ctx.getString(
                    item.isPurchased() ? R.string.a11y_purchased : R.string.a11y_not_purchased));
            holder.btnDeleteGrocery.setContentDescription(
                    ctx.getString(R.string.desc_delete_grocery_item, item.getName()));

            holder.cbItem.setOnCheckedChangeListener(null);
            holder.cbItem.setChecked(item.isPurchased());

            applyStrikeThrough(holder.tvGroceryName, item.isPurchased());
            holder.itemView.setAlpha(item.isPurchased() ? 0.6f : 1.0f);

            holder.cbItem.setOnCheckedChangeListener((buttonView, isChecked) -> {
                // Keep the submitted row unchanged until Room emits the updated list.
                AccessibilityUtils.setStateDescription(holder.cbItem, ctx.getString(
                        isChecked ? R.string.a11y_purchased : R.string.a11y_not_purchased));
                applyStrikeThrough(holder.tvGroceryName, isChecked);
                holder.itemView.setAlpha(isChecked ? 0.6f : 1.0f);
                if (listener != null) {
                    listener.onItemCheckChanged(item, isChecked);
                }
            });

            holder.btnDeleteGrocery.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemDeleted(item);
                }
            });
        }

        private void applyStrikeThrough(TextView textView, boolean strike) {
            if (strike) {
                textView.setPaintFlags(textView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            } else {
                textView.setPaintFlags(textView.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            }
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            CheckBox cbItem;
            TextView heading;
            TextView tvGroceryName;
            TextView tvGrocerySource;
            ImageButton btnDeleteGrocery;

            ViewHolder(View itemView) {
                super(itemView);
                heading = itemView.findViewById(R.id.tvGroceryHeading);
                AccessibilityUtils.setHeading(heading);
                cbItem = itemView.findViewById(R.id.cbGroceryItem);
                tvGroceryName = itemView.findViewById(R.id.tvGroceryName);
                tvGrocerySource = itemView.findViewById(R.id.tvGrocerySource);
                btnDeleteGrocery = itemView.findViewById(R.id.btnDeleteGrocery);
            }
        }
    }
}
