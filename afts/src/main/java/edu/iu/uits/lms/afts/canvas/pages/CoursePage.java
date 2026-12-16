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

/** A Canvas course: the course navigation menu and home page (course_page.rb + menu_mod.rb). */
@Component
@ScenarioScope
@Lazy
public class CoursePage extends CanvasPage {

    public static final By COURSE_TITLE = By.cssSelector("h1.course-title");
    public static final By HOMEPAGE_ANNOUNCEMENTS = By.id("announcements_on_home_page");

    public CoursePage(WebDriver driver) {
        super(driver);
    }

    /** A link in the course navigation menu, e.g. "Settings", "People", "View'em" */
    public static By courseMenuLink(String text) {
        return By.xpath("//*[@id='section-tabs' or @id='left-side']//a[normalize-space(.)=" + toXPathLiteral(text) + "]");
    }

    /** Click a course menu link and confirm Canvas navigated to it */
    public void clickCourseMenu(String text) {
        clickLinkAndNavigate(courseMenuLink(text), "course menu '" + text + "'");
    }

    /** Click a course menu link that opens its tool in a new window (e.g. QM Advantage) */
    public void clickCourseMenuOpeningWindow(String text) {
        clickOpeningNewWindow(courseMenuLink(text), "course menu '" + text + "' (new window)");
    }

    public void waitForHomepage() {
        waitForVisible(HOMEPAGE_ANNOUNCEMENTS);
    }
}
