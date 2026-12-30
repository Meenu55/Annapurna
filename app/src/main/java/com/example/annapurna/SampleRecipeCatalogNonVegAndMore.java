// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.List;

/**
 * Curated everyday Indian egg, chicken, fish, prawn, mutton, beverage,
 * chutney, raita, papad, and festive sweet starter recipes.
 */
final class SampleRecipeCatalogNonVegAndMore {

    private SampleRecipeCatalogNonVegAndMore() {
    }

    static void addAll(List<RecipeEntity> list) {
        addEggDishes(list);
        addChickenFishAndMutton(list);
        addBeverages(list);
        addAccompanimentsAndSweets(list);
    }

    private static void addEggDishes(List<RecipeEntity> list) {
        list.add(SampleRecipeSeeder.build(
                "Classic Masala Omelette", "Mom", "Breakfast", "Easy", 5, 6, 1,
                "Quick Protein Breakfast", "sample_masala_omelette",
                "Nonstick Skillet", "Non Vegetarian, Egg, Gluten Free, High Protein", "1 omelette",
                "2 Large Eggs\n2 tbsp Finely chopped onion\n2 tbsp Finely chopped tomato\n1 Green chili, finely chopped\n1 tbsp Coriander leaves\n1/4 tsp Turmeric powder\n1/4 tsp Red chili powder\n1 tsp Butter or oil\nSalt to taste",
                "1. Whisk eggs with salt, turmeric, and chili powder until frothy.\n2. Fold in finely chopped onion, tomato, green chili, and coriander.\n3. Heat butter on a medium hot skillet.\n4. Pour egg mixture evenly and swirl gently so edges set cleanly.\n5. Cook 2 minutes until golden underneath, flip, and cook 1 minute more.\n6. Fold and serve hot with whole wheat toast or chai.",
                "Adding 1 tsp milk while whisking makes the masala omelette noticeably fluffier.",
                "Chop onions very finely so they turn tender inside the quick cook time.",
                "210", "13", "4", "16", "1", "2", "340", "6", "135"));

        list.add(SampleRecipeSeeder.build(
                "Spinach Cheese Omelette", "Shashank", "Breakfast", "Easy", 5, 7, 1,
                "Post Workout Breakfast", "sample_spinach_cheese_omelette",
                "Nonstick Skillet", "Non Vegetarian, Egg, Gluten Free, High Protein", "1 omelette",
                "2 Large Eggs\n1/2 cup Fresh baby spinach, chopped\n25 g Grated cheddar or mozzarella\n1/4 tsp Black pepper\n1 pinch Garlic powder\n1 tsp Olive oil or butter\nSalt to taste",
                "1. Heat oil in a skillet and wilt chopped spinach for 60 seconds.\n2. Whisk eggs with salt, black pepper, and garlic powder until airy.\n3. Pour whisked eggs directly over the wilted spinach.\n4. Cook gently on medium low flame for 2 minutes until almost set.\n5. Sprinkle grated cheese across one half, fold over, cover 45 seconds, and serve.",
                "Keep the heat gentle so the cheese melts before the bottom browns too dark.",
                "Packs easily between two toasted sourdough slices for a quick meal.",
                "265", "18", "3", "20", "1", "1", "410", "9", "145"));

        list.add(SampleRecipeSeeder.build(
                "Home Style Egg Curry (Anda Curry)", "Dadi", "Main Course", "Easy", 15, 22, 4,
                "Weeknight Non Veg", "sample_egg_curry",
                "Saucepan, Kadai", "Non Vegetarian, Egg, Gluten Free, High Protein", "4 bowls (8 eggs)",
                "8 Boiled eggs, peeled\n2 tbsp Mustard oil or cooking oil\n1 tsp Cumin seeds\n1 Bay leaf\n2 medium Onions, finely chopped\n1 tbsp Ginger garlic paste\n2 large Tomatoes, pureed\n1/2 tsp Turmeric powder\n1 tsp Kashmiri chili powder\n1 tsp Coriander powder\n1/2 tsp Garam masala\nSalt to taste",
                "1. Prick peeled boiled eggs lightly with a fork and toss with a pinch of turmeric and chili.\n2. Shallow fry eggs in 1 tbsp oil for 2 minutes until lightly blistered; remove.\n3. In the same kadai, crackle cumin seeds and bay leaf.\n4. Brown onions for 6 minutes, then saute ginger garlic paste and tomato puree.\n5. Cook spices 6 minutes until oil releases; add 1.5 cups warm water and salt.\n6. Simmer gravy 8 minutes, nestle eggs in, finish with garam masala and coriander.",
                "Making shallow slits prevents boiled eggs from popping in oil and invites masala inside.",
                "Served over steamed rice or with hot phulkas for an easy family dinner.",
                "260", "15", "9", "18", "2", "4", "420", "5", "200"));

        list.add(SampleRecipeSeeder.build(
                "Street Style Egg Bhurji", "Shashank", "Breakfast", "Easy", 8, 10, 2,
                "Quick Dinner or Breakfast", "sample_egg_bhurji",
                "Skillet", "Non Vegetarian, Egg, Gluten Free, High Protein", "2 servings",
                "4 Large Eggs\n1 tbsp Butter or oil\n1/2 tsp Cumin seeds\n1 medium Onion, finely chopped\n1 Tomato, finely chopped\n1 Green chili, minced\n1/2 tsp Ginger garlic paste\n1/4 tsp Turmeric powder\n1/2 tsp Pav bhaji masala\nSalt to taste\n2 tbsp Coriander leaves",
                "1. Heat butter in a skillet; crackle cumin seeds and saute onions 3 minutes.\n2. Add ginger garlic paste, green chili, and tomatoes; cook 3 minutes until soft.\n3. Stir in turmeric, pav bhaji masala, and salt.\n4. Crack eggs straight into the masala and scramble slowly with a spatula.\n5. Pull off heat while slightly glossy and top with plenty of coriander.",
                "Remove from heat 30 seconds early; residual pan warmth finishes the eggs silky.",
                "Enjoy with toasted pav, phulka, or plain tawa paratha.",
                "245", "14", "6", "18", "1", "3", "390", "7", "155"));

        list.add(SampleRecipeSeeder.build(
                "Egg Fried Rice", "Shashank", "Main Course", "Easy", 10, 12, 3,
                "Busy Weeknight", "sample_egg_fried_rice",
                "Wok or Large Kadai", "Non Vegetarian, Egg, High Protein", "3 bowls",
                "3 cups Day old cooked rice\n3 Large Eggs, beaten\n1.5 tbsp Neutral oil\n4 cloves Garlic, minced\n1/2 cup Carrot & spring onion, finely diced\n1/4 cup Green peas\n1 tbsp Soy sauce\n1/2 tsp Black pepper\n1/2 tsp Vinegar\nSalt to taste",
                "1. Heat 1/2 tbsp oil in a hot wok; softly scramble beaten eggs and remove.\n2. Heat remaining oil; flash fry minced garlic, carrots, and peas for 2 minutes.\n3. Toss in chilled rice grains on high heat for 3 minutes until steaming hot.\n4. Return scrambled eggs; drizzle soy sauce, vinegar, pepper, and salt.\n5. Toss vigorously for 1 minute and finish with chopped spring onion greens.",
                "Cold day old rice separates cleanly without turning mushy in a hot wok.",
                "Add a pinch of toasted sesame oil at the end for subtle aroma.",
                "290", "11", "41", "9", "2", "2", "490", "2", "210"));
    }

