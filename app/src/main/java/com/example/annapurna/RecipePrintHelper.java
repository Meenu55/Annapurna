// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.app.Activity;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.text.TextUtils;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.List;

/**
 * Generates clean, printable PDF recipe cards using Android {@link PrintManager}
 * with zero external PDF dependencies.
 */
public final class RecipePrintHelper {

    private RecipePrintHelper() {
    }

    public static String buildPrintableHtml(RecipeEntity recipe, int servings) {
        if (recipe == null) return "<html><body></body></html>";
        String title = escapeHtml(nonEmpty(recipe.getName(), "Recipe"));
        String chef = escapeHtml(nonEmpty(recipe.getChef(), ""));
        String category = escapeHtml(nonEmpty(recipe.getCategory(), ""));
        String ingredients = nonEmpty(recipe.getIngredients(), "");
        String instructions = nonEmpty(recipe.getInstructions(), "");
        List<String> allergens = KitchenFeatureHelpers.detectAllergens(ingredients);

        StringBuilder sb = new StringBuilder();
        sb.append("<html><head><meta charset=\"UTF-8\"><style>")
                .append("body{font-family:sans-serif;padding:24px;color:#1c1b1f;line-height:1.5;}")
                .append("h1{margin:0 0 6px 0;font-size:24px;}h2{margin:18px 0 8px 0;font-size:16px;border-bottom:1px solid #ddd;padding-bottom:4px;}")
                .append(".meta{color:#555;font-size:13px;margin-bottom:12px;}.badge{color:#8a3b00;font-size:12px;margin-top:6px;}")
                .append("</style></head><body>");
        sb.append("<h1>").append(title).append("</h1>");
        sb.append("<div class=\"meta\">");
        if (!chef.isEmpty()) sb.append(chef).append(" | ");
        if (!category.isEmpty()) sb.append(category).append(" | ");
        sb.append("Servings: ").append(Math.max(1, servings));
        sb.append("</div>");
        if (RecipeDetailHelper.hasText(recipe.getCalories())) {
            sb.append("<div class=\"meta\">Calories: ").append(escapeHtml(recipe.getCalories()))
                    .append(" kcal");
            if (RecipeDetailHelper.hasText(recipe.getProtein())) {
                sb.append(" | Protein: ").append(escapeHtml(recipe.getProtein())).append(" g");
            }
            if (RecipeDetailHelper.hasText(recipe.getCarbs())) {
                sb.append(" | Carbs: ").append(escapeHtml(recipe.getCarbs())).append(" g");
            }
            if (RecipeDetailHelper.hasText(recipe.getFats())) {
                sb.append(" | Fats: ").append(escapeHtml(recipe.getFats())).append(" g");
            }
            sb.append("</div>");
        }
        if (!allergens.isEmpty()) {
            sb.append("<div class=\"badge\">Contains: ")
                    .append(escapeHtml(TextUtils.join(", ", allergens)))
                    .append("</div>");
        }
        sb.append("<h2>Ingredients</h2><ul>");
        for (String line : ingredients.split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) sb.append("<li>").append(escapeHtml(trimmed)).append("</li>");
        }
        sb.append("</ul><h2>Instructions</h2><ol>");
        for (String line : instructions.split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) sb.append("<li>").append(escapeHtml(trimmed)).append("</li>");
        }
        sb.append("</ol></body></html>");
        return sb.toString();
    }

    public static void printRecipe(Activity activity, RecipeEntity recipe, int servings) {
        if (activity == null || recipe == null) return;
        String html = buildPrintableHtml(recipe, servings);
        String jobName = nonEmpty(recipe.getName(), "Annapurna_Recipe");
        printHtml(activity, html, jobName);
    }

    public static String buildMonochromePrintableHtml(RecipeEntity recipe, int servings) {
        String base = buildPrintableHtml(recipe, servings);
        return base.replace("color:#1c1b1f;", "color:#000000;")
                .replace("color:#555;", "color:#000000;")
                .replace("color:#8a3b00;", "color:#000000;")
                .replace("border-bottom:1px solid #ddd;", "border-bottom:1px solid #000;");
    }

    public static void printMonochromeRecipe(Activity activity, RecipeEntity recipe, int servings) {
        if (activity == null || recipe == null) return;
        String html = buildMonochromePrintableHtml(recipe, servings);
        String jobName = nonEmpty(recipe.getName(), "Annapurna_Recipe") + "_Mono";
        printHtml(activity, html, jobName);
    }

    public static void printHtml(Activity activity, String html, String jobName) {
        if (activity == null || html == null || html.trim().isEmpty()) return;
        PrintManager printManager = (PrintManager) activity.getSystemService(Activity.PRINT_SERVICE);
        if (printManager == null) return;
        String safeJob = nonEmpty(jobName, "Annapurna_Document");
        WebView webView = new WebView(activity);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                printManager.print(safeJob, view.createPrintDocumentAdapter(safeJob),
                        new PrintAttributes.Builder().build());
            }
        });
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    private static String nonEmpty(String value, String fallback) {
        return (value == null || value.trim().isEmpty()) ? fallback : value.trim();
    }

    private static String escapeHtml(String raw) {
        return raw.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
