package edu.iu.uits.lms.afts.canvas.tools;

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
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.NoSuchFrameException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

/**
 * Completes a Canvas LTI tool launch that may require the tool's Canvas OAuth2 connection
 * (lms-embedded-services canvas-oauth2-client 7.1.3+). The whole round trip happens inside the LTI
 * iframe, exactly as a real user sees it:
 *
 * <pre>
 *   tool shows "Connect your Canvas account"  --click-->  tool /oauth2/authorization/...
 *     --> Canvas /login/oauth2/auth --> Canvas consent page  --Authorize-->
 *     tool /login/oauth2/code/... (token saved) --> tool redirects to its launch page
 * </pre>
 *
 * Canvas skips the consent page for trusted or force_token_reuse developer keys, so it is optional.
 * <p>
 * Java port of the Ruby lib/canvas_tool_login.rb. Enable DEBUG logging for this class
 * ({@code -D logging.level.edu.iu.uits.lms.afts.canvas.tools=DEBUG}) to log each step.
 * <p>
 * Usage, right after clicking the tool's course-menu link:
 * <pre>
 *   CanvasToolLogin.forDriver(driver, By.xpath("//h1[normalize-space(.)='Tool heading']")).complete();
 * </pre>
 * {@code ready} must match only the loaded tool (inside the tool_content iframe), not its connection page.
 */
@Slf4j
public class CanvasToolLogin {

    public static final String CONNECT_ID = "connect-canvas-button";
    /**
     * Canvas renders Authorize with Rails submit_tag: {@code <input type="submit" name="commit" value="Authorize">}
     * inside form#oauth2_accept_form. Match only that input: with Canvas's oauth2_deny_post feature on, Cancel is a
     * {@code <button type="submit" form="oauth2_deny_form">} placed inside the same form, before Authorize.
     */
    public static final String CONSENT_CSS = "#oauth2_accept_form input[type=submit][name=commit]";
    /** connectCanvas.html's own script adds this class to the Connect button when it is clicked. */
    public static final String CONNECT_LOADING_CLASS = "rvt-button--loading";
    /**
     * Set on the connection page's window just before clicking Connect. A connection page without it
     * is a newly loaded one, i.e. the OAuth round trip finished and the tool asked to connect again.
     */
    public static final String CLICK_MARKER = "__canvasToolLoginClicked";

    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(60);

    /** Raised for elements of a page the iframe is navigating away from; the next check searches again. */
    static final List<Class<? extends Throwable>> NAVIGATION_ERRORS =
            List.of(NoSuchElementException.class, StaleElementReferenceException.class, NoSuchFrameException.class);

    /** What CanvasToolLogin needs from the tool iframe. Every call looks the page up fresh. */
    public interface ToolFrame {
        /** The loaded tool (the ready locator) is displayed */
        boolean toolReady();

        /** The "Connect your Canvas account" button is displayed */
        boolean connectPresent();

        /** The Connect button has the loading class its click handler adds */
        boolean connectLoading();

        /** Canvas's Authorize button is displayed */
        boolean consentPresent();

        void clickConnect();

        void clickConsent();

        /** Runs JavaScript in the tool iframe's current page. Returns null if the iframe is mid-navigation. */
        Object script(String javascript);

        /** URL of the top-level page */
        String topUrl();

        /** The tool's error message if it is showing its error page (e.g. "Your session with this tool has timed out"), else null */
        String toolError();
    }

    private enum Step { TOOL, CONNECT, CONSENT, CONNECT_AGAIN, ACCESS_DENIED }

    /** Text of the IU tools' Access Denied message; features check for it, so it ends the launch normally */
    public static final String ACCESS_DENIED_TEXT = "You are not authorized to use this tool";

    private final ToolFrame frame;
    private final Duration pollInterval;
    private String lastIframeUrl;

    public CanvasToolLogin(ToolFrame frame) {
        this(frame, Duration.ofMillis(100));
    }

    CanvasToolLogin(ToolFrame frame, Duration pollInterval) {
        this.frame = frame;
        this.pollInterval = pollInterval;
    }

    /**
     * @param ready locator (inside the tool iframe) that only the loaded tool matches, not its connection page
     */
    public static CanvasToolLogin forDriver(WebDriver driver, By ready) {
        return new CanvasToolLogin(new SeleniumToolFrame(driver, ready));
    }

    public boolean complete() {
        return complete(DEFAULT_TIMEOUT);
    }

