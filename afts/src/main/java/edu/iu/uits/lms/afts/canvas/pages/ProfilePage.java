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

/** User account Settings/Profile pages (profile_page.rb). */
@Component
@ScenarioScope
@Lazy
public class ProfilePage extends CanvasPage {

    public static final By PROFILE_SETTINGS_TITLE = tagContainingText("h1", "'s Settings");
    public static final By ACCESS_TOKEN = By.id("eds-new-access-token");
    public static final By CANVAS_TOKEN = By.id("token_details_dialog");
    public static final By NEW_COURSE = linkWithText("Start a New Course");
    public static final By MULTI_MESSAGES = linkWithText("Multicourse Messages");
    public static final By DEFAULT_EMAIL = By.cssSelector("i[class*='icon-star']");
    public static final By PRONOUN_TEXT = By.id("eds-pronoun-text");

    public static final String IU_ACCESS_TOKEN_URL =
            "https://servicenow.iu.edu/kb?id=kb_article_view&sysparm_article=KB0027481";

    public ProfilePage(WebDriver driver) {
        super(driver);
    }
}
