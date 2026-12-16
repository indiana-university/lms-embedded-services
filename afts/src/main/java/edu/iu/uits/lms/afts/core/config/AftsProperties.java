package edu.iu.uits.lms.afts.core.config;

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

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

/** Generic AFT settings ({@code afts.*}), overridable with {@code -D afts.<property>=...}. */
@ConfigurationProperties(prefix = "afts")
@Data
public class AftsProperties {

    public static final String BROWSER_FIREFOX = "firefox";
    public static final String BROWSER_CHROME = "chrome";

    /** Where the browser runs: on this machine (default) or on a Selenium Grid */
    private DriverMode driverMode = DriverMode.LOCAL;
    /** Only used in {@link DriverMode#REMOTE} mode. CI and the dev container use http://selenium-hub:4444/wd/hub */
    private String seleniumGridUrl = "http://localhost:4444/wd/hub";
    /** The application under test */
    private String baseUrl;
    /** firefox or chrome */
    private String browser = BROWSER_FIREFOX;
    private boolean headless;
    private int windowWidth = 1400;
    private int windowHeight = 1400;
    private int readTimeoutSeconds = 120;
    /** Default for the explicit waits in the page helpers */
    private int waitTimeoutSeconds = 20;

    /** Shared password for all test users (usually from Vault) */
    private String password;

    /** Role name used in the feature files -> login id. Bracket keys ("[TA5]") to keep case and spaces. */
    private Map<String, String> roleMap = new HashMap<>();

    public enum DriverMode {
        /** A browser on this machine. Selenium Manager finds or downloads the driver (and the browser, if missing). */
        LOCAL,
        /** A browser on the Selenium Grid at {@code seleniumGridUrl} */
        REMOTE
    }

    public String getUsernameForRole(String role) {
        String username = roleMap.get(role);
        if (username == null) {
            throw new IllegalArgumentException("Role not configured: " + role);
        }
        return username;
    }
}
