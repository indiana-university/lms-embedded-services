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

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Entry point for IntelliJ's "Cucumber Java" run configurations when the project is opened in a dev container.
 * <p>
 * IntelliJ passes feature paths as it sees them, e.g.
 * {@code /$devcontainer.ij/665e334c6ecb@/workspaces/my-project/src/test/resources/features/x.feature:12},
 * but Cucumber runs inside the container, where that file is
 * {@code /workspaces/my-project/src/test/resources/features/x.feature:12}. Cucumber then fails with
 * "path must exist". This strips IntelliJ's {@code /$<environment>/<id>@} prefix from every argument and starts
 * Cucumber's normal CLI.
 * <p>
 * Setup (once): Run | Edit Configurations | Edit configuration templates | Cucumber Java | Main class:
 * {@code edu.iu.uits.lms.afts.core.DevcontainerCucumberMain}. Delete any Cucumber configurations created
 * before that so they pick up the template. Outside a dev container the arguments pass through unchanged.
 */
public final class DevcontainerCucumberMain {

    /** IntelliJ's environment prefix: "/$" + environment + "/" + id + "@", optionally after "file:" */
    private static final Pattern IDE_PATH_PREFIX = Pattern.compile("^(file:)?/\\$[^@\\s]*@(?=/)");

    private DevcontainerCucumberMain() {
    }

    public static void main(String[] args) throws Throwable {
        io.cucumber.core.cli.Main.main(rewrite(args));
    }

    static String[] rewrite(String[] args) {
        return Arrays.stream(args).map(DevcontainerCucumberMain::rewrite).toArray(String[]::new);
    }

    static String rewrite(String arg) {
        return IDE_PATH_PREFIX.matcher(arg).replaceFirst("$1");
    }
}
