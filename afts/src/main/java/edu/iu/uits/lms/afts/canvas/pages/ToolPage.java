package edu.iu.uits.lms.afts.canvas.pages;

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

import edu.iu.uits.lms.afts.canvas.CanvasConstants;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.NoSuchFrameException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.time.Duration;
import java.util.List;
import java.util.function.Predicate;

/**
 * Base for pages of IU LTI tools, which Canvas renders inside the tool_content iframe
 * (the Ruby page objects' {@code in_iframe(:id => /tool_content/)}).
 * Every method switches into the frame and back again.
 */
public abstract class ToolPage extends CanvasPage {

    /** The IU tools' page for a broken Canvas OAuth/LTI setup (e.g. missing custom_canvas_user_id) */
    public static final By CONNECT_ERROR_HEADING =
            By.xpath("//h1[contains(normalize-space(.), 'Unable to connect your Canvas account')]");

    /** LTI tools can be slow to launch */
    public static final Duration TOOL_LOAD_TIMEOUT = Duration.ofSeconds(30);

    protected ToolPage(WebDriver driver) {
        super(driver);
    }

    /**
     * Click inside the tool. Waits for the tool page to finish loading first: IU tools set hidden form values
     * (e.g. Blueprint Manager's action=save) in click handlers, and a click before their scripts run submits
     * the form without them.
     */
    public void clickInTool(By by) {
        runInToolFrame(() -> {
            waitForPageLoad();
            click(by);
        });
    }

    public boolean isDisplayedInTool(By by) {
        return inToolFrame(() -> isDisplayedSoon(by));
    }

    public boolean isDisplayedInTool(By by, Duration timeout) {
        return inToolFrame(() -> isDisplayedWithin(by, timeout));
    }

    public boolean isAbsentInTool(By by) {
        return inToolFrame(() -> isAbsent(by));
    }

    public boolean isAbsentInTool(By by, Duration timeout) {
        return inToolFrame(() -> isAbsentWithin(by, timeout));
    }

    /** Whether a checkbox/radio in the tool is selected (it may be visually hidden, so only presence is awaited) */
    public boolean isSelectedInTool(By by) {
        return inToolFrame(() -> {
            existsSoon(by);
            return driver.findElement(by).isSelected();
        });
    }

    public boolean existsInTool(By by) {
        return inToolFrame(() -> existsSoon(by));
    }

    public String textInTool(By by) {
        return inToolFrame(() -> waitForVisible(by).getText().trim());
    }

    /** Wait for text in the tool to satisfy a condition; returns the last text seen (for assertion messages) */
    public String waitForTextInTool(By by, Predicate<String> condition) {
        return inToolFrame(() -> waitForText(by, condition, timeout()));
    }

    public int countInTool(By by) {
        return inToolFrame(() -> driver.findElements(by).size());
    }

    /** Wait (up to the default timeout) for {@code expected} matching elements; returns the last count seen */
    public int waitForCountInTool(By by, int expected) {
        return inToolFrame(() -> {
            int[] last = {-1};
            try {
                waiter(timeout()).until(d -> (last[0] = d.findElements(by).size()) == expected);
            } catch (org.openqa.selenium.TimeoutException e) {
                // caller asserts on the returned count
            }
            return last[0];
        });
    }

    public void typeInTool(By by, String text) {
        runInToolFrame(() -> {
            WebElement field = waitForVisible(by);
            field.clear();
            field.sendKeys(text);
        });
    }

    /** The tool says it can't connect to Canvas (a tool configuration problem): fail now with its explanation */
    private void failIfConnectError() {
        if (isDisplayed(CONNECT_ERROR_HEADING)) {
            String explanation = driver.findElements(By.tagName("p")).stream()
                    .map(p -> p.getText().trim())
                    .filter(t -> !t.isEmpty())
                    .findFirst().orElse("");
            throw new IllegalStateException("The tool could not connect to Canvas: " + explanation);
        }
    }

    /**
     * Wait for the tool to show {@code readyMarker}. The iframe is looked up afresh on every check, because
     * the step before may have started a page load: switching into the old page's iframe would wait forever.
     */
    public void waitForTool(By readyMarker) {
        try {
            waiter(TOOL_LOAD_TIMEOUT)
                    .ignoring(NoSuchFrameException.class)
                    .ignoring(StaleElementReferenceException.class)
                    .ignoring(NoSuchElementException.class)
                    .until(d -> {
                        d.switchTo().defaultContent();
                        List<WebElement> frames = d.findElements(By.cssSelector(CanvasConstants.TOOL_FRAME_CSS));
                        if (frames.isEmpty()) {
                            return false;
                        }
                        d.switchTo().frame(frames.get(0));
                        if (isDisplayed(readyMarker)) {
                            return true;
                        }
                        failIfConnectError();
                        return false;
                    });
        } finally {
            switchToDefaultContent();
        }
    }
}
