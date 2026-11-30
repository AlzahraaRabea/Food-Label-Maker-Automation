package org.example.pages;

import org.example.config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/** Shared helpers. Explicit waits only: no Thread. Sleep, no implicit wait. */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    /**
     * When true, the free-demo popup is closed with "Continue Demo Recipe" whenever it is in the way
     * (before every click / typing). It never clicks Subscribe. Off by default so the popup tests can see it.
     */
    protected boolean autoDismissPopup;

    /** Text of the last popup closed by dismissDemoPopupIfOpen (null if none). Lets a test know it appeared. */
    protected String popupTextSeen;

    private static final By POPUP_MESSAGE = By.xpath(
            "//div[contains(@class,'modal') and contains(@class,'is-active')]"
                    + "//div[contains(@class,'green-text') and contains(normalize-space(.), 'free demo version')]");

    private static final By POPUP_CONTINUE = By.xpath(
            "//div[contains(@class,'modal') and contains(@class,'is-active')]"
                    + "//button[normalize-space(.)='Continue Demo Recipe']");

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Config.timeout());
        // NoSuchElement is already ignored by WebDriverWait; these are the usual re-render races.
        this.wait.ignoreAll(List.of(
                StaleElementReferenceException.class,
                ElementClickInterceptedException.class,
                ElementNotInteractableException.class));
    }

    protected WebElement visible(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    /** Closes the free-demo popup if it is open and auto-dismiss is on. No waiting: a quick look only. */
    protected void dismissDemoPopupIfOpen() {
        if (!autoDismissPopup) return;
        try {
            List<WebElement> buttons = driver.findElements(POPUP_CONTINUE);
            if (!buttons.isEmpty() && buttons.get(0).isDisplayed()) {
                List<WebElement> message = driver.findElements(POPUP_MESSAGE);
                popupTextSeen = message.isEmpty() ? "(popup without the expected message)"
                        : message.get(0).getText().replaceAll("\\s+", " ").trim();
                buttons.get(0).click();
            }
        } catch (WebDriverException ignored) {
            // popup closed or re-rendered while we looked: the caller's retry loop handles it
        }
    }

    /** Retries until the element exists, is interactable and the click went through. */
    protected void click(By by) {
        // Explicit ExpectedCondition type avoids the Function/Predicate overload ambiguity of until().
        wait.until((ExpectedCondition<Boolean>) d -> {
            dismissDemoPopupIfOpen();
            WebElement element = d.findElement(by);
            ((JavascriptExecutor) d).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
            element.click();
            return true;
        });
    }

    /** Clears (Ctrl+A, Backspace) and types. Safe to retry: it always clears first. */
    protected void clearAndType(By by, String text) {
        Keys modifier = System.getProperty("os.name").toLowerCase().contains("mac") ? Keys.COMMAND : Keys.CONTROL;
        wait.until((ExpectedCondition<Boolean>) d -> {
            dismissDemoPopupIfOpen();
            WebElement element = d.findElement(by);
            // A sticky header can cover a half-scrolled row: bring the field to the middle first.
            ((JavascriptExecutor) d).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
            element.click();
            element.sendKeys(Keys.chord(modifier, "a"), Keys.BACK_SPACE);
            element.sendKeys(text);
            return true;
        });
    }

    /** Scrolls the element to the middle of the screen (works for the page and for inner scroll areas). */
    protected void scrollIntoView(By by) {
        WebElement element = wait.until(ExpectedConditions.presenceOfElementLocated(by));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
    }

    /** True if the element becomes visible within the given time (a bounded condition wait, not a sleep). */
    protected boolean appearsWithin(By by, Duration timeout) {
        try {
            new WebDriverWait(driver, timeout).until(ExpectedConditions.visibilityOfElementLocated(by));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    protected boolean disappears(By by) {
        try {
            wait.until(ExpectedConditions.invisibilityOfElementLocated(by));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    protected boolean isPresent(By by) {
        return !driver.findElements(by).isEmpty();
    }

    protected void clickIfPresent(By by, Duration timeout) {
        if (appearsWithin(by, timeout)) {
            click(by);
        }
    }

    /** XPath string literal that survives quotes in the text. */
    protected static String lit(String s) {
        if (!s.contains("'")) return "'" + s + "'";
        if (!s.contains("\"")) return "\"" + s + "\"";
        String[] parts = s.split("'", -1);
        StringBuilder sb = new StringBuilder("concat(");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(", \"'\", ");
            sb.append("'").append(parts[i]).append("'");
        }
        return sb.append(")").toString();
    }
}