    /** @param timeout timeout for each step */
    public boolean complete(Duration timeout) {
        boolean consentShown = false;

        Step step = waitFor("the tool or its \"Connect your Canvas account\" page", timeout, () -> {
            if (frame.toolReady()) {
                return Step.TOOL;
            }
            if (frame.connectPresent()) {
                return Step.CONNECT;
            }
            return null;
        });
        if (step == Step.TOOL || step == Step.ACCESS_DENIED) {
            return true;
        }

        trace("clicking Connect your Canvas account");
        frame.script("window." + CLICK_MARKER + " = true");
        click(frame::clickConnect);

        step = waitFor("the Canvas consent page or the tool after clicking Connect", timeout, () -> {
            if (frame.toolReady()) {
                return Step.TOOL;
            }
            if (frame.consentPresent()) {
                return Step.CONSENT;
            }
            if (frame.connectPresent()) {
                if (!Boolean.TRUE.equals(frame.script("return window." + CLICK_MARKER + " === true"))) {
                    return Step.CONNECT_AGAIN;
                }
                if (!frame.connectLoading()) {
                    // Same page, and its click handler never ran: the click did not happen.
                    throw new IllegalStateException("Clicking 'Connect your Canvas account' did not register "
                            + "(the page did not react and did not navigate). " + location());
                }
                // Otherwise the click's navigation is still in progress.
            }
            return null;
        });

        if (step == Step.CONSENT) {
            consentShown = true;
            trace("clicking Authorize");
            click(frame::clickConsent);
            step = waitFor("the tool after clicking Authorize", timeout, () -> {
                if (frame.toolReady()) {
                    return Step.TOOL;
                }
                if (frame.connectPresent()) {
                    return Step.CONNECT_AGAIN;
                }
                return null;
            });
        }

        if (step == Step.CONNECT_AGAIN) {
            throw new IllegalStateException("The tool showed 'Connect your Canvas account' again after Canvas "
                    + "authorization (consent page " + (consentShown ? "was submitted" : "was not shown")
                    + "), so it did not save the Canvas token - check the tool's server log. " + location());
        }
        return true;
    }

    private void click(Runnable click) {
        try {
            click.run();
        } catch (NoSuchElementException | StaleElementReferenceException | NoSuchFrameException e) {
            // Usually the click's navigation replaced the page before WebDriver answered. The checks after
            // the click verify that something actually happened.
            trace("click raised " + e.getClass().getSimpleName() + ": " + e.getMessage().lines().findFirst().orElse(""));
        }
    }

    /** Polls the check until it returns a step, tolerating the iframe navigating mid-check. */
    private Step waitFor(String what, Duration timeout, Supplier<Step> check) {
        try {
            Step result = new FluentWait<>(frame)
                    .withTimeout(timeout)
                    .pollingEvery(pollInterval)
                    .ignoreAll(NAVIGATION_ERRORS)
                    .until(f -> {
                        traceIframeUrl();
                        Step step = check.get();
                        return step != null ? step : checkToolError();
                    });
            trace("found " + result);
            return result;
        } catch (TimeoutException e) {
            throw new TimeoutException("Timed out waiting for " + what + ". " + location(), e);
        }
    }

    /**
     * The tool is showing its own error page: no point waiting for it. Access Denied is an expected
     * outcome for some roles, so it ends the launch; any other error fails straight away.
     */
    private Step checkToolError() {
        String error = frame.toolError();
        if (error == null) {
            return null;
        }
        if (error.contains(ACCESS_DENIED_TEXT)) {
            trace("tool showed Access Denied");
            return Step.ACCESS_DENIED;
        }
        throw new IllegalStateException("The tool showed an error page: \"" + error + "\". " + location());
    }

    /** Where the browser is, for failure messages. */
    private String location() {
        Object iframeUrl = frame.script("return window.location.href");
        return "Top-level URL: " + frame.topUrl() + ", tool iframe URL: " + (iframeUrl != null ? iframeUrl : "unavailable");
    }

    /** In debug mode, logs each page the tool iframe shows (redirects that never render are skipped). */
    private void traceIframeUrl() {
        if (!log.isDebugEnabled()) {
            return;
        }
        Object url = frame.script("return window.location.href");
        if (url != null && !url.equals(lastIframeUrl)) {
            trace("tool iframe: " + url);
            lastIframeUrl = url.toString();
        }
    }

    private void trace(String message) {
        log.debug("[CanvasToolLogin] {}", message);
    }
}
