package org.example.core;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.IConfigurationListener;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.Reporter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * On any failure: screenshot -> target/screenshots, page HTML -> target/failure-pages.
 * The HTML dump is for YOU to inspect locators locally. It is deliberately not uploaded by CI.
 */
public class TestListener implements ITestListener, IConfigurationListener {

    @Override
    public void onTestFailure(ITestResult result) {
        capture(result);
    }

    @Override
    public void onConfigurationFailure(ITestResult result) {
        capture(result);
    }

    private void capture(ITestResult result) {
        WebDriver driver = DriverFactory.get();
        if (driver == null) return;
        String name = result.getTestClass().getRealClass().getSimpleName()
                + "." + result.getMethod().getMethodName() + "-" + System.currentTimeMillis();
        // Never leave the typed email/password in evidence: blank the inputs on the login page and skip its HTML.
        boolean onLoginPage = false;
        try {
            onLoginPage = String.valueOf(driver.getCurrentUrl()).contains("sign-in");
            if (onLoginPage) {
                ((JavascriptExecutor) driver).executeScript("document.querySelectorAll('input').forEach(i => i.value = '');");
            }
        } catch (Exception ignored) {
            // evidence capture must never hide the real failure
        }
        try {
            Path shots = Paths.get("target", "screenshots");
            Files.createDirectories(shots);
            Path png = shots.resolve(name + ".png");
            Files.write(png, ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
            Reporter.log("Screenshot saved: " + png, true);

            if (!onLoginPage) {
                Path pages = Paths.get("target", "failure-pages");
                Files.createDirectories(pages);
                Files.writeString(pages.resolve(name + ".html"), driver.getPageSource());
            }
        } catch (Exception e) {
            Reporter.log("Could not capture failure evidence: " + e.getMessage(), true);
        }
    }
}
