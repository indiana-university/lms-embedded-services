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

/** Course People page (people_page.rb). */
@Component
@ScenarioScope
@Lazy
public class PeoplePage extends CanvasPage {

    public static final By PEOPLE_CONTENT = By.id("group_categories_tabs");
    /** The page's "More Options" (3 dots) button; each user row has its own al-trigger too */
    public static final By THREE_DOTS = By.cssSelector("#people-options button.al-trigger");
    public static final By MORE_OPTIONS_LINK = By.cssSelector("#people-options .al-options a");
    public static final By ROSTER_STATUS = By.id("eds-roster-status-report");
    public static final By PHOTO_ROSTER = linkContainingText("Photo Roster");
    public static final By BULK_REMOVE_USERS = By.id("eds-bulk-remove-users");

    public PeoplePage(WebDriver driver) {
        super(driver);
    }

    public void waitForPeople() {
        waitForVisible(PEOPLE_CONTENT);
    }

    public void openMoreOptions() {
        clickUntil(THREE_DOTS, d -> isDisplayed(MORE_OPTIONS_LINK), "People 3 dots menu");
    }
}
