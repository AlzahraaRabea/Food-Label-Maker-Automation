package org.example.tests;

import org.example.config.Config;
import org.example.core.BaseTest;
import org.example.data.Ingredient;
import org.example.data.TestData;
import org.example.pages.CustomizeLabelPage;
import org.example.pages.FreeDemoPopup;
import org.example.pages.LoginPage;
import org.example.pages.RecipeBuilderPage;
import org.example.pages.RecipesPage;
import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.List;

/**
 * The assessment scenarios, run once and in order, sharing one browser, one login and one recipe.
 * Each scenario is its own test, so the report shows exactly which one failed. A later scenario is skipped
 * when the one it needs failed, but the cleanup (scenario 6) ALWAYS runs, so the account is left as found.
 * The suite never clicks Subscribe.
 */
public class RecipeBuilderTest extends BaseTest {

    private RecipesPage recipes;
    private RecipeBuilderPage builder;

    /** Popup seen right after adding ingredient i+1 (null = not seen). The popup appears at random moments. */
    private final String[] popupAfterIngredient = new String[3];

    @Test(description = "Scenario 1: log in")
    public void scenario1_login() {
        recipes = new LoginPage(driver).open().loginAs(Config.email(), Config.password());
        Assert.assertTrue(driver.getCurrentUrl().contains("/recipes"),
                "Expected the recipes list after login but was on: " + driver.getCurrentUrl());
    }

    @Test(dependsOnMethods = "scenario1_login",
            description = "Scenario 2: open the sample recipe and start from its original ingredients")
    public void scenario2_openSampleRecipe() {
        builder = recipes.open().openRecipe(Config.recipeName());
        builder.autoDismissPopup(true);           // the popup may block clicks: always "Continue Demo Recipe"
        builder.cleanupTestIngredients();         // leftovers of an earlier crashed run
        List<String> missing = builder.missingBaselineIngredients();
        Assert.assertTrue(missing.isEmpty(), "The sample recipe is missing its original ingredients: " + missing);
    }

