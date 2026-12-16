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

import org.junit.jupiter.api.Test;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Port of spec/canvas_tool_login_spec.rb. Runs without Canvas or a browser.
 */
class CanvasToolLoginTest {

    private static final String LOADING = "loading";
    private static final String FRESH = "fresh";

    /**
     * One page the tool iframe shows. A click moves to the next page. A page with polls: n stays for n checks
     * and then moves on by itself (a navigation still in progress).
     */
    static class Page {
        boolean tool;
        String connect;      // null, FRESH (a newly loaded connection page) or LOADING (right after its button was clicked)
        boolean consent;     // Canvas's consent page
        Integer polls;
        boolean same;        // still the previous page (a navigation has not replaced it yet)
        boolean marker;
        String error;        // the tool's error page message

        static Page error(String message) { Page p = new Page(); p.error = message; return p; }

        static Page tool() { Page p = new Page(); p.tool = true; return p; }
        static Page connect(String state) { Page p = new Page(); p.connect = state; return p; }
        static Page consent() { Page p = new Page(); p.consent = true; return p; }
        static Page blank() { return new Page(); }
        Page polls(int n) { polls = n; return this; }
        Page same() { same = true; return this; }
    }

    static class FakeFrame implements CanvasToolLogin.ToolFrame {
        final List<Page> pages;
        int connectClicks;
        int consentClicks;
        Runnable connectClickBehaviour = this::defaultConnectClick;
        boolean staleOnFirstConsentCheck;
        int consentChecks;

        FakeFrame(Page... pages) {
            this.pages = new ArrayList<>(List.of(pages));
        }

        Page page() {
            return pages.get(0);
        }

        void advance() {
            if (pages.size() < 2) {
                return;
            }
            if (pages.get(1).same) {
                pages.get(1).marker = page().marker;
            }
            pages.remove(0);
        }

        void defaultConnectClick() {
            // A real click runs the page's handler (adds the loading class) and starts the navigation.
            page().connect = LOADING;
            advance();
        }

        @Override
        public boolean toolReady() {
            // the first check of every poll, so it advances in-progress navigations
            if (page().polls != null) {
                page().polls--;
                if (page().polls < 0) {
                    advance();
                }
            }
            return page().tool;
        }

        @Override
        public boolean connectPresent() {
            return page().connect != null;
        }

        @Override
        public boolean connectLoading() {
            return LOADING.equals(page().connect);
        }

        @Override
        public boolean consentPresent() {
            consentChecks++;
            if (staleOnFirstConsentCheck && consentChecks == 1) {
                throw new StaleElementReferenceException("stale");
            }
            return page().consent;
        }

        @Override
        public void clickConnect() {
            connectClicks++;
            connectClickBehaviour.run();
        }

        @Override
        public void clickConsent() {
            consentClicks++;
            advance();
        }

        @Override
        public Object script(String javascript) {
            if (javascript.contains("=== true")) {
                return page().marker;
            }
            if (javascript.contains("= true")) {
                page().marker = true;
                return null;
            }
            return "https://tool.example/app/launch";
        }

        @Override
        public String toolError() {
            return page().error;
        }

        @Override
        public String topUrl() {
            return "https://canvas.example/courses/1/external_tools/2";
        }
    }

    private static boolean complete(FakeFrame frame, double timeoutSeconds) {
        return new CanvasToolLogin(frame, Duration.ofMillis(10)).complete(Duration.ofMillis((long) (timeoutSeconds * 1000)));
    }

    private static boolean complete(FakeFrame frame) {
        return complete(frame, 2);
    }

    private static void assertMessage(String regex, Throwable e) {
        assertTrue(Pattern.compile(regex, Pattern.DOTALL).matcher(e.getMessage()).find(),
                "message did not match /" + regex + "/: " + e.getMessage());
    }

    @Test
    void returnsAsSoonAsTheToolIsLoaded() {
        FakeFrame frame = new FakeFrame(Page.tool());
        assertTrue(complete(frame));
        assertEquals(0, frame.connectClicks);
        assertEquals(0, frame.consentClicks);
    }

