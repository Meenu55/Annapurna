// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.IllegalCharsetNameException;
import java.nio.charset.StandardCharsets;
import java.nio.charset.UnsupportedCharsetException;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fetches and merges structured recipe metadata from YouTube, Instagram, and recipe web pages.
 *
 * <p>Fallback chain when a source is private, age/region blocked, or behind a
 * login/consent wall: oEmbed, then watch/post-page OpenGraph tags, then the
 * embed page, then a thumbnail-only result flagged for manual entry. Blocked
 * or empty responses never surface as a recipe name; the caller shows a
 * message and keeps the original link for manual entry.
 */
public final class AddRecipeImportHelper {

    /** Callback receiving live import stage updates for UI progress text. */
    public interface ImportStageListener {
        int STAGE_RESOLVING = 0;
        int STAGE_FETCHING = 1;
        int STAGE_PARSING = 2;
        int STAGE_MACROS = 3;
        int STAGE_PARSING_DOM = 4;

        void onStageChanged(int stage);
    }

    private static volatile ImportStageListener activeStageListener;

    public static void setActiveStageListener(ImportStageListener listener) {
        activeStageListener = listener;
    }

    private static void notifyStage(int stage) {
        ImportStageListener listener = activeStageListener;
        if (listener != null) {
            listener.onStageChanged(stage);
        }
    }

    /** Reused translator instance so language-id/translate clients are not recreated per import. */
    private static MlKitMetadataTranslator sharedTranslator;

    private static synchronized MlKitMetadataTranslator getSharedTranslator() {
        if (sharedTranslator == null) {
            sharedTranslator = new MlKitMetadataTranslator();
        }
        return sharedTranslator;
    }

    /** How much of a response is inspected for a BOM / meta charset declaration. */
    static final int CHARSET_SNIFF_BYTES = 8192;

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    /**
     * Attributes of a single {@code <meta>} tag that can carry a charset. The tag text fed to
     * this pattern is length-bounded by the caller, so it cannot run away on hostile HTML.
     */
    private static final Pattern META_ATTRIBUTE_PATTERN = Pattern.compile(
            "\\b(charset|http-equiv|content)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))",
            Pattern.CASE_INSENSITIVE);

    private AddRecipeImportHelper() {
    }

    /** One HTTP fetch: status is -1 when the request itself failed. */
    static final class FetchResult {
        final int status;
        final String body;
        final String charsetName;
        final long retryAfterMs;
        final long elapsedMs;
        final String errorReason;

        FetchResult(int status, String body) {
            this(status, body, "UTF-8", 0L, 0L, "");
        }

        FetchResult(int status, String body, String charsetName,
                    long retryAfterMs, long elapsedMs, String errorReason) {
            this.status = status;
            this.body = body == null ? "" : body;
            this.charsetName = charsetName == null ? "" : charsetName;
            this.retryAfterMs = retryAfterMs;
            this.elapsedMs = elapsedMs;
            this.errorReason = errorReason == null ? "" : errorReason;
        }

        boolean isHttpError() {
            return status < 0 || status >= 400;
        }

        boolean looksBlocked() {
            return status == 401 || status == 403 || status == 404 || status == 429
                    || WebRecipeParserUtil.isBlockedOrLoginWallHtml(
                            body.toLowerCase(java.util.Locale.ROOT));
        }
    }

    /**
     * Downloads and parses recipe details for a normalized HTTP/HTTPS URL on a background thread.
     * Never throws for a blocked/failed fetch: the result is flagged
     * {@code importBlocked}/{@code needsManualEntry} with {@code sourceUrl}
     * preserved and, for YouTube, the thumbnail filled in from the video ID.
     */
    public static WebRecipeParserUtil.ParsedWebRecipe fetchAndParseRecipe(String cleanUrl, String source)
            throws Exception {
        return fetchAndParseRecipe(cleanUrl, source, false, null);
    }

    /**
     * As {@link #fetchAndParseRecipe(String, String)}, then best-effort translates
     * non-English name/notes/ingredients/instructions to English on-device when
     * {@code translateToEnglish} is on. Translation failure (offline, language pack
     * not downloaded yet, unsupported language) keeps the original metadata and
     * never fails the import. {@code originalHeaderTemplate} labels the preserved
     * original text appended to the notes and may contain one {@code %1$s} for the
     * detected language tag.
     */
    public static WebRecipeParserUtil.ParsedWebRecipe fetchAndParseRecipe(
            String cleanUrl, String source, boolean translateToEnglish, String originalHeaderTemplate)
            throws Exception {
        return fetchAndParseRecipe(cleanUrl, source, translateToEnglish,
                originalHeaderTemplate, "en");
    }

    /** As above, translating into {@code targetLanguage} ("hi" when Hindi is selected). */
    public static WebRecipeParserUtil.ParsedWebRecipe fetchAndParseRecipe(
            String cleanUrl, String source, boolean translateEnabled,
            String originalHeaderTemplate, String targetLanguage)
            throws Exception {
        return fetchAndParseRecipe(null, cleanUrl, source, translateEnabled,
                originalHeaderTemplate, targetLanguage, null);
    }

