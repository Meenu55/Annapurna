// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * Full featured receipt, bill text, and QR payload scanner UI helper for
 * importing items into the kitchen pantry. Supports in dialog loading state,
 * receipt photo preview, diagnostic metadata, editable OCR text re parsing,
 * clipboard paste, QR/UPI/barcode guidance, non food and duplicate detection,
 * inline item editing, smart default expiry days, and monthly spend logging.
 */
public final class ReceiptScannerDialogHelper {

    public interface ScanActions {
        void onPickPhoto();
        void onTakePhoto();
        void onPantryUpdated();
    }

    private ReceiptScannerDialogHelper() {
    }

    /** Shows the entry dialog for picking/capturing a photo, pasting bill text, or editing text. */
    public static void showEntryDialog(
            @NonNull Activity activity,
            @Nullable String prefillText,
            @Nullable Bitmap previewThumb,
            @Nullable String diagnosticNote,
            boolean showWeakQualityBanner,
            @NonNull AppDatabase db,
            @NonNull ExecutorService diskExecutor,
            @NonNull ScanActions actions) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        float d = activity.getResources().getDisplayMetrics().density;
        int pad = (int) (16 * d);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        if (previewThumb != null && !previewThumb.isRecycled()) {
            ImageView preview = new ImageView(activity);
            preview.setImageBitmap(previewThumb);
            preview.setAdjustViewBounds(true);
            preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            preview.setMaxHeight((int) (180 * d));
            preview.setContentDescription(activity.getString(R.string.bill_import_dialog_title));
            container.addView(preview);
        }

        TextView tip = new TextView(activity);
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tip.setPadding(0, (int) (6 * d), 0, (int) (8 * d));
        if (showWeakQualityBanner) {
            tip.setText(R.string.receipt_scan_weak_quality);
            tip.setTextColor(activity.getColor(R.color.error));
        } else if (diagnosticNote != null && !diagnosticNote.isEmpty()) {
            tip.setText(diagnosticNote);
        } else {
            tip.setText(R.string.receipt_scan_status_tip);
        }
        container.addView(tip);

        LinearLayout actionRow = new LinearLayout(activity);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton btnPick = makeOutlinedButton(activity, R.string.bill_import_scan_photo);
        MaterialButton btnCamera = makeOutlinedButton(activity, R.string.bill_import_take_photo);
        MaterialButton btnPaste = makeOutlinedButton(activity, R.string.receipt_scan_paste_btn);
        actionRow.addView(btnPick);
        actionRow.addView(btnCamera);
        actionRow.addView(btnPaste);
        container.addView(actionRow);

        TextView label = new TextView(activity);
        label.setText(R.string.receipt_scan_raw_text_label);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        label.setPadding(0, (int) (10 * d), 0, (int) (4 * d));
        container.addView(label);