    private static void addChickenFishAndMutton(List<RecipeEntity> list) {
        list.add(SampleRecipeSeeder.build(
                "Home Style Chicken Curry", "Mom", "Main Course", "Medium", 20, 35, 4,
                "Sunday Family Lunch", "sample_chicken_curry",
                "Kadai or Pressure Cooker", "Non Vegetarian, Gluten Free, High Protein", "4 bowls",
                "600 g Bone in chicken pieces\n1/2 cup Curd (whisked)\n2 tbsp Mustard oil or cooking oil\n1 Bay leaf\n2 Green cardamom\n1 inch Cinnamon\n2 large Onions, finely sliced\n1.5 tbsp Ginger garlic paste\n2 Tomatoes, pureed\n1 tsp Kashmiri chili powder\n1.5 tsp Coriander powder\n1/2 tsp Turmeric powder\n1 tsp Garam masala\nSalt to taste",
                "1. Marinate chicken with curd, turmeric, 1/2 tsp chili powder, and salt for 20 minutes.\n2. Heat oil in a heavy kadai; fry bay leaf, cardamom, and cinnamon.\n3. Brown sliced onions slowly for 10 minutes until rich amber.\n4. Saute ginger garlic paste and tomato puree with coriander and chili powders.\n5. Add marinated chicken; sear 6 minutes on medium high heat.\n6. Pour 1.5 cups warm water, cover, and simmer 20 minutes until tender.\n7. Finish with garam masala and fresh coriander.",
                "Browning onions patiently is the secret to glossy deep home style tari.",
                "Tastes great with steamed basmati rice or soft wheat phulkas.",
                "305", "27", "8", "18", "2", "3", "490", "5", "210"));

        list.add(SampleRecipeSeeder.build(
                "Classic Butter Chicken", "Shashank", "Main Course", "Medium", 30, 30, 4,
                "Celebration Dinner", "sample_butter_chicken",
                "Skillet, Blender, Kadai", "Non Vegetarian, Gluten Free, High Protein", "4 bowls",
                "500 g Boneless chicken thighs, cubed\n1/2 cup Curd\n1 tbsp Ginger garlic paste\n1 tsp Kashmiri chili powder\n2 tbsp Butter\n1 tbsp Oil\n3 large Tomatoes, chopped\n12 Cashew nuts\n1 tsp Kasuri methi\n1/2 tsp Garam masala\n3 tbsp Fresh cream\n1 tsp Sugar or honey\nSalt to taste",
                "1. Marinate chicken in curd, ginger garlic paste, chili powder, and salt for 30 minutes.\n2. Sear chicken on a hot oiled skillet until lightly charred; set aside.\n3. Simmer tomatoes, cashews, 1 tbsp butter, and 1/2 cup water for 12 minutes.\n4. Cool briefly and blend into a silky smooth orange puree.\n5. Strain puree back into kadai with remaining butter, garam masala, and honey.\n6. Fold in seared chicken, simmer 8 minutes, finish with kasuri methi and cream.",
                "Using chicken thighs keeps every bite juicy inside the silky tomato gravy.",
                "Swap heavy cream with whisked milk for a lighter weeknight version.",
                "340", "26", "11", "21", "2", "5", "510", "9", "200"));

        list.add(SampleRecipeSeeder.build(
                "Chicken Dum Biryani", "Dadi", "Main Course", "Hard", 40, 45, 5,
                "Festive Weekend", "sample_chicken_biryani",
                "Heavy Bottom Handi", "Non Vegetarian, Gluten Free, High Protein", "5 plates",
                "600 g Bone in chicken\n2 cups Aged Basmati rice\n1 cup Thick curd\n2 large Onions, thinly sliced and browned\n1.5 tbsp Ginger garlic paste\n1.5 tsp Biryani masala\n1/2 cup Mint & coriander leaves\n2 tbsp Ghee\n1 pinch Saffron soaked in 3 tbsp warm milk\nWhole spices (bay leaf, cardamom, cloves, star anise)\nSalt to taste",
                "1. Marinate chicken with curd, ginger garlic paste, biryani masala, half the browned onions, herbs, and salt for 40 minutes.\n2. Parboil soaked rice in salted water with whole spices until 75% cooked; drain.\n3. Layer marinated chicken inside a heavy ghee greased handi.\n4. Spread parboiled rice evenly over chicken; top with remaining onions, mint, ghee, and saffron milk.\n5. Seal tightly with lid and dough (or foil), cook 5 minutes medium then 22 minutes lowest flame.\n6. Rest off heat 10 minutes before gently scooping from the bottom up.",
                "Stop boiling the rice while the center still has a tiny chalky snap so dum cooking finishes it fluffy.",
                "Pair with cool cucumber raita or boondi raita.",
                "395", "22", "47", "13", "3", "3", "560", "5", "270"));

        list.add(SampleRecipeSeeder.build(
                "Pepper Chicken Dry Fry", "Shashank", "Main Course", "Easy", 15, 20, 4,
                "Protein Packed Side", "sample_pepper_chicken",
                "Kadai or Cast Iron Pan", "Non Vegetarian, Gluten Free, High Protein", "4 servings",
                "500 g Boneless chicken bites\n1.5 tbsp Oil\n1 tsp Fennel seeds\n1 sprig Curry leaves\n1 large Onion, sliced\n1 tbsp Ginger garlic paste\n1.5 tsp Freshly cracked black pepper\n1 tsp Coriander powder\n1/2 tsp Turmeric powder\n1 tbsp Lemon juice\nSalt to taste",
                "1. Toss chicken with turmeric, salt, and half the ginger garlic paste.\n2. Heat oil in a heavy pan; crackle fennel seeds and curry leaves.\n3. Saute onions 5 minutes until edges caramelize.\n4. Add remaining ginger garlic paste and seared chicken; stir fry 10 minutes.\n5. Sprinkle coriander powder and freshly crushed black pepper; roast 5 minutes dry.\n6. Turn off heat and squeeze fresh lemon juice over glossy dark pieces.",
                "Coarsely cracking whole peppercorns fresh beats pre ground dust every single time.",
                "Wonderful starter or accompaniment with curd rice and rasam.",
                "255", "29", "6", "12", "1", "2", "420", "3", "140"));

        list.add(SampleRecipeSeeder.build(
                "Palak Chicken", "Mom", "Main Course", "Easy", 20, 28, 4,
                "Iron Rich Dinner", "sample_palak_chicken",
                "Pot, Blender, Kadai", "Non Vegetarian, Gluten Free, High Protein", "4 bowls",
                "500 g Chicken pieces\n250 g Fresh spinach (blanched & pureed)\n1.5 tbsp Oil or ghee\n1 tsp Cumin seeds\n1 large Onion, finely chopped\n1 tbsp Ginger garlic paste\n1 large Tomato, chopped\n1 tsp Coriander powder\n1/2 tsp Garam masala\n1 pinch Kasuri methi\nSalt to taste",
                "1. Blanch spinach 2 minutes, cool in cold water, and blend smoothly.\n2. Heat oil; crackle cumin seeds and brown onions for 5 minutes.\n3. Saute ginger garlic paste, tomato, coriander powder, and salt.\n4. Add chicken and sear 6 minutes; cover and simmer 12 minutes with a splash of water.\n5. Fold in spinach puree, kasuri methi, and garam masala; simmer 6 minutes gently.",
                "Combines lean high protein chicken with nutrient dense greens in one bowl.",
                "Serve with whole wheat phulkas or steamed basmati rice.",
                "265", "28", "7", "14", "3", "2", "465", "4", "195"));

        list.add(SampleRecipeSeeder.build(
                "Chicken Keema Matar", "Dadi", "Main Course", "Easy", 15, 25, 4,
                "Tiffin & Family Dinner", "sample_chicken_keema",
                "Kadai", "Non Vegetarian, Gluten Free, High Protein", "4 servings",
                "450 g Minced chicken (keema)\n3/4 cup Green peas\n2 tbsp Oil\n1 tsp Cumin seeds\n1 Bay leaf\n2 medium Onions, finely chopped\n1 tbsp Ginger garlic paste\n2 Tomatoes, finely chopped\n1 tsp Coriander powder\n1 tsp Kashmiri chili powder\n1/2 tsp Turmeric powder\n1/2 tsp Garam masala\nSalt to taste",
                "1. Heat oil in a kadai; crackle cumin seeds and bay leaf.\n2. Saute onions for 6 minutes until golden; add ginger garlic paste.\n3. Add chicken mince and break clumps on high flame for 5 minutes until pale.\n4. Stir in tomatoes and dry spices; cook 7 minutes until masala coats the mince.\n5. Toss in green peas and 1/2 cup warm water; cover and simmer 10 minutes.\n6. Finish with garam masala, ginger juliennes, and fresh coriander.",
                "Breaking mince right away with a wooden masher keeps every spoonful fine and even.",
                "Tuck leftovers inside buttered pav or crispy tawa paratha.",
                "285", "26", "9", "16", "3", "3", "445", "4", "175"));

        list.add(SampleRecipeSeeder.build(
                "Home Style Rohu Fish Curry", "Mom", "Main Course", "Medium", 15, 25, 4,
                "Traditional Fish Lunch", "sample_rohu_fish_curry",
                "Heavy Kadai", "Non Vegetarian, Fish, Gluten Free, High Protein", "4 bowls",
                "500 g Rohu fish steaks\n2 tbsp Mustard oil\n1/2 tsp Nigella seeds (kalonji)\n1 medium Onion, ground or finely grated\n1 tsp Ginger paste\n2 Tomatoes, finely chopped\n1 medium Potato, wedged (optional)\n1 tsp Turmeric powder\n1 tsp Kashmiri chili powder\n1 tsp Cumin powder\n2 Green chilies, slit\nSalt to taste",
                "1. Rub fish steaks with 1/2 tsp turmeric and salt; rest 10 minutes.\n2. Heat mustard oil until lightly smoking, shallow fry fish 2 minutes per side; set aside.\n3. In the same oil, crackle kalonji seeds and golden brown potato wedges if using.\n4. Saute onion, ginger, tomatoes, turmeric, cumin, and chili powder for 6 minutes.\n5. Pour 2 cups warm water and bring to a gentle simmer for 6 minutes.\n6. Slip fried fish pieces into the gravy, add slit green chilies, and simmer 5 minutes.",
                "Gently swirl the kadai instead of stirring heavily so tender fish steaks never break.",
                "Naturally light Omega 3 rich curry served over hot steamed rice.",
                "235", "22", "8", "12", "2", "2", "395", "2", "190"));

        list.add(SampleRecipeSeeder.build(
                "Goan Coconut Fish Curry", "Nani", "Main Course", "Medium", 15, 20, 4,
                "Coastal Comfort", "sample_goan_fish_curry",
                "Blender, Earthen Pot or Kadai", "Non Vegetarian, Fish, Gluten Free, High Protein", "4 bowls",
                "500 g Firm white fish (surmai or kingfish)\n1 cup Fresh grated coconut\n4 Dried Kashmiri red chilies\n1 tsp Coriander seeds\n1/2 tsp Cumin seeds\n4 cloves Garlic\n1/2 tsp Turmeric powder\n1 tbsp Tamarind pulp\n1 small Onion, chopped\n1 tbsp Coconut oil\nSalt to taste",
                "1. Rub fish with turmeric and salt for 10 minutes.\n2. Blend coconut, chilies, coriander seeds, cumin, garlic, turmeric, and 1/2 cup water into a smooth paste.\n3. Heat coconut oil; soften chopped onion for 3 minutes.\n4. Pour blended masala paste and 1.5 cups water; simmer gently 6 minutes.\n5. Stir in tamarind pulp and salt.\n6. Slide fish pieces gently into the curry and poach 7 minutes until flaky.",
                "Avoid hard boiling after adding coconut paste so the gravy stays velvety and never splits.",
                "Best savored with steamed rice or plain neer dosa.",
                "270", "23", "9", "16", "3", "2", "410", "9", "195"));

        list.add(SampleRecipeSeeder.build(
                "Crispy Tawa Fish Fry", "Shashank", "Main Course", "Easy", 20, 12, 3,
                "Weekend Coastal Side", "sample_tawa_fish_fry",
                "Cast Iron Tawa", "Non Vegetarian, Fish, High Protein", "3 servings",
                "400 g Fish fillets or steaks (bangda, surmai, or tilapia)\n1 tbsp Ginger garlic paste\n1.5 tsp Kashmiri red chili powder\n1/2 tsp Turmeric powder\n1 tsp Coriander powder\n1 tbsp Lemon juice\n2 tbsp Fine rava (semolina) + 1 tbsp rice flour\n2 tbsp Oil for tawa frying\nSalt to taste",
                "1. Mix ginger garlic paste, chili, turmeric, coriander, lemon juice, and salt.\n2. Coat fish steaks thoroughly on all sides and marinate 20 minutes.\n3. Mix rava and rice flour on a flat plate; press marinated fish gently to coat.\n4. Heat 2 tbsp oil on a flat tawa over medium heat.\n5. Shallow fry 4 minutes per side until crisp golden crust forms and flesh flakes easily.\n6. Serve immediately with sliced onion and lime wedges.",
                "Blending rice flour with fine rava keeps the golden coating crunchy even after resting.",
                "Great alongside dal rice or masala chaas.",
                "245", "24", "10", "12", "1", "1", "385", "2", "140"));

        list.add(SampleRecipeSeeder.build(
                "Masala Prawn Curry", "Nani", "Main Course", "Easy", 15, 18, 4,
                "Coastal Dinner", "sample_prawn_curry",
                "Kadai", "Non Vegetarian, Seafood, Gluten Free, High Protein", "4 bowls",
                "400 g Cleaned deveined prawns\n1.5 tbsp Coconut oil or cooking oil\n1 tsp Mustard seeds\n1 sprig Curry leaves\n1 large Onion, finely chopped\n1 tbsp Ginger garlic paste\n2 Tomatoes, finely chopped\n1/2 tsp Turmeric powder\n1 tsp Kashmiri chili powder\n1 tsp Coriander powder\n3/4 cup Thin coconut milk\nSalt to taste",
                "1. Toss prawns lightly with a pinch of turmeric and salt.\n2. Heat oil; crackle mustard seeds and curry leaves.\n3. Saute onions 5 minutes, then cook ginger garlic paste and tomatoes.\n4. Add turmeric, chili, and coriander powders; cook 4 minutes.\n5. Pour coconut milk and bring to a gentle simmer.\n6. Slip in prawns and cook just 4 to 5 minutes until curled and pink; turn off heat.",
                "Never overcook prawns past 5 minutes or they turn rubbery instead of juicy.",
                "Serve fresh over warm steamed basmati rice.",
                "215", "20", "7", "12", "2", "3", "430", "7", "165"));

        list.add(SampleRecipeSeeder.build(
                "Home Style Mutton Curry", "Dadi", "Main Course", "Hard", 30, 50, 4,
                "Sunday Special Feast", "sample_mutton_curry",
                "Pressure Cooker", "Non Vegetarian, Gluten Free, High Protein", "4 bowls",
                "600 g Bone in goat mutton pieces\n1/2 cup Curd\n2.5 tbsp Mustard oil\n1 Bay leaf\n1 Black cardamom\n2 Green cardamom\n1 inch Cinnamon\n3 medium Onions, thinly sliced\n1.5 tbsp Ginger garlic paste\n2 Tomatoes, chopped\n1.5 tsp Coriander powder\n1 tsp Kashmiri chili powder\n1/2 tsp Turmeric powder\n1 tsp Meat or garam masala\nSalt to taste",
                "1. Marinate mutton with curd, ginger garlic paste, turmeric, and salt for 30 minutes.\n2. Heat mustard oil in a pressure cooker; crackle whole spices.\n3. Slowly brown sliced onions for 12 minutes until deep golden.\n4. Add marinated mutton and sear well on medium heat for 10 minutes.\n5. Stir in tomatoes, coriander, and chili powder; cook 6 minutes until oil shines.\n6. Pour 2 cups hot water, lock lid, and cook 5 to 6 whistles (then 10 minutes low).\n7. Let pressure release naturally, finish with garam masala and fresh coriander.",
                "Searing mutton patiently until dry releases deep bone broth aroma inside the pressure cooker.",
                "Even more flavorful the following afternoon served with plain paratha or steamed rice.",
                "335", "27", "8", "22", "2", "3", "495", "8", "210"));
    }

