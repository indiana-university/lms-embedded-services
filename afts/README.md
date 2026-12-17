# LMS AFTs

A framework for automated functional tests (AFTs): Cucumber features that drive a real browser, on your own machine or on a Selenium Grid.
It started as the shared part of the Canvas AFT suite (`ess-lms-canvas-afts_java`), so each tool can keep its own
AFTs next to its code.

Use it at **test** scope. It has two parts:

| Package | Enable with | What it provides |
|---|---|---|
| `edu.iu.uits.lms.afts.core` | `@EnableAfts` | A WebDriver per scenario (Firefox/Chrome, local or on a Grid), `afts.*` properties, `GenericPage` (waits, click-with-retry, iframe helpers), `ScenarioContext`, `Messages` (`messages.yml`), `TestFiles`. Glue: axe checks, failure screenshots + page source, the shared app steps ("I click Save", ...). Nothing Canvas-specific, so non-Canvas apps (e.g. CQDM) can use it too. |
| `edu.iu.uits.lms.afts.canvas` | `@EnableCanvasAfts` (includes core) | Canvas login, course sites (`afts.canvas.*`), Canvas page objects (dashboard, course menu, settings, people, flyouts...), `ToolPage` for LTI tools in the `#tool_content` iframe, `CanvasToolLogin` (completes a tool's Canvas OAuth2 "Connect your Canvas account" + consent round trip). Glue: login and navigation steps. |

These are not auto-configurations on purpose: the library shares the test classpath with a tool's unit tests, whose
Spring contexts must not get a browser.

## Adding AFTs to a tool

Put the tool's AFT code under `edu.iu.uits.lms.afts.<tool>` in `src/test/java`, **not** under the tool's own package:
the tool's `@SpringBootApplication` would otherwise component-scan the AFT pages into its own (unit test) contexts.
`tools/viewem` is the working example.

1. **pom.xml**: depend on `edu.iu.uits.lms:lms-afts` at test scope, and import `io.cucumber:cucumber-bom` (same
   version as this module) in `dependencyManagement`. Cucumber's own poms give some versions only as ranges; a bom
   imported here does not carry over to your project. Also set `<selenium.version>` to this module's, since Spring
   Boot manages an older one. Add a profile that runs only the suite class (e.g. `mvn test -P afts`), so a normal
   build doesn't open a browser.
2. **Context**: one `@CucumberContextConfiguration` class:
   ```java
   @CucumberContextConfiguration
   @SpringBootTest(classes = MyToolAftsContextConfiguration.Config.class, properties = "spring.config.name=afts",
           webEnvironment = SpringBootTest.WebEnvironment.NONE)
   public class MyToolAftsContextConfiguration {
       @Configuration
       @EnableCanvasAfts
       @ComponentScan(basePackages = "edu.iu.uits.lms.afts.mytool")
       static class Config {
       }
   }
   ```
   `spring.config.name=afts` reads `afts.yml`, which keeps the AFT settings apart from the tool's `application.yml`.
   There is no `@EnableAutoConfiguration`: the tool's classpath (JPA, Redis, ...) would otherwise auto-configure.
3. **Suite**: a JUnit `@Suite @IncludeEngines("cucumber") @SelectPackages("afts.features")` class, with a
   name surefire doesn't pick up by default (not `*Test`/`*Tests`).
4. **`junit-platform.properties`**: `cucumber.glue=edu.iu.uits.lms.afts.core,edu.iu.uits.lms.afts.canvas,edu.iu.uits.lms.afts.mytool`
   plus the report plugins you want.
5. **Tool-specific beans** (`@Component`s in your package):
   - `CanvasToolLaunch` for each tool the navigation steps open: the course menu link text and a locator that only
     the *loaded* tool matches. 'I click "My Tool" on the course menu' then completes the LTI launch, including
     Canvas OAuth2 consent.
   - `AppActions` if your features use the shared "I click Save" / "I expect to see the error message" steps. Its
     `app()` matches the `app` of the Canvas site the scenario entered.
   - Page objects extending `ToolPage` (`@Component @ScenarioScope @Lazy`, `WebDriver` constructor).

## Configuration (`afts.yml`)

```yaml
spring:
  config.import: optional:file:${user.home}/security/security.properties, vault://
  cloud.vault:           # afts.password comes from Vault
    kv:
      backend: ua-vpit/enterprise-systems/lms/kv
      application-name: canvasafts
afts:
  driver-mode: local          # local = browser on this machine; remote = Selenium Grid at selenium-grid-url
  selenium-grid-url: http://localhost:4444/wd/hub
  base-url: https://iu.beta.instructure.com
  browser: firefox            # or chrome
  headless: false
  wait-timeout-seconds: 20
  page-load-timeout-seconds: 90   # keep below read-timeout-seconds (120)
  proxy:                      # unset by default; the browser then uses its own setting
    http: http://proxy.example.edu:8080    # host:port, a scheme is ignored
    https: http://proxy.example.edu:8443
    no-proxy: localhost,.iu.edu
  role-map:                   # role used in the features -> login id; bracket keys keep case/spaces
    "[instructor1]": cqafts1
  canvas:
    login-path: /login/canvas
    sites:
      "[my site]": { course-id: "123", name: "Course name", app: mytool, section-id: "456" }
```

Every value can be overridden with `-D`, e.g. `-D afts.base-url=https://iu.test.instructure.com`, or with an
environment variable (`AFTS_DRIVER_MODE=remote`).

### Local or remote browser

| `afts.driver-mode` | What happens | Needs |
|---|---|---|
| `local` (default) | A Chrome/Firefox window opens on your machine. Selenium Manager finds or downloads the matching driver (and the browser, if missing) the first time. | Chrome or Firefox, or a desktop to download one to |
| `remote` | The browser runs on the Selenium Grid at `afts.selenium-grid-url` (default `http://localhost:4444/wd/hub`); file uploads are streamed to it. | A running grid |

CI and dev containers (no desktop) use `remote` with `http://selenium-hub:4444/wd/hub`, set through
`AFTS_DRIVER_MODE`/`AFTS_SELENIUM_GRID_URL`. To reproduce that locally:

```bash
docker run --rm -p 4444:4444 -p 7900:7900 --shm-size=2g selenium/standalone-firefox
mvn test -P afts -D afts.driver-mode=remote
```

and watch it at http://localhost:7900/?autoconnect=1&resize=scale&password=secret.

### Proxy

When the browser can only reach the app through a proxy (as on the self-hosted GitHub runners), set `afts.proxy.*`.
It is passed to the browser as the WebDriver proxy capability, which Chrome and Firefox always honor; `http_proxy` /
`https_proxy` in a Grid node's environment are not reliably picked up. As environment variables: `AFTS_PROXY_HTTP`,
`AFTS_PROXY_HTTPS` and `AFTS_PROXY_NOPROXY` (not `..._NO_PROXY`, which Spring would read as `afts.proxy.no.proxy`).
The shared GitHub workflow sets these from its `http_proxy`/`https_proxy` inputs.

A browser that can't reach the app hangs on its first page. With `afts.page-load-timeout-seconds` below
`afts.read-timeout-seconds` that fails as a page-load timeout rather than a bare `java.util.concurrent.TimeoutException`
from the Grid client.

## Debugging

- `-D logging.level.edu.iu.uits.lms.afts.canvas.tools=DEBUG` logs each page the tool iframe shows during a launch.
- A failed scenario's report gets a screenshot, the URL, the page source and the tool iframe's source.
- `-D cucumber.execution.dry-run=true` checks that every step has exactly one definition without starting a browser
  (add `-D spring.cloud.vault.enabled=false -D spring.config.on-not-found=ignore` to skip Vault).
- In a dev container, IntelliJ's Cucumber run configurations need `edu.iu.uits.lms.afts.core.DevcontainerCucumberMain`
  as their main class (see its javadoc).
