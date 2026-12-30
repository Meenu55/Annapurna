// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Resolves offline bundled starter recipe drawable keys ({@code res://sample_*})
 * directly to {@code R.drawable.*} resource IDs so release resource shrinking
 * preserves every photo and debug/release package suffixes never break URIs.
 */
public final class SampleRecipeImages {

    public static final String URI_PREFIX = "res://";

    private static final Map<String, Integer> DRAWABLE_MAP;

    static {
        Map<String, Integer> map = new HashMap<>(64);
        map.put("sample_dal_tadka", R.drawable.sample_dal_tadka);
        map.put("sample_dal_fry", R.drawable.sample_dal_fry);
        map.put("sample_dal_makhani", R.drawable.sample_dal_makhani);
        map.put("sample_rajma_masala", R.drawable.sample_rajma_masala);
        map.put("sample_amritsari_chole", R.drawable.sample_amritsari_chole);
        map.put("sample_kadhi_pakora", R.drawable.sample_kadhi_pakora);
        map.put("sample_moong_dal_khichdi", R.drawable.sample_moong_dal_khichdi);
        map.put("sample_palak_paneer", R.drawable.sample_palak_paneer);
        map.put("sample_paneer_bhurji", R.drawable.sample_paneer_bhurji);
        map.put("sample_matar_paneer", R.drawable.sample_matar_paneer);
        map.put("sample_aloo_gobhi", R.drawable.sample_aloo_gobhi);
        map.put("sample_jeera_aloo", R.drawable.sample_jeera_aloo);
        map.put("sample_bhindi_masala", R.drawable.sample_bhindi_masala);
        map.put("sample_baingan_bharta", R.drawable.sample_baingan_bharta);
        map.put("sample_lauki_chana_dal", R.drawable.sample_lauki_chana_dal);
        map.put("sample_mix_veg", R.drawable.sample_mix_veg);
        map.put("sample_phulka_roti", R.drawable.sample_phulka_roti);
        map.put("sample_aloo_paratha", R.drawable.sample_aloo_paratha);
        map.put("sample_palak_paneer_paratha", R.drawable.sample_palak_paneer_paratha);
        map.put("sample_plain_paratha", R.drawable.sample_plain_paratha);
        map.put("sample_steamed_rice", R.drawable.sample_steamed_rice);
        map.put("sample_jeera_rice", R.drawable.sample_jeera_rice);
        map.put("sample_veg_pulao", R.drawable.sample_veg_pulao);
        map.put("sample_lemon_rice", R.drawable.sample_lemon_rice);
        map.put("sample_curd_rice", R.drawable.sample_curd_rice);
        map.put("sample_idli_sambar", R.drawable.sample_idli_sambar);
        map.put("sample_masala_dosa", R.drawable.sample_masala_dosa);
        map.put("sample_rava_upma", R.drawable.sample_rava_upma);
        map.put("sample_masala_omelette", R.drawable.sample_masala_omelette);
        map.put("sample_spinach_cheese_omelette", R.drawable.sample_spinach_cheese_omelette);
        map.put("sample_egg_curry", R.drawable.sample_egg_curry);
        map.put("sample_egg_bhurji", R.drawable.sample_egg_bhurji);
        map.put("sample_egg_fried_rice", R.drawable.sample_egg_fried_rice);
        map.put("sample_chicken_curry", R.drawable.sample_chicken_curry);
        map.put("sample_butter_chicken", R.drawable.sample_butter_chicken);
        map.put("sample_chicken_biryani", R.drawable.sample_chicken_biryani);
        map.put("sample_pepper_chicken", R.drawable.sample_pepper_chicken);
        map.put("sample_palak_chicken", R.drawable.sample_palak_chicken);
        map.put("sample_chicken_keema", R.drawable.sample_chicken_keema);
        map.put("sample_rohu_fish_curry", R.drawable.sample_rohu_fish_curry);
        map.put("sample_goan_fish_curry", R.drawable.sample_goan_fish_curry);
        map.put("sample_tawa_fish_fry", R.drawable.sample_tawa_fish_fry);
        map.put("sample_prawn_curry", R.drawable.sample_prawn_curry);
        map.put("sample_mutton_curry", R.drawable.sample_mutton_curry);
        map.put("sample_masala_chai", R.drawable.sample_masala_chai);
        map.put("sample_adrak_chai", R.drawable.sample_adrak_chai);
        map.put("sample_filter_coffee", R.drawable.sample_filter_coffee);
        map.put("sample_cold_coffee", R.drawable.sample_cold_coffee);
        map.put("sample_sweet_lassi", R.drawable.sample_sweet_lassi);
        map.put("sample_masala_chaas", R.drawable.sample_masala_chaas);
        map.put("sample_shikanji", R.drawable.sample_shikanji);
        map.put("sample_haldi_doodh", R.drawable.sample_haldi_doodh);
        map.put("sample_mint_chutney", R.drawable.sample_mint_chutney);
        map.put("sample_coconut_chutney", R.drawable.sample_coconut_chutney);
        map.put("sample_cucumber_raita", R.drawable.sample_cucumber_raita);
        map.put("sample_boondi_raita", R.drawable.sample_boondi_raita);
        map.put("sample_roasted_papad", R.drawable.sample_roasted_papad);
        map.put("sample_besan_ladoo", R.drawable.sample_besan_ladoo);
        DRAWABLE_MAP = Collections.unmodifiableMap(map);
    }

    private SampleRecipeImages() {
    }

    public static String uriFor(String slug) {
        return URI_PREFIX + slug;
    }

    @DrawableRes
    public static int resolveResId(@Nullable String thumbnailUrl) {
        if (thumbnailUrl == null || !thumbnailUrl.startsWith(URI_PREFIX)) {
            return 0;
        }
        String key = thumbnailUrl.substring(URI_PREFIX.length()).trim();
        Integer resId = DRAWABLE_MAP.get(key);
        return resId != null ? resId : 0;
    }

    /** Returns a Glide-compatible model (Integer drawable resId or original String). */
    public static Object resolveGlideModel(@Nullable String thumbnailUrl) {
        int resId = resolveResId(thumbnailUrl);
        if (resId != 0) {
            return resId;
        }
        return thumbnailUrl != null ? thumbnailUrl.trim() : "";
    }

    public static int count() {
        return DRAWABLE_MAP.size();
    }
}
