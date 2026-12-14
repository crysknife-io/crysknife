/*
 * Copyright © 2026 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package io.crysknife.tests.templates;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TemplateIntegrationTest {

    /** Every page of the suite runs under Trusted Types enforcement with the default policy name. */
    static final String CSP = "require-trusted-types-for 'script'; trusted-types crysknife";

    /**
     * Policy set for a page loaded with {@code ?csp=<variant>}: users that do not opt into Trusted
     * Types, or only restrict policy names, must not be affected by the crysknife policy.
     */
    static String cspFor(String query) {
        String variant = query == null ? "" : query.replaceFirst("^.*\\bcsp=([^&]*).*$", "$1");
        switch (variant) {
            case "none":
                return null;
            case "names":
                return "trusted-types other-policy";
            case "enforced-other":
                return "require-trusted-types-for 'script'; trusted-types other-policy";
            case "strict-style":
                return CSP + "; style-src 'self'";
            default:
                return CSP;
        }
    }

    private static ChromeDriver driver;
    private static HttpServer server;
    private static String baseUrl;

    @BeforeAll
    static void setup() throws IOException {
        Path nested =
            Path.of("target/gwt/launcherDir/j2cl-tests-templates/j2cl-tests-templates")
                .toAbsolutePath();
        Path flat =
            Path.of("target/gwt/launcherDir/j2cl-tests-templates").toAbsolutePath();
        Path webappDir = Files.exists(nested) ? nested : flat;
        assertTrue(Files.exists(webappDir),
            "J2CL output not found — run 'mvn clean install' first");

        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }
            Path file = webappDir.resolve(path.substring(1));
            if (Files.exists(file) && !Files.isDirectory(file)) {
                byte[] data = Files.readAllBytes(file);
                String contentType = guessContentType(path);
                exchange.getResponseHeaders().set("Content-Type", contentType);
                String csp = cspFor(exchange.getRequestURI().getQuery());
                if (contentType.startsWith("text/html") && csp != null) {
                    exchange.getResponseHeaders().set("Content-Security-Policy", csp);
                }
                exchange.sendResponseHeaders(200, data.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(data);
                }
            } else {
                exchange.sendResponseHeaders(404, -1);
            }
        });
        server.start();
        int port = server.getAddress().getPort();
        baseUrl = "http://localhost:" + port;

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--window-size=1920,1200",
            "--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu",
            // window.gc() for the tests that check that beans are collected
            "--js-flags=--expose-gc");
        driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(15));
    }

    @BeforeEach
    void loadPage() {
        driver.get(baseUrl);
        try {
            waitForElement("basic-page");
        } catch (Exception e) {
            String src = driver.getPageSource();
            String tc = (String) ((JavascriptExecutor) driver).executeScript(
                "return document.getElementById('test-container') "
                    + "? document.getElementById('test-container').innerHTML : 'NOT FOUND'");
            String errors = (String) ((JavascriptExecutor) driver).executeScript(
                "return window.__jsErrors ? window.__jsErrors.join('\\n') : 'no error capture'");
            throw new RuntimeException(
                "basic-page not found.\ntest-container: " + tc
                    + "\npage source length: " + src.length()
                    + "\nJS errors: " + errors
                    + "\npage source (first 1000): " + src.substring(0, Math.min(1000, src.length())),
                e);
        }
        clearLog();
    }

    // ==================== Basic Templates ====================

    @Test
    void testBasicTemplateRenders() {
        assertNotNull(driver.findElement(By.id("basic-page")));
        assertEquals("Basic Template Test",
            driver.findElement(By.id("basic-title")).getText());
    }

    @Test
    void testBasicTemplateDataFieldSpan() {
        assertEquals("Default title text",
            driver.findElement(By.id("basic-span")).getText());
    }

    @Test
    void testRootElementAttributesFromTemplate() {
        String cls = driver.findElement(By.id("basic-page")).getAttribute("class");
        assertTrue(cls != null && cls.contains("basic-root-class"),
            "Root element should have class from template, got: " + cls);
    }

    @Test
    void testMultiLineRootAttributesArePreserved() {
        navigateToHash("MultiLineAttributes");
        waitForElement("multi-line-page");
        WebElement root = driver.findElement(By.id("multi-line-page"));

        assertEquals(java.util.Arrays.asList("fixed", "left-0", "top-0", "z-20", "h-full", "w-60",
                "-translate-x-full", "border-r", "border-gray-200", "bg-white/90", "backdrop-blur",
                "shadow-xl", "transition-transform", "duration-300"),
            java.util.Arrays.asList(root.getAttribute("class").trim().split("\\s+")));
        assertEquals("say \"hi\" \\ back\\nslash", root.getAttribute("title"));
    }

    @Test
    void testLineBreaksInTemplateContentArePreserved() {
        navigateToHash("MultiLineAttributes");
        waitForElement("multi-line-page");

        assertEquals("first second", ((JavascriptExecutor) driver).executeScript(
            "return Array.from(document.getElementById('multi-line-child').classList).join(' ')"));
        assertEquals("line one\nline two", ((JavascriptExecutor) driver).executeScript(
            "return document.getElementById('multi-line-pre').textContent"));
    }

    @Test
    void testExplicitPathTemplateRenders() {
        navigateToHash("ExplicitPath");
        waitForElement("explicit-path-page");
        assertEquals("Explicit Path Template",
            driver.findElement(By.id("explicit-path-title")).getText());
    }

    @Test
    void testInlineTemplateRenders() {
        navigateToHash("InlinePage");
        waitForElement("inline-page");
        assertEquals("Inline Template",
            driver.findElement(By.id("inline-title")).getText());
    }

    @Test
    void testInlineTemplateDataField() {
        navigateToHash("InlinePage");
        waitForElement("inline-page");
        assertEquals("Inline content here",
            driver.findElement(By.id("inline-content")).getText());
    }

    @Test
    void testFragmentSelectorRenders() {
        navigateToHash("FragmentPage");
        waitForElement("fragment-page");
        assertEquals("Fragment Template (section1)",
            driver.findElement(By.id("fragment-title")).getText());
    }

    @Test
    void testFragmentSelectorDoesNotRenderOtherSection() {
        navigateToHash("FragmentPage");
        waitForElement("fragment-page");
        assertTrue(driver.findElements(By.id("fragment-other")).isEmpty(),
            "section2 should NOT be rendered");
    }

    // ==================== DataField ====================

    @Test
    void testDataFieldDefaultName() {
        navigateToHash("DataFieldPage");
        waitForElement("datafield-page");
        assertEquals("initial",
            driver.findElement(By.id("datafield-info")).getText());
    }

    @Test
    void testDataFieldExplicitAlias() {
        navigateToHash("DataFieldPage");
        waitForElement("datafield-page");
        assertEquals("Renamed field content",
            driver.findElement(By.id("datafield-renamed")).getText());
    }

    @Test
    void testDataFieldInputInteraction() {
        navigateToHash("DataFieldPage");
        waitForElement("datafield-page");

        ((JavascriptExecutor) driver).executeScript(
            "document.getElementById('datafield-input').value = 'Hello Test'");
        clickElement("datafield-action-btn");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("datafield-info")).getText().equals("Hello Test"));

        assertEquals("Hello Test",
            driver.findElement(By.id("datafield-info")).getText());
    }

    @Test
    void testDataFieldPreInitialized() {
        navigateToHash("DataFieldInitialized");
        waitForElement("datafield-init-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> !d.findElements(By.id("initialized-banner")).isEmpty());

        assertEquals("Java-created banner",
            driver.findElement(By.id("initialized-banner")).getText());
    }

    @Test
    void testUseBeanPreservesTemplateOnlyAttributes() {
        navigateToHash("DataFieldInitialized");
        waitForElement("datafield-init-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> !d.findElements(By.id("initialized-banner")).isEmpty());

        String cls = driver.findElement(By.id("initialized-banner"))
            .getAttribute("class");
        assertTrue(cls != null && cls.contains("original-class"),
            "Template-only class should be copied to bean element, got: " + cls);

        String dataField = driver.findElement(By.id("initialized-banner"))
            .getAttribute("data-field");
        assertEquals("banner", dataField,
            "Template data-field attribute should be copied to bean element");
    }

    @Test
    void testUseBeanEmptyContentPreservesTemplateContent() {
        navigateToHash("MixedStrategy");
        waitForElement("mixed-strategy-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> !d.findElements(By.id("bean-empty-div")).isEmpty());

        assertEquals("Template content for empty bean",
            driver.findElement(By.id("bean-empty-div")).getText(),
            "USE_BEAN with empty bean content should preserve template content");
    }

    @Test
    void testMixedStrategiesOnSamePage() {
        navigateToHash("MixedStrategy");
        waitForElement("mixed-strategy-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> !d.findElements(By.id("bean-empty-div")).isEmpty());

        assertNotNull(driver.findElement(By.id("bean-empty-div")),
            "USE_BEAN field should keep bean id");

        String templateWinsId = (String) ((JavascriptExecutor) driver).executeScript(
            "var el = document.querySelector('[data-field=templateWins]');"
            + "return el ? el.id : null;");
        assertEquals("tpl-wins", templateWinsId,
            "USE_TEMPLATE field should have template id, not bean id");
    }

    /** Under both strategies the bean's classes and the template's are merged, without repeats. */
    @Test
    void testClassesOfBeanAndTemplateAreMerged() {
        navigateToHash("MixedStrategy");
        waitForElement("mixed-strategy-page");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> !d.findElements(By.id("bean-empty-div")).isEmpty());

        assertEquals("bean-wins-class tpl-wins-class", js(
            "return document.querySelector('[data-field=templateWins]').className"));
        assertEquals("bean-empty-class tpl-class", js(
            "return document.querySelector('[data-field=beanEmpty]').className"));
    }

    // ==================== EventHandler ====================

    @Test
    void testEventHandlerSingleClick() {
        navigateToHash("EventHandlerPage");
        waitForElement("event-page");

        clickElement("event-single-btn");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("event-result")).getText().equals("single-click"));

        assertEquals("single-click",
            driver.findElement(By.id("event-result")).getText());
    }

    @Test
    void testEventHandlerMultipleTargetA() {
        navigateToHash("EventHandlerPage");
        waitForElement("event-page");

        clickElement("event-btn-a");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("event-result")).getText()
                .contains("multi-target:event-btn-a"));

        assertTrue(driver.findElement(By.id("event-result")).getText()
            .contains("multi-target:event-btn-a"));
    }

    @Test
    void testEventHandlerMultipleTargetB() {
        navigateToHash("EventHandlerPage");
        waitForElement("event-page");

        clickElement("event-btn-b");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("event-result")).getText()
                .contains("multi-target:event-btn-b"));

        assertTrue(driver.findElement(By.id("event-result")).getText()
            .contains("multi-target:event-btn-b"));
    }

    @Test
    void testEventHandlerMultipleEventTypes() {
        navigateToHash("EventHandlerPage");
        waitForElement("event-page");

        ((JavascriptExecutor) driver).executeScript(
            "var btn = document.getElementById('event-multi-btn');"
                + "btn.dispatchEvent(new MouseEvent('mousedown', {bubbles: true}));"
                + "btn.dispatchEvent(new MouseEvent('mouseup', {bubbles: true}));");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("event-result")).getText()
                .contains("multi-event:mouseup"));

        String log = driver.findElement(By.id("log")).getText();
        assertTrue(log.contains("multi-event:mousedown"),
            "mousedown should have fired, log: " + log);
        assertTrue(log.contains("multi-event:mouseup"),
            "mouseup should have fired, log: " + log);
    }

    @Test
    void testEventHandlerRootElement() {
        navigateToHash("EventHandlerPage");
        waitForElement("event-page");

        clickElement("event-single-btn");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("root-click"));

        String log = driver.findElement(By.id("log")).getText();
        assertTrue(log.contains("root-click"),
            "Root click handler should have fired, log: " + log);
    }

    // ==================== Composition ====================

    @Test
    void testNestedTemplatedComponent() {
        navigateToHash("CompositionPage");
        waitForElement("composition-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> !d.findElements(By.id("child-content")).isEmpty());

        assertNotNull(driver.findElement(By.id("child-content")));
    }

    @Test
    void testChildComponentHasOwnMarkup() {
        navigateToHash("CompositionPage");
        waitForElement("composition-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> !d.findElements(By.id("child-content")).isEmpty());

        assertEquals("Child component rendered",
            driver.findElement(By.id("child-content")).getText());
    }

    @Test
    void testDependentChildComposition() {
        navigateToHash("DependentComposition");
        waitForElement("dependent-composition-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> !d.findElements(By.id("dependent-child-content")).isEmpty());

        assertEquals("Dependent child rendered",
            driver.findElement(By.id("dependent-child-content")).getText());
    }

    @Test
    void testEventHandlerOnIsElementChild() {
        navigateToHash("EventOnChild");
        waitForElement("event-on-child-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> !d.findElements(By.id("child-content")).isEmpty());

        clickElement("child-content");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("child-clicked"));

        assertTrue(driver.findElement(By.id("log")).getText()
            .contains("child-clicked"),
            "EventHandler on IsElement DataField should fire on click");
    }

    // ==================== Styles ====================

    @Test
    void testAutoDiscoveredStylesheet() {
        navigateToHash("AutoStylePage");
        waitForElement("auto-style-page");

        String color = (String) ((JavascriptExecutor) driver).executeScript(
            "return getComputedStyle(document.getElementById('auto-styled-element')).color");

        assertEquals("rgb(0, 128, 0)", color,
            "Auto-discovered CSS should set color to green");
    }

    @Test
    void testExplicitStylesheet() {
        navigateToHash("ExplicitStylePage");
        waitForElement("explicit-style-page");

        String borderWidth = (String) ((JavascriptExecutor) driver).executeScript(
            "return getComputedStyle(document.getElementById('explicit-styled-element'))"
                + ".borderTopWidth");

        assertEquals("2px", borderWidth,
            "Explicit stylesheet should set border-width to 2px");
    }

    /**
     * A strict style-src blocks injected {@code <style>} elements; template CSS is installed as an
     * adopted stylesheet, which style-src does not govern, so it still applies.
     */
    @Test
    void testTemplateCssAppliesUnderStrictStyleSrc() {
        driver.get(baseUrl + "/?csp=strict-style");
        waitForElement("basic-page");
        openPage("AutoStylePage", "auto-style-page");
        assertEquals("rgb(0, 128, 0)",
            js("return getComputedStyle(document.getElementById('auto-styled-element')).color"));
        openPage("ExplicitStylePage", "explicit-style-page");
        assertEquals("2px", js("return getComputedStyle("
            + "document.getElementById('explicit-styled-element')).borderTopWidth"));
        assertEquals(0L, js("return Array.from(document.head.querySelectorAll('style'))"
            + ".filter(s => s.textContent.includes('styled-element')).length"));
    }

    // ==================== Lifecycle ====================

    @Test
    void testPostConstructFires() {
        navigateToHash("LifecyclePage");
        waitForElement("lifecycle-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("[LifecyclePage] @PostConstruct"));

        String log = driver.findElement(By.id("log")).getText();
        assertTrue(log.contains("[LifecyclePage] @PostConstruct"),
            "Expected @PostConstruct in log, got: " + log);
    }

    @Test
    void testOnAttachFires() {
        navigateToHash("LifecyclePage");
        waitForElement("lifecycle-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("[LifecyclePage] @OnAttach"));

        String log = driver.findElement(By.id("log")).getText();
        assertTrue(log.contains("[LifecyclePage] @OnAttach"),
            "Expected @OnAttach in log, got: " + log);
    }

    @Test
    void testOnDetachFiresOnNavAway() {
        navigateToHash("LifecyclePage");
        waitForElement("lifecycle-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("[LifecyclePage] @OnAttach"));

        navigateToHash("BasicTemplatePage");
        waitForElement("basic-page");

        new WebDriverWait(driver, Duration.ofSeconds(10))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("[LifecyclePage] @OnDetach"));

        String log = driver.findElement(By.id("log")).getText();
        assertTrue(log.contains("[LifecyclePage] @OnDetach"),
            "Expected @OnDetach in log after navigating away, got: " + log);
    }

    // ==================== Circular dependencies ====================

    /**
     * The proxy of a circular dependency delegates generic, inherited and throwing methods,
     * equals and hashCode, and is destroyed through the bean it wraps.
     */
    @Test
    void testCircularDependencyProxy() {
        openPage("CyclePage", "cycle-page");
        assertEquals(String.join("\n",
            "equalsSelf=true",
            "equalsBean=true",
            "hashCode=true",
            "firstOf=a",
            "max=7",
            "value=v/v",
            "describe=edge",
            "cycle=true",
            "load=loaded x",
            "checked=empty name",
            "destroyed=1",
            "recreated=true"),
            driver.findElement(By.id("cycle-result")).getText().trim());
    }

    /** A templated bean that is a circular dependency renders through the default getElement(). */
    @Test
    void testTemplatedCircularDependency() {
        openPage("CycleViewPage", "cycle-view-page");
        assertEquals(String.join("\n",
            "element=cycle-view",
            "sameElement=true",
            "label=init",
            "labelField=init",
            "injectedField=true",
            "writtenField=written",
            "cycle=true",
            "fieldInjected=true"),
            driver.findElement(By.id("cycle-view-result")).getText().trim());
        assertEquals("init", driver.findElement(By.id("cycle-view-label")).getText());
    }

    /** An event handler of a templated circular dependency runs on the bean the proxy wraps. */
    @Test
    void testTemplatedCircularDependencyEventHandler() {
        openPage("CycleViewPage", "cycle-view-page");
        clickElement("cycle-view-save");
        assertEquals("saved 1", driver.findElement(By.id("cycle-view-label")).getText());
    }

    /** A page that is itself a circular dependency is shown and handles its events. */
    @Test
    void testCircularDependencyPage() {
        openPage("CycleRootPage", "cycle-root-page");
        assertEquals("init true", driver.findElement(By.id("cycle-root-label")).getText());
        clickElement("cycle-root-save");
        assertEquals("saved 1", driver.findElement(By.id("cycle-root-label")).getText());
    }

    // ==================== Template roots ====================

    /** A bean without getElement() must get the template's root tag, not a {@code <div>}. */
    @Test
    void testFormRootKeepsItsTag() {
        openPage("RootTags", "root-tags-page");
        assertEquals("FORM", js("return document.getElementById('form-root-input')"
            + ".parentElement.tagName"));
    }

    @Test
    void testSelectRootKeepsItsOptions() {
        openPage("RootTags", "root-tags-page");
        assertEquals("SELECT", js("var o = document.querySelector('#root-tags-page option');"
            + " return o ? o.parentElement.tagName : 'no option element'"));
        assertEquals(2L, js("return document.querySelectorAll('#root-tags-page option').length"));
    }

    // ==================== Composition ====================

    /** Placeholder content must not be appended to a component that has its own markup. */
    @Test
    void testPlaceholderContentNotAppendedToComponent() {
        openPage("CompositionPage", "composition-page");
        String text = (String) js("return document.getElementById('child-content')"
            + ".parentElement.textContent");
        assertTrue(text.contains("Child component rendered"), text);
        assertTrue(!text.contains("Child placeholder"),
            "placeholder text leaked into the child component: " + text);
    }

    /** An outer data-field must not resolve to an element inside a nested component. */
    @Test
    void testOuterDataFieldNotShadowedByNestedComponent() {
        openPage("ShadowedField", "shadowed-page");
        clickElement("outer-save");
        assertEquals("outer-save", driver.findElement(By.id("shadowed-result")).getText());
        assertEquals(1L, js("return document.querySelectorAll('#inner-save-component button')"
            + ".length"));
        assertEquals("inner-save", js("return document.querySelector("
            + "'#inner-save-component button').id"));
    }

    // ==================== Data field names ====================

    @Test
    void testDataFieldNameStartingWithDigit() {
        openPage("OddName", "odd-name-page");
        assertEquals("first-resolved", driver.findElement(By.id("odd-first")).getText());
    }

    @Test
    void testDataFieldNameWithDot() {
        openPage("OddName", "odd-name-page");
        assertEquals("dotted-resolved", driver.findElement(By.id("odd-dotted")).getText());
    }

    // ==================== Inheritance ====================

    @Test
    void testEventHandlerDeclaredInSuperclass() {
        openPage("InheritedHandler", "inherited-handler-page");
        clickElement("inherited-btn");
        new WebDriverWait(driver, Duration.ofSeconds(3)).until(
            d -> d.findElement(By.id("log")).getText().contains("[Inheritance] base-click"));
    }

    @Test
    void testPrivateDataFieldOfSuperclass() {
        openPage("InheritedPrivateField", "inherited-private-page");
        assertEquals("from-private-field",
            driver.findElement(By.id("inherited-private-label")).getText());
    }

    /** An inherited getElement() must keep returning the bean's own root field. */
    @Test
    void testInheritedGetElementKeepsRootField() {
        openPage("InheritedGetElement", "inherited-get-element-page");
        assertEquals("yes", driver.findElement(By.id("inherited-get-element-page"))
            .getAttribute("data-root-field"));
    }

    // ==================== Event handler bookkeeping ====================

    /** Destroying one bean must not detach the handlers of another bean that is equal() to it. */
    @Test
    void testHandlersOfEqualBeansAreKeptApart() {
        openPage("EqualHandlers", "equal-handlers-page");
        clickElement("equal-second");
        new WebDriverWait(driver, Duration.ofSeconds(3)).until(
            d -> d.findElement(By.id("log")).getText().contains("[EqualComponent] click:second"));
    }

    /** @EventHandler and @IfRole on SVG data fields: the element is an Element, not an HTMLElement. */
    @Test
    void testEventHandlersOnSvgElements() {
        openPage("SvgEvents", "svg-events-page");
        js("document.getElementById('svg-dot')"
            + ".dispatchEvent(new MouseEvent('click', {bubbles: true}));"
            + "document.getElementById('svg-icon').dispatchEvent(new MouseEvent('mouseover'));");
        WebElement root = driver.findElement(By.id("svg-events-page"));
        assertEquals("1", root.getAttribute("data-dot-clicks"));
        // the click on the circle bubbles to the svg
        assertEquals("1", root.getAttribute("data-icon-click"));
        assertEquals("1", root.getAttribute("data-icon-mouseover"));
        // @IfRole hides an SVG element too (nobody is logged in)
        assertEquals("none", js("return document.getElementById('svg-badge').style.display"));
        assertEquals("", js("return window.__jsErrors.join('\\n')"));
    }

    // ==================== @IfRole ====================

    @Test
    void testIfRoleOnComponentDataField() {
        openPage("IfRolePage", "if-role-page");
        assertEquals("none", js("return document.getElementById('guarded-child').style.display"));
    }

    /** Showing an element again restores the inline display it had, instead of clearing it. */
    @Test
    void testIfRoleKeepsInlineDisplay() {
        openPage("IfRolePage", "if-role-page");
        String display = "return document.getElementById('guarded-flex').style.display";
        assertEquals("none", js(display));
        js("window.__ifRoleToggle();");
        assertEquals("flex", js(display));
        js("window.__ifRoleToggle();");
        assertEquals("none", js(display));
        js("window.__ifRoleToggle();");
        assertEquals("flex", js(display));
    }

    @Test
    void testIfRoleGuardRemovedOnDestroy() {
        openPage("IfRoleLeak", "if-role-leak-page");
        WebElement root = driver.findElement(By.id("if-role-leak-page"));
        assertEquals("none", root.getAttribute("data-before"));
        assertEquals("none", root.getAttribute("data-after-destroy"),
            "the guard of a destroyed bean still follows role changes");
    }

    // ==================== Trusted Types ====================

    /** Template whitespace reaches the DOM as written: no collapsed runs, no added line breaks. */
    @Test
    void testTemplateWhitespaceIsKept() {
        openPage("Whitespace", "whitespace-page");
        assertEquals("a    b\n  c",
            js("return document.getElementById('whitespace-pre').textContent"));
        assertEquals(2L,
            js("return document.getElementById('whitespace-blocks').childNodes.length"));
    }

    /**
     * @Dependent templated beans that are never destroyed are collected, though they have DOM
     * event handlers and an @IfRole guard: neither the factory nor the SecurityContext keeps them
     * or their guarded elements.
     */
    @Test
    void testUndestroyedTemplatedBeansAreCollected() {
        openPage("Leak", "leak-page");
        assertEquals(20L, js("return window.__leakRefs.length"));
        Object alive = ((JavascriptExecutor) driver).executeAsyncScript(
            "const done = arguments[arguments.length - 1];"
                + "(async () => {"
                + "  for (let i = 0; i < 20; i++) {"
                + "    window.gc();"
                + "    await new Promise(r => setTimeout(r, 10));"
                + "    if (!window.__leakRefs.concat(window.__leakButtons)"
                + "        .some(r => r.deref() !== undefined)) { break; }"
                + "  }"
                + "  const count = refs => refs.filter(r => r.deref() !== undefined).length;"
                + "  done(count(window.__leakRefs) + ' rows, ' + count(window.__leakButtons)"
                + "      + ' buttons');"
                + "})();");
        assertEquals("0 rows, 0 buttons", alive, "still reachable after GC");
        // the guard of the row kept in the page still follows role changes, and the guards of
        // collected rows unsubscribe themselves instead of failing
        String button = "return document.querySelector('#leak-page button').style.display";
        assertEquals("none", js(button));
        js("window.__leakToggleRole();");
        assertEquals("", js(button));
        js("window.__leakToggleRole();");
        assertEquals("none", js(button));
        assertEquals("", js("return window.__jsErrors.join('\\n')"));
    }

    @Test
    void testTemplatesRenderUnderTrustedTypes() {
        openPage("TrustedTypesPage", "trusted-types-page");
        assertEquals("under", js("return document.querySelector('#trusted-types-label b')"
            + ".textContent"));
        assertEquals("", js("return window.__jsErrors.join('\\n')"));
    }

    @Test
    void testArbitraryStringsAreRejected() {
        openPage("TrustedTypesPage", "trusted-types-page");
        for (String probe : new String[] {"raw-inner-html", "second-policy", "script-text",
            "script-url-foreign", "script-url-data"}) {
            assertEquals("blocked", js("return document.getElementById('trusted-types-page')"
                + ".getAttribute('data-" + probe + "')"), probe);
        }
        assertEquals("allowed", js("return document.getElementById('trusted-types-page')"
            + ".getAttribute('data-script-url-same-origin')"));
        assertEquals(null, js("return window.__pwned === undefined ? null : 'executed'"));
    }

    /** An allowlist entry stands for an origin and a path of whole segments, not a string prefix. */
    @Test
    void testScriptUrlAllowlistMatchesOriginAndPathSegments() {
        openPage("TrustedTypesPage", "trusted-types-page");
        for (String probe : new String[] {"listed-origin", "listed-origin-query", "listed-path",
            "listed-path-exact"}) {
            assertEquals("allowed", js("return document.getElementById('trusted-types-page')"
                + ".getAttribute('data-script-url-" + probe + "')"), probe);
        }
        for (String probe : new String[] {"lookalike-host", "userinfo", "other-port",
            "other-scheme", "sibling-path", "parent-path", "encoded-parent-path"}) {
            assertEquals("blocked", js("return document.getElementById('trusted-types-page')"
                + ".getAttribute('data-script-url-" + probe + "')"), probe);
        }
    }

    @Test
    void testTemplatesRenderWithoutCsp() {
        driver.get(baseUrl + "/?csp=none");
        waitForElement("basic-page");
        openPage("RootTags", "root-tags-page");
        assertEquals("", js("return window.__jsErrors.join('\\n')"));
    }

    /** A trusted-types directive without require-trusted-types-for only restricts policy names. */
    @Test
    void testTemplatesRenderWhenPolicyNameIsNotListedButNotEnforced() {
        driver.get(baseUrl + "/?csp=names");
        waitForElement("basic-page");
        openPage("RootTags", "root-tags-page");
        assertEquals("", js("return window.__jsErrors.join('\\n')"));
    }

    /** Enforced, but the policy name is not allowed: fail with a message that names the fix. */
    @Test
    void testEnforcedCspWithoutPolicyNameFailsLoudly() {
        driver.get(baseUrl + "/?csp=enforced-other");
        new WebDriverWait(driver, Duration.ofSeconds(10))
            .until(d -> !"".equals(js("return window.__jsErrors.join('\\n')")));
        String errors = (String) js("return window.__jsErrors.join('\\n')");
        assertTrue(errors.contains("trusted-types") && errors.contains("crysknife"), errors);
        assertEquals(0L, js("return document.querySelectorAll('#basic-page').length"));
    }

    /**
     * Another application on the page already created the policy: without 'allow-duplicates' the
     * error must say so, not ask for a name the directive already lists.
     */
    @Test
    void testDuplicatePolicyNameIsReported() {
        driver.get(baseUrl + "/?taken=1");
        new WebDriverWait(driver, Duration.ofSeconds(10))
            .until(d -> !"".equals(js("return window.__jsErrors.join('\\n')")));
        String errors = (String) js("return window.__jsErrors.join('\\n')");
        assertTrue(errors.contains("'allow-duplicates'"), errors);
        assertTrue(errors.contains("crysknife.trustedtype.policy.name"), errors);
        assertEquals(0L, js("return document.querySelectorAll('#basic-page').length"));
    }

    // ==================== Helpers ====================

    private Object js(String script) {
        return ((JavascriptExecutor) driver).executeScript(script);
    }

    /** Navigates to a page and waits for its root, reporting JS errors if it never shows up. */
    private void openPage(String hash, String rootId) {
        navigateToHash(hash);
        try {
            waitForElement(rootId);
        } catch (RuntimeException e) {
            throw new AssertionError("page '" + hash + "' did not render; JS errors: "
                + js("return window.__jsErrors ? window.__jsErrors.join('\\n') : ''"), e);
        }
    }

    private void clickElement(String id) {
        new WebDriverWait(driver, Duration.ofSeconds(10))
            .until(ExpectedConditions.elementToBeClickable(By.id(id)));
        ((JavascriptExecutor) driver)
            .executeScript("document.getElementById('" + id + "').click()");
    }

    private void navigateToHash(String hash) {
        ((JavascriptExecutor) driver)
            .executeScript("window.location.hash = '#" + hash + "'");
    }

    private void waitForElement(String id) {
        new WebDriverWait(driver, Duration.ofSeconds(10))
            .until(ExpectedConditions.presenceOfElementLocated(By.id(id)));
    }

    private void clearLog() {
        ((JavascriptExecutor) driver)
            .executeScript("var el = document.getElementById('log'); if(el) el.textContent = ''");
    }

    private static String guessContentType(String path) {
        if (path.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (path.endsWith(".js")) {
            return "application/javascript";
        }
        if (path.endsWith(".css")) {
            return "text/css";
        }
        return "application/octet-stream";
    }

    @AfterAll
    static void tearDown() {
        if (driver != null) {
            driver.quit();
        }
        if (server != null) {
            server.stop(0);
        }
    }
}
