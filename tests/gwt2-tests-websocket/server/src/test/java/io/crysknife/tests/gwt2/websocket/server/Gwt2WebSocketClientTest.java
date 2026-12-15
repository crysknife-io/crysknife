/*
 * Copyright © 2024 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy
 * of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package io.crysknife.tests.gwt2.websocket.server;

import java.time.Duration;

import io.quarkus.test.junit.QuarkusTest;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
/** GWT 2 only: binary messages, close and error callbacks of the GWT 2 client. */
public class Gwt2WebSocketClientTest {

    @ConfigProperty(name = "quarkus.http.test-port")
    int port;

    private static WebDriver driver;

    @BeforeAll
    static void setupDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        driver = new ChromeDriver(options);
    }

    @AfterAll
    static void teardownDriver() {
        if (driver != null) {
            driver.quit();
        }
    }

    private String textOf(String id) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        return wait.until(ExpectedConditions.presenceOfElementLocated(By.id(id))).getText();
    }

    @Test
    public void binaryMessageIsEchoed() {
        driver.get("http://localhost:" + port + "/index.html");
        assertEquals("[1, 2, 3, -1, 0]", textOf("binaryEcho"));
    }

    @Test
    public void closingTheSessionCallsOnClose() {
        driver.get("http://localhost:" + port + "/index.html");
        assertEquals("CLOSED:1000", textOf("binaryClose"));
    }

    @Test
    public void unreachableServerCallsOnErrorAndOnClose() {
        driver.get("http://localhost:" + port + "/index.html");
        assertEquals("ERROR", textOf("unreachableError"));
        assertEquals("CLOSED:1006", textOf("unreachableClose"));
    }
}
