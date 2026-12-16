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

import io.cucumber.spring.ScenarioScope;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/** Canvas dashboard and global navigation (lib/common_pages/dashboard_page.rb). */
@Component
@ScenarioScope
@Lazy
public class DashboardPage extends CanvasPage {

    public static final By DASHBOARD_REGION = By.id("dashboard_header_container");
    public static final By CANVAS_TEST_WARNING = By.id("element_toggler_0");
    public static final By INBOX = By.id("global_nav_conversations_link");
    public static final By HELP = By.id("global_nav_help_link");
    public static final By ACCOUNT_PROFILE = By.id("global_nav_profile_link");
    public static final By COURSES_NAV = By.id("global_nav_courses_link");
    public static final By IU_TRIDENT = By.cssSelector("a.ic-app-header__logomark");
    /** IU's Start a New Course link */
    public static final By LMS_NEW_COURSE = By.id("lms_start_new_course");
    /** Canvas's own Start a New Course button (should be hidden) */
    public static final By CANVAS_NEW_COURSE = By.id("start_new_course");
    public static final By UNAUTHORIZED_ERROR = By.id("unauthorized_message");
    /** Container the global nav trays render into (it has no size of its own, so don't wait for it to be visible) */
    public static final By FLYOUT_MENU = By.id("nav-tray-portal");

    public DashboardPage(WebDriver driver) {
        super(driver);
    }

    public void waitForDashboard() {
        waitForVisible(DASHBOARD_REGION);
    }

    public void dismissTestWarning() {
        waitForVisible(CANVAS_TEST_WARNING).findElement(By.className("element_toggler")).click();
    }

    public void clickHelp() {
        clickUntil(HELP, d -> isDisplayed(HelpPage.ANY_HELP_LINK), "Help in the global nav");
    }

    /** Computed CSS value of the IU trident logo, e.g. "color" or "background-image" */
    public String tridentStyle(String property) {
        return waitForVisible(IU_TRIDENT).getCssValue(property);
    }

    /** Text of each paragraph on Canvas's (IU customized) unauthorized/404 page */
    public java.util.List<String> unauthorizedParagraphs() {
        return waitForVisible(UNAUTHORIZED_ERROR).findElements(By.tagName("p")).stream()
                .map(p -> p.getText().trim())
                .toList();
    }

    public void clickAccount() {
        clickUntil(ACCOUNT_PROFILE, d -> isDisplayed(FlyoutPage.ANY_TRAY_LINK), "Account in the global nav");
    }

    public void clickCourses() {
        clickUntil(COURSES_NAV, d -> isDisplayed(FlyoutPage.ANY_TRAY_LINK), "Courses in the global nav");
    }

    /** Click the IU trident logo, which returns to the dashboard */
    public void reloadDashboard() {
        click(IU_TRIDENT);
        waitForDashboard();
    }
}
