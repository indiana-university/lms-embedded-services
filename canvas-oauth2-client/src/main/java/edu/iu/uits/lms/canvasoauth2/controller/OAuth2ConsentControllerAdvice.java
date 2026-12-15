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

import edu.iu.uits.lms.canvasoauth2.CanvasOAuth2Registration;
import edu.iu.uits.lms.canvasoauth2.security.CanvasOAuth2AuthorizedClientRepository;
import edu.iu.uits.lms.common.server.BrandingControllerAdvice;
import edu.iu.uits.lms.lti.service.OidcTokenUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.ClientAuthorizationRequiredException;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import uk.ac.ox.ctl.lti13.security.oauth2.client.lti.authentication.OidcAuthenticationToken;

/**
 * Catches OAuth2-consent-required conditions raised while resolving
 * {@code @RegisteredOAuth2AuthorizedClient} controller parameters and renders the "connect your
 * Canvas account" full-page breakout interstitial instead of an error page.
 */
@ControllerAdvice
@Slf4j
public class OAuth2ConsentControllerAdvice {

    static final String PENDING_COURSE_ID_SESSION_KEY = "canvas_oauth2_pending_course_id";
    static final String PENDING_TOOL_ID_SESSION_KEY = "canvas_oauth2_pending_tool_id";
    static final String PENDING_LAUNCH_PATH_SESSION_KEY = "canvas_oauth2_pending_launch_path";
    /** Spring Security's OAuth2 callback path, which {@code OAuth2CallbackController} also maps. */
    static final String CALLBACK_PATH_PREFIX = "/login/oauth2/code/";

    @Autowired
    private CanvasOAuth2Registration canvasOAuth2Registration = null;
    @Autowired
    private CanvasOAuth2ConsentText canvasOAuth2ConsentText = null;
    @Autowired
    private CanvasOAuth2AuthorizedClientRepository canvasOAuth2AuthorizedClientRepository = null;
    /**
     * Not required: a host tool is always expected to have this (it's auto-configured whenever
     * lms-canvas-common-configuration is on the classpath, which every tool that adopts
     * {@code @EnableCanvasOAuth2Client} already has at compile scope), but staying optional keeps a
     * narrow test slice that doesn't wire it up from failing context startup over a feature that's
     * cosmetic, not functional.
     * <p>
     * Needed because the connect/missing-user-id interstitials below are rendered from genuine
     * {@code @ExceptionHandler} methods, not a normal {@code @RequestMapping} handler invocation -
     * {@code ExceptionHandlerExceptionResolver} builds a fresh {@code ModelAndViewContainer} for an
     * {@code @ExceptionHandler} method rather than reusing the one {@code RequestMappingHandlerAdapter}
     * populated (via {@code ModelFactory}) for the original request, so {@code @ModelAttribute} advice
     * methods like {@code BrandingControllerAdvice}'s own never run for this path. Fetching the same
     * {@link edu.iu.uits.lms.common.server.BrandingProperties} it would have contributed and adding it
     * to the model by hand, under the identical "BrandingProperties" key, is what lets the shared
     * {@code commonFragments/layouts::footer} fragment's logo/branding block show up here the same way
     * it does on every other, normally-dispatched page.
     */
    @Autowired(required = false)
    private BrandingControllerAdvice brandingControllerAdvice = null;

    @ExceptionHandler(ClientAuthorizationRequiredException.class)
    public ModelAndView handleClientAuthorizationRequired(HttpServletRequest request, ClientAuthorizationRequiredException exception) {
        Authentication principal = SecurityContextHolder.getContext().getAuthentication();
        if (!canvasOAuth2AuthorizedClientRepository.hasResolvableCanvasUserId(principal)) {
            // Sending this user to Canvas would be pointless: saveAuthorizedClient can't identify
            // who to save the resulting token for, so the round-trip would just loop back here again
            // with no indication why. Fail fast instead - the detailed root-cause log already comes
            // from CanvasOAuth2AuthorizedClientRepository's own resolution attempt below.
            log.warn("Canvas OAuth2 consent required for registration {}, but no Canvas user id could be " +
                            "resolved from this launch - not redirecting to Canvas since that round-trip " +
                            "cannot succeed",
                    exception.getClientRegistrationId());
            return buildMissingCanvasUserIdView();
        }

        log.info("Canvas OAuth2 consent required for registration {}", exception.getClientRegistrationId());
        rememberPendingLaunchClaims(request);
        rememberPendingLaunchPath(request);
        return buildConnectView(exception.getClientRegistrationId());
    }

