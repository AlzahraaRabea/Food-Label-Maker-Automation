# FLM Part 3 - UI automation (Selenium + Java + TestNG)

Automates the Food Label Maker free-demo flow on https://app.foodlabelmaker.com.
Selenium + Java + TestNG were chosen over Playwright because that is the stack I work in (see the assessment: "fine if you explain the choice").

## Setup
1. JDK 21+ (compiles with `--release 21`, runs on newer JDKs such as 25), Chrome installed. Selenium Manager downloads the driver.
2. Put your credentials in `config/credentials.properties` (git-ignored), or set the environment variables `FLM_EMAIL` and `FLM_PASSWORD`. Environment variables win.
3. IntelliJ: open `pom.xml` as a Maven project, then **Reload All Maven Projects**.

## Run
- IntelliJ: right-click `testng.xml` -> Run.
- Terminal: `mvn test` (visible browser) or `mvn test -DHEADLESS=true`.
- GitHub Actions: **Actions -> UI tests (manual run) -> Run workflow**. Manual trigger only. Add repo secrets `FLM_EMAIL`, `FLM_PASSWORD`.

Reports: `target/surefire-reports/index.html` (Maven) or `test-output/index.html` (IntelliJ). Failure screenshots: `target/screenshots/`.
`target/failure-pages/` holds page HTML for local locator debugging only; CI does not upload it.

## What is covered
One class, `RecipeBuilderTest`, run once and in order. Each scenario is its own test, so the report shows which one failed.

| # | Scenario | Test |
|---|----------|------|
| 1 | Log in | `scenario1_login` |
| 2 | Test recipe: open the sample recipe, start from its original ingredients | `scenario2_openSampleRecipe` |
| 3 | Add 3 allergen ingredients (100 g each), check name, quantity, unit | `scenario3_addThreeAllergenIngredients` |
| 4 | Popup at the 3rd ingredient, exact text, not at 1 or 2 | `scenario4_popupAppearsOnlyAtThirdIngredient` |
| 5 | Close the popup, what can the user still do | `scenario5_afterClosingPopupUserCanKeepWorking` |
| 5b | Save, then the label's "Contains" line lists Almond and Wheat | `scenario5b_savedLabelListsAllergens` |
| 7 | (optional) Customize Label > Allergen Compliance Map lists the recipe's allergens | `scenario7_allergenMapListsRecipeAllergens` |
| 6 | Clean up | `scenario6_cleanUp` (always runs, even after a failure) |

A scenario is skipped when the one it needs failed (TestNG `dependsOnMethods`). Scenario 6 has `alwaysRun`, so the account is always cleaned.

## Design decisions: free-account limits
- **Recipes cannot be deleted and only 2 fit on the account**, so the suite never creates a recipe. It always works in the sample recipe (`[DEMO] Chocolate Chip Cookies`), found by name because the id in the URL differs per account.
- **"Once the recipe has 3 ingredients":** the sample recipe already has 9. I count the 3 ingredients the suite adds.
- **Re-runnable:** scenario 2 removes leftovers of a crashed run, scenario 6 removes what the tests added. Cleanup discards any unsaved draft (Reset), deletes only ingredients listed in `TestData.CLEANUP_PREFIXES` and saves only if something was deleted. The 9 original ingredients are never deleted and are verified after cleanup.
- **Never subscribes:** the popup page object has no method that clicks Subscribe. The popup is closed only with "Continue Demo Recipe".
- **Credentials:** read from environment variables (or the git-ignored `config/credentials.properties`), never logged. On a failure on the login page the screenshot is taken with the inputs blanked and no page HTML is saved.
- Tests share one recipe, so the suite is sequential (`testng.xml`) and must not run in parallel.
- **No hard-coded waits:** only explicit waits (`WebDriverWait`). The one deliberate "watch" (`NO_POPUP_WATCH_SECONDS`, `POPUP_WAIT_SECONDS`) is a bounded wait for the popup to appear.

## Known limitations
- **The popup timing is random.** In my runs it appeared after the 1st ingredient in one run and not at all in another. The brief says it appears at the 3rd and not at 1 or 2, so scenario 4 can fail on a real run. That is the finding (a deviation between the brief and the app), not a flaky locator, and scenario 5 fails if the popup never shows. I kept the strict assertions on purpose.
- The US label's "Contains" line does not list Coconut for coconut milk. The Allergen Compliance Map explains it: Coconut is "Hidden" (auto-hidden, "should not be visible for the USA market"). Scenario 5b asserts only Almond and Wheat; scenario 7 asserts Coconut is listed as Hidden.
- Step 7 is only partly covered: the brief also mentions grouping by parent and switching the market preview. The map in this UI is a flat list, and I did not automate the market switch.
- Selenium has no trace files. Evidence is the TestNG HTML report plus failure screenshots.

## With more time
- Step 7 in full: switch the label market and check the map and label change with it.
- Replace XPaths based on classes and text with `data-testid` attributes (ask the devs to add them).
- Extent/Allure report, retry of known-flaky network waits, API-level cleanup.