    private static void addBeverages(List<RecipeEntity> list) {
        list.add(SampleRecipeSeeder.build(
                "Kadak Masala Chai", "Mom", "Beverages", "Easy", 5, 10, 2,
                "Morning & Rainy Evenings", "sample_masala_chai",
                "Saucepan, Fine Sieve", "Vegetarian, Gluten Free", "2 cups",
                "1 cup Water\n1 cup Whole milk\n2 tsp Assam loose black tea leaves\n2 tsp Sugar (or to taste)\n1 inch Fresh ginger, crushed\n2 Green cardamom pods, lightly crushed\n1 small Cinnamon stick",
                "1. Bring 1 cup water to a rolling boil with crushed ginger, cardamom, and cinnamon.\n2. Simmer spiced water 2 minutes so aromatics infuse fully.\n3. Add tea leaves and sugar; boil 2 minutes until deep amber.\n4. Pour 1 cup milk and bring to a gentle rise twice while whisking with a ladle.\n5. Strain through a fine sieve into warm cups and serve right away.",
                "Always crush fresh ginger and cardamom just before boiling instead of using old powder.",
                "Cut sugar by half when serving alongside besan ladoo or sweet biscuits.",
                "95", "3", "13", "3", "0", "11", "40", "2", "180"));

        list.add(SampleRecipeSeeder.build(
                "Adrak Elaichi Chai", "Dadi", "Beverages", "Easy", 3, 8, 2,
                "Everyday Morning Tea", "sample_adrak_chai",
                "Saucepan, Fine Sieve", "Vegetarian, Gluten Free", "2 cups",
                "1 cup Water\n1 cup Milk\n2 tsp Black tea leaves\n2 tsp Sugar\n1.5 inch Fresh ginger, grated\n2 Green cardamom pods, crushed",
                "1. Boil water with freshly grated ginger and crushed cardamom for 3 minutes.\n2. Add black tea leaves and sugar; simmer 2 minutes.\n3. Add milk and simmer gently 3 minutes until rich biscuit color appears.\n4. Strain hot into cups and enjoy immediately.",
                "Grating ginger finely extracts warmer soothing spice in less time than slicing.",
                "Classic soothing cup for cool mornings or tired evenings.",
                "90", "3", "12", "3", "0", "10", "38", "2", "175"));

        list.add(SampleRecipeSeeder.build(
                "South Indian Filter Coffee", "Nani", "Beverages", "Easy", 15, 5, 2,
                "Morning Ritual", "sample_filter_coffee",
                "Stainless Coffee Filter", "Vegetarian, Gluten Free", "2 dabarah cups",
                "2 tbsp Filter coffee powder (80:20 coffee chicory blend)\n1/2 cup Boiling water\n1 cup Whole milk, boiled\n2 tsp Sugar (or to taste)",
                "1. Pack coffee powder lightly into the upper chamber of a steel filter.\n2. Pour boiling water steadily, cover, and wait 15 minutes for thick decoction to drip.\n3. Warm steel tumbler and dabarah; add 2 to 3 tbsp strong decoction and sugar.\n4. Pour steaming frothy milk in a high arc between tumbler and dabarah twice.\n5. Serve instantly with creamy foam crowning the rim.",
                "Do not tamp the coffee powder too hard or the decoction takes far too long to drip.",
                "Pairs effortlessly with crisp masala dosa or hot rava upma.",
                "85", "3", "11", "3", "0", "9", "36", "2", "150"));

        list.add(SampleRecipeSeeder.build(
                "Classic Cold Coffee", "Shashank", "Beverages", "Easy", 5, 2, 2,
                "Summer Refreshment", "sample_cold_coffee",
                "Blender", "Vegetarian, Gluten Free", "2 tall glasses",
                "2 cups Chilled whole milk\n2 tsp Instant coffee powder\n2 tbsp Warm water\n2 tbsp Sugar\n6 Ice cubes\n1 pinch Cocoa powder for dusting",
                "1. Dissolve instant coffee and sugar cleanly in 2 tbsp warm water.\n2. Pour chilled milk, coffee mix, and ice cubes into a blender.\n3. Blend on high speed for 45 seconds until thick velvety foam rises.\n4. Pour into chilled glasses and dust lightly with cocoa powder.",
                "Pre dissolving coffee in warm water keeps cafe style smooth flavor with zero bitterness.",
                "Add a scoop of homemade frozen milk cubes for extra creaminess.",
                "160", "6", "22", "5", "0", "20", "75", "3", "260"));

        list.add(SampleRecipeSeeder.build(
                "Sweet Punjabi Lassi", "Dadi", "Beverages", "Easy", 5, 0, 2,
                "Hot Afternoon Cooler", "sample_sweet_lassi",
                "Hand Whisk (Madhani) or Blender", "Vegetarian, Gluten Free", "2 tall glasses",
                "2 cups Fresh thick chilled curd\n1/2 cup Cold water or milk\n3 tbsp Sugar\n1/4 tsp Green cardamom powder\n4 Ice cubes\n1 tbsp Chopped pistachios (optional)",
                "1. Whisk chilled curd vigorously with sugar and cardamom powder until silky smooth.\n2. Stream in cold water or milk and ice cubes; whip briefly until frothy.\n3. Pour into tall glasses and garnish with crushed pistachios.",
                "Hand whisking with a traditional madhani gives thick bubbly texture without thinning.",
                "Refreshing counterbalance after chole, parathas, or biryani.",
                "215", "7", "28", "8", "0", "26", "85", "5", "250"));

        list.add(SampleRecipeSeeder.build(
                "Masala Chaas (Spiced Buttermilk)", "Mom", "Beverages", "Easy", 5, 0, 2,
                "Post Meal Digestif", "sample_masala_chaas",
                "Whisk or Blender", "Vegetarian, Gluten Free, Low Calorie", "2 tall glasses",
                "1 cup Fresh curd\n2 cups Chilled water\n1/2 tsp Roasted cumin powder\n1/4 tsp Black salt (kala namak)\n1/4 tsp Regular salt\n1 tbsp Finely chopped mint & coriander\n1/2 inch Ginger, grated",
                "1. Whisk curd smoothly before adding water so zero lumps remain.\n2. Blend in chilled water, roasted cumin, black salt, salt, ginger, and fresh herbs.\n3. Chill 5 minutes and serve garnished with mint leaves and a pinch of cumin.",
                "Roasted cumin powder and black salt instantly give authentic dhaba chaas aroma.",
                "Hydrating low calorie cooler ideal after lunch in warm weather.",
                "48", "3", "5", "2", "0", "4", "340", "1", "260"));

        list.add(SampleRecipeSeeder.build(
                "Shikanji (Nimbu Paani)", "Shashank", "Beverages", "Easy", 5, 0, 2,
                "Instant Hydration", "sample_shikanji",
                "Pitcher and Spoon", "Vegetarian, Vegan, Gluten Free", "2 glasses",
                "2 cups Chilled water\n3 tbsp Fresh lemon juice\n2 tbsp Sugar (or honey)\n1/4 tsp Black salt\n1/4 tsp Roasted cumin powder\n1 pinch Chaat masala\n6 Fresh mint leaves, lightly muddled\nIce cubes",
                "1. Dissolve sugar and black salt cleanly in a splash of water.\n2. Add fresh lemon juice, roasted cumin, chaat masala, and muddled mint.\n3. Top with chilled water and plenty of ice cubes; stir briskly and serve.",
                "Lightly pressing mint leaves without shredding releases sweet essential oils.",
                "Swap sugar with stevia or reduce to taste for an electrolyte refresher.",
                "65", "0", "16", "0", "0", "15", "210", "0", "250"));

        list.add(SampleRecipeSeeder.build(
                "Haldi Doodh (Turmeric Milk)", "Dadi", "Beverages", "Easy", 2, 7, 1,
                "Bedtime Wellness", "sample_haldi_doodh",
                "Small Saucepan", "Vegetarian, Gluten Free", "1 warm mug",
                "1 cup Whole milk (or toned milk)\n1/2 tsp Turmeric powder\n1 pinch Freshly cracked black pepper\n1/4 tsp Grated fresh ginger\n1/4 tsp Cinnamon powder\n1 tsp Jaggery powder or honey",
                "1. Gently heat milk with turmeric, black pepper, ginger, and cinnamon.\n2. Simmer on low flame for 4 minutes so spices meld cleanly.\n3. Remove from heat, cool slightly if using honey, and stir in sweetener.\n4. Pour warm into a mug and sip slowly.",
                "Always pair turmeric with a tiny pinch of black pepper to aid absorption.",
                "Classic soothing night drink during changing seasons.",
                "145", "7", "15", "6", "0", "14", "90", "4", "240"));
    }

