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
    /** How long this client waits for the Grid to answer one command */
    private int readTimeoutSeconds = 120;
    /**
     * How long the browser waits for a page to load. Keep it below {@link #readTimeoutSeconds}, so a page that never
     * loads fails as a page-load timeout instead of a bare client {@code TimeoutException}.
     */
    private int pageLoadTimeoutSeconds = 90;
    /** Default for the explicit waits in the page helpers */
    private int waitTimeoutSeconds = 20;

    /**
     * Proxy the browser uses to reach the app under test, passed as the WebDriver proxy capability (browsers on a
     * Grid node don't reliably honor http_proxy/https_proxy). Unset (the default) leaves the browser's own setting.
     */
    private ProxySettings proxy = new ProxySettings();

    /** Shared password for all test users (usually from Vault) */
    private String password;

    /** Role name used in the feature files -> login id. Bracket keys ("[TA5]") to keep case and spaces. */
    private Map<String, String> roleMap = new HashMap<>();

    /**
     * {@code afts.proxy.*}. As environment variables: {@code AFTS_PROXY_HTTP}, {@code AFTS_PROXY_HTTPS} and
     * {@code AFTS_PROXY_NOPROXY}.
     */
    @Data
    public static class ProxySettings {
        /** Proxy for http URLs, as host:port (a leading scheme such as http:// is ignored) */
        private String http;
        /** Proxy for https URLs, as host:port (a leading scheme such as http:// is ignored) */
        private String https;
        /** Comma-separated hosts or domains that skip the proxy, e.g. localhost,.iu.edu */
        private String noProxy;
    }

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
