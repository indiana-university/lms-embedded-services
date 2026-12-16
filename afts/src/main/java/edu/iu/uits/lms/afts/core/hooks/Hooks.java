package edu.iu.uits.lms.afts.core.hooks;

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

import io.cucumber.java.After;
import io.cucumber.java.Scenario;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

/** Attaches failure details to the report and closes the browser after every scenario. */
@Slf4j
public class Hooks {

    @Autowired
    private WebDriver driver;

    @Autowired(required = false)
    private List<FailureReporter> failureReporters = List.of();

    @After
    public void tearDown(Scenario scenario) {
        try {
            if (scenario.isFailed()) {
                attachFailureDetails(scenario);
            }
        } finally {
            driver.quit();
            log.info("Browser closed.");
        }
    }

    /** Screenshot, URL and page source, then whatever the registered {@link FailureReporter}s add */
    public void attachFailureDetails(Scenario scenario) {
        try {
            driver.switchTo().defaultContent();
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", "FailedScreenshot");
            scenario.log("URL at failure: " + driver.getCurrentUrl());
            scenario.attach(driver.getPageSource(), "text/plain", "PageSource");
        } catch (Exception e) {
            log.warn("Unable to capture failure details", e);
        }
        for (FailureReporter reporter : failureReporters) {
            try {
                reporter.report(driver, scenario);
            } catch (Exception e) {
                log.warn("Failure reporter {} failed", reporter.getClass().getSimpleName(), e);
            }
        }
    }
}
