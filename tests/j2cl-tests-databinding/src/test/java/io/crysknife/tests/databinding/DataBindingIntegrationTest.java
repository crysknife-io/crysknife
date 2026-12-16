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
package io.crysknife.tests.databinding;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the data binding subsystem in a real browser, compiled by J2CL with ADVANCED optimizations:
 * real DOM events, element accessors, converters, nested paths, list rendering, business methods
 * and collection properties.
 */
public class DataBindingIntegrationTest {

  // Field order of Profile.summary(): name|age|active|role|bio|city|tags|labels|scores|permissions|members
  private static final int NAME = 0;
  private static final int AGE = 1;
  private static final int ACTIVE = 2;
  private static final int ROLE = 3;
  private static final int BIO = 4;
  private static final int CITY = 5;
  private static final int TAGS = 6;
  private static final int LABELS = 7;
  private static final int SCORES = 8;
  private static final int PERMISSIONS = 9;
  private static final int MEMBERS = 10;

  private static ChromeDriver driver;
  private static HttpServer server;
  private static String baseUrl;

  @BeforeAll
  static void setup() throws IOException {
    Path nested =
        Path.of("target/gwt/launcherDir/j2cl-tests-databinding/j2cl-tests-databinding")
            .toAbsolutePath();
    Path flat = Path.of("target/gwt/launcherDir/j2cl-tests-databinding").toAbsolutePath();
    Path webappDir = Files.exists(nested) ? nested : flat;
    assertTrue(Files.exists(webappDir), "J2CL output not found — run 'mvn clean install' first");

    server = HttpServer.create(new InetSocketAddress(0), 0);
    server.createContext("/", exchange -> {
      String path = exchange.getRequestURI().getPath();
      if (path.equals("/")) {
        path = "/index.html";
      }
      Path file = webappDir.resolve(path.substring(1));
      if (Files.exists(file) && !Files.isDirectory(file)) {
        byte[] data = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", guessContentType(path));
        exchange.sendResponseHeaders(200, data.length);
        try (OutputStream os = exchange.getResponseBody()) {
          os.write(data);
        }
      } else {
        exchange.sendResponseHeaders(404, -1);
      }
    });
    server.start();
    baseUrl = "http://localhost:" + server.getAddress().getPort();

    ChromeOptions options = new ChromeOptions();
    options.addArguments("--headless=new", "--window-size=1920,1200", "--no-sandbox",
        "--disable-dev-shm-usage", "--disable-gpu");
    driver = new ChromeDriver(options);
    driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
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

  @BeforeEach
  void loadPage() {
    driver.get(baseUrl);
    try {
      new WebDriverWait(driver, Duration.ofSeconds(10))
          .until(ExpectedConditions.presenceOfElementLocated(By.id("databinding-page")));
    } catch (RuntimeException e) {
      throw new RuntimeException("Page did not render. JS errors: "
          + ((JavascriptExecutor) driver).executeScript(
              "return window.__jsErrors ? window.__jsErrors.join('\\n') : 'n/a'"), e);
    }
  }

  // ==================== element binding ====================

  @Test
  void testTypingUpdatesModelAndOtherElementsOfTheProperty() {
    el("name-input").sendKeys("Ann");

    assertEquals("Ann", state(NAME));
    assertEquals("Ann", value("name-input-2"));
    assertEquals("Ann", el("name-label").getText());
  }

  @Test
  void testNumberInputIsConvertedAndInvalidInputIgnored() {
    assertEquals("0", value("age-input"));
    assertEquals("age: 0", el("age-label").getText());

    WebElement age = el("age-input");
    age.clear();
    age.sendKeys("42");
    assertEquals("42", state(AGE));
    assertEquals("age: 42", el("age-label").getText());

    age.sendKeys("x");
    assertEquals("42", state(AGE));
  }

  @Test
  void testCheckboxBinding() {
    el("active-checkbox").click();
    assertEquals("true", state(ACTIVE));

    el("active-checkbox").click();
    assertEquals("false", state(ACTIVE));
  }

  @Test
  void testSelectBoundToEnum() {
    new Select(el("role-select")).selectByValue("USER");
    assertEquals("USER", state(ROLE));

    new Select(el("role-select")).selectByValue("");
    assertEquals("null", state(ROLE));
  }

  @Test
  void testRadioGroupBoundToEnum() {
    el("role-user").click();
    assertEquals("USER", state(ROLE));
    assertEquals("USER", new Select(el("role-select")).getFirstSelectedOption().getAttribute("value"));

    new Select(el("role-select")).selectByValue("ADMIN");
    assertTrue(el("role-admin").isSelected());
    assertFalse(el("role-user").isSelected());

    new Select(el("role-select")).selectByValue("");
    assertFalse(el("role-admin").isSelected());
    assertFalse(el("role-user").isSelected());
  }

  @Test
  void testMultiSelectBoundToEnumSet() {
    Select permissions = new Select(el("permissions-select"));
    permissions.selectByValue("ADMIN");
    assertEquals("[ADMIN]", state(PERMISSIONS));

    permissions.selectByValue("USER");
    assertEquals("[ADMIN, USER]", state(PERMISSIONS));

    permissions.deselectByValue("ADMIN");
    assertEquals("[USER]", state(PERMISSIONS));

    el("load-btn").click();
    List<String> selected = permissions.getAllSelectedOptions().stream()
        .map(o -> o.getAttribute("value")).collect(Collectors.toList());
    assertEquals(List.of("USER"), selected);
  }

  @Test
  void testHasValueComponentBinding() {
    assertEquals("0", el("stepper-value").getText());

    el("stepper-inc").click();
    el("stepper-inc").click();
    assertEquals("2", state(AGE));
    assertEquals("2", value("age-input"));

    WebElement age = el("age-input");
    age.clear();
    age.sendKeys("7");
    assertEquals("7", el("stepper-value").getText());
  }

  @Test
  void testOnKeyUpFalseUpdatesModelOnlyOnChange() {
    WebElement bio = el("bio-on-change");
    bio.sendKeys("draft");
    assertEquals("", state(BIO));

    bio.sendKeys(Keys.TAB);
    assertEquals("draft", state(BIO));
    assertEquals("draft", value("bio-area"));
  }

  @Test
  void testDateInputBoundToDate() {
    ((JavascriptExecutor) driver).executeScript(
        "var i = document.getElementById('birthday-input');"
            + "i.value = '2026-03-07'; i.dispatchEvent(new Event('input'));");
    assertEquals("2026-03-07", el("birthday-label").getText());

    ((JavascriptExecutor) driver).executeScript(
        "var i = document.getElementById('birthday-input');"
            + "i.value = ''; i.dispatchEvent(new Event('input'));");
    assertEquals("", el("birthday-label").getText());
  }

  @Test
  void testPauseAndResumeFromModel() {
    el("pause-btn").click();
    el("rename-btn").click();
    assertEquals("", value("name-input"));
    assertEquals("", el("events").getText());

    el("resume-btn").click();
    assertEquals("Renamed", value("name-input"));
    assertEquals("", el("events").getText());
  }

  @Test
  void testPauseAndResumeFromUi() {
    el("pause-btn").click();
    el("name-input").sendKeys("Offline");
    assertEquals("", state(NAME));

    el("resume-from-ui-btn").click();
    assertEquals("Offline", state(NAME));
    assertEquals("Offline", value("name-input-2"));
  }

  /**
   * Resuming from the UI copies the elements into the model in the order their fields are
   * declared, whatever order the user filled them in.
   */
  @Test
  void testResumeFromUiFollowsFieldOrder() {
    el("pause-btn").click();
    ((JavascriptExecutor) driver).executeScript(
        "var i = document.getElementById('birthday-input'); i.value = '2026-03-07';");
    el("city-input").sendKeys("Kyiv");
    el("age-input").sendKeys("7");
    el("name-input").sendKeys("Offline");

    el("resume-from-ui-btn").click();
    List<String> typed = List.of("name", "age", "address.city", "birthday");
    List<String> fired = Arrays.stream(el("events").getText().split(","))
        .filter(typed::contains).collect(Collectors.toList());
    assertEquals(typed, fired, el("events").getText());
  }

  // ==================== ComponentList ====================

  private List<WebElement> memberInputs() {
    return el("members-list").findElements(By.className("member-name"));
  }

  private void clickWithoutFocus(String id) {
    ((JavascriptExecutor) driver).executeScript("document.getElementById(arguments[0]).click()", id);
  }

  @Test
  void testComponentListRendersRowPerItem() {
    el("add-member-btn").click();
    el("add-member-btn").click();

    List<WebElement> inputs = memberInputs();
    assertEquals(2, inputs.size());
    assertEquals("m1", inputs.get(0).getAttribute("value"));
    assertEquals("[m1, m2]", state(MEMBERS));
  }

  @Test
  void testRowEditUpdatesModel() {
    el("add-member-btn").click();
    el("add-member-btn").click();

    WebElement second = memberInputs().get(1);
    second.clear();
    second.sendKeys("Edited");
    // an item property change is not an event of the outer "members" property: re-render the state
    el("reset-events-btn").click();

    assertEquals("[m1, Edited]", state(MEMBERS));
  }

  @Test
  void testCodeChangeUpdatesRow() {
    el("add-member-btn").click();
    el("add-member-btn").click();

    el("rename-second-member-btn").click();

    assertEquals("Renamed member", memberInputs().get(1).getAttribute("value"));
  }

  @Test
  void testFocusSurvivesRemovalOfAnotherRow() {
    el("add-member-btn").click();
    el("add-member-btn").click();
    WebElement second = memberInputs().get(1);
    second.click();
    second.sendKeys("x");
    ((JavascriptExecutor) driver).executeScript("window.__focused = document.activeElement;");

    clickWithoutFocus("remove-first-member-btn");

    assertEquals(1, memberInputs().size());
    assertEquals(Boolean.TRUE, ((JavascriptExecutor) driver).executeScript(
        "return document.activeElement === window.__focused"));
    assertEquals("m2x", memberInputs().get(0).getAttribute("value"));
  }

  @Test
  void testAddKeepsTypedValueInOtherRows() {
    el("add-member-btn").click();
    WebElement first = memberInputs().get(0);
    first.clear();
    first.sendKeys("typed");
    ((JavascriptExecutor) driver).executeScript(
        "window.__row = document.querySelector('#members-list .member-name');");

    el("add-member-btn").click();

    assertEquals(2, memberInputs().size());
    assertEquals("typed", memberInputs().get(0).getAttribute("value"));
    assertEquals(Boolean.TRUE, ((JavascriptExecutor) driver).executeScript(
        "return document.querySelector('#members-list .member-name') === window.__row"));
  }

  @Test
  void testTextareaBinding() {
    el("bio-area").sendKeys("hello");
    assertEquals("hello", state(BIO));
  }

  @Test
  void testNestedPathFollowsReplacedBean() {
    el("city-input").sendKeys("Paris");
    assertEquals("Paris", state(CITY));

    el("replace-address-btn").click();
    assertEquals("Replaced City", value("city-input"));

    el("city-input").sendKeys("!");
    assertEquals("Replaced City!", state(CITY));
  }

  // ==================== business methods and collections ====================

  @Test
  void testBusinessMethodUpdatesElementsAndFiresEvent() {
    el("rename-btn").click();

    assertEquals("Renamed", value("name-input"));
    assertEquals("Renamed", el("name-label").getText());
    assertEquals("name", el("events").getText());
  }

  @Test
  void testBusinessMethodMutatingListRendersItems() {
    el("add-tag-btn").click();
    el("add-tag-btn").click();

    assertEquals(List.of("tag1", "tag2"), listItems());
    assertEquals("[tag1, tag2]", state(TAGS));
  }

  @Test
  void testSetMutationThroughGetterFiresEvent() {
    el("add-label-btn").click();

    assertEquals("1", state(LABELS));
    assertEquals("labels", el("events").getText());
  }

  @Test
  void testMapMergeThroughGetterFiresEvent() {
    el("put-score-btn").click();
    el("put-score-btn").click();

    assertEquals("{score=2}", state(SCORES));
    assertEquals("scores,scores", el("events").getText());
  }

  // ==================== setModel ====================

  @Test
  void testSetModelUpdatesEveryElementAndKeepsBindingsLive() {
    el("load-btn").click();

    assertEquals("Loaded", value("name-input"));
    assertEquals("30", value("age-input"));
    assertEquals("age: 30", el("age-label").getText());
    assertTrue(el("active-checkbox").isSelected());
    assertEquals("USER", value("role-select"));
    assertEquals("Loaded bio", value("bio-area"));
    assertEquals("Loaded City", value("city-input"));
    assertEquals(List.of("a", "b"), listItems());

    el("reset-events-btn").click();
    el("name-input").sendKeys("!");
    el("add-tag-btn").click();
    assertEquals("Loaded!", state(NAME));
    assertEquals(List.of("a", "b", "tag1"), listItems());
    assertFalse(el("events").getText().isEmpty());
  }

  // ==================== helpers ====================

  private static WebElement el(String id) {
    return driver.findElement(By.id(id));
  }

  private static String value(String id) {
    return el(id).getAttribute("value");
  }

  private static String state(int field) {
    return el("state").getText().split("\\|", -1)[field];
  }

  private static List<String> listItems() {
    return el("tags-list").findElements(By.tagName("li")).stream().map(WebElement::getText)
        .collect(Collectors.toList());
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
}
