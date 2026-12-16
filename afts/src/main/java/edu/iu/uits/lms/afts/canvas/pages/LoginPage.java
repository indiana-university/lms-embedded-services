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
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/** Canvas local login page (/login/canvas). */
@Component
@ScenarioScope
@Lazy
@Slf4j
public class LoginPage extends CanvasPage {

    @FindBy(id = "pseudonym_session_unique_id")
    private WebElement usernameField;

    @FindBy(id = "pseudonym_session_password")
    private WebElement passwordField;

    @FindBy(css = "button[type='submit'], input[type='submit']")
    private WebElement loginButton;

    /** Canvas (Passenger) server error page, seen intermittently on beta */
    public static final By CANVAS_SERVER_ERROR = By.xpath("//title[contains(., 'something went wrong')]");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public void login(String username, String password) {
        log.info("Logging in to Canvas as {}", username);
        waitForVisible(usernameField).sendKeys(username);
        passwordField.sendKeys(password);
        loginButton.click();
    }

    /**
     * Open the login page, log in and wait for Canvas's global navigation.
     * Canvas beta intermittently serves "Web application could not be started"; retry once if so.
     */
    public void loginAndVerify(String loginUrl, String username, String password) {
        for (int attempt = 1; ; attempt++) {
            navigateTo(loginUrl);
            if (!driver.findElements(CANVAS_SERVER_ERROR).isEmpty() && attempt == 1) {
                log.warn("Canvas returned its server error page on the login page; retrying");
                continue;
            }
            login(username, password);
            if (isDisplayedSoon(DashboardPage.ACCOUNT_PROFILE)) {
                return;
            }
            boolean serverError = !driver.findElements(CANVAS_SERVER_ERROR).isEmpty();
            if (serverError && attempt == 1) {
                log.warn("Canvas returned its server error page after logging in; retrying");
                continue;
            }
            throw new IllegalStateException("Login as " + username + " did not reach Canvas"
                    + (serverError ? " (Canvas returned 'Web application could not be started')" : "")
                    + ". URL: " + driver.getCurrentUrl());
        }
    }
}
