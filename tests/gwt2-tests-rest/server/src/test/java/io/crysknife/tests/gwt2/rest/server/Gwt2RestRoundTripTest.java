/*
 * Copyright © 2026 Treblereel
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
package io.crysknife.tests.gwt2.rest.server;

import java.net.URL;
import java.time.Duration;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * GWT 2 only: a long of 2^53 - 1, a Long and a null Long, a double, a list of strings and a list
 * of objects go to the server and back through the JSON mapper compiled by GWT.
 */
@QuarkusTest
public class Gwt2RestRoundTripTest {

    private static ChromeDriver driver;

    @TestHTTPResource("/")
    URL baseUrl;

    @BeforeAll
    static void setupDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage",
            "--disable-gpu");
        driver = new ChromeDriver(options);
    }

    @AfterAll
    static void teardownDriver() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void numbersAndListsRoundTrip() {
        driver.get(baseUrl.toString());
        String result = new WebDriverWait(driver, Duration.ofSeconds(10))
            .until(ExpectedConditions.presenceOfElementLocated(By.id("roundTrip"))).getText();
        assertEquals("PASS", result);
    }
}
