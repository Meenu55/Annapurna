// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.List;

/**
 * Curated everyday vegetarian Indian home recipes (dals, paneer, sabzis,
 * rotis, parathas, rice dishes, and South Indian staples) with full nutrition,
 * cookware, dietary tags, and offline bundled photos.
 */
final class SampleRecipeCatalogVeg {

    private SampleRecipeCatalogVeg() {
    }

    static void addAll(List<RecipeEntity> list) {
        addDalsAndLegumes(list);
        addPaneerAndSabzis(list);
        addBreadsRiceAndSouthIndian(list);
    }

    private static void addDalsAndLegumes(List<RecipeEntity> list) {
        list.add(SampleRecipeSeeder.build(
                "Grandma's Dal Tadka", "Dadi", "Main Course", "Easy", 10, 25, 4,
                "Everyday Comfort", "sample_dal_tadka",
                "Pressure Cooker, Tadka Pan", "Vegetarian, Gluten Free, High Fiber", "4 bowls",
                "1 cup Toor Dal (split pigeon peas)\n3 cups Water\n1/2 tsp Turmeric powder\n2 tbsp Ghee\n1 tsp Cumin seeds\n4 cloves Garlic, finely chopped\n1 medium Onion, finely chopped\n2 medium Tomatoes, chopped\n1 tsp Kashmiri red chili powder\n1 pinch Hing (asafoetida)\nSalt to taste\n2 tbsp Fresh coriander leaves",
                "1. Rinse 1 cup toor dal well and soak for 15 minutes.\n2. Pressure cook with 3 cups water, turmeric, and salt for 3 whistles until soft.\n3. Whisk cooked dal gently until smooth and keep warm on low heat.\n4. Heat 2 tbsp ghee in a tadka pan and splutter cumin seeds and hing.\n5. Saute garlic and onions for 4 minutes until golden.\n6. Add tomatoes and Kashmiri chili powder; cook 5 minutes until ghee separates.\n7. Pour sizzling tadka over the dal, garnish with coriander, and serve hot.",
                "Finish with crushed kasuri methi right before serving for gentle restaurant warmth.",
                "Add 1/2 cup warm water if the dal thickens after standing.",
                "185", "9", "24", "6", "5", "3", "310", "3", "180"));

        list.add(SampleRecipeSeeder.build(
                "Dhaba Style Dal Fry", "Mom", "Main Course", "Easy", 10, 25, 4,
                "Weeknight Dinner", "sample_dal_fry",
                "Pressure Cooker, Kadai", "Vegetarian, Gluten Free, High Fiber", "4 bowls",
                "3/4 cup Toor Dal\n1/4 cup Chana Dal\n3 cups Water\n1/2 tsp Turmeric powder\n1.5 tbsp Ghee\n1 tsp Cumin seeds\n2 Dried red chilies\n1 tbsp Ginger garlic paste\n1 large Onion, finely chopped\n2 Tomatoes, finely chopped\n1/2 tsp Garam masala\n1 tsp Coriander powder\nSalt to taste",
                "1. Wash both dals together and soak for 20 minutes.\n2. Pressure cook with water, turmeric, and salt for 4 whistles until tender.\n3. Heat ghee in a kadai; crackle cumin seeds and dried red chilies.\n4. Saute ginger garlic paste and onions for 6 minutes until deeply browned.\n5. Stir in tomatoes, coriander powder, and cook 5 minutes until glossy.\n6. Pour in the cooked dal, mash lightly, and simmer 6 minutes.\n7. Finish with garam masala and fresh coriander.",
                "Mixing a handful of chana dal gives home dal fry a richer nutty body.",
                "Pairs wonderfully with steamed basmati rice or tandoori roti.",
                "205", "10", "27", "6", "6", "3", "335", "3", "185"));

        list.add(SampleRecipeSeeder.build(
                "Creamy Dal Makhani", "Dadi", "Main Course", "Medium", 30, 45, 4,
                "Sunday Family Lunch", "sample_dal_makhani",
                "Pressure Cooker, Heavy Bottom Pan", "Vegetarian, Gluten Free, High Fiber", "4 bowls",
                "3/4 cup Whole Urad Dal (black gram)\n1/4 cup Rajma (kidney beans)\n4 cups Water\n1 tbsp Butter\n1 tbsp Ghee\n1 tbsp Ginger garlic paste\n1 cup Fresh tomato puree\n1 tsp Kashmiri chili powder\n1/2 tsp Garam masala\n3 tbsp Fresh cream (or milk)\n1 tsp Kasuri methi\nSalt to taste",
                "1. Soak urad dal and rajma overnight (8 hours) in plenty of water.\n2. Drain, rub urad dal gently, and pressure cook with fresh water and salt for 6 whistles.\n3. Lightly mash a scoop of beans for natural creaminess.\n4. Heat butter and ghee in a heavy pan; saute ginger garlic paste for 1 minute.\n5. Add tomato puree and chili powder; cook 10 minutes until rich and thick.\n6. Fold in cooked dal and simmer gently on low flame for 25 minutes, stirring often.\n7. Finish with garam masala, crushed kasuri methi, and cream.",
                "Slow simmering on the lowest flame creates velvet texture without heavy cream.",
                "Tastes even deeper the next day after flavors settle overnight.",
                "285", "12", "33", "12", "8", "4", "420", "6", "200"));

        list.add(SampleRecipeSeeder.build(
                "Punjabi Rajma Masala", "Mom", "Main Course", "Easy", 20, 35, 4,
                "Comfort Lunch", "sample_rajma_masala",
                "Pressure Cooker, Kadai", "Vegetarian, Vegan, Gluten Free, High Fiber", "4 bowls",
                "1 cup Red Kidney Beans (Rajma)\n4 cups Water\n2 tbsp Mustard oil or ghee\n1 tsp Cumin seeds\n1 Bay leaf\n2 medium Onions, finely grated\n1 tbsp Ginger garlic paste\n3 medium Tomatoes, pureed\n1 tsp Coriander powder\n1/2 tsp Turmeric powder\n1 tsp Red chili powder\n1 tsp Garam masala\nSalt to taste",
                "1. Soak rajma overnight for 8 hours and drain.\n2. Pressure cook with 4 cups water, bay leaf, and salt for 6 whistles until buttery soft.\n3. Heat oil in a kadai and crackle cumin seeds.\n4. Cook grated onions for 7 minutes until golden brown, then add ginger garlic paste.\n5. Stir in tomato puree and dry spices; cook 8 minutes until oil edges out.\n6. Add cooked rajma with its broth and mash a spoonful to thicken the gravy.\n7. Simmer uncovered for 12 minutes and finish with garam masala and coriander.",
                "Use the starchy rajma cooking water instead of plain water for thicker masala.",
                "Best served over steaming basmati rice with sliced onion and lime.",
                "220", "10", "32", "6", "8", "4", "390", "1", "190"));

        list.add(SampleRecipeSeeder.build(
                "Amritsari Chole", "Nani", "Main Course", "Medium", 20, 35, 4,
                "Weekend Special", "sample_amritsari_chole",
                "Pressure Cooker, Kadai", "Vegetarian, Vegan, Gluten Free, High Fiber", "4 bowls",
                "1 cup Kabuli Chana (chickpeas)\n1 Black tea bag (optional for color)\n2 tbsp Oil\n1 tsp Cumin seeds\n1 Black cardamom\n2 Onions, finely chopped\n1 tbsp Ginger garlic paste\n2 Tomatoes, pureed\n1.5 tsp Chole masala\n1 tsp Amchur (dry mango powder)\n1/2 tsp Roasted cumin powder\n1 tsp Kashmiri chili powder\nSalt to taste",
                "1. Soak chickpeas overnight with a pinch of baking soda if desired, then rinse.\n2. Pressure cook chickpeas with 3.5 cups water, salt, and tea bag for 6 whistles.\n3. Discard tea bag; reserve the dark chickpea broth.\n4. Heat oil in a kadai; add cumin seeds, black cardamom, and onions; brown well.\n5. Cook ginger garlic paste and tomato puree with all spices for 8 minutes.\n6. Add boiled chickpeas and 1 cup broth; simmer 15 minutes until glossy.\n7. Stir in amchur and garnish with ginger juliennes and green chili.",
                "Amchur added at the very end locks in authentic tangy Punjabi brightness.",
                "Pairs cleanly with whole wheat roti, plain paratha, or jeera rice.",
                "245", "10", "35", "7", "8", "5", "440", "1", "190"));

        list.add(SampleRecipeSeeder.build(
                "Punjabi Kadhi Pakora", "Dadi", "Main Course", "Medium", 15, 30, 4,
                "Rainy Day Lunch", "sample_kadhi_pakora",
                "Kadai, Tadka Pan", "Vegetarian, Gluten Free", "4 bowls",
                "1.5 cups Sour Curd (yogurt)\n1/2 cup Besan (gram flour) for kadhi\n4 cups Water\n1/2 tsp Turmeric powder\n3/4 cup Besan for pakoras\n1 small Onion, thinly sliced\n1/4 tsp Ajwain (carom seeds)\n2 tbsp Oil for shallow cooking + tadka\n1 tsp Fenugreek seeds (methi)\n1 tsp Cumin seeds\n2 Dried red chilies\nSalt to taste",
                "1. Whisk curd, 1/2 cup besan, turmeric, salt, and 4 cups water until completely smooth.\n2. Bring kadhi base to a boil while stirring continuously, then simmer 20 minutes on low.\n3. Mix pakora besan, sliced onion, ajwain, salt, and water into a thick batter.\n4. Pan fry or cook small pakoras in an appe pan until crisp and golden.\n5. Gently drop pakoras into simmering kadhi and cook 5 minutes more.\n6. Prepare tadka of oil, methi seeds, cumin seeds, and dried red chilies.\n7. Pour over kadhi right before serving with steamed rice.",
                "A day old slightly tangy curd gives kadhi its signature sweet and sour balance.",
                "Use an appe pan for pakoras to cut down oil while staying fluffy inside.",
                "210", "8", "24", "9", "3", "5", "460", "3", "220"));

        list.add(SampleRecipeSeeder.build(
                "Moong Dal Khichdi", "Mom", "Main Course", "Easy", 10, 20, 3,
                "Light Comfort Dinner", "sample_moong_dal_khichdi",
                "Pressure Cooker", "Vegetarian, Gluten Free, One Pot", "3 bowls",
                "1/2 cup Yellow Moong Dal\n1/2 cup Short grain rice or basmati\n4 cups Water\n1/2 tsp Turmeric powder\n1.5 tbsp Ghee\n1 tsp Cumin seeds\n1 pinch Hing\n1 small Carrot, finely diced\n1/4 cup Green peas\n1 inch Ginger, grated\nSalt to taste",
                "1. Rinse moong dal and rice together until water runs clear; soak 15 minutes.\n2. Heat ghee in a pressure cooker; crackle cumin seeds and hing.\n3. Add grated ginger, diced carrot, and green peas; saute 2 minutes.\n4. Add drained dal, rice, turmeric, salt, and 4 cups water.\n5. Close lid and cook for 3 whistles on medium flame.\n6. Let pressure release naturally, stir gently, and top with 1 tsp ghee.",
                "Using a 1:4 grain to water ratio keeps khichdi comforting and softly spoonable.",
                "Serve warm with cucumber raita, roasted papad, or mango pickle.",
                "230", "9", "36", "6", "4", "2", "290", "3", "240"));
    }

