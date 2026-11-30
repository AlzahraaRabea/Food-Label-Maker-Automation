package org.example.pages;

import org.example.config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class RecipesPage extends BasePage {

    public RecipesPage(WebDriver driver) {
        super(driver);
    }

    public RecipesPage open() {
        driver.get(Config.BASE_URL + "/recipes?page=1");
        visible(recipeLink(Config.recipeName()));
        return this;
    }

    /**
     * Opens a recipe by name. The sample recipe is found by its stable element id (flm-demo-recipe),
     * so nothing in the suite depends on the recipe's numeric id in the URL.
     */
    public RecipeBuilderPage openRecipe(String name) {
        click(recipeLink(name));
        wait.until(ExpectedConditions.urlContains("/label/builder"));
        RecipeBuilderPage builder = new RecipeBuilderPage(driver);
        builder.waitUntilLoaded();
        return builder;
    }

    private static By recipeLink(String name) {
        // DOM: <a id="flm-demo-recipe" href="/recipes/<id>/label/builder">[DEMO] Chocolate Chip Cookies</a>
        if (name.equals(Config.DEMO_RECIPE_NAME)) {
            return By.id("flm-demo-recipe");
        }
        return By.xpath("//td[@data-label='Recipe Name']//a[normalize-space(.)=" + lit(name) + "]");
    }
}