package org.example.pages;

import org.example.data.Ingredient;
import org.example.data.TestData;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Recipe Builder tab.
 *
 * LOCATORS: verified against the real page DOM (saved failure pages). All of them live in this file
 * (and FreeDemoPopup / LoginPage), so a UI change never touches the tests.
 */
public class RecipeBuilderPage extends BasePage {

    // DOM (verified from the saved failure page): EVERY ingredient row has its own name input with the same
    // placeholder "Add Ingredient" (hidden behind the name link). Only the empty tr.special-row at the bottom
    // is the real "add" box, so the locator must be scoped to it.
    private static final String ADD_ROW = "(//tr[contains(@class,'special-row')])[1]";
    private static final By ADD_INGREDIENT_INPUT = By.xpath(ADD_ROW + "//input[@placeholder='Add Ingredient']");
    // DOM (verified): <button class="button narrow is-primary"><span><div class="flex align-center">Save</div></span></button>
    private static final By SAVE_BUTTON = By.xpath("//button[contains(@class,'is-primary')][normalize-space(.)='Save']");
    // DOM (verified): <div dir="ltr"><span class="bold">Contains:</span><span class="w-400"> Wheat, Soy, ... </span></div>
    private static final By CONTAINS_LINE = By.xpath(
            "//span[contains(@class,'bold')][normalize-space(.)='Contains:']/following-sibling::span[contains(@class,'w-400')]");
    private static final By RESET_BUTTON = By.xpath("//button[normalize-space(.)='Reset']");
    private static final By SAVED_TOAST =
            By.xpath("//*[contains(normalize-space(text()), 'The recipe has been successfully saved')]");
    // DOM (verified): <a id="customize-label-btn" class="nuxt-link-exact-active"> ... Customize Label</a>
    private static final By CUSTOMIZE_LABEL_TAB = By.id("customize-label-btn");

    // Only used if the app asks "are you sure?" after Delete / Reset (not seen so far).
    private static final By CONFIRM_BUTTON = By.xpath(
            "//*[@role='dialog' or @role='alertdialog']//button[normalize-space(.)='Delete'"
                    + " or normalize-space(.)='Yes' or normalize-space(.)='Confirm' or normalize-space(.)='OK']");

    public RecipeBuilderPage(WebDriver driver) {
        super(driver);
    }

    /** Turns on closing the free-demo popup with "Continue Demo Recipe" whenever it gets in the way. */
    public RecipeBuilderPage autoDismissPopup(boolean on) {
        this.autoDismissPopup = on;
        return this;
    }

    /** Returns the text of a popup that was closed automatically since the last call, or null if none. */
    public String takePopupSighting() {
        String seen = popupTextSeen;
        popupTextSeen = null;
        return seen;
    }

    public void waitUntilLoaded() {
        visible(ADD_INGREDIENT_INPUT);
    }

    // ---------------------------------------------------------------- row locators

    /**
     * DOM (verified): the ingredient name is NOT the cell text (the cell text starts with the hidden search
     * dropdown). The name is in a.ingredient-name-link inside td.ingredient-name-cell.
     */
    private static String rowXpath(String namePrefix) {
        return "//tr[td[contains(@class,'ingredient-name-cell')]"
                + "//*[contains(@class,'ingredient-name-link')][starts-with(normalize-space(.), " + lit(namePrefix) + ")]]";
    }

    private static By row(String namePrefix) {
        return By.xpath(rowXpath(namePrefix));
    }

    /** DOM (verified): td.amount-cell > input[type=number] (id amount-input-N). */
    private static By amountInput(String namePrefix) {
        return By.xpath(rowXpath(namePrefix) + "//td[contains(@class,'amount-cell')]//input");
    }

    /** DOM (verified): the Grams column of the row. It follows the amount, so it proves the amount was accepted. */
    private static By gramsCell(String namePrefix) {
        return By.xpath(rowXpath(namePrefix) + "//td[contains(@class,'grams-column')]");
    }

    /** DOM (verified): td.actions-cell > .dropdown-trigger is the "..." button. */
    private static By rowMenuButton(String namePrefix) {
        return By.xpath(rowXpath(namePrefix) + "//td[contains(@class,'actions-cell')]//*[contains(@class,'dropdown-trigger')]");
    }

    /** DOM (verified): the menu has "Info" and a.delete-btn ("Delete"). */
    private static By rowDeleteItem(String namePrefix) {
        return By.xpath(rowXpath(namePrefix) + "//td[contains(@class,'actions-cell')]//a[contains(@class,'delete-btn')]");
    }

    /** DOM (verified): custom unit dropdown, the current unit is the text of .selected-unit. */
    private static By unitLabel(String namePrefix) {
        return By.xpath(rowXpath(namePrefix) + "//td[contains(@class,'unit-cell')]//*[contains(@class,'selected-unit')]");
    }

    /**
     * DOM (verified): a result is a.dropdown-item with the id in span.grey-text. Every row holds a hidden copy of
     * the dropdown, so the search is scoped to the add row.
     */
    private static By searchResult(String id) {
        return By.xpath(ADD_ROW + "//a[contains(@class,'dropdown-item')][.//span[contains(@class,'grey-text')]"
                + "[normalize-space(.)=" + lit(id) + "]]");
    }

    // ---------------------------------------------------------------- adding