        EditText billInput = new EditText(activity);
        billInput.setHint(R.string.bill_import_hint);
        billInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        billInput.setMinLines(4);
        billInput.setMaxLines(9);
        billInput.setGravity(Gravity.TOP | Gravity.START);
        if (prefillText != null) {
            billInput.setText(prefillText);
            billInput.setSelection(billInput.getText().length());
        }
        container.addView(billInput);
        scroll.addView(container);

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.bill_import_dialog_title)
                .setView(scroll)
                .setPositiveButton(R.string.bill_import_parse_btn, (dlg, which) -> {
                    String raw = billInput.getText() != null ? billInput.getText().toString() : "";
                    handleRawInput(activity, raw, previewThumb, diagnosticNote, db, diskExecutor, actions);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .create();

        btnPick.setOnClickListener(v -> {
            dialog.dismiss();
            actions.onPickPhoto();
        });
        btnCamera.setOnClickListener(v -> {
            dialog.dismiss();
            actions.onTakePhoto();
        });
        btnPaste.setOnClickListener(v -> {
            String clip = readClipboardText(activity);
            if (clip.isEmpty()) {
                Toast.makeText(activity, R.string.receipt_scan_clipboard_empty, Toast.LENGTH_SHORT).show();
            } else {
                billInput.setText(clip);
                billInput.setSelection(clip.length());
            }
        });
        dialog.show();
    }

    /** Shows an indeterminate scanning dialog while offline ML Kit OCR runs. */
    @NonNull
    public static AlertDialog showScanningProgressDialog(@NonNull Activity activity) {
        float d = activity.getResources().getDisplayMetrics().density;
        int pad = (int) (20 * d);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(pad, pad, pad, pad);

        ProgressBar progress = new ProgressBar(activity);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                (int) (36 * d), (int) (36 * d));
        pbLp.setMarginEnd((int) (16 * d));
        progress.setLayoutParams(pbLp);
        row.addView(progress);

        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(activity);
        title.setText(R.string.bill_import_scanning_toast);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        title.setTypeface(null, Typeface.BOLD);
        TextView status = new TextView(activity);
        status.setText(R.string.receipt_scan_status_scanning);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        textCol.addView(title);
        textCol.addView(status);
        row.addView(textCol);

        AlertDialog dlg = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.bill_import_dialog_title)
                .setView(row)
                .setCancelable(false)
                .create();
        dlg.show();
        return dlg;
    }

    /** Processes OCR output or pasted text/QR payload and launches the review screen. */
    public static void handleOcrResult(
            @NonNull Activity activity,
            @NonNull ReceiptPhotoOcrHelper.OcrScanResult result,
            @NonNull AppDatabase db,
            @NonNull ExecutorService diskExecutor,
            @NonNull ScanActions actions) {
        StringBuilder diag = new StringBuilder();
        ReceiptOcrEnhancerUtil.ReceiptMeta meta = ReceiptOcrEnhancerUtil.extractReceiptMeta(result.text);
        List<BillTextParserUtil.ParsedBillItem> items = BillTextParserUtil.parseBillText(result.text);
        diag.append(activity.getString(R.string.receipt_scan_meta_format, items.size(), result.lineCount));
        if (result.rotationApplied > 0) {
            diag.append(" · ").append(activity.getString(R.string.receipt_scan_meta_rotated, result.rotationApplied));
        }
        if (result.usedFallbackPass) {
            diag.append(" · ").append(activity.getString(R.string.receipt_scan_meta_fallback));
        }
        if (!meta.storeName.isEmpty() || !meta.dateText.isEmpty()) {
            diag.append("\n").append(activity.getString(
                    R.string.receipt_scan_meta_store_format,
                    meta.storeName.isEmpty() ? "Receipt" : meta.storeName,
                    meta.dateText.isEmpty() ? "" : meta.dateText).trim());
        }
        handleRawInput(activity, result.text, result.previewBitmap, diag.toString(), db, diskExecutor, actions);
    }

    /** Classifies raw pasted/scanned payload and routes to guidance or review picker. */
    public static void handleRawInput(
            @NonNull Activity activity,
            @Nullable String rawInput,
            @Nullable Bitmap previewThumb,
            @Nullable String diagnosticNote,
            @NonNull AppDatabase db,
            @NonNull ExecutorService diskExecutor,
            @NonNull ScanActions actions) {
        OcrImportHelper.ReceiptImportResult res = OcrImportHelper.parseReceiptOrPayload(rawInput);

        if (res.payload.type == ReceiptOcrEnhancerUtil.PayloadType.UPI_PAYMENT_QR) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.receipt_scan_qr_upi_title)
                    .setMessage(R.string.receipt_scan_qr_upi_msg)
                    .setPositiveButton(R.string.receipt_scan_retake_btn, (d, w) -> actions.onTakePhoto())
                    .setNeutralButton(R.string.bill_import_scan_photo, (d, w) -> actions.onPickPhoto())
                    .setNegativeButton(R.string.action_close, null)
                    .show();
            return;
        }
        if (res.payload.type == ReceiptOcrEnhancerUtil.PayloadType.BARCODE_ONLY) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.receipt_scan_qr_barcode_title)
                    .setMessage(activity.getString(
                            R.string.receipt_scan_qr_barcode_msg, res.payload.extractedDetail))
                    .setPositiveButton(R.string.receipt_scan_retake_btn, (d, w) -> actions.onTakePhoto())
                    .setNegativeButton(R.string.action_close, null)
                    .show();
            return;
        }
        if (res.payload.type == ReceiptOcrEnhancerUtil.PayloadType.INVOICE_URL_QR) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.receipt_scan_qr_url_title)
                    .setMessage(activity.getString(
                            R.string.receipt_scan_qr_url_msg, res.payload.extractedDetail))
                    .setPositiveButton(R.string.receipt_scan_paste_btn, (d, w) ->
                            showEntryDialog(activity, readClipboardText(activity), previewThumb,
                                    diagnosticNote, false, db, diskExecutor, actions))
                    .setNegativeButton(R.string.action_close, null)
                    .show();
            return;
        }

        if (res.items.isEmpty()) {
            Toast.makeText(activity, R.string.bill_import_none_found, Toast.LENGTH_SHORT).show();
            showEntryDialog(activity, rawInput, previewThumb, diagnosticNote, true, db, diskExecutor, actions);
            return;
        }

        diskExecutor.execute(() -> {
            List<PantryItemEntity> existing = db.pantryDao().getAllPantryItemsList();
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                showReviewDialog(activity, rawInput, previewThumb, diagnosticNote, res, existing, db, diskExecutor, actions);
            });
        });
    }

    private static void showReviewDialog(
            @NonNull Activity activity,
            @Nullable String rawInput,
            @Nullable Bitmap previewThumb,
            @Nullable String diagnosticNote,
            @NonNull OcrImportHelper.ReceiptImportResult res,
            @NonNull List<PantryItemEntity> existingPantry,
            @NonNull AppDatabase db,
            @NonNull ExecutorService diskExecutor,
            @NonNull ScanActions actions) {
        List<BillTextParserUtil.ParsedBillItem> working = new ArrayList<>(res.items);
        boolean[] checked = new boolean[working.size()];
        boolean[] isDup = new boolean[working.size()];
        Map<String, PantryItemEntity> existingMap = new HashMap<>();
        for (PantryItemEntity p : existingPantry) {
            if (p != null && p.getName() != null) {
                existingMap.put(p.getName().trim().toLowerCase(Locale.ROOT), p);
            }
        }
        for (int i = 0; i < working.size(); i++) {
            BillTextParserUtil.ParsedBillItem it = working.get(i);
            boolean dup = existingMap.containsKey(it.name.trim().toLowerCase(Locale.ROOT))
                    || GroceryGroupingHelper.hasPantryDuplicate(existingPantry, it.name);
            isDup[i] = dup;
            checked[i] = !dup && !it.nonFood;
        }

        float d = activity.getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad / 2, pad, pad / 2);

        if (previewThumb != null && !previewThumb.isRecycled()) {
            ImageView preview = new ImageView(activity);
            preview.setImageBitmap(previewThumb);
            preview.setAdjustViewBounds(true);
            preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            preview.setMaxHeight((int) (130 * d));
            preview.setContentDescription(activity.getString(R.string.bill_import_select_title));
            root.addView(preview);
        }

        TextView summary = new TextView(activity);
        summary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        summary.setPadding(0, (int) (6 * d), 0, (int) (6 * d));
        summary.setText(diagnosticNote != null && !diagnosticNote.isEmpty()
                ? diagnosticNote
                : activity.getString(R.string.receipt_scan_meta_format, working.size(), res.meta.lineCount));
        root.addView(summary);

        if (res.weakQuality) {
            TextView warn = new TextView(activity);
            warn.setText(R.string.receipt_scan_weak_quality);
            warn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            warn.setTextColor(activity.getColor(R.color.error));
            warn.setPadding(0, 0, 0, (int) (6 * d));
            root.addView(warn);
        }

        LinearLayout controlRow = new LinearLayout(activity);
        controlRow.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton btnSelectAll = makeOutlinedButton(activity, R.string.receipt_scan_select_all);
        MaterialButton btnClearAll = makeOutlinedButton(activity, R.string.receipt_scan_clear_all);
        MaterialButton btnEditText = makeOutlinedButton(activity, R.string.receipt_scan_reparse_btn);
        controlRow.addView(btnSelectAll);
        controlRow.addView(btnClearAll);
        controlRow.addView(btnEditText);
        root.addView(controlRow);

        LinearLayout itemsBox = new LinearLayout(activity);
        itemsBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(itemsBox);

        Runnable[] rebuildRows = new Runnable[1];
        rebuildRows[0] = () -> {
            itemsBox.removeAllViews();
            for (int i = 0; i < working.size(); i++) {
                final int idx = i;
                BillTextParserUtil.ParsedBillItem item = working.get(i);
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, (int) (4 * d), 0, (int) (4 * d));

                CheckBox cb = new CheckBox(activity);
                cb.setChecked(checked[i]);
                cb.setOnCheckedChangeListener((btn, isChecked) -> checked[idx] = isChecked);

                StringBuilder title = new StringBuilder();
                title.append(item.name).append(" · ").append(item.quantity);
                if (item.suggestedExpiryDays > 0) {
                    title.append(" · ").append(activity.getString(
                            R.string.receipt_scan_badge_expiry_days, item.suggestedExpiryDays));
                }
                StringBuilder badges = new StringBuilder(item.category);
                if (isDup[i]) {
                    badges.append(" · ").append(activity.getString(R.string.receipt_scan_badge_in_pantry));
                }
                if (item.nonFood) {
                    badges.append(" · ").append(activity.getString(R.string.receipt_scan_badge_non_food));
                }
                LinearLayout textCol = new LinearLayout(activity);
                textCol.setOrientation(LinearLayout.VERTICAL);
                textCol.setLayoutParams(new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView tvName = new TextView(activity);
                tvName.setText(title.toString());
                tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
                tvName.setTypeface(null, Typeface.BOLD);
                TextView tvMeta = new TextView(activity);
                tvMeta.setText(badges.toString());
                tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                textCol.addView(tvName);
                textCol.addView(tvMeta);
                textCol.setOnClickListener(v -> cb.toggle());

                MaterialButton btnEdit = new MaterialButton(
                        activity, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
                btnEdit.setText(R.string.receipt_scan_edit_btn);
                btnEdit.setMinWidth(0);
                btnEdit.setMinimumWidth(0);
                btnEdit.setMinHeight((int) (48 * d));
                btnEdit.setPadding((int) (12 * d), 0, (int) (12 * d), 0);
                btnEdit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                btnEdit.setOnClickListener(v -> showInlineItemEditor(activity, item, updated -> {
                    working.set(idx, updated);
                    isDup[idx] = existingMap.containsKey(updated.name.trim().toLowerCase(Locale.ROOT))
                            || GroceryGroupingHelper.hasPantryDuplicate(existingPantry, updated.name);
                    rebuildRows[0].run();
                }));

                row.addView(cb);
                row.addView(textCol);
                row.addView(btnEdit);
                itemsBox.addView(row);
            }
        };
        rebuildRows[0].run();

        CheckBox cbUpdateDupes = new CheckBox(activity);
        cbUpdateDupes.setText(R.string.receipt_scan_update_existing);
        cbUpdateDupes.setChecked(false);
        root.addView(cbUpdateDupes);

        CheckBox cbLogSpend = null;
        if (res.meta.grandTotal > 0.0) {
            cbLogSpend = new CheckBox(activity);
            cbLogSpend.setText(activity.getString(R.string.receipt_scan_log_spend_format, res.meta.grandTotal));
            cbLogSpend.setChecked(false);
            root.addView(cbLogSpend);
        }
        final CheckBox spendBoxRef = cbLogSpend;

        MaterialButton btnRetakeInline = makeOutlinedButton(activity, R.string.receipt_scan_retake_btn);
        btnRetakeInline.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(btnRetakeInline);

        scroll.addView(root);

        AlertDialog reviewDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.bill_import_select_title)
                .setView(scroll)
                .setPositiveButton(R.string.bill_import_add_btn, (dlg, w) -> {
                    boolean updateExisting = cbUpdateDupes.isChecked();
                    boolean logSpend = spendBoxRef != null && spendBoxRef.isChecked();
                    saveSelectedItems(activity, working, checked, existingPantry, existingMap,
                            updateExisting, logSpend, res.meta.grandTotal, db, diskExecutor, actions);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .create();

        btnRetakeInline.setOnClickListener(v -> {
            reviewDialog.dismiss();
            actions.onTakePhoto();
        });

        btnSelectAll.setOnClickListener(v -> {
            for (int i = 0; i < checked.length; i++) checked[i] = true;
            rebuildRows[0].run();
        });
        btnClearAll.setOnClickListener(v -> {
            for (int i = 0; i < checked.length; i++) checked[i] = false;
            rebuildRows[0].run();
        });
        btnEditText.setOnClickListener(v -> {
            reviewDialog.dismiss();
            showEntryDialog(activity, rawInput, previewThumb, diagnosticNote, false, db, diskExecutor, actions);
        });
        reviewDialog.show();
    }

    private interface ItemUpdatedCallback {
        void onUpdated(BillTextParserUtil.ParsedBillItem updated);
    }

    private static void showInlineItemEditor(
            Context context,
            BillTextParserUtil.ParsedBillItem original,
            ItemUpdatedCallback callback) {
        float d = context.getResources().getDisplayMetrics().density;
        int pad = (int) (16 * d);
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, 0);

        EditText etName = new EditText(context);
        etName.setHint(R.string.receipt_scan_hint_item_name);
        etName.setText(original.name);
        box.addView(etName);

        EditText etQty = new EditText(context);
        etQty.setHint(R.string.receipt_scan_hint_item_qty);
        etQty.setText(original.quantity);
        box.addView(etQty);

        EditText etExp = new EditText(context);
        etExp.setInputType(InputType.TYPE_CLASS_NUMBER);
        etExp.setHint(R.string.receipt_scan_hint_expiry_days);
        etExp.setText(String.valueOf(original.suggestedExpiryDays));
        box.addView(etExp);

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.receipt_scan_edit_item_title)
                .setView(box)
                .setPositiveButton(android.R.string.ok, (dlg, w) -> {
                    String name = etName.getText() != null ? etName.getText().toString().trim() : original.name;
                    if (name.isEmpty()) name = original.name;
                    String qty = etQty.getText() != null ? etQty.getText().toString().trim() : original.quantity;
                    int exp = original.suggestedExpiryDays;
                    try {
                        String rawExp = etExp.getText() != null ? etExp.getText().toString().trim() : "";
                        exp = rawExp.isEmpty() ? 0 : Math.max(0, Math.min(730, Integer.parseInt(rawExp)));
                    } catch (NumberFormatException ignored) {
                    }
                    callback.onUpdated(original.withUpdates(name, qty, exp));
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static void saveSelectedItems(
            Activity activity,
            List<BillTextParserUtil.ParsedBillItem> working,
            boolean[] checked,
            List<PantryItemEntity> existingPantry,
            Map<String, PantryItemEntity> existingMap,
            boolean updateExisting,
            boolean logSpend,
            double grandTotal,
            AppDatabase db,
            ExecutorService diskExecutor,
            ScanActions actions) {
        long now = PantryExpiryUtil.startOfDayMillis(System.currentTimeMillis());
        diskExecutor.execute(() -> {
            int added = 0;
            int updated = 0;
            for (int i = 0; i < working.size(); i++) {
                if (!checked[i]) continue;
                BillTextParserUtil.ParsedBillItem item = working.get(i);
                Long expiryMillis = item.suggestedExpiryDays > 0
                        ? (now + item.suggestedExpiryDays * PantryExpiryUtil.DAY_MILLIS)
                        : null;
                String key = item.name.trim().toLowerCase(Locale.ROOT);
                PantryItemEntity existing = existingMap.get(key);
                if (existing != null || GroceryGroupingHelper.hasPantryDuplicate(existingPantry, item.name)) {
                    if (updateExisting && existing != null) {
                        existing.setQuantity(item.quantity);
                        existing.setAvailable(true);
                        if (expiryMillis != null) {
                            existing.setExpiryDateMillis(expiryMillis);
                        }
                        db.pantryDao().updatePantryItem(existing);
                        updated++;
                    }
                } else {
                    PantryItemEntity entity = new PantryItemEntity(item.name, item.quantity, expiryMillis);
                    entity.setAvailable(true);
                    db.pantryDao().insertPantryItem(entity);
                    existingPantry.add(entity);
                    existingMap.put(key, entity);
                    added++;
                }
            }
            if (logSpend && grandTotal > 0.0) {
                String ym = new SimpleDateFormat("yyyy-MM", Locale.ROOT).format(new Date());
                CookingCraftAndPantryUtil.addMonthlySpend(activity.getApplicationContext(), ym, grandTotal);
            }
            final int finalAdded = added;
            final int finalUpdated = updated;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (finalUpdated > 0) {
                    Toast.makeText(activity,
                            activity.getString(R.string.receipt_scan_updated_existing_toast, finalAdded, finalUpdated),
                            Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(activity,
                            activity.getResources().getQuantityString(
                                    R.plurals.bill_import_added_plurals, finalAdded, finalAdded),
                            Toast.LENGTH_SHORT).show();
                }
                actions.onPantryUpdated();
            });
        });
    }

    private static MaterialButton makeOutlinedButton(Context context, int textRes) {
        float d = context.getResources().getDisplayMetrics().density;
        MaterialButton btn = new MaterialButton(
                context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btn.setText(textRes);
        btn.setMinWidth(0);
        btn.setMinimumWidth(0);
        btn.setMinHeight((int) (48 * d));
        btn.setPadding((int) (6 * d), (int) (4 * d), (int) (6 * d), (int) (4 * d));
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.setMarginEnd((int) (4 * d));
        btn.setLayoutParams(lp);
        return btn;
    }

    private static String readClipboardText(Context context) {
        ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) return "";
        ClipData clip = cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return "";
        CharSequence cs = clip.getItemAt(0).coerceToText(context);
        return cs != null ? cs.toString().trim() : "";
    }
}
