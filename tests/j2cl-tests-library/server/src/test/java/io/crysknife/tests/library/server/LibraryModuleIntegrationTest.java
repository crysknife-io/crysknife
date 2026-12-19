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

package io.crysknife.tests.library.server;

import java.net.URL;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The application module holds {@code @Application} and nothing else; the page, the bean, the
 * {@code RestConfig} producer and the {@code Caller} injection point live in a library module
 * without {@code @Application}. The application's pass generates for all of them.
 */
@QuarkusTest
public class LibraryModuleIntegrationTest {

    private static ChromeDriver driver;

    @TestHTTPResource("/")
    URL baseUrl;

    @BeforeAll
    static void setupDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--window-size=1920,1200",
            "--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu");
        driver = new ChromeDriver(options);
    }

    @AfterAll
    static void quitDriver() {
        if (driver != null) {
            driver.quit();
        }
    }

    @BeforeEach
    void loadPage() {
        driver.get(baseUrl.toString());
        waitFor(() -> !greetings().isEmpty());
    }

    /** The library's {@code @Page} is the default page, with the library's template. */
    @Test
    void testLibraryPageIsShown() {
        assertTrue(driver.findElement(By.id("greetings-page")).isDisplayed());
        assertTrue(driver.getCurrentUrl().endsWith("#GreetingsPage"), driver.getCurrentUrl());
    }

    /** The page's injected caller loaded the list, and the library's bean formatted it. */
    @Test
    void testLibraryCallerAndBean() {
        assertEquals("\u201cHello\u201d \u2014 server", greetings().get(0));
        assertEquals(greetings().size() + " greetings",
            driver.findElement(By.id("greetings-status")).getText());
    }

    /** The server takes the POST: the library's caller has the library's {@code RestConfig}. */
    @Test
    void testLibraryCallerSendsTheLibrarysHeader() {
        int before = greetings().size();
        driver.findElement(By.id("greeting-text")).sendKeys("From the library");
        driver.findElement(By.id("add-greeting")).click();
        waitFor(() -> greetings().size() == before + 1);
        assertEquals("\u201cFrom the library\u201d \u2014 library", greetings().get(before));
    }

    /** The application's own caller is the same generated class and reaches the same resource. */
    @Test
    void testApplicationCallerLists() {
        driver.findElement(By.id("app-list")).click();
        waitFor(() -> !text("app-count").isEmpty());
        assertEquals(String.valueOf(greetings().size()), text("app-count"));
    }

    /** It has the default {@code RestConfig}, not the library's: the server refuses its POST. */
    @Test
    void testApplicationCallerHasNoLibraryHeader() {
        driver.findElement(By.id("app-add")).click();
        waitFor(() -> !text("app-added").isEmpty());
        assertEquals("refused:403", text("app-added"));
    }

    private static List<String> greetings() {
        return driver.findElements(By.cssSelector("#greetings li")).stream()
            .map(WebElement::getText).collect(Collectors.toList());
    }

    private static String text(String id) {
        return driver.findElement(By.id(id)).getText();
    }

    private static void waitFor(java.util.function.BooleanSupplier condition) {
        new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> condition.getAsBoolean());
    }
}
