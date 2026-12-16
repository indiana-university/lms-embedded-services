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
import edu.iu.uits.lms.afts.canvas.pages.LoginPage;
import edu.iu.uits.lms.afts.core.ScenarioContext;
import edu.iu.uits.lms.afts.core.config.AftsProperties;
import io.cucumber.java.en.Given;
import org.springframework.beans.factory.annotation.Autowired;

public class LoginSteps {

    @Autowired
    private AftsProperties aftsProperties;
    @Autowired
    private CanvasUrls canvasUrls;
    @Autowired
    private LoginPage loginPage;
    @Autowired
    private ScenarioContext context;

    @Given("I am logged in as {string}")
    public void userLogin(String role) {
        String username = aftsProperties.getUsernameForRole(role);
        String password = aftsProperties.getPassword();
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("afts.password is not set. It normally comes from Vault (check your "
                    + "Vault token) or from security.properties.");
        }

        loginPage.loginAndVerify(canvasUrls.loginUrl(), username, password);

        context.setRole(role);
        context.setUsername(username);
    }
}
