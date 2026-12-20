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
import java.util.List;
import java.util.stream.Stream;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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
  private static String loaded;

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
  }

  /** Loads the page for a locale ({@code ""} for the default) unless it is already loaded. */
  private static void open(String locale) {
    if (locale.equals(loaded)) {
      return;
    }
    driver.get("http://127.0.0.1:" + server.getAddress().getPort() + "/"
        + (locale.isEmpty() ? "" : "?locale=" + locale));
    new WebDriverWait(driver, Duration.ofSeconds(30))
        .until(ExpectedConditions.presenceOfElementLocated(By.id("done")));
    loaded = locale;
  }

  /**
   * The text of the element named after a scenario or a message, markup characters raw; waits for
   * the element.
   */
  private static String text(String id) {
    // some results, such as attach observers, arrive after #done
    new WebDriverWait(driver, Duration.ofSeconds(10))
        .until(ExpectedConditions.presenceOfElementLocated(By.id(id)));
    return driver.findElement(By.id(id)).getAttribute("textContent");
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

  static Stream<Arguments> scenarios() {
    return Stream.of("", "ru").flatMap(locale -> SCENARIOS.stream()
        .map(scenario -> Arguments.of(locale, scenario)));
  }

  private static final List<String> SCENARIOS = List.of("scopes", "constructorInjection", "lazyFieldInjection", "fieldCycle",
      "privatePostConstructAndPreDestroy", "inheritedPrivatePostConstruct", "observers",
      "producersAndDisposes", "subclassInterception", "methodValidation", "circularDependencyGenericDefault",
      "unreadFieldDoesNotBreakStartup", "managedInstance", "safeHtmlScriptSrc", "injectedElements", "mutationObserverOnAttach", "isElementRoot",
      "isElementRootThroughProxy", "isElementWithoutRootThrows", "templateFileTemplate",
      "templatePageCssOverridesComponent", "templatePrivateDataField",
      "templateUnreferencedDataField", "templateInjectedDataField",
      "templateInheritedDataField", "templatePrivateEventHandler",
      "templateInheritedPrivateEventHandler", "templateRootEventHandler", "templateNestedComponent",
      "templateProxiedBean", "templateI18nKey", "templateIfRole", "templateElementoDataField",
      "templateDestroyClearsHandlers", "bindingSmoke", "bindingTyping",
      "bindingNumberConvertsAndIgnoresInvalid", "bindingCheckbox", "bindingSelectEnum",
      "bindingRadioEnum", "bindingMultiSelectEnumSet", "bindingHasValue", "bindingOnKeyUpFalse",
      "bindingDate", "bindingPauseResumeFromModel", "bindingPauseResumeFromUi",
      "bindingComponentListRows", "bindingRowEdit", "bindingCodeChangeUpdatesRow",
      "bindingFocusSurvivesRemoval", "bindingAddKeepsTypedValue", "bindingTextarea",
      "bindingNestedPath", "bindingBusinessMethod", "bindingBusinessMethodList",
      "bindingSetThroughGetter", "bindingMapThroughGetter", "bindingSetModel",
      "bindingDestroyUnbinds", "done");

  /** Every permutation, default and {@code ru}, runs the DI core alike. */
  @ParameterizedTest(name = "[{0}] {1}")
  @MethodSource("scenarios")
  void scenarioPasses(String locale, String scenario) {
    open(locale);
    assertEquals("PASS", text(scenario), scenario);
  }

  /**
   * The same messages and expectations as the J2CL translation tests; keys without a {@code ru}
   * translation fall back to the default message.
   */
  static Stream<Arguments> messages() {
    return Stream.of(
        // set in a template by data-i18n-key
        Arguments.of("", "templateHello", "Hello template"),
        Arguments.of("", "greeting", "Hello Bob, you have 5 messages"),
        Arguments.of("", "reordered", "two / one / two"),
        Arguments.of("", "escapedHtml", "&lt;b><em>Billy</em>&lt;/b>"),
        Arguments.of("", "unescapedHtml", "<b>&amp;</b> &"),
        Arguments.of("", "apostrophe", "It's x {braces}"),
        Arguments.of("", "braces", "{x} {}"),
        Arguments.of("", "dropped", "3 new messages"),
        Arguments.of("ru", "greeting", "Привет Bob, у вас 5 сообщений"),
        Arguments.of("ru", "reordered", "two / one / two"),
        Arguments.of("ru", "escapedHtml", "&lt;i><em>Billy</em>&lt;/i>"),
        Arguments.of("ru", "unescapedHtml", "<b>&amp;</b> &"),
        Arguments.of("ru", "apostrophe", "Это x {скобки}"),
        Arguments.of("ru", "braces", "{}x}"),
        Arguments.of("ru", "dropped", "Новые сообщения"),
        Arguments.of("ru", "templateHello", "Привет шаблон"));
  }

  @ParameterizedTest(name = "[{0}] {1}")
  @MethodSource("messages")
  void messageIsTranslated(String locale, String message, String expected) {
    open(locale);
    assertEquals(expected, text(message), message);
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
