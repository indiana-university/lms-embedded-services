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

/** The global nav tray (Account and Courses flyouts) (profile_flyout_page.rb + courses_flyout_page.rb). */
@Component
@ScenarioScope
@Lazy
public class FlyoutPage extends CanvasPage {

    private static final String TRAY = "//*[@id='nav-tray-portal']";

    /** Any link in an open tray: the tray has rendered */
    public static final By ANY_TRAY_LINK = By.xpath(TRAY + "//a");

    // Account flyout
    public static final By PROFILE_SETTINGS = trayLink("Settings");
    public static final By PROFILE_PROFILE = trayLink("Profile");
    public static final By PROFILE_EPORTFOLIOS = By.xpath(TRAY + "//a[contains(normalize-space(.), 'ePortfolios')]");
    public static final By PROFILE_COURSELISTER = trayLink("Search, Filter, and Manage Courses");

    // Courses flyout
    public static final By ALL_COURSES = trayLink("All Courses");
    public static final By COURSELISTER_TOOL = By.id("eds-manage-courses-link");

    public FlyoutPage(WebDriver driver) {
        super(driver);
    }

    /** A link in the nav tray whose text is exactly {@code text} */
    public static By trayLink(String text) {
        return By.xpath(TRAY + "//a[normalize-space(.)=" + toXPathLiteral(text) + "]");
    }

    /** A course link in the Courses flyout. Matches on "contains" since the tray may truncate or decorate names. */
    public static By courseLink(String courseName) {
        return By.xpath(TRAY + "//a[contains(normalize-space(.), " + toXPathLiteral(courseName) + ")]");
    }
}
