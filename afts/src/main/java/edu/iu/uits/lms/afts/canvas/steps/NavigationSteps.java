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

import edu.iu.uits.lms.afts.canvas.CanvasUrls;
import edu.iu.uits.lms.afts.canvas.config.CanvasAftsProperties;
import edu.iu.uits.lms.afts.canvas.pages.AccessDeniedPage;
import edu.iu.uits.lms.afts.canvas.pages.CoursePage;
import edu.iu.uits.lms.afts.canvas.pages.DashboardPage;
import edu.iu.uits.lms.afts.canvas.pages.FlyoutPage;
import edu.iu.uits.lms.afts.canvas.pages.PeoplePage;
import edu.iu.uits.lms.afts.canvas.pages.ProfilePage;
import edu.iu.uits.lms.afts.canvas.pages.SettingsPage;
import edu.iu.uits.lms.afts.canvas.tools.CanvasToolLaunch;
import edu.iu.uits.lms.afts.canvas.tools.CanvasToolLogin;
import edu.iu.uits.lms.afts.core.ScenarioContext;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Getting around Canvas: course sites, the course menu, global nav and flyouts. Course menu items that are LTI
 * tools are launched through their {@link CanvasToolLaunch} bean.
 */
public class NavigationSteps {

    /** Name of the IU Course Lister tool for the account/Courses flyout steps (needs a {@link CanvasToolLaunch}) */
    public static final String COURSELISTER = "courselister";

    /** Course menu tools that open in a new browser window */
    static final Set<String> NEW_WINDOW_TOOLS = Set.of("QM Advantage");

    public static final String IN_PORTAL = "in portal";
    public static final String NO_PORTAL = "no portal";

    @Autowired
    private WebDriver driver;
    @Autowired
    private CanvasAftsProperties canvasProperties;
    @Autowired
    private CanvasUrls canvasUrls;
    @Autowired
    private ScenarioContext context;
    @Autowired
    private DashboardPage dashboardPage;
    @Autowired
    private CoursePage coursePage;
    @Autowired
    private SettingsPage settingsPage;
    @Autowired
    private PeoplePage peoplePage;
    @Autowired
    private FlyoutPage flyoutPage;
    @Autowired
    private AccessDeniedPage accessDeniedPage;
    @Autowired(required = false)
    private List<CanvasToolLaunch> toolLaunches = List.of();

    @And("I enter the {string} site")
    public void enterSite(String siteKey) {
        CanvasAftsProperties.Site site = canvasProperties.getSite(siteKey);
        context.setApp(site.getApp());
        coursePage.navigateTo(canvasUrls.courseUrl(site.getCourseId()));
    }

    @And("I click {string} on the course menu")
    public void clickCourseMenu(String menuItem) {
        if (NEW_WINDOW_TOOLS.contains(menuItem)) {
            // opens in a new window; "I switch to the new window" follows
            coursePage.clickCourseMenuOpeningWindow(menuItem);
            return;
        }
        coursePage.clickCourseMenu(menuItem);
        Optional<CanvasToolLaunch> tool = toolLaunch(menuItem);
        if (tool.isPresent()) {
            completeLaunch(tool.get());
            return;
        }
        switch (menuItem) {
            case "Settings" -> settingsPage.waitForCourseDetails();
            case "People" -> peoplePage.waitForPeople();
            default -> coursePage.waitForPageLoad();
        }
    }

    @And("I click Account in the navigation")
    public void clickAccount() {
        dashboardPage.clickAccount();
    }

    @Then("I click {string} for my account")
    public void clickAccountLink(String link) {
        switch (link) {
            case "Settings" -> {
                flyoutPage.click(FlyoutPage.PROFILE_SETTINGS);
                flyoutPage.waitForVisible(ProfilePage.PROFILE_SETTINGS_TITLE);
            }
            case "Profile" -> flyoutPage.click(FlyoutPage.PROFILE_PROFILE);
            case "ePortfolios" -> flyoutPage.click(FlyoutPage.PROFILE_EPORTFOLIOS);
            case COURSELISTER -> {
                flyoutPage.click(FlyoutPage.PROFILE_COURSELISTER);
                completeLaunch(requiredToolLaunch(COURSELISTER));
            }
            default -> throw new IllegalArgumentException("Unknown account link: " + link);
        }
    }