    /** Searches, picks the result by id, waits for the row and types the amount. */
    public void addIngredient(Ingredient ingredient) {
        scrollIntoView(ADD_INGREDIENT_INPUT);          // the add row moves down with every ingredient
        click(ADD_INGREDIENT_INPUT);
        driver.findElement(ADD_INGREDIENT_INPUT).sendKeys(ingredient.searchTerm());

        By result = searchResult(ingredient.id());
        click(result);                                                // waits for the API results
        wait.until(ExpectedConditions.invisibilityOfElementLocated(result)); // dropdown closed
        visible(row(ingredient.namePrefix()));

        scrollIntoView(amountInput(ingredient.namePrefix()));
        clearAndType(amountInput(ingredient.namePrefix()), ingredient.amount());
        driver.findElement(amountInput(ingredient.namePrefix())).sendKeys(Keys.TAB);
        // The Grams column recalculates: proves the amount was accepted (unit g, waste 0).
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                gramsCell(ingredient.namePrefix()), ingredient.expectedGrams()));
    }

    // ---------------------------------------------------------------- reading

    public boolean hasIngredient(String namePrefix) {
        return isPresent(row(namePrefix));
    }

    public String amountOf(Ingredient ingredient) {
        return driver.findElement(amountInput(ingredient.namePrefix())).getDomProperty("value");
    }

    public boolean rowShowsUnit(Ingredient ingredient) {
        return visible(unitLabel(ingredient.namePrefix())).getText().trim().equals(ingredient.unit());
    }

    /**
     * Scrolls the label down to the "Contains:" line and returns its allergens. Waits (bounded) until all the
     * expected ones are shown, because the label refreshes a moment after Save.
     */
    public List<String> containsAllergens(List<String> expected) {
        scrollIntoView(CONTAINS_LINE);
        try {
            wait.until((org.openqa.selenium.support.ui.ExpectedCondition<Boolean>) d ->
                    parseContains(d.findElement(CONTAINS_LINE).getText()).containsAll(expected));
        } catch (org.openqa.selenium.TimeoutException ignored) {
            // the test's assertion reports what was actually shown
        }
        return parseContains(driver.findElement(CONTAINS_LINE).getText());
    }

    private static List<String> parseContains(String text) {
        List<String> result = new ArrayList<>();
        for (String part : text.split(",")) {
            if (!part.isBlank()) result.add(part.trim());
        }
        return result;
    }

    // ---------------------------------------------------------------- "what can the user still do"

    public boolean canStillAddIngredients() {
        return driver.findElement(ADD_INGREDIENT_INPUT).isEnabled();
    }

    /** Edits an existing row's amount and waits for the Grams column to follow. */
    public boolean canEditAmount(Ingredient ingredient, String newAmount) {
        clearAndType(amountInput(ingredient.namePrefix()), newAmount);
        driver.findElement(amountInput(ingredient.namePrefix())).sendKeys(Keys.TAB);
        String grams = new java.math.BigDecimal(newAmount).setScale(2).toPlainString();
        return wait.until(ExpectedConditions.textToBePresentInElementLocated(gramsCell(ingredient.namePrefix()), grams));
    }

    /** Opens the Customize Label tab (call it after saving, so no unsaved draft is lost). */
    public CustomizeLabelPage openCustomizeLabel() {
        click(CUSTOMIZE_LABEL_TAB);
        wait.until(ExpectedConditions.urlContains("/label/customize"));
        return new CustomizeLabelPage(driver);
    }

    // ---------------------------------------------------------------- cleanup (re-runnability)

    /**
     * Brings the recipe back to its original ingredients:
     *  1) discards any unsaved draft (Reset),
     *  2) deletes every ingredient in TestData.CLEANUP_PREFIXES (suite + legacy manual leftovers),
     *  3) saves only if something was actually deleted.
     * Baseline ingredients are never touched. Safe to call when there is nothing to clean.
     */
    public void cleanupTestIngredients() {
        boolean before = autoDismissPopup;
        autoDismissPopup = true;                 // a popup must never block the cleanup
        try {
            cleanup();
        } finally {
            autoDismissPopup = before;
        }
    }

    private void cleanup() {
        if (isPresent(RESET_BUTTON)) {
            click(RESET_BUTTON);
            clickIfPresent(CONFIRM_BUTTON, Duration.ofSeconds(2));
            wait.until(ExpectedConditions.invisibilityOfElementLocated(SAVE_BUTTON));
        }

        boolean removedAny = false;
        for (String prefix : TestData.CLEANUP_PREFIXES) {
            while (hasIngredient(prefix)) {
                removeIngredient(prefix);
                removedAny = true;
            }
        }
        if (removedAny) {
            save();
        }
    }

    private void removeIngredient(String namePrefix) {
        click(rowMenuButton(namePrefix));
        click(rowDeleteItem(namePrefix));
        clickIfPresent(CONFIRM_BUTTON, Duration.ofSeconds(2));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(row(namePrefix)));
    }

    /** Clicks the green Save button and waits for the success toast. */
    public void save() {
        click(SAVE_BUTTON);
        visible(SAVED_TOAST);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(SAVE_BUTTON));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(SAVED_TOAST));
    }

    /** Names of original sample-recipe ingredients that are missing (empty list = recipe intact). */
    public List<String> missingBaselineIngredients() {
        List<String> missing = new ArrayList<>();
        for (String prefix : TestData.baselinePrefixes()) {
            if (!hasIngredient(prefix)) missing.add(prefix);
        }
        return missing;
    }
}