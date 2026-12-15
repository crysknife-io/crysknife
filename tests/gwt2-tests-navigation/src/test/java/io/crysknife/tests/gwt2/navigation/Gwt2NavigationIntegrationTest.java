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

package io.crysknife.tests.gwt2.navigation;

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
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class Gwt2NavigationIntegrationTest {

    private static ChromeDriver driver;
    private static HttpServer server;
    private static String baseUrl;

    @BeforeAll
    static void setup() throws IOException {
        // the GWT2 build, and the host page from src/main/webapp
        Path compiled = Path.of("target/gwt-out").toAbsolutePath();
        Path webapp = Path.of("src/main/webapp").toAbsolutePath();
        assertTrue(Files.exists(compiled),
            "GWT2 output not found — run 'mvn clean verify' first");

        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }
            Path file = webapp.resolve(path.substring(1));
            if (!Files.exists(file)) {
                file = compiled.resolve(path.substring(1));
            }
            if (Files.exists(file) && !Files.isDirectory(file)) {
                byte[] data = Files.readAllBytes(file);
                String contentType = guessContentType(path);
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.sendResponseHeaders(200, data.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(data);
                }
                System.err.println("[HTTP] 200 " + path + " (" + data.length + " bytes)");
            } else {
                exchange.sendResponseHeaders(404, -1);
                System.err.println("[HTTP] 404 " + path);
            }
        });
        server.start();
        int port = server.getAddress().getPort();
        baseUrl = "http://localhost:" + port;

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--window-size=1920,1200",
            "--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu");
        java.util.Map<String, String> logPrefs = new java.util.HashMap<>();
        logPrefs.put("browser", "ALL");
        options.setCapability("goog:loggingPrefs", logPrefs);
        driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(15));
    }

    @BeforeEach
    void loadPage() {
        driver.get(baseUrl);
        try {
            waitForElement("home-page");
        } catch (Exception e) {
            try {
                driver.manage().logs().get("browser").getAll()
                    .forEach(entry -> System.err.println(
                        "BROWSER: " + entry.getLevel() + " " + entry.getMessage()));
            } catch (Exception ignored) {
            }
            try {
                Object diag = ((JavascriptExecutor) driver).executeScript(
                    "var r = {};"
                    + "r.url = location.href;"
                    + "r.navHTML = document.getElementById('navigation-container').innerHTML;"
                    + "r.logHTML = document.getElementById('log').textContent;"
                    + "r.scripts = document.querySelectorAll('script').length;"
                    + "return JSON.stringify(r);");
                System.err.println("=== DIAG: " + diag);
            } catch (Exception ignored) {
            }
            throw e;
        }
    }

    // --- Default page ---

    @Test
    void testDefaultPageLoads() {
        assertNotNull(driver.findElement(By.id("home-page")));
        assertEquals("Home Page (DefaultPage)",
            driver.findElement(By.id("home-title")).getText());
    }

    @Test
    void testHomePageButtonsPresent() {
        assertNotNull(driver.findElement(By.id("go-to-a-btn")));
        assertNotNull(driver.findElement(By.id("go-to-b-btn")));
    }

    @Test
    void testNavigationContainerExists() {
        assertNotNull(driver.findElement(By.id("navigation-container")));
    }

    @Test
    void testLogDivExists() {
        assertNotNull(driver.findElement(By.id("log")));
    }

    // --- Navigation to PageA via button ---

    @Test
    void testNavigateToPageAViaButton() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");
        assertEquals("Page A",
            driver.findElement(By.id("page-a-title")).getText());
    }

    @Test
    void testPageABackButtonPresent() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");
        assertNotNull(driver.findElement(By.id("page-a-back-btn")));
    }

    @Test
    void testNavigateBackFromPageA() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");

        clickElement("page-a-back-btn");
        waitForElement("home-page");
        assertEquals("Home Page (DefaultPage)",
            driver.findElement(By.id("home-title")).getText());
    }

    // --- Navigation to PageB with state ---

    @Test
    void testNavigateToPageBWithState() {
        clickElement("go-to-b-btn");
        waitForElement("page-b");
        assertEquals("Page B (State Parameters)",
            driver.findElement(By.id("page-b-title")).getText());
    }

    @Test
    void testPageStateFieldInjection() {
        clickElement("go-to-b-btn");
        waitForElement("page-b");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display")).getText();
                return text.contains("userId=123");
            });

        String stateText = driver.findElement(By.id("state-display")).getText();
        assertTrue(stateText.contains("userId=123"),
            "@PageState userId should be 123, got: " + stateText);
        assertTrue(stateText.contains("action=edit"),
            "@PageState action should be edit, got: " + stateText);
    }

    @Test
    void testPageStateDefaultValue() {
        clickElement("go-to-b-btn");
        waitForElement("page-b");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display")).getText();
                return text.contains("withDefault=");
            });

        String stateText = driver.findElement(By.id("state-display")).getText();
        assertTrue(stateText.contains("withDefault=fallback"),
            "@PageState defaultValue should be 'fallback', got: " + stateText);
    }

    /** A parameter the next address lacks resets the field: the page does not keep the old value. */
    @Test
    void testPageStateResetWhenAbsentOnNextVisit() {
        navigateToHash("PageB?key1=first&key2=x");
        waitForElement("page-b");
        new WebDriverWait(driver, Duration.ofSeconds(5)).until(
            d -> d.findElement(By.id("state-display")).getText().contains("key1=first"));

        navigateToHash("PageB?key2=y");
        new WebDriverWait(driver, Duration.ofSeconds(5)).until(
            d -> d.findElement(By.id("state-display")).getText().contains("key2=y"));
        String stateText = driver.findElement(By.id("state-display")).getText();
        assertTrue(stateText.contains("key1=null"), stateText);
    }

    @Test
    void testPageStateNullWhenAbsent() {
        clickElement("go-to-b-btn");
        waitForElement("page-b");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display")).getText();
                return text.contains("userId=123");
            });

        String stateText = driver.findElement(By.id("state-display")).getText();
        assertTrue(stateText.contains("key1=null"),
            "@PageState field should be null when param absent, got: " + stateText);
        assertTrue(stateText.contains("renamedField=null"),
            "@PageState renamedField should be null when param absent, got: " + stateText);
    }

    @Test
    void testPageStateRenamedParam() {
        navigateToHash("PageB?renamed_param=hello");
        waitForElement("page-b");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display")).getText();
                return text.contains("renamedField=");
            });

        String stateText = driver.findElement(By.id("state-display")).getText();
        assertTrue(stateText.contains("renamedField=hello"),
            "@PageState(value='renamed_param') should map to renamedField, got: " + stateText);
    }

    @Test
    void testPageStateViaHashWithParams() {
        navigateToHash("PageB?key1=value1&key2=value2");
        waitForElement("page-b");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display")).getText();
                return text.contains("key1=");
            });

        String stateText = driver.findElement(By.id("state-display")).getText();
        assertTrue(stateText.contains("key1=value1"),
            "@PageState key1 should be value1, got: " + stateText);
        assertTrue(stateText.contains("key2=value2"),
            "@PageState key2 should be value2, got: " + stateText);
    }

    @Test
    void testNavigateBackFromPageB() {
        clickElement("go-to-b-btn");
        waitForElement("page-b");

        clickElement("page-b-back-btn");
        waitForElement("home-page");
        assertNotNull(driver.findElement(By.id("home-title")));
    }

    // --- Hash-based navigation ---

    @Test
    void testHashNavigationToPageA() {
        navigateToHash("PageA");
        waitForElement("page-a");
        assertEquals("Page A",
            driver.findElement(By.id("page-a-title")).getText());
    }

    @Test
    void testHashNavigationToPageB() {
        navigateToHash("PageB");
        waitForElement("page-b");
        assertEquals("Page B (State Parameters)",
            driver.findElement(By.id("page-b-title")).getText());
    }

    @Test
    void testHashNavigationBackToHome() {
        navigateToHash("PageA");
        waitForElement("page-a");

        navigateToHash("HomePage");
        waitForElement("home-page");
        assertNotNull(driver.findElement(By.id("home-title")));
    }

    // --- Path parameters ---

    @Test
    void testPathParameterNavigation() {
        navigateToHash("items/42/detail");
        waitForElement("item-detail-page");
        assertEquals("Item Detail (Path Parameter)",
            driver.findElement(By.id("item-detail-title")).getText());
    }

    @Test
    void testPathParameterDisplaysValue() {
        navigateToHash("items/42/detail");
        waitForElement("item-detail-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("param-display")).getText();
                return text.contains("id");
            });

        String paramText =
            driver.findElement(By.id("param-display")).getText();
        assertTrue(paramText.contains("id"),
            "Expected 'id' in params, got: " + paramText);
        assertTrue(paramText.contains("42"),
            "Expected '42' in params, got: " + paramText);
    }

    @Test
    void testPathParameterBackButton() {
        navigateToHash("items/42/detail");
        waitForElement("item-detail-page");

        clickElement("item-detail-back-btn");
        waitForElement("home-page");
        assertNotNull(driver.findElement(By.id("home-title")));
    }

    // --- Lifecycle callbacks ---

    @Test
    void testHomePageLifecycleOnLoad() {
        String log = driver.findElement(By.id("log")).getText();
        assertTrue(log.contains("[HomePage] @PageShowing"),
            "Expected @PageShowing in log, got: " + log);
        assertTrue(log.contains("[HomePage] @PageShown"),
            "Expected @PageShown in log, got: " + log);
    }

    @Test
    void testLifecycleOrderOnNavigation() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("[PageA] @PageShown"));

        String log = driver.findElement(By.id("log")).getText();
        int homeHiding = log.indexOf("[HomePage] @PageHiding");
        int homeHidden = log.indexOf("[HomePage] @PageHidden");
        int pageAShowing = log.indexOf("[PageA] @PageShowing");
        int pageAShown = log.indexOf("[PageA] @PageShown");

        assertTrue(homeHiding >= 0, "Missing [HomePage] @PageHiding");
        assertTrue(homeHidden >= 0, "Missing [HomePage] @PageHidden");
        assertTrue(pageAShowing >= 0, "Missing [PageA] @PageShowing");
        assertTrue(pageAShown >= 0, "Missing [PageA] @PageShown");

        assertTrue(homeHiding < pageAShowing,
            "HomePage @PageHiding should precede PageA @PageShowing");
        assertTrue(pageAShowing < pageAShown,
            "@PageShowing should precede @PageShown");
    }

    @Test
    void testLifecycleOnRoundTrip() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("[PageA] @PageShown"));

        clickElement("page-a-back-btn");
        waitForElement("home-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("log")).getText();
                int count = countOccurrences(text, "[HomePage] @PageShown");
                return count >= 2;
            });

        String log = driver.findElement(By.id("log")).getText();
        assertTrue(log.contains("[PageA] @PageHiding"),
            "Missing [PageA] @PageHiding in round-trip");
        assertTrue(log.contains("[PageA] @PageHidden"),
            "Missing [PageA] @PageHidden in round-trip");
        assertTrue(countOccurrences(log, "[HomePage] @PageShowing") >= 2,
            "Expected at least 2 HomePage @PageShowing events");
    }

    // --- Sequential navigation ---

    @Test
    void testSequentialNavigation() {
        navigateToHash("PageA");
        waitForElement("page-a");

        navigateToHash("PageB");
        waitForElement("page-b");

        navigateToHash("items/99/detail");
        waitForElement("item-detail-page");

        navigateToHash("HomePage");
        waitForElement("home-page");
        assertNotNull(driver.findElement(By.id("home-title")));
    }

    // --- @PageState primitive types (PageC) ---

    @Test
    void testPageStatePrimitiveIntAndBoolean() {
        navigateToHash("PageC?count=7&active=true");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("count=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("count=7"),
            "@PageState int count should be 7, got: " + stateText);
        assertTrue(stateText.contains("active=true"),
            "@PageState boolean active should be true, got: " + stateText);
    }

    @Test
    void testPageStatePrimitiveLongAndDouble() {
        navigateToHash("PageC?bigNum=9999999&ratio=3.14");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("bigNum=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("bigNum=9999999"),
            "@PageState long bigNum should be 9999999, got: " + stateText);
        assertTrue(stateText.contains("ratio=3.14"),
            "@PageState double ratio should be 3.14, got: " + stateText);
    }

    @Test
    void testPageStatePrimitiveFloatShortByte() {
        navigateToHash("PageC?score=1.5&level=3&code=7");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("score=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("score=1.5"),
            "@PageState float score should be 1.5, got: " + stateText);
        assertTrue(stateText.contains("level=3"),
            "@PageState short level should be 3, got: " + stateText);
        assertTrue(stateText.contains("code=7"),
            "@PageState byte code should be 7, got: " + stateText);
    }

    @Test
    void testPageStatePrimitiveDefaults() {
        navigateToHash("PageC");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("countWithDefault=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("countWithDefault=42"),
            "@PageState int with defaultValue=42, got: " + stateText);
        assertTrue(stateText.contains("flagWithDefault=true"),
            "@PageState boolean with defaultValue=true, got: " + stateText);
        assertTrue(stateText.contains("longWithDefault=1000000"),
            "@PageState long with defaultValue=1000000, got: " + stateText);
        assertTrue(stateText.contains("doubleWithDefault=3.14"),
            "@PageState double with defaultValue=3.14, got: " + stateText);
        assertTrue(stateText.contains("floatWithDefault=1.5"),
            "@PageState float with defaultValue=1.5, got: " + stateText);
        assertTrue(stateText.contains("shortWithDefault=7"),
            "@PageState short with defaultValue=7, got: " + stateText);
        assertTrue(stateText.contains("byteWithDefault=3"),
            "@PageState byte with defaultValue=3, got: " + stateText);
    }

    @Test
    void testPageStatePrimitiveZeroDefaults() {
        navigateToHash("PageC");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("count=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("count=0"),
            "@PageState int without value should be 0 (Java default), got: " + stateText);
        assertTrue(stateText.contains("active=false"),
            "@PageState boolean without value should be false, got: " + stateText);
    }

    // --- @PageState boxed types (PageC) ---

    @Test
    void testPageStateBoxedTypesInjection() {
        navigateToHash("PageC?boxedInt=10&boxedLong=555&boxedBool=true&boxedDouble=2.71");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("boxedInt=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("boxedInt=10"),
            "@PageState Integer should be 10, got: " + stateText);
        assertTrue(stateText.contains("boxedLong=555"),
            "@PageState Long should be 555, got: " + stateText);
        assertTrue(stateText.contains("boxedBool=true"),
            "@PageState Boolean should be true, got: " + stateText);
        assertTrue(stateText.contains("boxedDouble=2.71"),
            "@PageState Double should be 2.71, got: " + stateText);
    }

    @Test
    void testPageStateBoxedNullWhenAbsent() {
        navigateToHash("PageC");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("boxedInt=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("boxedInt=null"),
            "@PageState Integer should be null when absent, got: " + stateText);
        assertTrue(stateText.contains("boxedLong=null"),
            "@PageState Long should be null when absent, got: " + stateText);
        assertTrue(stateText.contains("boxedBool=null"),
            "@PageState Boolean should be null when absent, got: " + stateText);
        assertTrue(stateText.contains("boxedDouble=null"),
            "@PageState Double should be null when absent, got: " + stateText);
    }

    @Test
    void testPageStateBoxedDefaultValue() {
        navigateToHash("PageC");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("boxedIntWithDefault=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("boxedIntWithDefault=99"),
            "@PageState Integer with defaultValue=99, got: " + stateText);
        assertTrue(stateText.contains("boxedLongWithDefault=500"),
            "@PageState Long with defaultValue=500, got: " + stateText);
        assertTrue(stateText.contains("boxedBoolWithDefault=false"),
            "@PageState Boolean with defaultValue=false, got: " + stateText);
        assertTrue(stateText.contains("boxedDoubleWithDefault=2.72"),
            "@PageState Double with defaultValue=2.72, got: " + stateText);
    }

    @Test
    void testPageStateListOfStrings() {
        navigateToHash("PageC?tags=alpha&tags=beta&tags=gamma");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("tags=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("tags=[alpha, beta, gamma]"),
            "@PageState List<String> tags should be [alpha, beta, gamma], got: " + stateText);
    }

    @Test
    void testPageStateListOfIntegers() {
        navigateToHash("PageC?ids=10&ids=20&ids=30");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("ids=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("ids=[10, 20, 30]"),
            "@PageState List<Integer> ids should be [10, 20, 30], got: " + stateText);
    }

    @Test
    void testPageStateListEmptyWhenAbsent() {
        navigateToHash("PageC");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("tags=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("tags=[]"),
            "@PageState List<String> should be empty when absent, got: " + stateText);
        assertTrue(stateText.contains("ids=[]"),
            "@PageState List<Integer> should be empty when absent, got: " + stateText);
        assertTrue(stateText.contains("longList=[]"),
            "@PageState List<Long> should be empty when absent, got: " + stateText);
        assertTrue(stateText.contains("flags=[]"),
            "@PageState List<Boolean> should be empty when absent, got: " + stateText);
    }

    @Test
    void testPageStateListOfMixedTypes() {
        navigateToHash("PageC?longList=100&longList=200&flags=true&flags=false");
        waitForElement("page-c");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> {
                String text = d.findElement(By.id("state-display-c")).getText();
                return text.contains("longList=");
            });

        String stateText = driver.findElement(By.id("state-display-c")).getText();
        assertTrue(stateText.contains("longList=[100, 200]"),
            "@PageState List<Long> should be [100, 200], got: " + stateText);
        assertTrue(stateText.contains("flags=[true, false]"),
            "@PageState List<Boolean> should be [true, false], got: " + stateText);
    }

    // --- Listener dedup after reinit ---

    @Test
    void testNoDoubleEventsAfterReinit() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("[PageA] @PageShown"));

        clickElement("page-a-back-btn");
        waitForElement("home-page");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> countOccurrences(
                d.findElement(By.id("log")).getText(), "[HomePage] @PageShown") >= 2);

        // Re-initialize navigation (calls setNavigationContainer again → init())
        clickElement("reinit-nav-btn");

        // Clear the log so we can count fresh events
        ((JavascriptExecutor) driver)
            .executeScript("document.getElementById('log').textContent = ''");

        // Navigate to PageA via hash
        navigateToHash("PageA");
        waitForElement("page-a");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("[PageA] @PageShown"));

        String log = driver.findElement(By.id("log")).getText();
        assertEquals(1, countOccurrences(log, "[PageA] @PageShowing"),
            "After reinit, @PageShowing should fire exactly once, log: " + log);
        assertEquals(1, countOccurrences(log, "[PageA] @PageShown"),
            "After reinit, @PageShown should fire exactly once, log: " + log);
    }

    @Test
    void testMultipleReinitStillSingleEvents() {
        // Reinit navigation 3 times
        clickElement("reinit-nav-btn");
        clickElement("reinit-nav-btn");
        clickElement("reinit-nav-btn");

        // Clear log
        ((JavascriptExecutor) driver)
            .executeScript("document.getElementById('log').textContent = ''");

        navigateToHash("PageA");
        waitForElement("page-a");

        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> d.findElement(By.id("log")).getText()
                .contains("[PageA] @PageShown"));

        String log = driver.findElement(By.id("log")).getText();
        assertEquals(1, countOccurrences(log, "[PageA] @PageShowing"),
            "After 3 reinits, @PageShowing should fire exactly once, log: " + log);
        assertEquals(1, countOccurrences(log, "[PageA] @PageShown"),
            "After 3 reinits, @PageShown should fire exactly once, log: " + log);
    }

    // --- helpers ---

    // --- Lifecycle method parameters, @PageUpdate ---

    @Test
    void testLifecycleMethodsGetHistoryToken() {
        navigateToHash("Lifecycle?x=1");
        waitForElement("lifecycle-page");
        new WebDriverWait(driver, Duration.ofSeconds(5)).until(
            d -> log().contains("[Lifecycle] shown [1]"));
        assertTrue(log().contains("[Lifecycle] showing [1]"), log());
    }

    @Test
    void testPageUpdateIsCalled() {
        navigateToHash("Lifecycle?x=1");
        waitForElement("lifecycle-page");
        ((JavascriptExecutor) driver).executeScript("window.__updateState('2')");
        new WebDriverWait(driver, Duration.ofSeconds(5)).until(
            d -> log().contains("[Lifecycle] updated [2]"));
    }

    /** A @PageShowing method that takes the NavigationControl decides when the page is shown. */
    @Test
    void testPageShowingWithControlHoldsNavigation() throws InterruptedException {
        navigateToHash("Lifecycle?x=hold");
        new WebDriverWait(driver, Duration.ofSeconds(5)).until(
            d -> log().contains("[Lifecycle] showing [hold]"));
        Thread.sleep(200);
        assertEquals(0L, ((JavascriptExecutor) driver).executeScript(
            "return document.querySelectorAll('#lifecycle-page').length"));
        ((JavascriptExecutor) driver).executeScript("window.__proceed()");
        waitForElement("lifecycle-page");

        navigateToHash("HomePage");
        waitForElement("home-page");
        assertTrue(log().contains("[Lifecycle] hiding"), log());
    }

    // --- Security guard ---

    private String log() {
        return driver.findElement(By.id("log")).getText();
    }

    /**
     * A user who may not see a page is redirected before the page is created, and the page shown
     * before is hidden once, not again on the next navigation.
     */
    @Test
    void testDeniedPageIsNotCreatedAndPreviousPageHiddenOnce() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");

        navigateToHash("Secured");
        waitForElement("sign-in-page");
        assertEquals(0, countOccurrences(log(), "[Secured] created"), log());

        navigateToHash("HomePage");
        waitForElement("home-page");
        assertEquals(1, countOccurrences(log(), "[PageA] @PageHiding"), log());
        assertEquals(1, countOccurrences(log(), "[PageA] @PageHidden"), log());
    }

    @Test
    void testUserWithoutRoleGetsSecurityError() {
        ((JavascriptExecutor) driver).executeScript("window.__signIn('user')");
        navigateToHash("Secured");
        waitForElement("denied-page");
        assertEquals(0, countOccurrences(log(), "[Secured] created"), log());
    }

    @Test
    void testUserWithRoleSeesPage() {
        ((JavascriptExecutor) driver).executeScript("window.__signIn('admin')");
        navigateToHash("Secured");
        waitForElement("secured-page");
        assertEquals(1, countOccurrences(log(), "[Secured] created"), log());

        navigateToHash("HomePage");
        waitForElement("home-page");
        assertEquals(1, countOccurrences(log(), "[Secured] destroyed"), log());
    }

    /** @RolesAllowed lets in a user with any one of its roles, as in Jakarta. */
    @Test
    void testUserWithAnyOfTheRolesSeesPage() {
        ((JavascriptExecutor) driver).executeScript("window.__signIn('editor')");
        navigateToHash("Secured");
        waitForElement("secured-page");
    }

    /** A state value that fails to parse must not leave the hidden page as the current one. */
    @Test
    void testInvalidPageStatePreviousPageHiddenOnce() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");

        navigateToHash("PageC?count=abc");
        waitForElement("not-found-page");
        navigateToHash("HomePage");
        waitForElement("home-page");
        clickElement("go-to-a-btn");
        waitForElement("page-a");
        navigateToHash("HomePage");
        waitForElement("home-page");
        assertEquals(2, countOccurrences(log(), "[PageA] @PageHidden"), log());
    }

    // --- Encoding of state values ---

    /** A path parameter the browser would percent-encode reaches the page decoded, once. */
    @Test
    void testPathParameterWithSpaceAndCyrillicIsShownOnce() {
        ((JavascriptExecutor) driver)
            .executeScript("window.__goToItem('\u041f\u0440\u0438 1', null)");
        waitForParamDisplay("id = [\u041f\u0440\u0438 1]");
        assertEquals(1, countOccurrences(log(), "[ItemDetailPage] @PageShown"), log());
        assertEquals("items/%D0%9F%D1%80%D0%B8%201/detail", hash());
    }

    /** A query parameter after a path parameter leaves no dangling separator in the URL. */
    @Test
    void testQueryParameterAfterPathParameter() {
        ((JavascriptExecutor) driver).executeScript("window.__goToItem('7', 'a&b c')");
        waitForParamDisplay("note = [a&b c]");
        assertEquals("items/7/detail?note=a%26b%20c", hash());
        assertEquals(1, countOccurrences(log(), "[ItemDetailPage] @PageShown"), log());
        assertFalse(log().contains(" = []"), log());
    }

    /** A URL typed with raw characters is decoded the same way. */
    @Test
    void testTypedPathParameterIsDecoded() {
        navigateToHash("items/\u041f\u0440\u0438 1/detail");
        waitForParamDisplay("id = [\u041f\u0440\u0438 1]");
        assertEquals(1, countOccurrences(log(), "[ItemDetailPage] @PageShown"), log());
    }

    // --- Page paths ---

    /** A literal path is chosen over a pattern with a parameter that also matches it. */
    @Test
    void testLiteralPathWinsOverPathParameter() {
        navigateToHash("items/new/detail");
        waitForElement("new-item-page");
        navigateToHash("items/42/detail");
        waitForElement("item-detail-page");
    }

    /** Characters of a path that are special in a regular expression match only themselves. */
    @Test
    void testPathWithRegexCharactersMatchesLiterally() {
        navigateToHash("v1.0/c++");
        waitForElement("version-page");
        navigateToHash("v1x0/c++");
        waitForElement("not-found-page");
    }

    // --- Navigation filters ---

    /** A filter redirect happens before the page is created, in place of the URL that was opened. */
    @Test
    void testFilterRedirectsBeforePageIsCreated() {
        js("window.__filterMode('redirect')");
        navigateToHash("Filtered");
        waitForElement("page-a");
        assertEquals("PageA", hash());
        assertEquals(0, countOccurrences(log(), "[Filtered] created"), log());

        js("history.back()");
        waitForElement("home-page");
    }

    /** A filter that cancels keeps the current page and puts its URL back. */
    @Test
    void testFilterStayKeepsCurrentPage() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");
        js("window.__filterMode('stay')");
        navigateToHash("Filtered");
        new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> "PageA".equals(hash()));
        assertNotNull(driver.findElement(By.id("page-a")));
        assertEquals(0, countOccurrences(log(), "[Filtered] created"), log());
        assertEquals(0, countOccurrences(log(), "[PageA] @PageHiding"), log());
    }

    /** Filters are asked in the order of their priority and see the current page. */
    @Test
    void testFiltersRunInPriorityOrder() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");
        navigateToHash("Filtered");
        waitForElement("filtered-page");
        String log = log();
        int first = log.indexOf("[Filter] first from PageA");
        int second = log.indexOf("[Filter] second");
        assertTrue(first >= 0 && second > first, log);
    }

    // --- Replacing the history entry ---

    @Test
    void testReplaceDoesNotAddHistoryEntry() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");
        js("window.__replaceWithB()");
        waitForElement("page-b");
        assertTrue(hash().startsWith("PageB"), hash());

        js("history.back()");
        waitForElement("home-page");
    }

    /** Going back from the sign-in page must not land on the denied URL, which redirects again. */
    @Test
    void testDeniedRedirectReplacesUrl() {
        navigateToHash("Secured");
        waitForElement("sign-in-page");
        js("history.back()");
        waitForElement("home-page");
    }

    /** Going back from the page shown for an invalid URL must not land on that URL again. */
    @Test
    void testInvalidUrlIsReplaced() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");
        navigateToHash("NoSuchPage");
        waitForElement("not-found-page");
        js("history.back()");
        waitForElement("page-a");
    }

    // --- URL and lifecycle consistency ---

    /** While @PageHiding holds a navigation by goTo, the URL still shows the current page. */
    @Test
    void testHeldPageHidingKeepsUrlOnGoTo() throws InterruptedException {
        navigateToHash("Lifecycle");
        waitForElement("lifecycle-page");
        js("window.__holdHiding()");
        js("window.__goTo('PageA')");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[Lifecycle] hiding"));
        Thread.sleep(200);
        assertEquals("Lifecycle", hash());

        js("window.__proceed()");
        waitForElement("page-a");
        assertEquals("PageA", hash());
        js("history.back()");
        waitForElement("lifecycle-page");
    }

    /** A URL opened while @PageHiding holds is put back to the current page until it proceeds. */
    @Test
    void testHeldPageHidingRestoresOpenedUrl() throws InterruptedException {
        navigateToHash("Lifecycle");
        waitForElement("lifecycle-page");
        js("window.__holdHiding()");
        navigateToHash("PageA");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[Lifecycle] hiding"));
        Thread.sleep(200);
        assertEquals("Lifecycle", hash());

        js("window.__proceed()");
        waitForElement("page-a");
        assertEquals("PageA", hash());
        js("history.back()");
        waitForElement("lifecycle-page");
    }

    /**
     * A navigation that takes the place of one held by @PageHiding destroys the @Dependent page
     * created for the held one, and the held control no longer shows it.
     */
    @Test
    void testSupersededHeldNavigationDestroysItsPage() throws InterruptedException {
        navigateToHash("Lifecycle");
        waitForElement("lifecycle-page");
        js("window.__holdHiding()");
        js("window.__goTo('DependentTargetPage')");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[DependentTarget] created #"));
        String id = createdId();

        js("window.__goTo('PageA')");
        waitForElement("page-a");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[DependentTarget] destroyed #" + id));

        js("window.__proceed()");
        Thread.sleep(200);
        assertTrue(driver.findElements(By.id("dependent-target-page")).isEmpty(), log());
        assertTrue(!log().contains("[DependentTarget] shown"), log());
        assertEquals("PageA", hash());
    }

    /** A held @PageHiding that redirects destroys the @Dependent page created for the request. */
    @Test
    void testRedirectedHeldNavigationDestroysItsPage() {
        navigateToHash("Lifecycle");
        waitForElement("lifecycle-page");
        js("window.__holdHiding()");
        js("window.__goTo('DependentTargetPage')");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[DependentTarget] created #"));
        String id = createdId();

        js("window.__redirectHeld()");
        waitForElement("page-a");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[DependentTarget] destroyed #" + id));
        assertTrue(!log().contains("[DependentTarget] shown"), log());
    }

    private String createdId() {
        String log = log();
        int at = log.indexOf("[DependentTarget] created #") + "[DependentTarget] created #".length();
        int end = at;
        while (end < log.length() && Character.isDigit(log.charAt(end))) {
            end++;
        }
        return log.substring(at, end);
    }

    /** updateState puts the new state in the URL, so a reload keeps it. */
    @Test
    void testUpdateStateChangesUrl() {
        navigateToHash("Lifecycle?x=1");
        waitForElement("lifecycle-page");
        js("window.__updateState('2')");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[Lifecycle] updated [2]"));
        assertEquals("Lifecycle?x=2", hash());
        assertEquals(1, countOccurrences(log(), "[Lifecycle] showing"), log());

        driver.navigate().refresh();
        waitForElement("lifecycle-page");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[Lifecycle] shown [2]"));
    }

    /** A @PageState field set in @PageShowing keeps its value in @PageShown. */
    @Test
    void testPageShownSeesStateSetInPageShowing() {
        navigateToHash("Lifecycle?n=0");
        waitForElement("lifecycle-page");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[Lifecycle] shown"));
        assertTrue(log().contains("[Lifecycle] shown [] n=1"), log());
    }

    /** Observers of NavigationEvent get the name and the state of the page. */
    @Test
    void testNavigationEventCarriesState() {
        navigateToHash("PageB?userId=7&tag=a&tag=b");
        waitForElement("page-b");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> log().contains("[Event] PageB"));
        assertTrue(log().contains("[Event] PageB {tag=[a, b], userId=7}"), log());
    }

    // --- Browser history ---

    /**
     * Back and forward show the page with the state of the history entry. In a tab of its own:
     * Chrome keeps 50 history entries, which the tests before fill.
     */
    @Test
    void testBackAndForwardRestoreState() {
        String tab = driver.getWindowHandle();
        driver.switchTo().newWindow(org.openqa.selenium.WindowType.TAB);
        try {
            loadPage();
            backAndForward();
        } finally {
            driver.close();
            driver.switchTo().window(tab);
        }
    }

    private void backAndForward() {
        navigateToHash("PageB?userId=1");
        waitForState("userId=1");
        navigateToHash("PageB?userId=2");
        waitForState("userId=2");
        navigateToHash("PageA");
        waitForElement("page-a");

        js("history.back()");
        waitForState("userId=2");
        js("history.back()");
        waitForState("userId=1");
        js("history.forward()");
        waitForState("userId=2");
    }

    // --- Opening the application with a URL ---

    @Test
    void testDeepLinkWithState() {
        open("PageB?userId=5");
        waitForState("userId=5");
        assertEquals(1, countOccurrences(log(), "[PageB] @PageShowing"), log());
        assertEquals(0, countOccurrences(log(), "[HomePage]"), log());
    }

    @Test
    void testDeepLinkWithPathParameter() {
        open("items/42/detail");
        waitForParamDisplay("id = [42]");
    }

    @Test
    void testDeepLinkToUnknownPage() {
        open("NoSuchPage");
        waitForElement("not-found-page");
        assertEquals("NotFound", hash());
    }

    @Test
    void testDeepLinkToDeniedPage() {
        open("Secured");
        waitForElement("sign-in-page");
        assertEquals(0, countOccurrences(log(), "[Secured] created"), log());
    }

    /** On the first navigation a filter sees no current page. */
    @Test
    void testDeepLinkFilterSeesNoCurrentPage() {
        open("Filtered");
        waitForElement("filtered-page");
        assertTrue(log().contains("[Filter] first from null"), log());
    }

    // --- Navigating to the page shown ---

    /** Going to the page shown again runs its lifecycle once more, hidden before shown. */
    @Test
    void testGoToPageShownAgain() {
        clickElement("go-to-a-btn");
        waitForElement("page-a");
        js("window.__goTo('PageA')");
        new WebDriverWait(driver, Duration.ofSeconds(5))
            .until(d -> countOccurrences(log(), "[PageA] @PageShown") == 2);
        assertEquals(1, countOccurrences(log(), "[PageA] @PageHidden"), log());
        assertNotNull(driver.findElement(By.id("page-a")));
        assertEquals("PageA", hash());
    }

    // --- Redirects ---

    /** A redirect from @PageShowing shows the other page, in place of the URL that was opened. */
    @Test
    void testRedirectFromPageShowing() {
        navigateToHash("Redirecting");
        waitForElement("page-a");
        assertEquals("PageA", hash());
        js("history.back()");
        waitForElement("home-page");
    }

    /** After a redirect loop is detected, navigation goes on working. */
    @Test
    void testNavigationWorksAfterRedirectLoop() throws InterruptedException {
        js("window.__filterMode('loop')");
        navigateToHash("Filtered");
        Thread.sleep(500);
        js("window.__filterMode(null)");
        navigateToHash("PageA");
        waitForElement("page-a");
    }

    @Test
    void testGoToUnknownPageShowsNotFoundPage() {
        js("window.__goTo('NoSuchPage')");
        waitForElement("not-found-page");
    }

    // --- Roles, links, delegation, scopes ---

    @Test
    void testDenyAllPageIsDeniedEvenToAdmins() {
        js("window.__signIn('admin')");
        navigateToHash("Closed");
        waitForElement("denied-page");
    }

    @Test
    void testTransitionToRole() {
        js("window.__toLogin()");
        waitForElement("sign-in-page");
    }

    /** A TransitionAnchor is a link with the URL of its page, and clicking it goes there. */
    @Test
    void testTransitionAnchor() {
        js("window.__addAnchor('to B')");
        waitForElement("anchor-b");
        String href = driver.findElement(By.id("anchor-b")).getAttribute("href");
        assertTrue(href.endsWith("#PageB?userId=9"), href);
        clickElement("anchor-b");
        waitForState("userId=9");
    }

    @Test
    void testCustomContentDelegation() {
        js("window.__logDelegation()");
        clickElement("go-to-a-btn");
        waitForElement("page-a");
        assertTrue(log().contains("[Delegation] show"), log());
    }

    /** A @Dependent page is created for every visit and destroyed when it is left. */
    @Test
    void testDependentPageIsCreatedPerVisit() {
        navigateToHash("Filtered");
        waitForElement("filtered-page");
        navigateToHash("HomePage");
        waitForElement("home-page");
        navigateToHash("Filtered");
        waitForElement("filtered-page");
        assertEquals(2, countOccurrences(log(), "[Filtered] created"), log());
        assertEquals(1, countOccurrences(log(), "[Filtered] destroyed"), log());
    }

    private void open(String hash) {
        driver.get("about:blank");
        driver.get(baseUrl + "/#" + hash);
    }

    private void waitForState(String text) {
        new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> {
            java.util.List<org.openqa.selenium.WebElement> display =
                d.findElements(By.id("state-display"));
            return !display.isEmpty() && display.get(0).getText().contains(text);
        });
    }

    private void js(String script) {
        ((JavascriptExecutor) driver).executeScript(script);
    }

    private void waitForParamDisplay(String text) {
        new WebDriverWait(driver, Duration.ofSeconds(10))
            .until(d -> d.findElement(By.id("param-display")).getText().contains(text));
    }

    private String hash() {
        return (String) ((JavascriptExecutor) driver)
            .executeScript("return window.location.hash.substring(1)");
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

    private int countOccurrences(String text, String pattern) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(pattern, idx)) != -1) {
            count++;
            idx += pattern.length();
        }
        return count;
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
