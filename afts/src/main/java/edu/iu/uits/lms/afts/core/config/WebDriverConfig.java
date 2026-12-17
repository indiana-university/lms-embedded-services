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

import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.Proxy;
import org.openqa.selenium.SessionNotCreatedException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.AbstractDriverOptions;
import org.openqa.selenium.remote.HttpCommandExecutor;
import org.openqa.selenium.remote.LocalFileDetector;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.remote.http.ClientConfig;
import org.openqa.selenium.remote.http.jdk.ConnectionException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.util.StringUtils;

import java.net.ConnectException;
import java.net.URI;
import java.nio.channels.UnresolvedAddressException;
import java.time.Duration;

/**
 * One WebDriver per scenario: a browser on this machine, or on a Selenium Grid with {@code afts.driver-mode=remote}.
 * {@code Hooks} quits it after each scenario.
 */
@Configuration
@Slf4j
public class WebDriverConfig {

    private final AftsProperties props;

    public WebDriverConfig(AftsProperties props) {
        this.props = props;
        log.info("Starting Cucumber with {} ({} driver, headless: {}), pointing at {}",
                props.getBrowser(), props.getDriverMode(), props.isHeadless(), props.getBaseUrl());
        if (props.getPageLoadTimeoutSeconds() >= props.getReadTimeoutSeconds()) {
            log.warn("afts.page-load-timeout-seconds ({}) is not below afts.read-timeout-seconds ({}): a page that never"
                    + " loads will fail as a bare client TimeoutException", props.getPageLoadTimeoutSeconds(),
                    props.getReadTimeoutSeconds());
        }
    }

    @Bean(destroyMethod = "")
    @Scope("cucumber-glue")
    public WebDriver webDriver() throws Exception {
        AbstractDriverOptions<?> options = AftsProperties.BROWSER_CHROME.equalsIgnoreCase(props.getBrowser())
                ? chromeOptions()
                : firefoxOptions();
        options.setPageLoadTimeout(Duration.ofSeconds(props.getPageLoadTimeoutSeconds()));
        Proxy proxy = browserProxy(props.getProxy());
        if (proxy != null) {
            log.info("Browser proxy: http={}, https={}, no proxy for {}", proxy.getHttpProxy(), proxy.getSslProxy(),
                    proxy.getNoProxy());
            options.setProxy(proxy);
        }

        RemoteWebDriver driver = props.getDriverMode() == AftsProperties.DriverMode.REMOTE
                ? remoteDriver(options)
                : switch (options) {
                    case ChromeOptions chrome -> new ChromeDriver(chrome);
                    case FirefoxOptions firefox -> new FirefoxDriver(firefox);
                    default -> throw new IllegalStateException("Unsupported browser options: " + options.getClass());
                };
        driver.manage().window().setSize(new Dimension(props.getWindowWidth(), props.getWindowHeight()));
        return driver;
    }

    private RemoteWebDriver remoteDriver(AbstractDriverOptions<?> options) throws Exception {
        ClientConfig clientConfig = ClientConfig.defaultConfig()
                .baseUri(new URI(props.getSeleniumGridUrl()))
                .readTimeout(Duration.ofSeconds(props.getReadTimeoutSeconds()));
        try {
            RemoteWebDriver driver = new RemoteWebDriver(new HttpCommandExecutor(clientConfig), options);
            // The browser runs on the Grid, so file uploads must be streamed from this machine
            driver.setFileDetector(new LocalFileDetector());
            return driver;
        } catch (SessionNotCreatedException e) {
            if (isConnectionFailure(e)) {
                throw new IllegalStateException("Can't reach the Selenium Grid at " + props.getSeleniumGridUrl()
                        + " (afts.driver-mode=remote). Start one (e.g. docker run -d -p 4444:4444 --shm-size=2g"
                        + " selenium/standalone-firefox), point -D afts.selenium-grid-url at it, or drop"
                        + " afts.driver-mode=remote to use a browser on this machine.", e);
            }
            throw e;
        }
    }

    /**
     * The WebDriver proxy capability for {@code afts.proxy.*}, or null when neither an http nor an https proxy is set.
     * Chromedriver and geckodriver turn it into the browser's own proxy settings, which (unlike http_proxy/https_proxy
     * in the node's environment) the browser always honors.
     */
    static Proxy browserProxy(AftsProperties.ProxySettings settings) {
        String http = hostAndPort(settings.getHttp());
        String https = hostAndPort(settings.getHttps());
        if (http == null && https == null) {
            return null;
        }
        Proxy proxy = new Proxy().setProxyType(Proxy.ProxyType.MANUAL);
        if (http != null) {
            proxy.setHttpProxy(http);
        }
        if (https != null) {
            proxy.setSslProxy(https);
        }
        if (StringUtils.hasText(settings.getNoProxy())) {
            proxy.setNoProxy(settings.getNoProxy().trim());
        }
        return proxy;
    }

    /** "http://host:8080/" -> "host:8080"; blank -> null. WebDriver wants host:port, proxy env vars carry a scheme. */
    private static String hostAndPort(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim().replaceFirst("^[A-Za-z][A-Za-z0-9+.-]*://", "").replaceFirst("/+$", "");
    }

    private static boolean isConnectionFailure(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ConnectionException || t instanceof ConnectException
                    || t instanceof UnresolvedAddressException) {
                return true;
            }
        }
        return false;
    }

    private FirefoxOptions firefoxOptions() {
        FirefoxOptions options = new FirefoxOptions();
        // Allow iframes (e.g. LTI tools) to redirect the top-level page without a user click. Otherwise Firefox's
        // framebusting intervention blocks it with "Firefox prevented this site from redirecting".
        options.addPreference("dom.security.framebusting_intervention.enabled", false);
        // Don't block pop-ups/new windows
        options.addPreference("dom.disable_open_during_load", false);
        if (props.isHeadless()) {
            options.addArguments("--headless");
        }
        return options;
    }

    private ChromeOptions chromeOptions() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--disable-infobars", "--disable-popup-blocking", "--no-sandbox",
                "--disable-dev-shm-usage");
        if (props.isHeadless()) {
            options.addArguments("--headless=new");
        }
        return options;
    }
}