    /** Full pipeline with optional context (diagnostics + custom macros) and cancellation flag. */
    public static WebRecipeParserUtil.ParsedWebRecipe fetchAndParseRecipe(
            Context context,
            String cleanUrl, String source, boolean translateEnabled,
            String originalHeaderTemplate, String targetLanguage,
            AtomicBoolean cancelled)
            throws Exception {
        WebRecipeParserUtil.ParsedWebRecipe parsed = new WebRecipeParserUtil.ParsedWebRecipe();
        if (cleanUrl == null || cleanUrl.isEmpty()) {
            parsed.needsManualEntry = true;
            return parsed;
        }
            notifyStage(ImportStageListener.STAGE_RESOLVING);
        String unwrappedUrl = LinkImportEnhancerUtil.stripTrackingParams(
                LinkImportEnhancerUtil.unwrapAmpUrl(LinkWrapperAndSanitizerUtil.unwrapRedirectWrapper(cleanUrl)));
        String effectiveUrl = ImportNetworkUtil.isShortenerUrl(unwrappedUrl)
                ? ImportNetworkUtil.resolveShortUrl(unwrappedUrl, cancelled)
                : unwrappedUrl;
        if (!effectiveUrl.equals(cleanUrl)) {
            String normalizedResolved = LinkParserUtil.normalizeWebUrl(effectiveUrl);
            if (!normalizedResolved.isEmpty()) effectiveUrl = normalizedResolved;
            source = LinkParserUtil.detectSource(effectiveUrl);
        }
        parsed.sourceUrl = effectiveUrl;
        notifyStage(ImportStageListener.STAGE_FETCHING);
        String acceptLang = ImportNetworkUtil.buildAcceptLanguageHeader(targetLanguage);
        boolean sawBlocked = false;
        boolean sawFailure = false;
        long totalStart = System.currentTimeMillis();
        String branch = source != null && !source.isEmpty() ? source.toLowerCase(Locale.ROOT) : "web";
        int lastStatus = 0;
        String lastCharset = "";
        long maxRetryAfter = 0L;
        String lastErrorReason = "";

        if (LinkParserUtil.SOURCE_YOUTUBE.equals(source)) {
            String ytId = LinkParserUtil.extractYouTubeId(effectiveUrl);
            int urlStartSec = LinkParserUtil.extractYouTubeTimestampSeconds(cleanUrl);
            if (urlStartSec > 0) parsed.introSkipSeconds = urlStartSec;
            if (ytId != null) {
                String thumb = LinkParserUtil.getYouTubeThumbnailUrl(ytId);
                if (thumb != null) parsed.thumbnailUrl = thumb;
            }
            String oEmbedUrl = LinkParserUtil.getYouTubeOEmbedUrl(effectiveUrl);
            if (oEmbedUrl != null) {
                FetchResult oEmbed = fetchUrl(oEmbedUrl, 50_000, null, acceptLang, cancelled);
                sawBlocked |= oEmbed.looksBlocked();
                sawFailure |= oEmbed.isHttpError();
                lastStatus = oEmbed.status;
                lastCharset = oEmbed.charsetName;
                maxRetryAfter = Math.max(maxRetryAfter, oEmbed.retryAfterMs);
                if (!oEmbed.errorReason.isEmpty()) lastErrorReason = oEmbed.errorReason;
                if (!oEmbed.body.isEmpty()) {
                    branch = "youtube_oembed";
                    mergeParsedRecipe(parsed,
                            WebRecipeParserUtil.parseYouTubeOEmbedJson(oEmbed.body, ytId));
                }
            }
            // Fetch watch page whenever title, ingredients, instructions, or macros are missing.
            if (parsed.name.isEmpty() || parsed.ingredients.isEmpty()
                    || parsed.instructions.isEmpty() || parsed.calories.isEmpty()) {
                String langParam = buildSafeHlParam(targetLanguage);
                String watchUrl = ytId != null
                        ? LinkParserUtil.getCanonicalYouTubeUrl(ytId) + langParam : effectiveUrl;
                FetchResult watch = fetchUrl(watchUrl, 1_200_000, null, acceptLang, cancelled);
                sawBlocked |= watch.looksBlocked();
                sawFailure |= watch.isHttpError();
                lastStatus = watch.status;
                lastCharset = watch.charsetName;
                maxRetryAfter = Math.max(maxRetryAfter, watch.retryAfterMs);
                if (!watch.errorReason.isEmpty()) lastErrorReason = watch.errorReason;
                if (!watch.body.isEmpty()) {
                    branch = "youtube_watch";
                    mergeParsedRecipe(parsed,
                            WebRecipeParserUtil.parseYouTubeHtml(watch.body, ytId, effectiveUrl, targetLanguage));
                }
            }
            // Tier 3: YouTube timedtext caption tracks when description omits steps or macros.
            if ((parsed.ingredients.isEmpty() || parsed.instructions.isEmpty() || parsed.calories.isEmpty())
                    && !parsed.captionTracks.isEmpty()
                    && (cancelled == null || !cancelled.get())) {
                VideoSignalExtractor.CaptionTrack best = parsed.captionTracks.get(0);
                FetchResult captions = fetchUrl(best.baseUrl, 400_000, null, acceptLang, cancelled);
                if (captions.status == 200 && !captions.body.isEmpty()) {
                    String transcript = VideoSignalExtractor.parseTimedTextTranscript(captions.body);
                    if (!transcript.isEmpty()) {
                        VideoSignalExtractor.MacroSignals spokenMacros =
                                VideoSignalExtractor.extractMacrosFromText(
                                        transcript, parsed.servings, "youtube_captions");
                        if (spokenMacros.hasAnyMacro() && parsed.calories.isEmpty()) {
                            parsed.calories = spokenMacros.calories;
                            if (parsed.protein.isEmpty()) parsed.protein = spokenMacros.protein;
                            if (parsed.carbs.isEmpty()) parsed.carbs = spokenMacros.carbs;
                            if (parsed.fats.isEmpty()) parsed.fats = spokenMacros.fats;
                            parsed.nutritionSource = "youtube_captions";
                            parsed.nutritionSnippet = spokenMacros.sourceSnippet;
                        }
                        if (parsed.instructions.isEmpty()) {
                            WebRecipeParserUtil.extractRecipeFromVideoDescription(transcript, parsed);
                        }
                        branch = "youtube_captions";
                    }
                }
            }
            if (parsed.name.isEmpty() && ytId != null && (cancelled == null || !cancelled.get())) {
                FetchResult embed = fetchUrl(
                        "https://www.youtube.com/embed/" + ytId, 500_000, null, acceptLang, cancelled);
                sawBlocked |= embed.looksBlocked();
                sawFailure |= embed.isHttpError();
                lastStatus = embed.status;
                lastCharset = embed.charsetName;
                maxRetryAfter = Math.max(maxRetryAfter, embed.retryAfterMs);
                if (!embed.errorReason.isEmpty()) lastErrorReason = embed.errorReason;
                if (!embed.body.isEmpty()) {
                    branch = "youtube_embed";
                    mergeParsedRecipe(parsed,
                            WebRecipeParserUtil.parseYouTubeHtml(embed.body, ytId, effectiveUrl, targetLanguage));
                }
            }
        } else if (LinkParserUtil.SOURCE_INSTAGRAM.equals(source)) {
            String igUrl = LinkParserUtil.buildCleanInstagramPostUrl(effectiveUrl);
            FetchResult page = fetchUrl(
                    igUrl,
                    500_000,
                    "facebookexternalhit/1.1 (+https://www.facebook.com/externalhit_uatext.php)",
                    acceptLang,
                    cancelled
            );
            sawBlocked |= page.looksBlocked();
            sawFailure |= page.isHttpError();
            lastStatus = page.status;
            lastCharset = page.charsetName;
            maxRetryAfter = Math.max(maxRetryAfter, page.retryAfterMs);
            if (!page.errorReason.isEmpty()) lastErrorReason = page.errorReason;
            branch = "instagram_page";
            if (!page.body.isEmpty()) {
                mergeParsedRecipe(parsed,
                        WebRecipeParserUtil.parseInstagramHtml(page.body, effectiveUrl, targetLanguage));
            }
            if ((parsed.chef.isEmpty() || parsed.name.isEmpty()
                    || (!parsed.hasRichDetails && parsed.notes.isEmpty()))
                    && (cancelled == null || !cancelled.get())) {
                String embedUrl = LinkParserUtil.getInstagramEmbedCaptionedUrl(effectiveUrl);
                if (!embedUrl.isEmpty()) {
                    FetchResult embed = fetchUrl(embedUrl, 500_000, null, acceptLang, cancelled);
                    sawBlocked |= embed.looksBlocked();
                    sawFailure |= embed.isHttpError();
                    lastStatus = embed.status;
                    lastCharset = embed.charsetName;
                    maxRetryAfter = Math.max(maxRetryAfter, embed.retryAfterMs);
                    if (!embed.errorReason.isEmpty()) lastErrorReason = embed.errorReason;
                    if (!embed.body.isEmpty()) {
                        branch = "instagram_embed";
                        mergeParsedRecipe(parsed,
                                WebRecipeParserUtil.parseInstagramHtml(embed.body, effectiveUrl, targetLanguage));
                    }
                }
            }
        } else if (LinkParserUtil.isSocialSource(source)) {
            // Social platforms: public oEmbed first where one exists, then
            // the post page OpenGraph tags. Login walls fall through to manual
            // entry with the resolved link preserved.
            String oEmbedUrl = LinkParserUtil.getSocialOEmbedUrl(effectiveUrl, source);
            if (oEmbedUrl != null && (cancelled == null || !cancelled.get())) {
                FetchResult oEmbed = fetchUrl(oEmbedUrl, 100_000, null, acceptLang, cancelled);
                sawBlocked |= oEmbed.looksBlocked();
                sawFailure |= oEmbed.isHttpError();
                lastStatus = oEmbed.status;
                lastCharset = oEmbed.charsetName;
                maxRetryAfter = Math.max(maxRetryAfter, oEmbed.retryAfterMs);
                if (!oEmbed.errorReason.isEmpty()) lastErrorReason = oEmbed.errorReason;
                if (!oEmbed.body.isEmpty()) {
                    branch = branch + "_oembed";
                    mergeParsedRecipe(parsed,
                            WebRecipeParserUtil.parseSocialOEmbedJson(oEmbed.body));
                }
            }
            if ((parsed.name.isEmpty() || !parsed.hasRichDetails)
                    && (cancelled == null || !cancelled.get())) {
                String ua = LinkParserUtil.SOURCE_FACEBOOK.equals(source)
                        ? "facebookexternalhit/1.1 (+https://www.facebook.com/externalhit_uatext.php)"
                        : null;
                FetchResult page = fetchUrl(effectiveUrl, 600_000, ua, acceptLang, cancelled);
                sawBlocked |= page.looksBlocked();
                sawFailure |= page.isHttpError();
                lastStatus = page.status;
                lastCharset = page.charsetName;
                maxRetryAfter = Math.max(maxRetryAfter, page.retryAfterMs);
                if (!page.errorReason.isEmpty()) lastErrorReason = page.errorReason;
                if (!page.body.isEmpty()) {
                    branch = source.toLowerCase(Locale.ROOT) + "_page";
                    mergeParsedRecipe(parsed,
                            WebRecipeParserUtil.parseHtml(page.body, effectiveUrl, targetLanguage));
                }
            }
        } else {
            FetchResult page = fetchUrl(effectiveUrl, 450_000, null, acceptLang, cancelled);
            sawBlocked |= page.looksBlocked();
            sawFailure |= page.isHttpError();
            lastStatus = page.status;
            lastCharset = page.charsetName;
            maxRetryAfter = Math.max(maxRetryAfter, page.retryAfterMs);
            if (!page.errorReason.isEmpty()) lastErrorReason = page.errorReason;
            branch = "web_page";
            if (!page.body.isEmpty()) {
                notifyStage(ImportStageListener.STAGE_PARSING);
                String canonical = LinkImportEnhancerUtil.extractCanonicalLink(page.body, effectiveUrl);
                if (!canonical.isEmpty()) {
                    effectiveUrl = canonical;
                }
                mergeParsedRecipe(parsed,
                        WebRecipeParserUtil.parseHtml(page.body, effectiveUrl, targetLanguage));
                if (parsed.ingredients.isEmpty() && parsed.instructions.isEmpty()) {
                                      UnstructuredRecipeSignalsUtil.FallbackSchemaResult fallback =
                            UnstructuredRecipeSignalsUtil.extractFromHowToOrVideoObject(page.body);
                    if (fallback.hasContent()) {
                        if (parsed.name.isEmpty()) parsed.name = fallback.title;
                        if (parsed.instructions.isEmpty()) parsed.instructions = fallback.steps;
                        if (parsed.thumbnailUrl.isEmpty()
                                && LinkWrapperAndSanitizerUtil.isValidThumbnailUrlOrDataUri(fallback.thumbnailUrl)) {
                            parsed.thumbnailUrl = fallback.thumbnailUrl;
                        }
                        branch = branch + "+howto_video";
                    } else {
                        java.util.List<String> heuristic =
                                UnstructuredRecipeSignalsUtil.extractKitchenSignalBlocks(page.body);
                        if (!heuristic.isEmpty()) {
                            parsed.instructions = android.text.TextUtils.join("\n", heuristic);
                            branch = branch + "+kitchen_heuristic";
                        }
                    }
                }
                    notifyStage(ImportStageListener.STAGE_PARSING_DOM);
                    RecipeCardDomExtractor.ExtractedCard domCard =
                            RecipeCardDomExtractor.extractFromWpOrTastyCard(page.body);
                    if (domCard.hasContent()) {
                        if (parsed.ingredients.isEmpty() && !domCard.ingredients.isEmpty()) {
                            parsed.ingredients = android.text.TextUtils.join("\n", domCard.ingredients);
                        }
                        if (parsed.instructions.isEmpty() && !domCard.instructions.isEmpty()) {
                            parsed.instructions = android.text.TextUtils.join("\n", domCard.instructions);
                        }
                        branch = branch + "+dom_card";
                    } else {
                        org.json.JSONObject hydrated = RecipeCardDomExtractor.extractFromHydratedState(page.body);
                        if (hydrated != null) {
                            mergeParsedRecipe(parsed,
                                    WebRecipeParserUtil.parseHtml(
                                            "<script type=\"application/ld+json\">" + hydrated + "</script>",
                                            effectiveUrl, targetLanguage));
                            branch = branch + "+hydrated_state";
                        }
                    }
                }
            if (context != null && page.status == 429) {
                ImportCacheAndRateLimitStore.recordHostBackoff(
                        context, effectiveUrl, page.retryAfterMs, System.currentTimeMillis());
            }
        }

        if (context != null) {
            String cutoff = LinkImportEnhancerUtil.loadDomainCleanupPhrase(context, effectiveUrl);
            if (!cutoff.isEmpty()) {
                parsed.notes = LinkImportEnhancerUtil.applyDomainCleanup(parsed.notes, cutoff);
            }
        }

        // Tier 2: follow a linked full-recipe blog URL found inside a video description.
        if (!parsed.linkedBlogUrl.isEmpty()
                && (parsed.ingredients.isEmpty() || parsed.instructions.isEmpty() || parsed.calories.isEmpty())
                && (cancelled == null || !cancelled.get())) {
            FetchResult blog = fetchUrl(parsed.linkedBlogUrl, 450_000, null, acceptLang, cancelled);
            if (blog.status == 200 && !blog.body.isEmpty()) {
                branch = branch + "+linked_blog";
                mergeParsedRecipe(parsed,
                        WebRecipeParserUtil.parseHtml(blog.body, parsed.linkedBlogUrl, targetLanguage));
            }
        }

        // Tier 5: 100% offline macro estimation when ingredients exist without macros.
        if (parsed.calories.isEmpty() && !parsed.ingredients.isEmpty()) {
            notifyStage(ImportStageListener.STAGE_MACROS);
            Map<String, CustomIngredientStore.CustomMacroEntry> custom =
                    context != null ? CustomIngredientStore.asLookupMap(context) : null;
            OfflineMacroEstimator.MacroEstimate est = OfflineMacroEstimator.estimate(
                    parsed.ingredients, parsed.instructions, parsed.servings, custom);
            if (est.matchedCount > 0 && est.caloriesPerServing > 0) {
                parsed.calories = VideoSignalExtractor.formatClean(est.caloriesPerServing);
                parsed.protein = VideoSignalExtractor.formatClean(est.proteinPerServing);
                parsed.carbs = VideoSignalExtractor.formatClean(est.carbsPerServing);
                parsed.fats = VideoSignalExtractor.formatClean(est.fatsPerServing);
                if (parsed.fiber.isEmpty() && est.fiberPerServing > 0) {
                    parsed.fiber = VideoSignalExtractor.formatClean(est.fiberPerServing);
                }
                if (parsed.sodium.isEmpty() && est.sodiumMgPerServing > 0) {
                    parsed.sodium = VideoSignalExtractor.formatClean(est.sodiumMgPerServing);
                }
                parsed.nutritionSource = "offline_estimate";
                parsed.macroConfidenceSummary = context != null
                        ? est.confidenceSummary(context)
                        : "";
            }
        }

        WebRecipeParserUtil.sanitizeNoiseFields(parsed);
        parsed.sourceUrl = effectiveUrl;
        parsed.httpStatus = lastStatus;
        parsed.parserBranch = branch;
        parsed.detectedCharset = lastCharset;
        parsed.retryAfterMs = maxRetryAfter;
        parsed.elapsedMs = System.currentTimeMillis() - totalStart;

        if (parsed.name.isEmpty()) {
            parsed.needsManualEntry = true;
            parsed.importBlocked = sawBlocked || sawFailure;
        } else {
            parsed.needsManualEntry = false;
            parsed.importBlocked = false;
        }

        if (context != null) {
            ImportDiagnosticsStore.record(context, new ImportDiagnosticsStore.DiagnosticEntry(
                    System.currentTimeMillis(),
                    ImportDiagnosticsStore.hostForUrl(effectiveUrl),
                    lastStatus,
                    branch,
                    lastCharset,
                    parsed.elapsedMs,
                    !lastErrorReason.isEmpty() ? lastErrorReason
                            : (parsed.importBlocked ? "blocked_or_wall" : "ok")
            ));
            ImportPrivacyAndReliabilityUtil.recordDomainOutcome(
                    context, effectiveUrl, !parsed.needsManualEntry);
        }

        if (translateEnabled && (cancelled == null || !cancelled.get())) {
            try {
                ImportTranslationUtil.translateIfNeeded(
                        parsed, true, getSharedTranslator(), originalHeaderTemplate, targetLanguage);
            } catch (Exception ignored) {
                // Keep the original metadata; translation must never block import.
            }
        }
        return parsed;
    }

