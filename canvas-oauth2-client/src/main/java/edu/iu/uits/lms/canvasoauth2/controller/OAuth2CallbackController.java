package edu.iu.uits.lms.canvasoauth2.controller;

/*-
 * #%L
 * LMS Canvas OAuth2 Client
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

import edu.iu.uits.lms.canvas.config.CanvasConfiguration;
import edu.iu.uits.lms.canvasoauth2.CanvasOAuth2Registration;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

/**
 * Handles the browser's return trip to {@code /login/oauth2/code/{registrationId}} once Canvas has
 * finished (or refused) the user's consent to that tool's own Canvas OAuth2 Developer Key. Each
 * adopting tool has its own registration id (see {@code CanvasOAuth2Registration}), so this mapping
 * uses a path variable rather than a fixed literal to match Spring Security's own routing convention.
 * The path variable is used only for routing, though - Spring Security's own filter doesn't guarantee
 * every request that reaches this mapping had a real {@code ClientRegistration} resolved first (e.g. a
 * request with no matching session-stored authorization request just passes through unchecked), so the
 * registration id used to build the "connect" interstitial is always resolved via the injected
 * {@code CanvasOAuth2Registration} bean instead of trusting the raw path segment.
 * <p>
 * Spring Security's {@code OAuth2AuthorizationCodeGrantFilter} intercepts every request to this same
 * URL first. On a successful code exchange it saves the {@code OAuth2AuthorizedClient} (via
 * {@code CanvasOAuth2AuthorizedClientRepository}) and then lets the filter chain continue, which is
 * what reaches this controller. But when Canvas rejects the authorization code - expired, reused,
 * invalid, or the user declined consent - the filter's own
 * {@code processAuthorizationResponse(...)} catches that {@code OAuth2AuthorizationException}
 * internally and issues an HTTP redirect back to this exact same URL with {@code error},
 * {@code error_description}, and {@code error_uri} query parameters attached (verified by reading the
 * real 7.0.6 {@code OAuth2AuthorizationCodeGrantFilter} source: it never lets the exception propagate,
 * and it never saves an authorized client on that path). That redirected request also lands here, so
 * this controller must treat a present {@code error} parameter as a distinct, expected outcome rather
 * than assuming every hit on this mapping means a successful connection.
 */
@Controller
@Slf4j
public class OAuth2CallbackController {

    @Autowired
    private CanvasConfiguration canvasConfiguration = null;
    @Autowired
    private OAuth2ConsentControllerAdvice oAuth2ConsentControllerAdvice = null;
    @Autowired
    private CanvasOAuth2Registration canvasOAuth2Registration = null;

    @GetMapping("/login/oauth2/code/{registrationId}")
    public ModelAndView connected(@PathVariable String registrationId,
                                   HttpServletRequest request,
                                   @RequestParam(required = false) String error) {
        if (StringUtils.hasText(error)) {
            // Canvas rejected the authorization code; OAuth2AuthorizationCodeGrantFilter redirected
            // back here instead of completing the connection. Give the user another chance rather
            // than showing an error page - re-render the same "connect your Canvas account"
            // interstitial so they can retry from a clean authorization request.
            log.warn("Canvas OAuth2 callback reported an error instead of completing the connection: " +
                            "error={}, error_description={}, error_uri={}",
                    error, request.getParameter("error_description"), request.getParameter("error_uri"));
            return oAuth2ConsentControllerAdvice.buildConnectView(canvasOAuth2Registration.getRegistrationId());
        }

        String courseId = null;
        String toolId = null;
        String launchPath = null;
        HttpSession session = request.getSession(false);
        if (session != null) {
            courseId = (String) session.getAttribute(OAuth2ConsentControllerAdvice.PENDING_COURSE_ID_SESSION_KEY);
            toolId = (String) session.getAttribute(OAuth2ConsentControllerAdvice.PENDING_TOOL_ID_SESSION_KEY);
            launchPath = (String) session.getAttribute(OAuth2ConsentControllerAdvice.PENDING_LAUNCH_PATH_SESSION_KEY);
            session.removeAttribute(OAuth2ConsentControllerAdvice.PENDING_COURSE_ID_SESSION_KEY);
            session.removeAttribute(OAuth2ConsentControllerAdvice.PENDING_TOOL_ID_SESSION_KEY);
            session.removeAttribute(OAuth2ConsentControllerAdvice.PENDING_LAUNCH_PATH_SESSION_KEY);
        }

        String returnUrl = buildReturnUrl(courseId, toolId, launchPath);

        log.info("Canvas OAuth2 account connected; returning user to {}", returnUrl);

        // No intermediate "you're connected" confirmation page. Note the whole consent round-trip runs
        // inside the tool's Canvas iframe (the "Connect your Canvas account" link on connectCanvas.html
        // has no target, and Canvas's authorize page renders in-frame), so this redirect happens
        // in-frame too. That's what we want for the captured launch path. The Canvas-URL fallbacks,
        // though, load a full copy of Canvas inside the frame (double course navigation) - which is why
        // OAuth2ConsentControllerAdvice remembers the launch path on every non-callback path into the
        // consent flow, so those fallbacks are only reached when the session didn't survive the trip.
        return new ModelAndView("redirect:" + returnUrl);
    }

    /**
     * Prefers an internal redirect straight back to the tool's own launch request (the exact request
     * URI captured when consent was first required - see
     * {@code OAuth2ConsentControllerAdvice#rememberPendingLaunchPath}), since it needs no Canvas-side
     * configuration and works regardless of what this (or any other) tool's launch endpoint happens to
     * be. Falls back to a Canvas relaunch URL ({@code toolId} is only available when the Developer Key
     * requests {@code $Canvas.externalTool.id}), then a bare course page, then the base Canvas URL, for
     * the rare case a launch path wasn't captured (e.g. the browser navigated to the authorization
     * endpoint directly rather than through a real launch).
     */
    private String buildReturnUrl(String courseId, String toolId, String launchPath) {
        if (StringUtils.hasText(launchPath)) {
            return launchPath;
        }
        if (StringUtils.hasText(courseId) && StringUtils.hasText(toolId)) {
            return canvasConfiguration.getBaseUrl() + "/courses/" + courseId + "/external_tools/" + toolId;
        }
        if (StringUtils.hasText(courseId)) {
            return canvasConfiguration.getBaseUrl() + "/courses/" + courseId;
        }
        return canvasConfiguration.getBaseUrl();
    }
}
