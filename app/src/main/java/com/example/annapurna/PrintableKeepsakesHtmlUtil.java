// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;
import java.util.Map;

/**
 * HTML generators ready for Android PrintManager to create fridge ready
 * weekly grocery checklists, minimalist bilingual spice jar sticker sheets,
 * and heirloom mini cookbook binders with cover page and table of contents.
 */
public final class PrintableKeepsakesHtmlUtil {

    private PrintableKeepsakesHtmlUtil() {
    }

    public static final class SpiceLabel {
        public final String regionalName;
        public final String englishName;

        public SpiceLabel(String regionalName, String englishName) {
            this.regionalName = regionalName == null ? "" : regionalName.trim();
            this.englishName = englishName == null ? "" : englishName.trim();
        }
    }

    @NonNull
    public static String buildPrintableGroceryChecklistHtml(
            @Nullable String title,
            @Nullable Map<String, List<String>> aisleItems
    ) {
        String safeTitle = escapeHtml(title == null || title.trim().isEmpty() ? "Weekly Grocery List" : title.trim());
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\">")
                .append("<style>body{font-family:sans-serif;padding:24px;color:#222;}")
                .append("h1{font-size:20px;border-bottom:2px solid #444;padding-bottom:6px;}")
                .append("h2{font-size:14px;margin-top:16px;text-transform:uppercase;color:#555;}")
                .append("ul{list-style:none;padding:0;margin:0;}")
                .append("li{padding:4px 0;font-size:13px;}")
                .append(".box{display:inline-block;width:12px;height:12px;border:1.5px solid #222;margin-right:8px;vertical-align:middle;}")
                .append("</style></head><body><h1>").append(safeTitle).append("</h1>");
        if (aisleItems != null) {
            for (Map.Entry<String, List<String>> entry : aisleItems.entrySet()) {
                List<String> items = entry.getValue();
                if (items == null || items.isEmpty()) continue;
                sb.append("<h2>").append(escapeHtml(entry.getKey())).append("</h2><ul>");
                for (String item : items) {
                    sb.append("<li><span class=\"box\"></span>").append(escapeHtml(item)).append("</li>");
                }
                sb.append("</ul>");
            }
        }
        sb.append("</body></html>");
        return sb.toString();
    }

    @NonNull
    public static String buildBilingualSpiceLabelSheetHtml(@Nullable List<SpiceLabel> labels) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\">")
                .append("<style>body{font-family:sans-serif;padding:16px;}")
                .append(".grid{display:flex;flex-wrap:wrap;gap:10px;}")
                .append(".label{width:170px;border:1.5px solid #222;border-radius:10px;padding:12px;text-align:center;}")
                .append(".reg{font-size:17px;font-weight:bold;}")
                .append(".eng{font-size:11px;color:#555;margin-top:4px;text-transform:uppercase;letter-spacing:1px;}")
                .append("</style></head><body><div class=\"grid\">");
        if (labels != null) {
            for (SpiceLabel label : labels) {
                sb.append("<div class=\"label\"><div class=\"reg\">")
                        .append(escapeHtml(label.regionalName))
                        .append("</div><div class=\"eng\">")
                        .append(escapeHtml(label.englishName))
                        .append("</div></div>");
            }
        }
        sb.append("</div></body></html>");
        return sb.toString();
    }

    @NonNull
    public static String buildCookbookBinderHtml(
            @Nullable String bookTitle,
            @Nullable String author,
            @Nullable List<RecipeEntity> recipes
    ) {
        String title = escapeHtml(bookTitle == null || bookTitle.trim().isEmpty() ? "Family Kitchen Cookbook" : bookTitle.trim());
        String by = escapeHtml(author == null || author.trim().isEmpty() ? "Annapurna" : author.trim());
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\">")
                .append("<style>body{font-family:Georgia,serif;padding:32px;color:#222;}")
                .append(".cover{text-align:center;padding:80px 20px;page-break-after:always;}")
                .append(".cover h1{font-size:32px;margin-bottom:8px;}")
                .append(".toc{page-break-after:always;}")
                .append(".recipe{page-break-after:always;}")
                .append("pre{white-space:pre-wrap;font-family:sans-serif;font-size:13px;}")
                .append("</style></head><body>");
        sb.append("<div class=\"cover\"><h1>").append(title).append("</h1><p>Curated by ").append(by).append("</p></div>");
        sb.append("<div class=\"toc\"><h2>Table of Contents</h2><ol>");
        if (recipes != null) {
            for (RecipeEntity r : recipes) {
                if (r != null) {
                    sb.append("<li>").append(escapeHtml(r.getName())).append("</li>");
                }
            }
        }
        sb.append("</ol></div>");
        if (recipes != null) {
            for (RecipeEntity r : recipes) {
                if (r == null) continue;
                sb.append("<div class=\"recipe\"><h2>").append(escapeHtml(r.getName())).append("</h2>")
                        .append("<h3>Ingredients</h3><pre>").append(escapeHtml(r.getIngredients())).append("</pre>")
                        .append("<h3>Instructions</h3><pre>").append(escapeHtml(r.getInstructions())).append("</pre></div>");
            }
        }
        sb.append("</body></html>");
        return sb.toString();
    }

    @NonNull
    private static String escapeHtml(@Nullable String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
