/*
 * Copyright © 2020 Treblereel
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
package io.crysknife.tests.gwt2;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openqa.selenium.By;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Loads the OBFUSCATED GWT2 build in headless Chrome once; the application runs every scenario on
 * startup and writes {@code PASS} or {@code FAIL: ...} into an element named after it.
 */
class Gwt2IntegrationTest {

  private static final Path COMPILED = Path.of("target", "gwt-out");
  private static final Path WEBAPP = Path.of("src", "main", "webapp");

  private static HttpServer server;
  private static ChromeDriver driver;

  @BeforeAll
  static void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", exchange -> {
      String path = exchange.getRequestURI().getPath();
      Path file = resolve(path.equals("/") ? "index.html" : path.substring(1));
      if (file == null) {
        exchange.sendResponseHeaders(404, -1);
        exchange.close();
        return;
      }
      byte[] body = Files.readAllBytes(file);
      exchange.getResponseHeaders().add("Content-Type", contentType(file.toString()));
      exchange.sendResponseHeaders(200, body.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(body);
      }
    });
    server.start();

    ChromeOptions options = new ChromeOptions();
    options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage",
        "--disable-gpu");
    driver = new ChromeDriver(options);
    driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
    driver.get("http://127.0.0.1:" + server.getAddress().getPort() + "/");
    new WebDriverWait(driver, Duration.ofSeconds(30))
        .until(ExpectedConditions.presenceOfElementLocated(By.id("done")));
  }

  /** The compiled module first, then the static page. */
  private static Path resolve(String relative) {
    for (Path root : new Path[] {COMPILED, WEBAPP}) {
      Path file = root.resolve(relative).normalize();
      if (file.startsWith(root) && Files.isRegularFile(file)) {
        return file;
      }
    }
    return null;
  }

  private static String contentType(String path) {
    if (path.endsWith(".html")) {
      return "text/html; charset=utf-8";
    }
    if (path.endsWith(".js")) {
      return "application/javascript";
    }
    return "application/octet-stream";
  }

  @ParameterizedTest
  @ValueSource(strings = {"scopes", "constructorInjection", "lazyFieldInjection", "fieldCycle",
      "privatePostConstructAndPreDestroy", "inheritedPrivatePostConstruct", "observers",
      "producersAndDisposes", "subclassInterception", "circularDependencyGenericDefault",
      "unreadFieldDoesNotBreakStartup", "managedInstance", "done"})
  void scenarioPasses(String scenario) {
    assertEquals("PASS", driver.findElement(By.id(scenario)).getText(), scenario);
  }

  @AfterAll
  static void stop() {
    if (driver != null) {
      driver.quit();
    }
    if (server != null) {
      server.stop(0);
    }
  }
}
