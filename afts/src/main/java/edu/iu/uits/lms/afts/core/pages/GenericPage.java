package edu.iu.uits.lms.afts.core.pages;

/*-
 * #%L
 * lms-afts
 * %%
 * Copyright (C) 2015 - 2026 Indiana University
 * %%
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 * 
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 * 
 * 3. Neither the name of the Indiana University nor the names of its contributors
 *    may be used to endorse or promote products derived from this software without
 *    specific prior written permission.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING,
 * BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
 * LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE
 * OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED
 * OF THE POSSIBILITY OF SUCH DAMAGE.
 * #L%
 */

import edu.iu.uits.lms.afts.core.config.AftsProperties;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Base page with wait, scroll, click-retry and iframe helpers.
 * <p>
 * Pages expose {@link By} locators plus actions. Elements inside an iframe must be looked up after switching
 * into the frame, so use {@link #inFrame(By, Supplier)} rather than {@code @FindBy} for those.
 * <p>
 * No implicit wait is configured: use the explicit wait helpers here instead of sleeps.
 * <p>
 * Subclasses are usually {@code @Component @ScenarioScope @Lazy} beans with a {@code WebDriver} constructor.
 */
@Slf4j
public class GenericPage {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(20);
    /** How long a "should not see" check gives the page's JavaScript to hide something */
    public static final Duration ABSENCE_TIMEOUT = Duration.ofSeconds(5);

    protected final WebDriver driver;

    @Autowired
    protected AftsProperties aftsProperties;

    public GenericPage(WebDriver driver) {
        this.driver = driver;
        PageFactory.initElements(driver, this);
    }

    // ---------- locator builders ----------

    /** A link whose (whitespace normalized) text is exactly {@code text} - Watir's link(text: '...') */
    public static By linkWithText(String text) {
        return By.xpath("//a[normalize-space(.)=" + toXPathLiteral(text) + "]");
    }

    /** A link whose text contains {@code text} - Watir's link(text: /.../) */
    public static By linkContainingText(String text) {
        return By.xpath("//a[contains(normalize-space(.), " + toXPathLiteral(text) + ")]");
    }

    /** Any element of {@code tag} whose text contains {@code text} */
    public static By tagContainingText(String tag, String text) {
        return By.xpath("//" + tag + "[contains(normalize-space(.), " + toXPathLiteral(text) + ")]");
    }

    /**
     * A button whose text contains {@code text}, matching what Watir's button(text: /.../) found:
     * {@code <button>}, {@code <input type=button|submit|reset>} (by value) and role="button" elements.
     */
    public static By buttonContainingText(String text) {
        String t = toXPathLiteral(text);
        return By.xpath("//button[contains(normalize-space(.), " + t + ")]"
                + " | //input[@type='button' or @type='submit' or @type='reset'][contains(@value, " + t + ")]"
                + " | //*[@role='button'][contains(normalize-space(.), " + t + ")]");
    }

    // ---------- navigation ----------

    public void navigateTo(String url) {
        driver.get(url);
        waitForPageLoad();
    }

    public void waitForPageLoad() {
        waiter(timeout()).until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
    }

    /** Click something that opens a new browser window/tab (e.g. a target=_blank link), retrying if no window opens */
    public void clickOpeningNewWindow(By by, String description) {
        int before = driver.getWindowHandles().size();
        clickUntil(by, d -> d.getWindowHandles().size() > before, description);
    }

    public void switchToNewWindow() {
        String current = driver.getWindowHandle();
        String newWindow = waiter(timeout()).until(d -> d.getWindowHandles().stream()
                .filter(h -> !h.equals(current)).findFirst().orElse(null));
        driver.switchTo().window(newWindow);
    }

    // ---------- waits ----------

    protected Duration timeout() {
        return aftsProperties != null ? Duration.ofSeconds(aftsProperties.getWaitTimeoutSeconds()) : DEFAULT_TIMEOUT;
    }

    protected WebDriverWait waiter(Duration timeout) {
        return new WebDriverWait(driver, timeout);
    }

    public WebElement waitForVisible(By by) {
        return waiter(timeout()).until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    public WebElement waitForVisibleWithin(By by, Duration timeout) {
        return waiter(timeout).until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    public WebElement waitForVisible(WebElement element) {
        return waiter(timeout()).until(ExpectedConditions.visibilityOf(element));
    }

    public WebElement waitForClickable(By by) {
        return waitForClickable(by, timeout());
    }

    public WebElement waitForClickable(By by, Duration timeout) {
        return waiter(timeout).until(ExpectedConditions.elementToBeClickable(by));
    }

    /** Displayed right now (Watir's present?) */
    public boolean isDisplayed(By by) {
        try {
            List<WebElement> elements = driver.findElements(by);
            return elements.stream().anyMatch(WebElement::isDisplayed);
        } catch (StaleElementReferenceException e) {
            return false;
        }
    }

    /** No matching element exists in the DOM right now */
    public boolean driverFindsNone(By by) {
        return driver.findElements(by).isEmpty();
    }

    /** Becomes displayed within the default timeout */
    public boolean isDisplayedSoon(By by) {
        return isDisplayedWithin(by, timeout());
    }

    public boolean isDisplayedWithin(By by, Duration timeout) {
        try {
            waiter(timeout).until(d -> isDisplayed(by));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Not displayed, giving page scripts a few seconds to hide it */
    public boolean isAbsent(By by) {
        return isAbsentWithin(by, ABSENCE_TIMEOUT);
    }

    /** Not displayed within {@code timeout} (e.g. waiting for a dialog to close) */
    public boolean isAbsentWithin(By by, Duration timeout) {
        try {
            waiter(timeout).until(d -> !isDisplayed(by));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Exists in the DOM (displayed or not) within the default timeout - Watir's exists? */
    public boolean existsSoon(By by) {
        try {
            waiter(timeout()).until(d -> !d.findElements(by).isEmpty());
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Wait (default timeout) for an element to become displayed / hidden (e.g. after an accordion toggle) */
    public boolean waitForDisplayed(WebElement element, boolean displayed) {
        try {
            waiter(timeout()).until(d -> element.isDisplayed() == displayed);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * Like {@link #waitForText} but reads textContent, so it also works for hidden elements
     * (e.g. QMA's hidden #tool-title). Watir's text_content.
     */
    public String waitForTextContent(By by, java.util.function.Predicate<String> condition, Duration timeout) {
        String[] last = {null};
        try {
            waiter(timeout).until(d -> {
                List<WebElement> elements = d.findElements(by);
                String text = elements.isEmpty() ? null : elements.get(0).getDomProperty("textContent");
                last[0] = text == null ? null : text.trim();
                return last[0] != null && condition.test(last[0]);
            });
        } catch (TimeoutException e) {
            // caller asserts on the returned text
        }
        return last[0];
    }

    /** Wait for an element's text to satisfy a condition; returns the last text seen */
    public String waitForText(By by, java.util.function.Predicate<String> condition, Duration timeout) {
        String[] last = {null};
        try {
            waiter(timeout).until(d -> {
                List<WebElement> elements = d.findElements(by);
                last[0] = elements.isEmpty() ? null : elements.get(0).getText().trim();
                return last[0] != null && condition.test(last[0]);
            });
        } catch (TimeoutException e) {
            // caller asserts on the returned text
        }
        return last[0];
    }

    // ---------- interaction ----------

    public WebElement scrollTo(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", element);
        return element;
    }

    public WebElement scrollTo(By by) {
        return scrollTo(waitForVisible(by));
    }

    /** Wait for, scroll to and click an element */
    public void click(By by) {
        click(by, timeout());
    }

    /**
     * Wait (up to {@code timeout}) for, scroll to and click an element. Retries while something else covers it
     * (e.g. a nav tray still sliding in) or it is re-rendered under us.
     */
    public void click(By by, Duration timeout) {
        waiter(timeout)
                .ignoring(ElementClickInterceptedException.class)
                .ignoring(StaleElementReferenceException.class)
                .until(d -> {
                    WebElement element = ExpectedConditions.elementToBeClickable(by).apply(d);
                    if (element == null) {
                        return false;
                    }
                    scrollTo(element).click();
                    return true;
                });
    }

    /**
     * Click something and confirm the click had an effect, retrying if it didn't.
     * <p>
     * Canvas sometimes ignores clicks that land while its late-loading scripts are still starting up
     * (the Ruby suite hid this with sleep(5) after login and after opening a course). Each attempt waits
     * {@code perAttempt} for {@code clickWorked}; the last attempt uses a JavaScript click.
     */
    public void clickUntil(By by, Function<WebDriver, Boolean> clickWorked, String description) {
        int attempts = 3;
        Duration perAttempt = Duration.ofSeconds(7);
        for (int attempt = 1; attempt <= attempts; attempt++) {
            WebElement element = waitForClickable(by);
            scrollTo(element);
            try {
                if (attempt < attempts) {
                    element.click();
                } else {
                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
                }
            } catch (ElementClickInterceptedException | StaleElementReferenceException e) {
                log.warn("Click {} on {} was blocked ({}); retrying", attempt, description, e.getClass().getSimpleName());
                pause(Duration.ofSeconds(1));
                continue;
            }
            try {
                waiter(perAttempt).until(clickWorked::apply);
                if (attempt > 1) {
                    log.warn("Click on {} needed {} attempts", description, attempt);
                }
                return;
            } catch (TimeoutException e) {
                log.warn("Click {} on {} had no effect after {}s (url: {})", attempt, description,
                        perAttempt.toSeconds(), driver.getCurrentUrl());
            }
        }
        throw new TimeoutException("Clicking " + description + " had no effect after " + attempts
                + " attempts. Current URL: " + driver.getCurrentUrl());
    }

    /**
     * Click a link and confirm the browser navigated: either to the link's href, or anywhere else
     * (Canvas redirects some links, e.g. /grades -> /gradebook).
     */
    public void clickLinkAndNavigate(By link, String description) {
        String startUrl = driver.getCurrentUrl();
        String href = waitForVisible(link).getDomProperty("href");
        String path = null;
        try {
            path = href == null || !href.startsWith("http") ? null : java.net.URI.create(href).getPath();
        } catch (IllegalArgumentException e) {
            // not a navigable URL; just wait for the URL to change
        }
        String target = path == null || path.isEmpty() || path.equals("/") ? null : path;
        clickUntil(link, d -> (target != null && d.getCurrentUrl().contains(target)) || !d.getCurrentUrl().equals(startUrl),
                description + (target != null ? " (" + target + ")" : ""));
        waitForPageLoad();
    }

    /** A short fixed pause; only for retry back-off, never as a substitute for waiting on a condition */
    protected static void pause(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---------- iframes ----------

    /** Switch into the first iframe matching {@code frame}, waiting for it to be available */
    public void switchToFrame(By frame) {
        driver.switchTo().defaultContent();
        waiter(timeout()).until(ExpectedConditions.frameToBeAvailableAndSwitchToIt(frame));
    }

    public void switchToDefaultContent() {
        driver.switchTo().defaultContent();
    }

    /** Run something inside an iframe, always returning to the top document afterwards. */
    public <T> T inFrame(By frame, Supplier<T> action) {
        switchToFrame(frame);
        try {
            return action.get();
        } finally {
            switchToDefaultContent();
        }
    }

    public void runInFrame(By frame, Runnable action) {
        inFrame(frame, () -> {
            action.run();
            return null;
        });
    }

    // ---------- lookup helpers ----------

    public WebElement findLinkByText(String text) {
        return driver.findElement(linkWithText(text));
    }

    public WebElement findLinkByText(WebElement context, String text) {
        return context.findElement(By.xpath(".//a[normalize-space(.)=" + toXPathLiteral(text) + "]"));
    }

    protected WebElement findByTagAndText(WebElement context, String tagName, String text) {
        return context.findElement(By.xpath(".//" + tagName + "[normalize-space(.)=" + toXPathLiteral(text) + "]"));
    }

    public static String toXPathLiteral(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }
        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }
        StringBuilder xpathBuilder = new StringBuilder("concat(");
        List<String> parts = List.of(value.split("'", -1));
        for (int i = 0; i < parts.size(); i++) {
            xpathBuilder.append("'").append(parts.get(i)).append("'");
            if (i < parts.size() - 1) {
                xpathBuilder.append(", \"'\", ");
            }
        }
        xpathBuilder.append(")");
        return xpathBuilder.toString();
    }
}