    @Test(dependsOnMethods = "scenario2_openSampleRecipe",
            description = "Scenario 3: add 3 allergen ingredients, each with the right quantity and unit")
    public void scenario3_addThreeAllergenIngredients() {
        FreeDemoPopup popup = new FreeDemoPopup(driver);
        List<Ingredient> ingredients = TestData.ALLERGEN_INGREDIENTS;

        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            builder.addIngredient(ingredient);

            Assert.assertTrue(builder.hasIngredient(ingredient.namePrefix()),
                    ingredient.namePrefix() + " is not in the recipe");
            Assert.assertEquals(builder.amountOf(ingredient), ingredient.amount(),
                    "Wrong quantity for " + ingredient.namePrefix());
            Assert.assertTrue(builder.rowShowsUnit(ingredient),
                    "Wrong unit for " + ingredient.namePrefix() + " (expected " + ingredient.unit() + ")");

            // Watch for the popup after each ingredient (scenario 4 asserts what was seen).
            String seen = builder.takePopupSighting();
            if (seen == null && popup.appearsWithin(i < 2 ? Config.noPopupWatch() : Config.popupWait())) {
                seen = popup.text();
                popup.close();
                Assert.assertTrue(popup.isGone(), "Popup is still visible after 'Continue Demo Recipe'");
            }
            popupAfterIngredient[i] = seen;
        }
    }

    @Test(dependsOnMethods = "scenario3_addThreeAllergenIngredients",
            description = "Scenario 4: popup appears at the 3rd ingredient with exactly this text, not at 1 or 2")
    public void scenario4_popupAppearsOnlyAtThirdIngredient() {
        Assert.assertNull(popupAfterIngredient[0], "Popup appeared with only 1 ingredient added");
        Assert.assertNull(popupAfterIngredient[1], "Popup appeared with only 2 ingredients added");
        Assert.assertNotNull(popupAfterIngredient[2], "Popup did not appear after the 3rd ingredient (waited "
                + Config.popupWait().toSeconds() + "s)");
        Assert.assertEquals(popupAfterIngredient[2], FreeDemoPopup.EXPECTED_TEXT, "Unexpected popup text");
    }

    @Test(dependsOnMethods = "scenario3_addThreeAllergenIngredients",
            description = "Scenario 5: close the popup and check what the user can still do (never clicks Subscribe)")
    public void scenario5_afterClosingPopupUserCanKeepWorking() {
        boolean popupSeen = popupAfterIngredient[0] != null || popupAfterIngredient[1] != null
                || popupAfterIngredient[2] != null;
        Assert.assertTrue(popupSeen, "The popup never appeared, so there was nothing to close");
        Assert.assertFalse(new FreeDemoPopup(driver).isVisibleNow(), "Popup is still visible after closing it");

        Assert.assertTrue(builder.canStillAddIngredients(), "'Add Ingredient' is disabled after closing the popup");
        Assert.assertTrue(builder.canEditAmount(TestData.ALMONDS, "25"),
                "Could not edit an amount after closing the popup");
    }

    @Test(dependsOnMethods = "scenario5_afterClosingPopupUserCanKeepWorking",
            description = "Save, then check that the label's Contains line lists the allergens")
    public void scenario5b_savedLabelListsAllergens() {
        builder.save();

        // Coconut is not asserted here: the US label does not list it in "Contains" (scenario 7 shows why).
        // Wheat is already declared by the sample recipe's flour, so Almond is what proves the label updated.
        List<String> required = List.of(TestData.ALMONDS.allergen(), TestData.WHEAT_FLOUR.allergen());
        List<String> shown = builder.containsAllergens(required);
        Reporter.log("Contains line after saving: " + shown
                + " | Coconut declared: " + shown.contains(TestData.COCONUT_MILK.allergen()), true);
        for (String allergen : required) {
            Assert.assertTrue(shown.contains(allergen),
                    "'" + allergen + "' is missing from the label's Contains line. Shown: " + shown);
        }
    }

    @Test(dependsOnMethods = "scenario5b_savedLabelListsAllergens",
            description = "Scenario 7: Customize Label > Allergen Compliance Map lists the recipe's allergens")
    public void scenario7_allergenMapListsRecipeAllergens() {
        CustomizeLabelPage map = builder.openCustomizeLabel().openAllergenMap();

        for (String allergen : List.of(TestData.ALMONDS.allergen(), TestData.WHEAT_FLOUR.allergen())) {
            Assert.assertTrue(map.listsAllergen(allergen), allergen + " is missing from the Allergen Compliance Map");
            Assert.assertEquals(map.visibilityOf(allergen), "Shown", allergen + " should be shown on the US label");
        }
        // The app itself says Coconut "should not be visible for the USA market": it is listed but hidden,
        // which agrees with the Contains line on the label (scenario 5b).
        String coconut = TestData.COCONUT_MILK.allergen();
        Assert.assertTrue(map.listsAllergen(coconut), coconut + " is missing from the Allergen Compliance Map");
        Assert.assertEquals(map.visibilityOf(coconut), "Hidden", coconut + " should be hidden for the US market");
    }

    @Test(dependsOnMethods = {"scenario2_openSampleRecipe", "scenario3_addThreeAllergenIngredients",
            "scenario4_popupAppearsOnlyAtThirdIngredient", "scenario5_afterClosingPopupUserCanKeepWorking",
            "scenario5b_savedLabelListsAllergens", "scenario7_allergenMapListsRecipeAllergens"}, alwaysRun = true,
            description = "Scenario 6: clean up the ingredients the tests added (runs even if a scenario failed)")
    public void scenario6_cleanUp() {
        if (recipes == null) {
            throw new SkipException("Login did not happen, nothing to clean up");
        }
        RecipeBuilderPage fresh = recipes.open().openRecipe(Config.recipeName());
        fresh.cleanupTestIngredients();

        List<String> missing = fresh.missingBaselineIngredients();
        Assert.assertTrue(missing.isEmpty(),
                "Original sample-recipe ingredients are missing after cleanup: " + missing);
        for (Ingredient ingredient : TestData.ALLERGEN_INGREDIENTS) {
            Assert.assertFalse(fresh.hasIngredient(ingredient.namePrefix()),
                    ingredient.namePrefix() + " is still in the recipe after cleanup");
        }
    }
}
