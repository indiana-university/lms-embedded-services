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

import edu.iu.uits.lms.afts.core.ScenarioContext;
import edu.iu.uits.lms.afts.core.app.AppActions;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

/**
 * Steps whose meaning depends on which app the scenario is in (see {@link ScenarioContext#getApp()}).
 * Each app supplies an {@link AppActions} bean.
 */
public class AppSteps {

    @Autowired
    private ScenarioContext context;
    @Autowired(required = false)
    private List<AppActions> apps = List.of();

    @And("I click Save")
    public void clickSave() {
        actions().clickSave();
    }

    @Then("I click Continue")
    public void clickContinue() {
        actions().clickContinue();
    }

    @And("I click Submit")
    public void clickSubmit() {
        actions().clickSubmit();
    }

    @And("I click Cancel")
    public void clickCancel() {
        actions().clickCancel();
    }

    @And("I click Edit")
    public void clickEdit() {
        actions().clickEdit();
    }

    @And("I click Reset")
    public void clickReset() {
        actions().clickReset();
    }

    @And("I click Publish")
    public void clickPublish() {
        actions().clickPublish();
    }

    @And("I click Preview")
    public void clickPreview() {
        actions().clickPreview();
    }

    @And("I select term {string}")
    public void selectTerm(String term) {
        actions().selectTerm(term);
    }

    @Then("I expect to see the error message")
    public void expectErrorMessage() {
        actions().expectErrorMessage();
    }

    @Then("I expect to see the success message")
    public void expectSuccessMessage() {
        actions().expectSuccessMessage();
    }

    private AppActions actions() {
        String app = context.getApp();
        return apps.stream()
                .filter(a -> a.app().equals(app))
                .findFirst()
                .orElseThrow(() -> new UnsupportedOperationException("No AppActions registered for app: " + app));
    }
}