    private static void addAccompanimentsAndSweets(List<RecipeEntity> list) {
        list.add(SampleRecipeSeeder.build(
                "Mint Coriander Chutney", "Mom", "Side Dish", "Easy", 10, 0, 6,
                "Daily Pairing", "sample_mint_chutney",
                "Mixer Grinder", "Vegetarian, Vegan, Gluten Free", "6 servings (1 small jar)",
                "1 cup Fresh coriander leaves with tender stems\n1/2 cup Fresh mint leaves\n2 Green chilies\n1/2 inch Fresh ginger\n2 tbsp Fresh lemon juice\n1 tbsp Roasted chana dal (dalia)\n1/2 tsp Cumin powder\n1/4 tsp Black salt\nSalt to taste\n2 Ice cubes",
                "1. Rinse coriander and mint thoroughly to remove grit.\n2. Add herbs, green chilies, ginger, roasted chana dal, spices, lemon juice, and ice cubes to a grinder.\n3. Blend into a bright vibrant paste using minimal cold water.\n4. Store in a clean glass jar refrigerated for up to 4 days.",
                "Blending with ice cubes keeps the chutney neon green instead of turning dark olive.",
                "Essential match for parathas, sandwiches, pakoras, and tikkis.",
                "25", "1", "4", "0", "1", "1", "185", "0", "25"));

        list.add(SampleRecipeSeeder.build(
                "Coconut Chutney", "Nani", "Side Dish", "Easy", 10, 3, 6,
                "South Indian Pairing", "sample_coconut_chutney",
                "Mixer Grinder, Tadka Pan", "Vegetarian, Vegan, Gluten Free", "6 servings",
                "1 cup Fresh grated coconut\n2 tbsp Roasted chana dal\n1 Green chili\n1/2 inch Ginger\n1/4 cup Water\n1 tsp Coconut oil\n1/2 tsp Mustard seeds\n1/2 tsp Urad dal\n1 sprig Curry leaves\nSalt to taste",
                "1. Blend grated coconut, roasted chana dal, green chili, ginger, salt, and water until creamy.\n2. Transfer chutney into a clean serving bowl.\n3. Heat coconut oil in a tadka pan; pop mustard seeds, urad dal, and curry leaves.\n4. Pour sizzling tempering over coconut chutney and serve fresh.",
                "Use fresh coconut with a splash of cold water so the chutney stays light and sweet.",
                "Classic companion for idli, masala dosa, and rava upma.",
                "80", "2", "4", "7", "2", "1", "165", "6", "35"));

        list.add(SampleRecipeSeeder.build(
                "Cucumber Raita (Kheera Raita)", "Mom", "Side Dish", "Easy", 8, 0, 4,
                "Cooling Pairing", "sample_cucumber_raita",
                "Mixing Bowl", "Vegetarian, Gluten Free", "4 small bowls",
                "1.5 cups Fresh curd (yogurt)\n1 medium Cucumber, peeled and grated\n1/2 tsp Roasted cumin powder\n1/4 tsp Black salt\n1/4 tsp Chaat masala\n1 pinch Red chili powder\n2 tbsp Fresh coriander\nSalt to taste",
                "1. Whisk chilled curd until silky smooth.\n2. Lightly squeeze excess water from grated cucumber.\n3. Fold cucumber, cumin powder, black salt, regular salt, and coriander into curd.\n4. Dust lightly with chaat masala and Kashmiri chili before serving cold.",
                "Always taste cucumber ends first to verify freshness before grating.",
                "Balances biryani, pulao, paratha, and hearty dal lunches cleanly.",
                "65", "4", "6", "3", "1", "4", "170", "2", "100"));

        list.add(SampleRecipeSeeder.build(
                "Boondi Raita", "Dadi", "Side Dish", "Easy", 8, 0, 4,
                "Feast & Everyday Pairing", "sample_boondi_raita",
                "Mixing Bowl", "Vegetarian", "4 small bowls",
                "1.5 cups Chilled fresh curd\n1/2 cup Salted gram flour boondi\n1/4 cup Water or milk\n1/2 tsp Roasted cumin powder\n1/4 tsp Black salt\n1/4 tsp Red chili powder\n2 tbsp Fresh coriander\nSalt to taste",
                "1. Soak boondi in lukewarm water 2 minutes if you prefer soft texture, then squeeze gently.\n2. Whisk curd with water, cumin powder, black salt, and salt until creamy.\n3. Fold in boondi right before serving (skip soaking if you love extra crunch).\n4. Garnish with red chili powder and chopped coriander.",
                "Mix boondi right at the table so crisp pearls keep pleasant bite.",
                "Ideal side for pulao, khichdi, chole, and stuffed parathas.",
                "105", "4", "11", "5", "1", "4", "245", "2", "95"));

        list.add(SampleRecipeSeeder.build(
                "Roasted Papad Masala", "Shashank", "Snacks", "Easy", 6, 3, 2,
                "Crunchy Accompaniment", "sample_roasted_papad",
                "Direct Flame or Tawa", "Vegetarian, Vegan, Gluten Free", "2 masala papads",
                "2 Urad dal papads\n1 small Onion, finely chopped\n1 small Tomato, deseeded and finely diced\n2 tbsp Fresh coriander\n1/2 tsp Chaat masala\n1/4 tsp Kashmiri red chili powder\n1 tsp Fresh lemon juice\n1 tbsp Fine sev (optional)",
                "1. Roast each papad dry on a tawa or low open flame turning constantly until crisp and blistered.\n2. Lay flat on plates immediately before curling.\n3. Mix diced onion, tomato, coriander, chaat masala, chili powder, and lemon juice.\n4. Spoon topping onto papads right before serving and scatter fine sev.",
                "Deseed tomatoes first so crisp papads stay crunchy instead of turning soggy.",
                "Great accompaniment to dal khichdi or evening chai.",
                "95", "4", "15", "2", "2", "2", "360", "0", "65"));

        list.add(SampleRecipeSeeder.build(
                "Festive Besan Ladoo", "Nani", "Sweets", "Medium", 15, 25, 12,
                "Diwali & Celebrations", "sample_besan_ladoo",
                "Heavy Kadai", "Vegetarian, Gluten Free", "12 ladoos",
                "2 cups Coarse gram flour (Besan)\n3/4 cup Pure cow ghee\n1 cup Powdered sugar (bura)\n1/2 tsp Green cardamom powder\n2 tbsp Chopped almonds & pistachios",
                "1. Warm ghee in a heavy bottom kadai on the lowest flame.\n2. Add besan and stir non stop for 18 to 20 minutes until golden and deeply nutty.\n3. Turn off flame, transfer to a wide bowl, and cool until comfortably lukewarm.\n4. Mix cardamom powder, chopped nuts, and powdered sugar completely.\n5. Shape firmly into smooth round ladoos while still faintly warm.",
                "Never add sugar to piping hot besan or the sugar melts and flattens the ladoos.",
                "Stores cleanly in an airtight steel tin at room temperature for up to 3 weeks.",
                "190", "4", "20", "11", "2", "13", "10", "6", "38"));
    }
}
