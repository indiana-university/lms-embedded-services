package edu.iu.uits.lms.afts.canvas.tools;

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
import edu.iu.uits.lms.afts.canvas.pages.ToolPage;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;

import java.util.function.Function;

/**
 * {@link CanvasToolLogin.ToolFrame} backed by WebDriver. Every lookup switches into the tool iframe afresh,
 * so nothing located before a navigation (or in another frame) is reused - reusing one raises Firefox's
 * "element ... is not known in the current browsing context". WebDriver is always left on the top document.
 */
class SeleniumToolFrame implements CanvasToolLogin.ToolFrame {

    /** Error message on the IU tools' shared error page (lms-canvas-common error template) */
    static final By TOOL_ERROR = By.id("errorMessage");

    private final WebDriver driver;
    private final By ready;

    SeleniumToolFrame(WebDriver driver, By ready) {
        this.driver = driver;
        this.ready = ready;
    }

    private <T> T inFrame(Function<WebDriver, T> action) {
        driver.switchTo().defaultContent();
        driver.switchTo().frame(driver.findElement(By.cssSelector(CanvasConstants.TOOL_FRAME_CSS)));
        try {
            return action.apply(driver);
        } finally {
            try {
                driver.switchTo().defaultContent();
            } catch (WebDriverException ignored) {
                // nothing more we can do
            }
        }
    }

    private boolean displayed(By by) {
        return inFrame(d -> d.findElements(by).stream().anyMatch(WebElement::isDisplayed));
    }

    @Override
    public boolean toolReady() {
        return displayed(ready);
    }

    @Override
    public boolean connectPresent() {
        return displayed(By.id(CanvasToolLogin.CONNECT_ID));
    }

    @Override
    public boolean connectLoading() {
        return inFrame(d -> {
            String classes = d.findElement(By.id(CanvasToolLogin.CONNECT_ID)).getDomAttribute("class");
            return classes != null && classes.contains(CanvasToolLogin.CONNECT_LOADING_CLASS);
        });
    }

    @Override
    public boolean consentPresent() {
        return displayed(By.cssSelector(CanvasToolLogin.CONSENT_CSS));
    }

    @Override
    public void clickConnect() {
        inFrame(d -> {
            d.findElement(By.id(CanvasToolLogin.CONNECT_ID)).click();
            return null;
        });
    }

    @Override
    public void clickConsent() {
        inFrame(d -> {
            d.findElement(By.cssSelector(CanvasToolLogin.CONSENT_CSS)).click();
            return null;
        });
    }

    @Override
    public Object script(String javascript) {
        try {
            return inFrame(d -> ((JavascriptExecutor) d).executeScript(javascript));
        } catch (WebDriverException e) {
            return null;
        }
    }

    @Override
    public String toolError() {
        return inFrame(d -> {
            if (d.findElements(ToolPage.CONNECT_ERROR_HEADING).stream().anyMatch(WebElement::isDisplayed)) {
                // the tool's Canvas OAuth/LTI setup is broken; its first paragraph explains why
                return "Unable to connect your Canvas account: " + d.findElements(By.tagName("p")).stream()
                        .map(p -> p.getText().trim()).filter(t -> !t.isEmpty()).findFirst().orElse("");
            }
            return d.findElements(TOOL_ERROR).stream()
                    .filter(WebElement::isDisplayed)
                    .map(e -> e.getText().trim())
                    .findFirst()
                    .orElse(null);
        });
    }

    @Override
    public String topUrl() {
        return driver.getCurrentUrl();
    }
}
