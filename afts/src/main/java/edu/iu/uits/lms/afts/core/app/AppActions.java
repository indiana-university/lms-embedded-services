package edu.iu.uits.lms.afts.core.app;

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

/**
 * What the shared steps in {@link edu.iu.uits.lms.afts.core.steps.AppSteps} ("I click Save", "I expect to see the
 * error message", ...) do in one app. Register one bean per app; {@link #app()} is matched against
 * {@link edu.iu.uits.lms.afts.core.ScenarioContext#getApp()}. Override only what the app supports.
 */
public interface AppActions {

    /** The app key, as set in the scenario context (e.g. from a Canvas site's {@code app}) */
    String app();

    default void clickSave() {
        throw notSupported("I click Save");
    }

    default void clickContinue() {
        throw notSupported("I click Continue");
    }

    default void clickSubmit() {
        throw notSupported("I click Submit");
    }

    default void clickCancel() {
        throw notSupported("I click Cancel");
    }

    default void clickEdit() {
        throw notSupported("I click Edit");
    }

    default void clickReset() {
        throw notSupported("I click Reset");
    }

    default void clickPublish() {
        throw notSupported("I click Publish");
    }

    default void clickPreview() {
        throw notSupported("I click Preview");
    }

    default void selectTerm(String term) {
        throw notSupported("I select term");
    }

    default void expectErrorMessage() {
        throw notSupported("I expect to see the error message");
    }

    default void expectSuccessMessage() {
        throw notSupported("I expect to see the success message");
    }

    default UnsupportedOperationException notSupported(String step) {
        return new UnsupportedOperationException("'" + step + "' is not implemented for app: " + app());
    }
}