    /** Quality-based merge preferring richer text fields and higher-resolution thumbnails. */
    public static void mergeParsedRecipe(
            WebRecipeParserUtil.ParsedWebRecipe target,
            WebRecipeParserUtil.ParsedWebRecipe source
    ) {
        if (target == null || source == null) return;
        WebRecipeParserUtil.sanitizeNoiseFields(source);
        if (isBetterTitle(target.name, source.name)) target.name = source.name;
        if (target.chef.isEmpty() && !source.chef.isEmpty()) target.chef = source.chef;
        if (isBetterThumbnail(target.thumbnailUrl, source.thumbnailUrl)) {
            target.thumbnailUrl = source.thumbnailUrl;
        }
        if (source.ingredients.length() > target.ingredients.length()) {
            target.ingredients = source.ingredients;
        }
        if (source.instructions.length() > target.instructions.length()) {
            target.instructions = source.instructions;
        }
        if (source.notes.length() > target.notes.length()) {
            target.notes = source.notes;
        }
        if (target.servings == 0 && source.servings > 0) target.servings = source.servings;
        if (target.prepTimeMinutes == 0 && source.prepTimeMinutes > 0) {
            target.prepTimeMinutes = source.prepTimeMinutes;
        }
        if (target.cookTimeMinutes == 0 && source.cookTimeMinutes > 0) {
            target.cookTimeMinutes = source.cookTimeMinutes;
        }
        if (target.category.isEmpty() || (target.categoryGuessed && !source.category.isEmpty() && !source.categoryGuessed)) {
            if (!source.category.isEmpty()) {
                target.category = source.category;
                target.categoryGuessed = source.categoryGuessed;
            }
        }
        if (target.calories.isEmpty()) target.calories = source.calories;
        if (target.protein.isEmpty()) target.protein = source.protein;
        if (target.carbs.isEmpty()) target.carbs = source.carbs;
        if (target.fats.isEmpty()) target.fats = source.fats;
        if (target.fiber.isEmpty()) target.fiber = source.fiber;
        if (target.sugar.isEmpty()) target.sugar = source.sugar;
        if (target.sodium.isEmpty()) target.sodium = source.sodium;
        if (target.saturatedFat.isEmpty()) target.saturatedFat = source.saturatedFat;
        if (target.servingWeightGrams.isEmpty()) target.servingWeightGrams = source.servingWeightGrams;
        if (target.nutritionSource.isEmpty()) target.nutritionSource = source.nutritionSource;
        if (target.nutritionSnippet.isEmpty()) target.nutritionSnippet = source.nutritionSnippet;
        if (target.yieldText.isEmpty()) target.yieldText = source.yieldText;
        if (target.difficulty.isEmpty()) target.difficulty = source.difficulty;
        if (target.cookware.isEmpty()) target.cookware = source.cookware;
        if (target.dietaryTags.isEmpty()) target.dietaryTags = source.dietaryTags;
        if (target.occasionHint.isEmpty()) target.occasionHint = source.occasionHint;
        if (target.budgetNote.isEmpty()) target.budgetNote = source.budgetNote;
        if (target.whistleNote.isEmpty()) target.whistleNote = source.whistleNote;
        if (target.flameNote.isEmpty()) target.flameNote = source.flameNote;
        if (target.detectedTemp.isEmpty()) target.detectedTemp = source.detectedTemp;
        if (target.linkedBlogUrl.isEmpty()) target.linkedBlogUrl = source.linkedBlogUrl;
        if (target.companionLinks.isEmpty()) target.companionLinks = source.companionLinks;
        if (target.introSkipSeconds == 0 && source.introSkipSeconds > 0) {
            target.introSkipSeconds = source.introSkipSeconds;
        }
        target.isVerticalVideo = target.isVerticalVideo || source.isVerticalVideo;
        if (target.captionTracks.isEmpty() && !source.captionTracks.isEmpty()) {
            target.captionTracks = source.captionTracks;
        }
        if (target.chapterMarkers.isEmpty() && !source.chapterMarkers.isEmpty()) {
            target.chapterMarkers = source.chapterMarkers;
        }
        if (target.sourceUrl.isEmpty()) target.sourceUrl = source.sourceUrl;
        target.importBlocked = target.importBlocked || source.importBlocked;
        target.isRoundupPage = target.isRoundupPage || source.isRoundupPage;
        target.isPer100gNutrition = target.isPer100gNutrition || source.isPer100gNutrition;
        target.hasPinnedCommentCue = target.hasPinnedCommentCue || source.hasPinnedCommentCue;
        target.calorieSanityPassed = target.calorieSanityPassed && source.calorieSanityPassed;
        target.hasRichDetails = !target.ingredients.isEmpty()
                || !target.instructions.isEmpty()
                || target.prepTimeMinutes > 0
                || target.cookTimeMinutes > 0
                || !target.notes.isEmpty();
    }

