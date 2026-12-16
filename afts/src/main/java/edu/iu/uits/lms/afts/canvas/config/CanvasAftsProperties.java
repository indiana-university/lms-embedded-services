package edu.iu.uits.lms.afts.canvas.config;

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

/** Canvas settings ({@code afts.canvas.*}). The Canvas URL itself is {@code afts.base-url}. */
@ConfigurationProperties(prefix = "afts.canvas")
@Data
public class CanvasAftsProperties {

    /** Canvas local login (no SSO/Duo) */
    private String loginPath = "/login/canvas";
    /** Time zone of the test users (e.g. for dates entered in tools) */
    private String timeZone = "America/Indiana/Indianapolis";

    /**
     * Named course sites used by the features ('I enter the "..." site'). Bracket keys ("[course a]") to keep
     * case and spaces.
     */
    private Map<String, Site> sites = new HashMap<>();

    public Site getSite(String key) {
        Site site = sites.get(key);
        if (site == null) {
            throw new IllegalArgumentException("Site not configured: " + key);
        }
        return site;
    }

    /** Find a configured site by its Canvas course name (e.g. "CQ-BP-Template1.1") */
    public Site getSiteByName(String name) {
        return sites.values().stream()
                .filter(site -> name.equals(site.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No site configured with name: " + name));
    }

    @Data
    public static class Site {
        private String courseId;
        /** Canvas course name */
        private String name;
        /** The app key entering this site sets in the scenario context (see AppActions) */
        private String app;
        private String sectionId;
    }
}
