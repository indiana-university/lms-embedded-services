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

import org.junit.jupiter.api.Test;
import org.openqa.selenium.Proxy;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WebDriverConfigProxyTest {

    @Test
    void noProxyConfiguredMeansNoProxyCapability() {
        assertNull(WebDriverConfig.browserProxy(new AftsProperties.ProxySettings()));
    }

    @Test
    void blankValuesCountAsUnset() {
        AftsProperties.ProxySettings settings = new AftsProperties.ProxySettings();
        settings.setHttp(" ");
        settings.setHttps("");
        assertNull(WebDriverConfig.browserProxy(settings));
    }

    @Test
    void schemeAndTrailingSlashAreStrippedToHostAndPort() {
        AftsProperties.ProxySettings settings = new AftsProperties.ProxySettings();
        settings.setHttp("http://proxy.example.edu:8080");
        settings.setHttps("http://proxy.example.edu:8443/");
        settings.setNoProxy("localhost,.iu.edu");

        Proxy proxy = WebDriverConfig.browserProxy(settings);

        assertEquals(Proxy.ProxyType.MANUAL, proxy.getProxyType());
        assertEquals("proxy.example.edu:8080", proxy.getHttpProxy());
        assertEquals("proxy.example.edu:8443", proxy.getSslProxy());
        assertEquals("localhost,.iu.edu", proxy.getNoProxy());
    }

    @Test
    void httpsAloneIsEnough() {
        AftsProperties.ProxySettings settings = new AftsProperties.ProxySettings();
        settings.setHttps("proxy.example.edu:8443");

        Proxy proxy = WebDriverConfig.browserProxy(settings);

        assertNull(proxy.getHttpProxy());
        assertEquals("proxy.example.edu:8443", proxy.getSslProxy());
    }

    /** The shared AFT workflow sets these exact names; AFTS_PROXY_NO_PROXY would bind to afts.proxy.no.proxy instead */
    @Test
    void bindsFromTheEnvironmentVariablesTheWorkflowSets() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().replace(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                new SystemEnvironmentPropertySource(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                        Map.of("AFTS_PROXY_HTTP", "http://proxy.example.edu:8080",
                                "AFTS_PROXY_HTTPS", "http://proxy.example.edu:8443",
                                "AFTS_PROXY_NOPROXY", "localhost,.iu.edu",
                                "AFTS_PAGE_LOAD_TIMEOUT_SECONDS", "45")));

        AftsProperties props = Binder.get(environment).bind("afts", AftsProperties.class).get();

        assertEquals("http://proxy.example.edu:8080", props.getProxy().getHttp());
        assertEquals("http://proxy.example.edu:8443", props.getProxy().getHttps());
        assertEquals("localhost,.iu.edu", props.getProxy().getNoProxy());
        assertEquals(45, props.getPageLoadTimeoutSeconds());
    }
}