    private static void addPaneerAndSabzis(List<RecipeEntity> list) {
        list.add(SampleRecipeSeeder.build(
                "Home Style Palak Paneer", "Mom", "Main Course", "Easy", 15, 20, 4,
                "Weeknight Dinner", "sample_palak_paneer",
                "Pot, Blender, Kadai", "Vegetarian, Gluten Free, High Protein", "4 bowls",
                "250 g Fresh Spinach (Palak)\n200 g Paneer, cubed\n1.5 tbsp Oil or ghee\n1 tsp Cumin seeds\n1 medium Onion, chopped\n1 tbsp Ginger garlic paste\n1 large Tomato, chopped\n1 Green chili\n1/2 tsp Garam masala\n1/4 tsp Kasuri methi\nSalt to taste",
                "1. Blanch spinach leaves in boiling water for 2 minutes, then plunge into cold water.\n2. Blend spinach with green chili into a bright smooth puree.\n3. Heat oil in a kadai; splutter cumin seeds and saute onions for 4 minutes.\n4. Add ginger garlic paste and chopped tomato; cook 5 minutes until soft.\n5. Pour in spinach puree, salt, and simmer gently 5 minutes without covering tightly.\n6. Fold in paneer cubes, kasuri methi, and garam masala; simmer 3 minutes.",
                "Shocking blanched spinach in cold water keeps the gravy vibrant emerald green.",
                "Avoid boiling hard after adding paneer so cubes stay pillowy soft.",
                "240", "13", "10", "16", "5", "3", "460", "8", "165"));

        list.add(SampleRecipeSeeder.build(
                "Quick Paneer Bhurji", "Shashank", "Main Course", "Easy", 10, 12, 3,
                "High Protein Dinner", "sample_paneer_bhurji",
                "Kadai or Skillet", "Vegetarian, Gluten Free, High Protein", "3 servings",
                "250 g Fresh Paneer, crumbled\n1 tbsp Oil or ghee\n1 tsp Cumin seeds\n1 medium Onion, finely chopped\n1 small Capsicum, finely diced\n2 medium Tomatoes, chopped\n1 tsp Ginger garlic paste\n1/4 tsp Turmeric powder\n1/2 tsp Pav bhaji or garam masala\n1/2 tsp Red chili powder\nSalt to taste\n2 tbsp Coriander leaves",
                "1. Heat oil in a wide skillet and crackle cumin seeds.\n2. Saute onion and capsicum for 3 minutes until glossy.\n3. Add ginger garlic paste and tomatoes; cook 4 minutes until mushy.\n4. Stir in turmeric, chili powder, masala, and salt.\n5. Fold in crumbled paneer and cook gently on medium flame for 3 minutes.\n6. Finish with fresh coriander and serve hot with phulka or toast.",
                "Add 2 tbsp milk right after paneer if you love moist cafe style bhurji.",
                "Great stuffing for morning wraps and tiffin parathas too.",
                "275", "16", "9", "19", "2", "4", "430", "10", "135"));

        list.add(SampleRecipeSeeder.build(
                "Matar Paneer", "Dadi", "Main Course", "Easy", 15, 25, 4,
                "Family Dinner", "sample_matar_paneer",
                "Kadai", "Vegetarian, Gluten Free, High Protein", "4 bowls",
                "200 g Paneer, cubed\n1 cup Green peas (fresh or frozen)\n2 tbsp Oil or ghee\n1 tsp Cumin seeds\n1 large Onion, finely chopped\n1 tbsp Ginger garlic paste\n2 Tomatoes, pureed\n1 tsp Coriander powder\n1/2 tsp Turmeric powder\n1 tsp Kashmiri red chili powder\n1/2 tsp Garam masala\nSalt to taste",
                "1. Heat oil in a kadai and crackle cumin seeds.\n2. Saute onions for 5 minutes until golden; add ginger garlic paste.\n3. Stir in tomato puree and dry spices; cook 7 minutes until masala thickens.\n4. Add green peas and 1 cup warm water; cover and simmer 8 minutes.\n5. Gently fold in paneer cubes and garam masala; simmer 4 minutes.\n6. Garnish with fresh coriander and serve hot.",
                "Soak paneer cubes in warm salted water for 5 minutes before cooking for extra softness.",
                "Frozen peas cook quickly and stay bright green all year.",
                "255", "12", "15", "16", "4", "5", "450", "8", "175"));

        list.add(SampleRecipeSeeder.build(
                "Aloo Gobhi Dry Sabzi", "Mom", "Main Course", "Easy", 12, 20, 4,
                "Everyday Lunch", "sample_aloo_gobhi",
                "Kadai with Lid", "Vegetarian, Vegan, Gluten Free", "4 servings",
                "1 medium Cauliflower, cut into florets\n2 medium Potatoes, cubed\n2 tbsp Mustard oil or cooking oil\n1 tsp Cumin seeds\n1 inch Ginger, julienned\n1/2 tsp Turmeric powder\n1 tsp Coriander powder\n1/2 tsp Kashmiri chili powder\n1/2 tsp Amchur powder\n1/2 tsp Garam masala\nSalt to taste\n2 tbsp Coriander leaves",
                "1. Wash cauliflower florets well and pat completely dry.\n2. Heat oil in a heavy kadai; crackle cumin seeds and ginger.\n3. Toss in potatoes and cauliflower with turmeric and salt.\n4. Cook covered on medium low flame for 15 minutes, stirring gently every 4 minutes.\n5. Uncover, add coriander powder, chili powder, and crisp edges for 4 minutes.\n6. Finish with amchur, garam masala, and chopped coriander.",
                "Dry cauliflower thoroughly so florets roast cleanly instead of steaming mushy.",
                "Ideal dry sabzi for office tiffins alongside phulka and dal.",
                "165", "3", "21", "8", "4", "3", "320", "1", "160"));

        list.add(SampleRecipeSeeder.build(
                "Punjabi Jeera Aloo", "Mom", "Main Course", "Easy", 10, 15, 3,
                "Quick Tiffin", "sample_jeera_aloo",
                "Kadai or Nonstick Pan", "Vegetarian, Vegan, Gluten Free", "3 servings",
                "3 medium Boiled potatoes, cubed\n1.5 tbsp Ghee or oil\n1.5 tsp Cumin seeds\n1 pinch Hing\n1 Green chili, slit\n1/2 tsp Turmeric powder\n1 tsp Coriander powder\n1/2 tsp Roasted cumin powder\n1/2 tsp Amchur powder\nSalt to taste\n2 tbsp Coriander leaves",
                "1. Cool boiled potatoes completely before cubing so edges hold shape.\n2. Heat ghee in a pan and generously splutter cumin seeds and hing.\n3. Add green chili and turmeric; drop in potato cubes carefully.\n4. Toss gently over medium heat for 6 minutes until light golden crusts appear.\n5. Sprinkle coriander powder, roasted cumin, amchur, and salt.\n6. Cook 3 more minutes, toss with fresh coriander, and serve.",
                "Letting boiled potatoes rest in the fridge for 30 minutes prevents sticking.",
                "Works nicely for fasting days when rock salt replaces regular salt.",
                "175", "3", "25", "7", "3", "2", "310", "3", "150"));

        list.add(SampleRecipeSeeder.build(
                "Bhindi Masala", "Dadi", "Main Course", "Easy", 12, 18, 4,
                "Everyday Sabzi", "sample_bhindi_masala",
                "Wide Kadai", "Vegetarian, Vegan, Gluten Free, High Fiber", "4 servings",
                "400 g Fresh Okra (Bhindi)\n2 tbsp Oil\n1 tsp Cumin seeds\n1 medium Onion, thinly sliced\n1 medium Tomato, finely chopped\n1/2 tsp Turmeric powder\n1 tsp Coriander powder\n1/2 tsp Red chili powder\n1/2 tsp Amchur powder\nSalt to taste",
                "1. Rinse bhindi, wipe every pod dry with a kitchen towel, and slice into 1 inch pieces.\n2. Heat 1 tbsp oil in a wide kadai; saute bhindi 8 minutes on medium until no longer sticky.\n3. Transfer bhindi aside. Add remaining oil, cumin seeds, and sliced onions.\n4. Saute onions 4 minutes; add tomatoes and dry spices except amchur.\n5. Return bhindi, add salt and amchur, and toss gently 5 minutes on low flame.",
                "Never cover bhindi while frying and add salt only after the moisture dries out.",
                "Pairs cleanly with dal tadka and whole wheat phulka.",
                "135", "3", "12", "8", "5", "4", "340", "1", "145"));

        list.add(SampleRecipeSeeder.build(
                "Smoky Baingan Bharta", "Dadi", "Main Course", "Medium", 15, 25, 4,
                "Homestyle Dinner", "sample_baingan_bharta",
                "Direct Flame or Oven, Kadai", "Vegetarian, Vegan, Gluten Free", "4 servings",
                "1 large Eggplant (Bharta Baingan, ~500 g)\n2 cloves Garlic (inserted inside)\n2 tbsp Mustard oil\n1 tsp Cumin seeds\n1 large Onion, finely chopped\n2 Tomatoes, finely chopped\n1 Green chili, chopped\n1 tsp Ginger, minced\n1/2 tsp Turmeric powder\n1/2 tsp Red chili powder\nSalt to taste\n3 tbsp Coriander leaves",
                "1. Brush eggplant with a drop of oil, slit lightly to tuck in garlic cloves.\n2. Roast directly over gas flame (turning often) for 12 minutes until charred and collapsed.\n3. Cool 5 minutes, peel off burnt skin cleanly, and mash the smoky flesh.\n4. Heat mustard oil in a kadai until fragrant; add cumin, ginger, and onions.\n5. Cook onions 5 minutes, then stir in tomatoes, green chili, turmeric, and chili powder.\n6. Fold in mashed eggplant, salt, and cook 8 minutes until cohesive. Garnish generously.",
                "Mustard oil brings out the classic North Indian smoky earthiness.",
                "Serve warm with ghee brushed phulka or bajra roti.",
                "120", "2", "13", "7", "4", "6", "310", "1", "165"));

        list.add(SampleRecipeSeeder.build(
                "Lauki Chana Dal Sabzi", "Mom", "Main Course", "Easy", 15, 20, 4,
                "Light Weekday Meal", "sample_lauki_chana_dal",
                "Pressure Cooker", "Vegetarian, Vegan, Gluten Free, High Fiber", "4 bowls",
                "300 g Bottle Gourd (Lauki), peeled and cubed\n1/2 cup Chana Dal, soaked 30 min\n1.5 tbsp Oil or ghee\n1 tsp Cumin seeds\n1 pinch Hing\n1 medium Onion, chopped\n1 Tomato, chopped\n1/2 tsp Turmeric powder\n1 tsp Coriander powder\n1/2 tsp Garam masala\nSalt to taste\n2 tbsp Fresh coriander",
                "1. Heat oil in a pressure cooker; splutter cumin seeds and hing.\n2. Saute onion 4 minutes, add tomato, turmeric, and coriander powder.\n3. Toss in cubed lauki and soaked drained chana dal.\n4. Add 1.5 cups water and salt; pressure cook for 3 whistles.\n5. Release pressure naturally, simmer uncovered 3 minutes, finish with garam masala and coriander.",
                "Taste a raw corner of bottle gourd before chopping to confirm it is not bitter.",
                "Easy to digest, low calorie, and ideal for weekday lunches.",
                "155", "7", "21", "5", "6", "4", "285", "1", "185"));

        list.add(SampleRecipeSeeder.build(
                "Mixed Veg Sabzi", "Mom", "Main Course", "Easy", 15, 20, 4,
                "Everyday Thali", "sample_mix_veg",
                "Kadai", "Vegetarian, Vegan, Gluten Free", "4 servings",
                "1 cup Carrot & French beans, diced\n1 cup Cauliflower florets\n1/2 cup Green peas\n1 small Capsicum, cubed\n1 small Potato, cubed\n2 tbsp Oil\n1 tsp Cumin seeds\n1 Onion, finely chopped\n1 tbsp Ginger garlic paste\n2 Tomatoes, chopped\n1 tsp Kitchen king or garam masala\n1/2 tsp Turmeric powder\nSalt to taste",
                "1. Heat oil in a kadai; crackle cumin seeds and saute onions 4 minutes.\n2. Add ginger garlic paste, tomatoes, turmeric, and salt; cook 5 minutes.\n3. Add firmer vegetables first (potato, carrot, cauliflower) with a splash of water.\n4. Cover and cook 10 minutes until nearly tender.\n5. Stir in green peas, beans, and capsicum; cook uncovered 6 minutes.\n6. Sprinkle kitchen king masala, toss well, and garnish with coriander.",
                "Add capsicum in the final 5 minutes so it stays crisp and colorful.",
                "Easy clean out the fridge dish using any seasonal vegetables.",
                "150", "4", "18", "7", "5", "5", "325", "1", "170"));
    }

