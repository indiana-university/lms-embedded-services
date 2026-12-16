package edu.iu.uits.lms.afts.canvas.steps;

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

import edu.iu.uits.lms.afts.canvas.hooks.ToolFrameFailureReporter;
import edu.iu.uits.lms.afts.canvas.pages.SettingsPage;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Autowired;

/** Helpers for exploring pages while writing features (e.g. in @explore features, not nightly runs). */
public class DebugSteps {

    @Autowired
    private WebDriver driver;
    @Autowired
    private SettingsPage settingsPage;
    @Autowired
    private ToolFrameFailureReporter toolFrameReporter;

    private Scenario scenario;

    @Before
    public void captureScenario(Scenario scenario) {
        this.scenario = scenario;
    }

    @When("I open the {string} tool in Course Settings")
    public void openSettingsTool(String toolName) {
        settingsPage.clickLinkAndNavigate(SettingsPage.settingsToolLink(toolName), "Settings tool '" + toolName + "'");
        settingsPage.switchToToolFrame();
        settingsPage.switchToDefaultContent();
    }

    /** Attach the page and tool iframe HTML to the report so they can be reviewed */
    @Then("I capture the page for review")
    public void capturePage() throws InterruptedException {
        Thread.sleep(3000); // let the tool finish rendering
        driver.switchTo().defaultContent();
        scenario.log("URL: " + driver.getCurrentUrl());
        scenario.attach(driver.getPageSource(), "text/plain", "PageSource");
        toolFrameReporter.report(driver, scenario);
    }
}
