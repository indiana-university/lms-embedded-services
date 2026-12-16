package edu.iu.uits.lms.afts.canvas;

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

import edu.iu.uits.lms.afts.canvas.config.CanvasAftsProperties;
import edu.iu.uits.lms.afts.canvas.hooks.ToolFrameFailureReporter;
import edu.iu.uits.lms.afts.core.config.AftsProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The context a tool's AFTs start: no auto-configuration, config from a file other than application.yml (so it
 * can sit next to the tool's own). No browser is started: the WebDriver is cucumber-glue scoped.
 */
@SpringBootTest(classes = EnableCanvasAftsWiringTest.Config.class, properties = "spring.config.name=afts-wiring-test")
class EnableCanvasAftsWiringTest {

    @Configuration
    @EnableCanvasAfts
    static class Config {
    }

    @Autowired
    private AftsProperties aftsProperties;
    @Autowired
    private CanvasAftsProperties canvasProperties;
    @Autowired
    private CanvasUrls canvasUrls;
    @Autowired
    private ApplicationContext context;

    @Test
    void bindsPropertiesFromTheNamedConfigFile() {
        assertEquals("secret", aftsProperties.getPassword());
        assertEquals("user5", aftsProperties.getUsernameForRole("TA5"));
        assertEquals("user4", aftsProperties.getUsernameForRole("1 course instructor"));
        assertEquals("456", canvasProperties.getSite("course a").getSectionId());
    }

    @Test
    void buildsCanvasUrls() {
        assertEquals("https://canvas.example.edu/login/canvas", canvasUrls.loginUrl());
        assertEquals("https://canvas.example.edu/courses/123", canvasUrls.courseUrl("123"));
    }

    @Test
    void registersCanvasBeans() {
        assertTrue(context.containsBean("webDriver"));
        assertEquals(1, context.getBeansOfType(ToolFrameFailureReporter.class).size());
    }
}