    private static void addBreadsRiceAndSouthIndian(List<RecipeEntity> list) {
        list.add(SampleRecipeSeeder.build(
                "Whole Wheat Phulka (Roti)", "Mom", "Main Course", "Easy", 15, 15, 4,
                "Daily Staple", "sample_phulka_roti",
                "Tawa, Tongs", "Vegetarian, Vegan", "8 phulkas (2 per serving)",
                "2 cups Whole wheat atta\n1 cup Warm water (as needed)\n1/4 tsp Salt (optional)\n1 tsp Ghee (optional for brushing)",
                "1. Mix atta and salt in a wide bowl; add warm water gradually to form a soft supple dough.\n2. Knead firmly for 5 minutes, cover with a damp cloth, and rest 15 minutes.\n3. Divide into 8 smooth balls and roll evenly into thin 6 inch circles.\n4. Place on a hot tawa for 20 seconds until tiny bubbles appear, then flip.\n5. Cook second side 35 seconds until light brown spots show.\n6. Lift onto direct medium flame with tongs so the phulka puffs completely.\n7. Tap off excess steam and optionally brush lightly with ghee.",
                "Resting the dough 15 minutes lets gluten relax so every roti puffs like a balloon.",
                "Keep stacked phulkas wrapped in a clean cotton cloth inside a casserole.",
                "180", "6", "34", "2", "5", "1", "95", "1", "75"));

        list.add(SampleRecipeSeeder.build(
                "Aloo Paratha", "Dadi", "Breakfast", "Medium", 20, 20, 4,
                "Sunday Breakfast & Tiffin", "sample_aloo_paratha",
                "Tawa", "Vegetarian", "4 parathas",
                "2 cups Whole wheat flour\n1 cup Warm water\n3 medium Potatoes, boiled and mashed\n1/2 tsp Ajwain (carom seeds)\n1 Green chili, finely minced\n1 tsp Amchur powder\n1/2 tsp Garam masala\n2 tbsp Fresh coriander, chopped\n2 tbsp Ghee for roasting\nSalt to taste",
                "1. Knead whole wheat flour with salt and warm water into a soft dough; rest 15 minutes.\n2. Mix cooled mashed potatoes with ajwain, chili, amchur, garam masala, coriander, and salt.\n3. Flatten a dough ball, tuck a generous scoop of filling inside, and seal tightly.\n4. Dust lightly with dry flour and roll smoothly into an even circle.\n5. Cook on a hot tawa, flipping once light golden spots form.\n6. Brush both sides with ghee, press gently with a spatula until crisp, and serve hot.",
                "Keep the potato mash completely cool and dry so the dough never tears.",
                "Top with homemade curd, cucumber raita, or mango pickle.",
                "290", "7", "46", "9", "5", "2", "330", "4", "130"));

        list.add(SampleRecipeSeeder.build(
                "Palak Paneer Paratha", "Mom", "Main Course", "Medium", 20, 20, 4,
                "Tiffin & Dinner", "sample_palak_paneer_paratha",
                "Tawa", "Vegetarian, High Protein", "4 parathas",
                "1.5 cups Whole wheat flour\n1 cup Blanched spinach puree\n150 g Paneer, finely crumbled\n1/2 tsp Ajwain\n1/2 tsp Roasted cumin powder\n1/2 tsp Garam masala\n1 Green chili, minced\n2 tbsp Ghee for roasting\nSalt to taste",
                "1. Knead wheat flour with spinach puree, ajwain, and salt into a smooth green dough; rest 10 minutes.\n2. Mix crumbled paneer with cumin powder, garam masala, green chili, and salt.\n3. Divide dough into 4 portions, stuff with paneer filling, and seal securely.\n4. Roll evenly with light dusting of flour.\n5. Roast on a hot tawa with ghee on both sides until crisp golden spots appear.",
                "Squeeze excess water from spinach puree before kneading so you need minimal extra flour.",
                "Wrap cooled parathas in parchment paper for clean lunchbox packing.",
                "315", "13", "39", "12", "5", "2", "360", "6", "145"));

        list.add(SampleRecipeSeeder.build(
                "Plain Tawa Paratha", "Mom", "Main Course", "Easy", 15, 15, 4,
                "Everyday Side", "sample_plain_paratha",
                "Tawa", "Vegetarian", "4 parathas",
                "2 cups Whole wheat atta\n1 cup Water\n1/4 tsp Ajwain\n1/4 tsp Salt\n2 tbsp Ghee for layering & roasting",
                "1. Knead atta, salt, ajwain, and water into a soft smooth dough; rest 15 minutes.\n2. Roll one ball into a small circle, brush with ghee, dust with flour, and fold into a triangle.\n3. Roll the triangle gently into a thin even flatbread.\n4. Cook on a hot tawa until golden spots form, brushing ghee lightly on both sides.",
                "Brushing ghee between folds gives crisp flaky layers without deep frying.",
                "Pairs effortlessly with dry sabzis, egg curry, or morning chai.",
                "245", "6", "35", "9", "5", "1", "160", "4", "95"));

        list.add(SampleRecipeSeeder.build(
                "Steamed Basmati Rice", "Mom", "Main Course", "Easy", 15, 15, 4,
                "Daily Staple", "sample_steamed_rice",
                "Pot with Lid or Rice Cooker", "Vegetarian, Vegan, Gluten Free", "4 bowls",
                "1 cup Aged Basmati rice\n2 cups Water\n1/4 tsp Salt (optional)\n1/2 tsp Ghee (optional)",
                "1. Rinse basmati rice gently 3 times until water runs mostly clear.\n2. Soak in clean water for 20 minutes, then drain completely.\n3. Bring 2 cups water and salt to a brisk boil in a heavy saucepan.\n4. Add drained rice and optional ghee; reduce heat to the lowest setting.\n5. Cover tightly and steam 12 minutes until grains are tender and water is absorbed.\n6. Rest covered 5 minutes off heat, then fluff gently with a fork.",
                "Always fluff steamed rice with a fork rather than a spoon so long grains stay intact.",
                "One cup dry rice yields about three generous cups cooked.",
                "185", "4", "40", "1", "1", "0", "80", "0", "155"));

        list.add(SampleRecipeSeeder.build(
                "Aromatic Jeera Rice", "Mom", "Main Course", "Easy", 15, 15, 4,
                "Weeknight Combo", "sample_jeera_rice",
                "Saucepan or Pressure Cooker", "Vegetarian, Gluten Free", "4 bowls",
                "1 cup Aged Basmati rice\n2 cups Water\n1.5 tbsp Ghee\n1.5 tsp Cumin seeds\n1 Bay leaf\n2 Green cardamom pods\n2 Cloves\nSalt to taste\n2 tbsp Fresh coriander",
                "1. Rinse basmati rice well and soak 20 minutes, then drain.\n2. Heat ghee in a heavy pot; crackle cumin seeds, bay leaf, cardamom, and cloves.\n3. Stir drained rice gently for 1 minute until lightly coated in aromatic ghee.\n4. Pour in 2 cups water and salt; bring to a boil.\n5. Cover tightly and simmer on low flame for 12 minutes.\n6. Rest 5 minutes, fluff gently, and scatter fresh coriander.",
                "Let cumin turn deep bronze before adding rice for unmistakable nutty fragrance.",
                "Classic companion for dal fry, rajma, chole, and paneer curries.",
                "225", "4", "39", "6", "1", "0", "240", "3", "160"));

        list.add(SampleRecipeSeeder.build(
                "Vegetable Pulao", "Dadi", "Main Course", "Easy", 15, 20, 4,
                "One Pot Lunch", "sample_veg_pulao",
                "Pressure Cooker or Pot", "Vegetarian, Gluten Free, One Pot", "4 bowls",
                "1 cup Basmati rice\n1.5 cups Mixed veggies (carrot, beans, peas, cauliflower)\n1 medium Onion, thinly sliced\n1.5 tbsp Ghee\n1 tsp Cumin seeds\n1 Bay leaf\n1 inch Cinnamon\n3 Cloves\n2 Green cardamom\n1 tbsp Ginger garlic paste\n2 cups Water\nSalt to taste",
                "1. Rinse and soak basmati rice 20 minutes; drain.\n2. Heat ghee in a heavy pot; fry whole spices and sliced onions for 5 minutes.\n3. Add ginger garlic paste and mixed veggies; saute 3 minutes.\n4. Fold in drained rice gently with salt and 2 cups warm water.\n5. Cover tightly and cook on low heat 14 minutes (or 1 whistle in cooker).\n6. Rest covered 5 minutes, fluff lightly, and serve with raita.",
                "Adding a few drops of lemon juice keeps every rice grain separate and bright.",
                "Pack cleanly for office lunchboxes with cucumber or boondi raita.",
                "255", "5", "44", "6", "3", "2", "310", "3", "195"));

        list.add(SampleRecipeSeeder.build(
                "South Indian Lemon Rice", "Nani", "Main Course", "Easy", 10, 12, 3,
                "Travel & Tiffin", "sample_lemon_rice",
                "Kadai or Pan", "Vegetarian, Vegan, Gluten Free", "3 bowls",
                "2 cups Cooked cooled rice\n1.5 tbsp Sesame or peanut oil\n1 tsp Mustard seeds\n1 tsp Chana dal\n1 tsp Urad dal\n2 tbsp Raw peanuts\n1 sprig Curry leaves\n2 Green chilies, slit\n1/2 tsp Turmeric powder\n2 tbsp Fresh lemon juice\nSalt to taste",
                "1. Spread cooked rice flat to cool completely with loose grains.\n2. Heat oil in a kadai; crackle mustard seeds.\n3. Fry peanuts, chana dal, and urad dal until golden crunch develops.\n4. Add curry leaves, green chilies, and turmeric; turn off flame after 20 seconds.\n5. Toss cooled rice and salt into the warm tempering.\n6. Drizzle fresh lemon juice off heat and mix gently.",
                "Always squeeze lemon juice off the stove so it stays bright and never turns bitter.",
                "Holds fresh for hours, making it a favorite train journey and lunchbox meal.",
                "245", "5", "38", "8", "2", "1", "295", "1", "175"));

        list.add(SampleRecipeSeeder.build(
                "Cooling Curd Rice", "Nani", "Main Course", "Easy", 5, 10, 3,
                "Summer Comfort", "sample_curd_rice",
                "Mixing Bowl, Tadka Pan", "Vegetarian, Gluten Free", "3 bowls",
                "1.5 cups Soft cooked rice\n1 cup Fresh thick curd\n1/4 cup Milk\n2 tbsp Grated carrot\n2 tbsp Pomegranate seeds (optional)\n1 tbsp Oil\n1/2 tsp Mustard seeds\n1/2 tsp Urad dal\n1 sprig Curry leaves\n1 Dried red chili\nSalt to taste",
                "1. Mash warm cooked rice gently with a spoon and let cool until lukewarm.\n2. Stir in curd, milk, salt, and grated carrot until creamy.\n3. Heat oil in a tadka pan; pop mustard seeds, urad dal, curry leaves, and red chili.\n4. Pour tempering over curd rice and mix well.\n5. Top with fresh pomegranate seeds and coriander.",
                "Mixing a splash of milk prevents curd rice from turning overly sour hours later.",
                "Refreshing gut friendly meal after spicy curries or hot afternoons.",
                "210", "6", "34", "6", "1", "4", "260", "3", "185"));

        list.add(SampleRecipeSeeder.build(
                "Soft Idli with Sambar", "Mom", "Breakfast", "Medium", 15, 20, 4,
                "Classic Breakfast", "sample_idli_sambar",
                "Idli Steamer, Pressure Cooker", "Vegetarian, Vegan, Gluten Free", "4 servings (12 idlis)",
                "3 cups Fermented idli batter\n1/2 cup Toor dal (for sambar)\n1 cup Mixed veggies (drumstick, carrot, onion)\n1 tbsp Sambar powder\n1 tbsp Tamarind pulp\n1 tsp Oil\n1/2 tsp Mustard seeds\n1 sprig Curry leaves\nSalt to taste",
                "1. Grease idli molds lightly and pour fermented batter 3/4 full.\n2. Steam covered for 10 to 12 minutes until a toothpick emerges clean.\n3. Meanwhile pressure cook toor dal with turmeric and veggies for 3 whistles.\n4. Add tamarind pulp, sambar powder, and salt; simmer 8 minutes.\n5. Temper mustard seeds and curry leaves in oil and pour over sambar.\n6. Serve warm fluffy idlis dipped in hot sambar with coconut chutney.",
                "Rest steamed idlis 2 minutes with lid open before scooping with a wet spoon.",
                "Natural fermentation boosts digestibility and light airy softness.",
                "265", "9", "49", "3", "6", "4", "410", "1", "260"));

        list.add(SampleRecipeSeeder.build(
                "Crispy Masala Dosa", "Mom", "Breakfast", "Medium", 15, 20, 4,
                "Weekend Breakfast", "sample_masala_dosa",
                "Cast Iron Tawa", "Vegetarian, Gluten Free", "4 dosas",
                "2 cups Fermented dosa batter\n3 Boiled potatoes, lightly mashed\n1 medium Onion, sliced\n1 tbsp Oil\n1/2 tsp Mustard seeds\n1 tsp Chana dal\n1/4 tsp Turmeric powder\n1 sprig Curry leaves\n2 tsp Ghee for crisping\nSalt to taste",
                "1. For filling, heat oil, crackle mustard seeds, chana dal, and curry leaves.\n2. Saute sliced onions 3 minutes, add turmeric, mashed potatoes, salt, and 2 tbsp water.\n3. Heat a flat tawa until hot, sprinkle water and wipe clean.\n4. Pour a ladle of batter in the center and swirl outward into a thin circle.\n5. Drizzle 1/2 tsp ghee along edges and cook until golden crisp.\n6. Spoon potato masala down the center, fold, and serve immediately.",
                "A light wipe of damp cloth drops tawa temperature just enough for effortless swirling.",
                "Serve hot with coconut chutney and sambar.",
                "310", "7", "52", "8", "5", "2", "440", "3", "210"));

        list.add(SampleRecipeSeeder.build(
                "Rava Upma", "Mom", "Breakfast", "Easy", 10, 15, 3,
                "Quick Weekday Breakfast", "sample_rava_upma",
                "Kadai", "Vegetarian", "3 bowls",
                "1 cup Sooji (rava / semolina)\n2.5 cups Hot water\n1.5 tbsp Ghee or oil\n1 tsp Mustard seeds\n1 tsp Urad dal\n1 tsp Chana dal\n8 Cashews (optional)\n1 sprig Curry leaves\n1 small Onion, chopped\n1/4 cup Green peas & carrot\n1 Green chili\n1 tbsp Lemon juice\nSalt to taste",
                "1. Dry roast sooji in a kadai on low flame for 4 minutes until fragrant; set aside.\n2. Heat ghee; crackle mustard seeds, dals, cashews, and curry leaves.\n3. Saute onion, green chili, carrot, and peas for 3 minutes.\n4. Pour 2.5 cups hot water and salt; bring to a rolling boil.\n5. Lower heat and pour roasted sooji in a slow stream while stirring steadily.\n6. Cover and steam 3 minutes, turn off heat, and fold in lemon juice and coriander.",
                "Using boiling water and pouring sooji slowly guarantees fluffy lump free upma.",
                "Great pairing alongside fresh coconut chutney or hot filter coffee.",
                "255", "6", "40", "8", "3", "2", "330", "3", "180"));
    }
}