    @And("I click on Courses in the navigation")
    public void clickCourses() {
        dashboardPage.clickCourses();
    }

    @And("click All Courses in the flyout menu")
    public void clickAllCourses() {
        flyoutPage.click(FlyoutPage.ALL_COURSES);
        flyoutPage.waitForPageLoad();
    }

    @Then("I should see {string} in the Courses flyout menu")
    public void shouldSeeInCoursesFlyout(String siteKey) {
        By link = FlyoutPage.courseLink(canvasProperties.getSite(siteKey).getName());
        assertTrue(flyoutPage.isDisplayedSoon(link), siteKey + " should be in the Courses flyout");
    }

    @Then("I should not see {string} in the Courses flyout menu")
    public void shouldNotSeeInCoursesFlyout(String siteKey) {
        By link = FlyoutPage.courseLink(canvasProperties.getSite(siteKey).getName());
        assertTrue(flyoutPage.isAbsent(link), siteKey + " should not be in the Courses flyout");
    }

    @And("I click {string} in the Courses flyout menu")
    public void clickInCoursesFlyout(String item) {
        if (COURSELISTER.equals(item)) {
            flyoutPage.click(FlyoutPage.COURSELISTER_TOOL);
            completeLaunch(requiredToolLaunch(COURSELISTER));
            return;
        }
        CanvasAftsProperties.Site site = canvasProperties.getSite(item);
        context.setApp(site.getApp());
        flyoutPage.scrollTo(FlyoutPage.courseLink(site.getName())).sendKeys(Keys.RETURN);
        flyoutPage.waitForPageLoad();
    }

    @And("I click Help in the navigation")
    public void clickHelp() {
        dashboardPage.clickHelp();
    }

    @And("I reload Canvas dashboard")
    public void reloadDashboard() {
        dashboardPage.reloadDashboard();
    }

    @And("I am redirected to the Course homepage")
    public void redirectedToCourseHomepage() {
        coursePage.waitForHomepage();
    }

    /** Used when an action opens a new tab/window and you need to test that new window */
    @And("I switch to the new window")
    public void switchToNewWindow() {
        dashboardPage.switchToNewWindow();
    }

    /** Kept for parity with the Ruby suite. Prefer waiting for something specific. */
    @And("I wait {string} seconds")
    public void waitSeconds(String seconds) throws InterruptedException {
        Thread.sleep((long) (Double.parseDouble(seconds) * 1000));
    }

    @Then("I should see the Access Denied page {string}")
    public void shouldSeeAccessDenied(String portalOption) {
        switch (portalOption) {
            case IN_PORTAL -> assertTrue(accessDeniedPage.isShownInPortal(), "Access Denied should show in the Canvas portal");
            case NO_PORTAL -> assertTrue(accessDeniedPage.isShown(), "Access Denied page should show");
            default -> throw new IllegalArgumentException("Portal option not valid: " + portalOption);
        }
    }

    @When("I go to the Canvas dashboard")
    public void goToDashboard() {
        dashboardPage.navigateTo(canvasUrls.baseUrl());
        dashboardPage.waitForDashboard();
    }

    private Optional<CanvasToolLaunch> toolLaunch(String name) {
        return toolLaunches.stream().filter(t -> t.name().equals(name)).findFirst();
    }

    private CanvasToolLaunch requiredToolLaunch(String name) {
        return toolLaunch(name).orElseThrow(() -> new IllegalStateException(
                "No CanvasToolLaunch bean registered for '" + name + "'"));
    }

    private void completeLaunch(CanvasToolLaunch tool) {
        CanvasToolLogin.forDriver(driver, tool.readyMarker()).complete();
    }
}