    @Test
    void clicksConnectThenAuthorizeAndWaitsForTheTool() {
        FakeFrame frame = new FakeFrame(Page.connect(FRESH), Page.consent(), Page.tool());
        assertTrue(complete(frame));
        assertEquals(1, frame.connectClicks);
        assertEquals(1, frame.consentClicks);
    }

    @Test
    void waitsInsteadOfActingOnTheOldPage() {
        FakeFrame frame = new FakeFrame(Page.connect(FRESH), Page.connect(LOADING).polls(2).same(), Page.blank().polls(2),
                Page.consent(), Page.consent().polls(2), Page.blank().polls(1), Page.tool());
        assertTrue(complete(frame));
        assertEquals(1, frame.connectClicks);
        assertEquals(1, frame.consentClicks);
    }

    @Test
    void acceptsTheToolWhenCanvasSkipsTheConsentPage() {
        FakeFrame frame = new FakeFrame(Page.connect(FRESH), Page.tool());
        assertTrue(complete(frame));
        assertEquals(0, frame.consentClicks);
    }

    @Test
    void treatsAClickThatRaisesBecauseThePageNavigatedAsDone() {
        FakeFrame frame = new FakeFrame(Page.connect(FRESH), Page.consent(), Page.tool());
        frame.connectClickBehaviour = () -> {
            frame.advance();
            throw new NoSuchElementException("The element with the reference abc is not known in the current browsing context");
        };
        assertTrue(complete(frame));
        assertEquals(1, frame.connectClicks);
    }

    @Test
    void checksAgainWhenACheckRunsWhileTheIframeIsNavigating() {
        FakeFrame frame = new FakeFrame(Page.connect(FRESH), Page.consent(), Page.tool());
        frame.staleOnFirstConsentCheck = true;
        assertTrue(complete(frame));
        assertEquals(1, frame.consentClicks);
    }

    @Test
    void failsWhenTheToolAsksForAConnectionAgainAfterAuthorize() {
        FakeFrame frame = new FakeFrame(Page.connect(FRESH), Page.consent(), Page.connect(FRESH));
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> complete(frame));
        assertMessage("again.*consent page was submitted.*did not.*save.*tool iframe URL", e);
    }

    @Test
    void recognisesANewlyLoadedConnectionPageWithoutAConsentPage() {
        FakeFrame frame = new FakeFrame(Page.connect(FRESH), Page.connect(FRESH));
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> complete(frame));
        assertMessage("again.*consent page was not shown", e);
    }

    @Test
    void saysSoWhenTheConnectClickDoesNotRegister() {
        FakeFrame frame = new FakeFrame(Page.connect(FRESH));
        frame.connectClickBehaviour = () -> { };
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> complete(frame));
        assertMessage("did not register.*tool iframe URL", e);
    }

    @Test
    void timesOutWithTheIframeLocationWhenConnectNeverLeavesTheConnectionPage() {
        FakeFrame frame = new FakeFrame(Page.connect(FRESH), Page.connect(LOADING).same());
        TimeoutException e = assertThrows(TimeoutException.class, () -> complete(frame, 0.5));
        assertMessage("after clicking Connect.*tool iframe URL", e);
    }

    @Test
    void failsStraightAwayWhenTheToolShowsItsErrorPage() {
        FakeFrame frame = new FakeFrame(Page.error("Your session with this tool has timed out."));
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> complete(frame, 30));
        assertMessage("error page.*session with this tool has timed out.*tool iframe URL", e);
        assertEquals(0, frame.connectClicks);
    }

    @Test
    void endsNormallyWhenTheToolShowsAccessDenied() {
        FakeFrame frame = new FakeFrame(Page.error(
                "You are not authorized to use this tool. Access is limited to specific Canvas roles."));
        assertTrue(complete(frame, 30));
        assertEquals(0, frame.connectClicks);
    }

    @Test
    void timesOutWithoutClickingAnythingWhenNeitherToolNorConnectionPageShows() {
        FakeFrame frame = new FakeFrame(Page.blank());
        TimeoutException e = assertThrows(TimeoutException.class, () -> complete(frame, 0.5));
        assertMessage("tool or its \"Connect your Canvas account\" page", e);
        assertEquals(0, frame.connectClicks);
        assertEquals(0, frame.consentClicks);
    }
}
