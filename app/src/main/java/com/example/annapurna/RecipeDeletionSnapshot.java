// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import java.util.List;

/** The rows needed to undo one recipe deletion. Both operations run on the disk executor. */
final class RecipeDeletionSnapshot {
    private final RecipeEntity recipe;
    private final List<MealPlanEntity> mealPlans;
    private final List<RecipeLabelCrossRef> labels;

    private RecipeDeletionSnapshot(RecipeEntity recipe, List<MealPlanEntity> mealPlans,
                                   List<RecipeLabelCrossRef> labels) {
        this.recipe = recipe;
        this.mealPlans = mealPlans;
        this.labels = labels;
    }

    static RecipeDeletionSnapshot captureAndDelete(AppDatabase db, RecipeEntity recipe) {
        return db.runInTransaction(() -> {
            int id = recipe.getId();
            // Deleting the recipe cascades to its label associations.
            RecipeDeletionSnapshot snapshot = new RecipeDeletionSnapshot(recipe,
                    db.mealPlanDao().getMealPlansByRecipeId(id),
                    db.recipeLabelDao().getCrossRefsForRecipe(id));
            db.mealPlanDao().deleteMealPlansByRecipeId(id);
            db.recipeDao().deleteRecipe(recipe);
            return snapshot;
        });
    }

    void restore(AppDatabase db) {
        db.runInTransaction(() -> {
            db.recipeDao().insertRecipe(recipe);
            if (!mealPlans.isEmpty()) {
                db.mealPlanDao().insertMealPlans(mealPlans);
            }
            for (RecipeLabelCrossRef label : labels) {
                db.recipeLabelDao().restoreCrossRefIfLabelExists(recipe.getId(), label.getLabelId());
            }
        });
    }
}
