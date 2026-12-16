package edu.iu.uits.lms.afts.core.steps;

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

import com.deque.html.axecore.results.Results;
import com.deque.html.axecore.results.Rule;
import com.deque.html.axecore.selenium.AxeBuilder;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Then;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Accessibility checks with axe-core. Iframes inside the checked region (e.g. Canvas's #tool_content) are
 * analyzed too.
 */
public class AxeSteps {

    @Autowired
    private WebDriver driver;

    private Scenario scenario;

    @Before
    public void captureScenario(Scenario scenario) {
        this.scenario = scenario;
    }

    @Then("the page should be axe clean")
    public void pageShouldBeAxeClean() {
        check(null, null);
    }

    @Then("the page should be axe clean within {string}")
    public void pageShouldBeAxeCleanWithin(String selector) {
        check(selector, null);
    }

    @Then("the page should be axe clean; excluding {string}")
    public void pageShouldBeAxeCleanExcluding(String selector) {
        check(null, selector);
    }

    private void check(String include, String exclude) {
        driver.switchTo().defaultContent();
        AxeBuilder builder = new AxeBuilder();
        if (include != null) {
            builder.include(List.of(include));
        }
        if (exclude != null) {
            builder.exclude(List.of(exclude));
        }
        Results results = builder.analyze(driver);
        List<Rule> violations = results.getViolations();
        if (!violations.isEmpty()) {
            String report = format(violations);
            scenario.attach(report, "text/plain", "axe violations");
            fail("Found " + violations.size() + " accessibility violation(s)"
                    + (include != null ? " within " + include : "") + ":\n" + report);
        }
    }

    private static String format(List<Rule> violations) {
        return violations.stream()
                .map(rule -> "- [" + rule.getImpact() + "] " + rule.getId() + ": " + rule.getHelp()
                        + " (" + rule.getHelpUrl() + ")\n"
                        + rule.getNodes().stream()
                                .map(node -> "    " + node.getTarget())
                                .collect(Collectors.joining("\n")))
                .collect(Collectors.joining("\n"));
    }
}
