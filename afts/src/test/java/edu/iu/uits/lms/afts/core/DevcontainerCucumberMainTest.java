package edu.iu.uits.lms.afts.core;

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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class DevcontainerCucumberMainTest {

    private static final String CONTAINER_PATH =
            "/workspaces/my-project/src/test/resources/features/viewem/viewem_role_tests.feature";

    @Test
    void stripsTheIdePrefixFromFeaturePaths() {
        assertEquals(CONTAINER_PATH, DevcontainerCucumberMain.rewrite("/$devcontainer.ij/665e334c6ecb@" + CONTAINER_PATH));
    }

    @Test
    void keepsLineNumbersAndFileScheme() {
        assertEquals(CONTAINER_PATH + ":12", DevcontainerCucumberMain.rewrite("/$devcontainer.ij/665e334c6ecb@" + CONTAINER_PATH + ":12"));
        assertEquals("file:" + CONTAINER_PATH, DevcontainerCucumberMain.rewrite("file:/$devcontainer.ij/665e334c6ecb@" + CONTAINER_PATH));
    }

    @Test
    void leavesEverythingElseAlone() {
        String[] args = {"--glue", "edu.iu.uits.lms.afts", "--plugin",
                "org.jetbrains.plugins.cucumber.java.run.CucumberJvm7SMFormatter", CONTAINER_PATH, "--name", "^The TA should$"};
        assertArrayEquals(args, DevcontainerCucumberMain.rewrite(args));
    }
}