    /** Formats a validated 2-letter {@code &hl=} query parameter for YouTube watch requests. */
    static String buildSafeHlParam(String targetLanguage) {
        if (targetLanguage == null || targetLanguage.trim().isEmpty()) return "";
        String norm = targetLanguage.trim().toLowerCase(Locale.ROOT);
        int dash = norm.indexOf('-');
        String base = dash > 0 ? norm.substring(0, dash) : norm;
        if (base.length() == 2
                && base.charAt(0) >= 'a' && base.charAt(0) <= 'z'
                && base.charAt(1) >= 'a' && base.charAt(1) <= 'z') {
            return "&hl=" + base;
        }
        return "";
    }

    private static boolean isBetterTitle(String current, String candidate) {
        if (candidate == null || candidate.trim().isEmpty()) return false;
        if (current == null || current.isEmpty()) return true;
        boolean curTrunc = current.endsWith("...") || current.endsWith("…");
        boolean candTrunc = candidate.endsWith("...") || candidate.endsWith("…");
        return curTrunc && !candTrunc;
    }

    private static boolean isBetterThumbnail(String current, String candidate) {
        if (candidate == null || candidate.trim().isEmpty()) return false;
        if (current == null || current.trim().isEmpty()) return true;
        return thumbQualityScore(candidate) > thumbQualityScore(current);
    }