    @ExceptionHandler(OAuth2AuthorizationException.class)
    public ModelAndView handleOAuth2AuthorizationException(HttpServletRequest request, OAuth2AuthorizationException exception) {
        log.warn("Canvas OAuth2 authorization failed: {}", exception.getError(), exception);
        rememberPendingLaunchClaims(request);
        // This handler runs in two quite different situations:
        // - On the OAuth2 callback request itself (/login/oauth2/code/...) when the token exchange
        //   fails. Capturing *that* URI would clobber the launch path already remembered by
        //   handleClientAuthorizationRequired with the callback URL, so it must be skipped there.
        // - On the tool's own launch request, when a stored token's refresh is rejected (e.g.
        //   "[invalid_grant] refresh_token not found" after a Canvas beta/test data refresh or a
        //   revoked integration). Spring has already deleted the stored authorization by then, so this
        //   is effectively a fresh consent and the launch path MUST be remembered - otherwise the
        //   callback has nowhere in the tool to return to and falls back to a Canvas URL, which (with
        //   consent now running inside the tool's iframe) nests a second copy of Canvas in the frame.
        if (!isCallbackRequest(request)) {
            rememberPendingLaunchPath(request);
        }
        return buildConnectView(canvasOAuth2Registration.getRegistrationId());
    }

    /**
     * Remembers course/tool ids from the launch token, so {@code OAuth2CallbackController} can build
     * a Canvas relaunch URL as a fallback if no pending launch path was captured (see
     * {@link #rememberPendingLaunchPath}).
     */
    private void rememberPendingLaunchClaims(HttpServletRequest request) {
        Authentication principal = SecurityContextHolder.getContext().getAuthentication();
        if (principal instanceof OidcAuthenticationToken oidcAuthenticationToken) {
            OidcTokenUtils oidcTokenUtils = new OidcTokenUtils(oidcAuthenticationToken);
            request.getSession().setAttribute(PENDING_COURSE_ID_SESSION_KEY, oidcTokenUtils.getCourseId());
            request.getSession().setAttribute(PENDING_TOOL_ID_SESSION_KEY, oidcTokenUtils.getExternalToolId());
        } else {
            log.debug("Principal is not an OidcAuthenticationToken ({}); skipping pending launch context tracking",
                    principal != null ? principal.getClass().getName() : "null");
        }
    }

    /**
     * Remembers the exact request URI (path + query string) that triggered the OAuth2 consent
     * requirement, so {@code OAuth2CallbackController} can redirect straight back into wherever this
     * tool's own launch endpoint happens to be - without hardcoding a tool-specific path. Doesn't
     * depend on the principal type since it's derived purely from the current request, not the token.
     */
    private void rememberPendingLaunchPath(HttpServletRequest request) {
        String queryString = request.getQueryString();
        String launchPath = StringUtils.hasText(queryString)
                ? request.getRequestURI() + "?" + queryString
                : request.getRequestURI();
        request.getSession().setAttribute(PENDING_LAUNCH_PATH_SESSION_KEY, launchPath);
    }

    private boolean isCallbackRequest(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        return requestUri != null && requestUri.startsWith(request.getContextPath() + CALLBACK_PATH_PREFIX);
    }

    ModelAndView buildConnectView(String registrationId) {
        ModelAndView mav = new ModelAndView();
        mav.addObject("authorizationUri", "/oauth2/authorization/" + registrationId);
        mav.addObject("heading", canvasOAuth2ConsentText.get(CanvasOAuth2ConsentText.CONNECT_CANVAS_HEADING));
        mav.addObject("instructions", canvasOAuth2ConsentText.get(CanvasOAuth2ConsentText.CONNECT_CANVAS_INSTRUCTIONS));
        mav.addObject("connectButtonText", canvasOAuth2ConsentText.get(CanvasOAuth2ConsentText.CONNECT_CANVAS_CONNECT_BUTTON));
        mav.addObject("rivetCssPathPrefix", canvasOAuth2Registration.getRivetCssPathPrefix());
        // This is an exception flow, not a normal request, so BrandingControllerAdvice's
        // @ModelAttribute never runs - without this, "BrandingProperties" stays null and the
        // footer's th:if="${BrandingProperties?.footerBrandingEnabled}" silently skips the IU logo.
        addBrandingProperties(mav);
        mav.setViewName("connectCanvas");
        return mav;
    }

    ModelAndView buildMissingCanvasUserIdView() {
        ModelAndView mav = new ModelAndView();
        mav.addObject("heading", canvasOAuth2ConsentText.get(CanvasOAuth2ConsentText.MISSING_CANVAS_USER_ID_HEADING));
        mav.addObject("instructions", canvasOAuth2ConsentText.get(CanvasOAuth2ConsentText.MISSING_CANVAS_USER_ID_INSTRUCTIONS));
        mav.addObject("rivetCssPathPrefix", canvasOAuth2Registration.getRivetCssPathPrefix());
        addBrandingProperties(mav);
        mav.setViewName("canvasUserIdMissing");
        return mav;
    }

    /**
     * See {@link #brandingControllerAdvice}'s javadoc for why this has to be done explicitly here
     * instead of happening for free the way it does for a normally-dispatched page.
     */
    private void addBrandingProperties(ModelAndView mav) {
        if (brandingControllerAdvice != null) {
            mav.addObject("BrandingProperties", brandingControllerAdvice.getBrandingProperties());
        }
    }
}
