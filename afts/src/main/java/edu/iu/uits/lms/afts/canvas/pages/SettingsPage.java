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

import java.time.Duration;

/** Course Settings (lib/common_pages/settings_page.rb). */
@Component
@ScenarioScope
@Lazy
public class SettingsPage extends CanvasPage {

    /** Canvas keeps changing this markup (tab-details -> tab-details-mount, h2 text), so match loosely */
    public static final By COURSE_DETAILS_TITLE =
            By.xpath("//*[self::h1 or self::h2 or self::h3][contains(normalize-space(.), 'Course Details')]");
    /** Canvas's course details form; long-standing fallback marker for the settings page */
    public static final By COURSE_FORM = By.id("course_form");
    public static final By COURSE_SETTINGS = By.cssSelector("div.coursesettings");
    public static final By SETTINGS_RIGHT_NAV = By.id("right-side");
    public static final By COURSE_CODE = By.id("course_course_code");

    // IU (eds) tools in the right side nav
    /**
     * IU's Course Unlocker button, added by IU.js. Its label shows the action ("Unlock Course" when locked).
     * Canvas's own "Lock Status" LTI link is hidden by IU and is not what we test.
     */
    public static final By COURSE_UNLOCKER = By.id("eds-course-locker");
    /** Status text shown on Settings for a locked / unlocked course */
    public static final By LOCKED_TEXT = tagContainingText("span",
            "Course participation is limited to term start and end dates.");
    public static final By UNLOCKED_TEXT = tagContainingText("span",
            "Course participation is limited to course start and end dates. Any section dates created in the course may override course dates.");
    public static final By BLUEPRINT_MANAGER = By.id("eds-blueprint-manager");
    public static final By CROSSLISTING_ASSISTANT = linkWithText("Cross-listing Assistant");
    public static final By APPLY_COURSE_TEMPLATE = linkContainingText("Apply Course Template");
    public static final By REAPPLY_TEMPLATE = By.id("eds-reapply-default-template");
    public static final By COURSE_SETUP_WIZARD = linkWithText("Course Setup Wizard");
    public static final By IMPORT_COURSE_CONTENT = linkContainingText("Import Course Content");
    public static final By EDIT_COURSE_APPS = By.id("eds-edit-course-apps");

    // Canvas links IU hides
    public static final By DELETE_CONTENT = linkWithText("Delete All Course Content");
    public static final By RESET_CONTENT = By.id("reset_course_content_dialog");
    public static final By CONCLUDE_COURSE = linkWithText("Conclude this Course");
    public static final By DELETE_COURSE = linkWithText("Delete this Course");
    public static final By CANVAS_REAPPLY_TEMPLATE = linkContainingText("Reapply Default Template");
    public static final By CANVAS_LOCK_STATUS = linkWithText("Canvas Lock Status");
    /** Canvas's Blueprint Manager link has no id, so it is any Blueprint Manager link that isn't ours */
    public static final By CANVAS_BLUEPRINT_MANAGER =
            By.xpath("//a[normalize-space(.)='Blueprint Manager' and not(@id='eds-blueprint-manager')]");

    // Tabs
    public static final By SECTIONS_TAB = By.id("sections_tab");
    public static final By SECTIONS = By.xpath("//*[@id='tab-sections' or @id='sections_tab']/descendant-or-self::*[normalize-space(.)='Sections']");
    public static final By COURSE_SECTIONS = By.id("sections");
    public static final By APPS_TAB = By.id("tab-tools");
    public static final By NAVIGATION_TAB = By.id("navigation-link");

    // Sections
    public static final By EDIT_SECTION = By.cssSelector("a.edit_section_link");
    public static final By CROSSLIST_SECTION = linkWithText("Cross-List this Section");
    public static final By DE_CROSSLIST_SECTION = linkWithText("De-Cross-List this Section");
    public static final By RE_CROSSLIST_SECTION = linkWithText("Re-Cross-List this Section");
    public static final By CROSSLIST_SECTION_CLASS = By.cssSelector("a.crosslist_link");
    public static final By UNCROSSLIST_SECTION_CLASS = By.cssSelector("a.uncrosslist_link");

    // Apps / Navigation
    public static final By VIEW_APP_CONFIG = buttonContainingText("View App Configurations");
    public static final By ADD_APP = By.id("add-app-button");
    public static final By HONORLOCK = linkContainingText("Honorlock");

    public static final String LOCK_COURSE = "Lock Course";
    public static final String UNLOCK_COURSE = "Unlock Course";

    public SettingsPage(WebDriver driver) {
        super(driver);
    }

    /** Wait for the Course Details tab of Settings to load */
    public void waitForCourseDetails() {
        waiter(timeout()).withMessage("Course Settings (Course Details) to load")
                .until(d -> d.getCurrentUrl().contains("/settings")
                        && (isDisplayed(COURSE_DETAILS_TITLE) || isDisplayed(COURSE_FORM)));
    }

    /** An LTI tool link in the Settings right side nav (course_settings_sub_navigation placement) */
    public static By settingsToolLink(String text) {
        return By.xpath("//aside[@id='right-side']//a[contains(@class, 'course-settings-sub-navigation-lti')"
                + " and normalize-space(.)=" + toXPathLiteral(text) + "]");
    }

    /** Link to a section on the Sections tab, e.g. View'em's section */
    public static By sectionLink(String courseId, String sectionId) {
        return By.cssSelector("a[href$='/courses/" + courseId + "/sections/" + sectionId + "']");
    }

    /** Click Unlock Course / Lock Course and wait for the link to flip to the other state */
    public void toggleCourseLock(String expectedCurrentText) {
        String newText = UNLOCK_COURSE.equals(expectedCurrentText) ? LOCK_COURSE : UNLOCK_COURSE;
        click(COURSE_UNLOCKER);
        waiter(Duration.ofSeconds(30)).until(d -> newText.equals(d.findElement(COURSE_UNLOCKER).getText().trim()));
    }

    /** Locked courses show "Unlock Course" on the unlocker button */
    public boolean isCourseLocked() {
        return UNLOCK_COURSE.equals(scrollTo(COURSE_UNLOCKER).getText().trim());
    }

    public boolean isCourseCodeDisabled() {
        return !waitForVisible(COURSE_CODE).isEnabled();
    }
}