    private static int thumbQualityScore(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.contains("maxresdefault")) return 4;
        if (lower.contains("sddefault")) return 3;
        if (lower.contains("hqdefault")) return 2;
        if (lower.contains("mqdefault")) return 1;
        return 2;
    }


    /** Hardened fetch delegating redirects, SSRF checks, gzip/deflate, raw byte cap, and caching to ImportNetworkUtil. */
    static FetchResult fetchUrl(String targetUrl, int maxChars, String customUserAgent,
                                String acceptLanguage, AtomicBoolean cancelled) {
        int rawByteLimit = Math.min(Math.max(maxChars, 16_384) * 2, 2_500_000);
        ImportNetworkUtil.RawResponse response = ImportNetworkUtil.fetchBytes(
                targetUrl, rawByteLimit, customUserAgent, acceptLanguage, true, cancelled);
        if (response.bytes.length == 0) {
            return new FetchResult(response.status, "", "", response.retryAfterMs,
                    response.elapsedMs, response.errorReason);
        }
        Charset charset = resolveCharset(response.contentType, response.bytes,
                Math.min(response.bytes.length, CHARSET_SNIFF_BYTES));
        String decoded = repairMojibake(new String(response.bytes, charset));
        if (decoded.length() > maxChars) {
            decoded = decoded.substring(0, maxChars);
        }
        return new FetchResult(response.status, decoded, charset.name(),
                response.retryAfterMs, response.elapsedMs, response.errorReason);
    }

    /**
     * Decodes a response body using, in order: the Content-Type charset, a BOM, a meta
     * charset / http-equiv declaration in the first {@link #CHARSET_SNIFF_BYTES} bytes, and
     * finally UTF-8. Unknown or malformed charset names fall through to the next source
     * instead of failing the import.
     */
    static String decodeResponseBody(byte[] bytes, String contentType) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        Charset charset = resolveCharset(contentType, bytes, Math.min(bytes.length, CHARSET_SNIFF_BYTES));
        return repairMojibake(new String(bytes, charset));
    }

    static Charset resolveCharset(String contentType, byte[] prefix, int prefixLength) {
        Charset headerCharset = charsetFromContentType(contentType);
        if (headerCharset != null) {
            return headerCharset;
        }
        return charsetFromPrefix(prefix, prefixLength);
    }

    /** Parses {@code charset=...} out of a Content-Type header value, or returns null. */
    static Charset charsetFromContentType(String contentType) {
        if (contentType == null) {
            return null;
        }
        for (String parameter : contentType.split(";")) {
            int equals = parameter.indexOf('=');
            if (equals < 0) continue;
            if (!"charset".equalsIgnoreCase(parameter.substring(0, equals).trim())) continue;
            return charsetForName(parameter.substring(equals + 1));
        }
        return null;
    }

    /** BOM first, then meta declaration, then UTF-8. */
    static Charset charsetFromPrefix(byte[] prefix, int length) {
        if (prefix == null || length <= 0) {
            return StandardCharsets.UTF_8;
        }
        int available = Math.min(length, prefix.length);
        if (available >= 3
                && (prefix[0] & 0xFF) == 0xEF
                && (prefix[1] & 0xFF) == 0xBB
                && (prefix[2] & 0xFF) == 0xBF) {
            return StandardCharsets.UTF_8;
        }
        if (available >= 2 && (prefix[0] & 0xFF) == 0xFF && (prefix[1] & 0xFF) == 0xFE) {
            return StandardCharsets.UTF_16LE;
        }
        if (available >= 2 && (prefix[0] & 0xFF) == 0xFE && (prefix[1] & 0xFF) == 0xFF) {
            return StandardCharsets.UTF_16BE;
        }
        Charset metaCharset = charsetFromMeta(prefix, available);
        return metaCharset != null ? metaCharset : StandardCharsets.UTF_8;
    }

    /**
     * Finds {@code <meta charset="...">} or
     * {@code <meta http-equiv="Content-Type" content="text/html; charset=...">} in the
     * sniffed prefix. The prefix is viewed through ISO-8859-1, which maps bytes 1:1, so
     * ASCII markup stays readable whatever the page encoding is.
     */
    static Charset charsetFromMeta(byte[] prefix, int length) {
        String head = new String(prefix, 0, length, StandardCharsets.ISO_8859_1);
        String lowerHead = head.toLowerCase(Locale.ROOT);
        int searchFrom = 0;
        while (true) {
            int tagStart = lowerHead.indexOf("<meta", searchFrom);
            if (tagStart < 0) {
                return null;
            }
            int afterName = tagStart + "<meta".length();
            if (afterName < head.length()
                    && !Character.isWhitespace(head.charAt(afterName))
                    && head.charAt(afterName) != '/'
                    && head.charAt(afterName) != '>') {
                searchFrom = afterName;
                continue;
            }
            int tagEnd = head.indexOf('>', afterName);
            if (tagEnd < 0) {
                return null;
            }
            // Bound the attribute scan so a single huge tag cannot stall the import.
            int scanEnd = Math.min(tagEnd, afterName + 2048);
            Charset charset = charsetFromMetaTag(head.substring(afterName, scanEnd));
            if (charset != null) {
                return charset;
            }
            searchFrom = tagEnd + 1;
        }
    }

    private static Charset charsetFromMetaTag(String tagAttributes) {
        String charsetValue = null;
        String httpEquiv = null;
        String content = null;
        Matcher matcher = META_ATTRIBUTE_PATTERN.matcher(tagAttributes);
        while (matcher.find()) {
            String name = matcher.group(1).toLowerCase(Locale.ROOT);
            String value = matcher.group(2) != null ? matcher.group(2)
                    : matcher.group(3) != null ? matcher.group(3)
                    : matcher.group(4);
            if ("charset".equals(name) && charsetValue == null) {
                charsetValue = value;
            } else if ("http-equiv".equals(name) && httpEquiv == null) {
                httpEquiv = value;
            } else if ("content".equals(name) && content == null) {
                content = value;
            }
        }
        Charset declared = null;
        if (charsetValue != null) {
            declared = charsetForName(charsetValue);
        } else if (httpEquiv != null
                && "content-type".equalsIgnoreCase(httpEquiv.trim())
                && content != null) {
            declared = charsetFromContentType(content);
        }
        // A meta tag readable as ASCII cannot itself be UTF-16; per the HTML standard a
        // UTF-16 label in a meta declaration is treated as UTF-8. (A real UTF-16 body is
        // still caught earlier by its BOM, and a UTF-16 Content-Type header is honoured.)
        if (declared != null && declared.name().startsWith("UTF-16")) {
            return StandardCharsets.UTF_8;
        }
        return declared;
    }

    /**
     * Resolves a declared charset name, or returns null when it is missing, malformed, or
     * unsupported so the caller can fall back. Per the HTML standard, pages labelled
     * ISO-8859-1 / US-ASCII are decoded as windows-1252: the printable characters agree,
     * and bytes 0x80-0x9F then yield the smart quotes/dashes servers actually send instead
     * of C1 control characters.
     */
    static Charset charsetForName(String name) {
        if (name == null) {
            return null;
        }
        String cleaned = name.trim();
        if (cleaned.length() >= 2
                && ((cleaned.startsWith("\"") && cleaned.endsWith("\""))
                || (cleaned.startsWith("'") && cleaned.endsWith("'")))) {
            cleaned = cleaned.substring(1, cleaned.length() - 1).trim();
        }
        // Drop anything after the token itself, e.g. a stray parameter in a meta value.
        int end = 0;
        while (end < cleaned.length()) {
            char c = cleaned.charAt(end);
            if (Character.isLetterOrDigit(c) || c == '-' || c == '_' || c == '.' || c == ':') {
                end++;
            } else {
                break;
            }
        }
        cleaned = cleaned.substring(0, end);
        if (cleaned.isEmpty()) {
            return null;
        }
        String normalized = cleaned.toLowerCase(Locale.ROOT);
        if ("iso-8859-1".equals(normalized)
                || "iso8859-1".equals(normalized)
                || "iso_8859-1".equals(normalized)
                || "latin1".equals(normalized)
                || "us-ascii".equals(normalized)
                || "ascii".equals(normalized)) {
            return WINDOWS_1252;
        }
        try {
            return Charset.forName(cleaned);
        } catch (IllegalCharsetNameException | UnsupportedCharsetException e) {
            return null;
        }
    }

    /**
     * Repairs common double-encoded UTF-8 mojibake (UTF-8 bytes once decoded as
     * windows-1252, then re-encoded as UTF-8: "café" arriving as "cafÃ©") and strips any
     * U+FFFD replacement characters left over from undecodable bytes. Repair is attempted
     * only when mojibake markers are present and the whole text strictly round-trips
     * through windows-1252 into valid UTF-8 with fewer markers, so correctly decoded
     * Hindi/Marathi/Spanish text is never altered.
     */
    static String repairMojibake(String text) {
        if (text == null || text.isEmpty()) {
            return text == null ? "" : text;
        }
        String result = text;
        if (result.startsWith("\uFEFF")) {
            result = result.substring(1);
        }
        for (int attempt = 0; attempt < 2 && mojibakeScore(result) > 0; attempt++) {
            String repaired = tryRepairDoubleEncodedUtf8(result);
            if (repaired == null || mojibakeScore(repaired) >= mojibakeScore(result)) {
                break;
            }
            result = repaired;
        }
        if (result.indexOf('\uFFFD') >= 0) {
            result = result.replace("\uFFFD", "");
        }
        return result;
    }

    private static String tryRepairDoubleEncodedUtf8(String text) {
        try {
            ByteBuffer bytes = WINDOWS_1252.newEncoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .encode(CharBuffer.wrap(text));
            CharBuffer decoded = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(bytes);
            return decoded.toString();
        } catch (CharacterCodingException e) {
            return null;
        }
    }

    /**
     * Counts lead characters typical of UTF-8 misread as windows-1252 (Ã/Â for Latin
     * scripts, à for Devanagari, â/ð for punctuation and emoji) when followed by another
     * non-ASCII character, which is how the continuation bytes show up.
     */
    private static int mojibakeScore(String text) {
        int score = 0;
        for (int i = 0; i + 1 < text.length(); i++) {
            char c = text.charAt(i);
            if ((c == '\u00C3' || c == '\u00C2' || c == '\u00E0' || c == '\u00E2' || c == '\u00F0')
                    && text.charAt(i + 1) > 0x7F) {
                score++;
            }
        }
        return score;
    }
}
