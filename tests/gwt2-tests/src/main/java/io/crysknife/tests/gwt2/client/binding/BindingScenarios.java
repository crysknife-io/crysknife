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
package io.crysknife.tests.gwt2.client.binding;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import elemental2.dom.DomGlobal;
import elemental2.dom.Element;
import elemental2.dom.Event;
import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLInputElement;
import elemental2.dom.HTMLOptionElement;
import elemental2.dom.HTMLSelectElement;
import elemental2.dom.NodeList;
import jsinterop.base.Js;

/**
 * The tests of j2cl-tests-databinding, run inside the page: each scenario gets a fresh
 * {@link DataBindingPage} in the document and drives it as the J2CL test drives it with Selenium.
 * Typing appends to the value and fires {@code input}; leaving a field fires {@code change};
 * selecting an option sets it and fires {@code change}; {@code click()} clicks.
 */
public final class BindingScenarios {

  // field order of Profile.summary(): name|age|active|role|bio|city|tags|labels|scores|permissions|members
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

  private final BiConsumer<String, Runnable> scenario;
  private final Supplier<DataBindingPage> pages;
  private final Consumer<Object> destroy;

  private BindingScenarios(BiConsumer<String, Runnable> scenario,
      Supplier<DataBindingPage> pages, Consumer<Object> destroy) {
    this.scenario = scenario;
    this.pages = pages;
    this.destroy = destroy;
  }

  /**
   * Runs every scenario through {@code scenario}, which reports PASS or FAIL by name;
   * {@code destroy} destroys a bean, as {@code BeanManager.destroyBean} does.
   */
  public static void run(BiConsumer<String, Runnable> scenario, Supplier<DataBindingPage> pages,
      Consumer<Object> destroy) {
    new BindingScenarios(scenario, pages, destroy).all();
  }

  private void onPage(String name, Runnable body) {
    scenario.accept(name, () -> {
      HTMLElement root = pages.get().getElement();
      DomGlobal.document.body.appendChild(root);
      try {
        body.run();
      } finally {
        root.remove();
      }
    });
  }

  private void all() {
    onPage("bindingTyping", () -> {
      type("name-input", "Ann");
      eq("Ann", state(NAME), "state name");
      eq("Ann", value("name-input-2"), "name-input-2");
      eq("Ann", text("name-label"), "name-label");
    });
    onPage("bindingNumberConvertsAndIgnoresInvalid", () -> {
      eq("0", value("age-input"), "initial age");
      eq("age: 0", text("age-label"), "initial age label");
      clear("age-input");
      type("age-input", "42");
      eq("42", state(AGE), "state age");
      eq("age: 42", text("age-label"), "age label");
      type("age-input", "x");
      eq("42", state(AGE), "state age after invalid input");
    });
    onPage("bindingCheckbox", () -> {
      el("active-checkbox").click();
      eq("true", state(ACTIVE), "active after first click");
      el("active-checkbox").click();
      eq("false", state(ACTIVE), "active after second click");
    });
    onPage("bindingSelectEnum", () -> {
      select("role-select", "USER", true);
      eq("USER", state(ROLE), "role");
      select("role-select", "", true);
      eq("null", state(ROLE), "role after empty option");
    });
    onPage("bindingRadioEnum", () -> {
      el("role-user").click();
      eq("USER", state(ROLE), "role");
      eq("USER", value("role-select"), "role-select");
      select("role-select", "ADMIN", true);
      eq(true, checked("role-admin"), "role-admin checked");
      eq(false, checked("role-user"), "role-user checked");
      select("role-select", "", true);
      eq(false, checked("role-admin"), "role-admin checked after empty option");
      eq(false, checked("role-user"), "role-user checked after empty option");
    });
    onPage("bindingMultiSelectEnumSet", () -> {
      select("permissions-select", "ADMIN", true);
      eq("[ADMIN]", state(PERMISSIONS), "permissions");
      select("permissions-select", "USER", true);
      eq("[ADMIN, USER]", state(PERMISSIONS), "permissions");
      select("permissions-select", "ADMIN", false);
      eq("[USER]", state(PERMISSIONS), "permissions after deselect");
      el("load-btn").click();
      eq(List.of("USER"), selectedValues("permissions-select"), "selected after load");
    });
    onPage("bindingHasValue", () -> {
      eq("0", text("stepper-value"), "stepper");
      el("stepper-inc").click();
      el("stepper-inc").click();
      eq("2", state(AGE), "state age");
      eq("2", value("age-input"), "age-input");
      clear("age-input");
      type("age-input", "7");
      eq("7", text("stepper-value"), "stepper after typing");
    });
    onPage("bindingOnKeyUpFalse", () -> {
      type("bio-on-change", "draft");
      eq("", state(BIO), "bio before change");
      leave("bio-on-change");
      eq("draft", state(BIO), "bio after change");
      eq("draft", value("bio-area"), "bio-area");
    });
    onPage("bindingDate", () -> {
      setAndInput("birthday-input", "2026-03-07");
      eq("2026-03-07", text("birthday-label"), "birthday label");
      setAndInput("birthday-input", "");
      eq("", text("birthday-label"), "birthday label after clearing");
    });
    onPage("bindingPauseResumeFromModel", () -> {
      el("pause-btn").click();
      el("rename-btn").click();
      eq("", value("name-input"), "name-input while paused");
      eq("", text("events"), "events while paused");
      el("resume-btn").click();
      eq("Renamed", value("name-input"), "name-input after resume");
      eq("", text("events"), "events after resume");
    });
    onPage("bindingPauseResumeFromUi", () -> {
      el("pause-btn").click();
      type("name-input", "Offline");
      eq("", state(NAME), "state name while paused");
      el("resume-from-ui-btn").click();
      eq("Offline", state(NAME), "state name after resume from UI");
      eq("Offline", value("name-input-2"), "name-input-2");
    });
    onPage("bindingComponentListRows", () -> {
      el("add-member-btn").click();
      el("add-member-btn").click();
      List<HTMLInputElement> inputs = memberInputs();
      eq(2, inputs.size(), "rows");
      eq("m1", inputs.get(0).value, "first row");
      eq("[m1, m2]", state(MEMBERS), "members");
    });
    onPage("bindingRowEdit", () -> {
      el("add-member-btn").click();
      el("add-member-btn").click();
      HTMLInputElement second = memberInputs().get(1);
      clear(second);
      type(second, "Edited");
      // an item property change is not an event of the outer "members" property: re-render
      el("reset-events-btn").click();
      eq("[m1, Edited]", state(MEMBERS), "members");
    });
    onPage("bindingCodeChangeUpdatesRow", () -> {
      el("add-member-btn").click();
      el("add-member-btn").click();
      el("rename-second-member-btn").click();
      eq("Renamed member", memberInputs().get(1).value, "second row");
    });
    onPage("bindingFocusSurvivesRemoval", () -> {
      el("add-member-btn").click();
      el("add-member-btn").click();
      HTMLInputElement second = memberInputs().get(1);
      second.focus();
      type(second, "x");
      Element focused = DomGlobal.document.activeElement;
      eq(true, focused == second, "second row focused before removal");
      el("remove-first-member-btn").click();
      eq(1, memberInputs().size(), "rows after removal");
      eq(true, DomGlobal.document.activeElement == focused, "focus kept");
      eq("m2x", memberInputs().get(0).value, "remaining row");
    });
    onPage("bindingAddKeepsTypedValue", () -> {
      el("add-member-btn").click();
      HTMLInputElement first = memberInputs().get(0);
      clear(first);
      type(first, "typed");
      el("add-member-btn").click();
      eq(2, memberInputs().size(), "rows");
      eq("typed", memberInputs().get(0).value, "first row");
      eq(true, memberInputs().get(0) == first, "first row is the same node");
    });
    onPage("bindingTextarea", () -> {
      type("bio-area", "hello");
      eq("hello", state(BIO), "bio");
    });
    onPage("bindingNestedPath", () -> {
      type("city-input", "Paris");
      eq("Paris", state(CITY), "city");
      el("replace-address-btn").click();
      eq("Replaced City", value("city-input"), "city-input after replace");
      type("city-input", "!");
      eq("Replaced City!", state(CITY), "city after typing into the replaced bean");
    });
    onPage("bindingBusinessMethod", () -> {
      el("rename-btn").click();
      eq("Renamed", value("name-input"), "name-input");
      eq("Renamed", text("name-label"), "name-label");
      eq("name", text("events"), "events");
    });
    onPage("bindingBusinessMethodList", () -> {
      el("add-tag-btn").click();
      el("add-tag-btn").click();
      eq(List.of("tag1", "tag2"), listItems(), "tags list");
      eq("[tag1, tag2]", state(TAGS), "tags");
    });
    onPage("bindingSetThroughGetter", () -> {
      el("add-label-btn").click();
      eq("1", state(LABELS), "labels");
      eq("labels", text("events"), "events");
    });
    onPage("bindingMapThroughGetter", () -> {
      el("put-score-btn").click();
      el("put-score-btn").click();
      eq("{score=2}", state(SCORES), "scores");
      eq("scores,scores", text("events"), "events");
    });
    onPage("bindingSetModel", () -> {
      el("load-btn").click();
      eq("Loaded", value("name-input"), "name-input");
      eq("30", value("age-input"), "age-input");
      eq("age: 30", text("age-label"), "age-label");
      eq(true, checked("active-checkbox"), "active-checkbox");
      eq("USER", value("role-select"), "role-select");
      eq("Loaded bio", value("bio-area"), "bio-area");
      eq("Loaded City", value("city-input"), "city-input");
      eq(List.of("a", "b"), listItems(), "tags list");
      el("reset-events-btn").click();
      type("name-input", "!");
      el("add-tag-btn").click();
      eq("Loaded!", state(NAME), "state name");
      eq(List.of("a", "b", "tag1"), listItems(), "tags list after adding");
      eq(false, text("events").isEmpty(), "events empty");
    });
    destroyUnbinds();
  }

  // ---------------------------------------------------------------- GWT2 only

  /** DataBinderDestroyDecorator: destroying the page unbinds its binder (not in the J2CL tests). */
  private void destroyUnbinds() {
    scenario.accept("bindingDestroyUnbinds", () -> {
      DataBindingPage page = pages.get();
      HTMLElement root = page.getElement();
      Profile model = page.binder.getModel();
      DomGlobal.document.body.appendChild(root);
      try {
        destroy.accept(page);
        type("name-input", "After");
        eq("", model.getName(), "model name after typing into a destroyed page");
      } finally {
        root.remove();
      }
    });
  }

  // ---------------------------------------------------------------- the page, as Selenium sees it

  private static HTMLElement el(String id) {
    HTMLElement element = (HTMLElement) DomGlobal.document.getElementById(id);
    if (element == null) {
      throw new IllegalStateException("no element #" + id);
    }
    return element;
  }

  private static String value(String id) {
    return Js.asPropertyMap(el(id)).getAsAny("value").asString();
  }

  private static String text(String id) {
    return el(id).textContent.trim();
  }

  private static boolean checked(String id) {
    return Js.<HTMLInputElement>uncheckedCast(el(id)).checked;
  }

  private static String state(int field) {
    return text("state").split("\\|", -1)[field];
  }

  /** Types at the end of the value, firing input after each character. */
  private static void type(String id, String keys) {
    type(Js.<HTMLInputElement>uncheckedCast(el(id)), keys);
  }

  private static void type(HTMLInputElement input, String keys) {
    for (int i = 0; i < keys.length(); i++) {
      input.value = input.value + keys.charAt(i);
      input.dispatchEvent(new Event("input"));
    }
  }

  private static void clear(String id) {
    clear(Js.<HTMLInputElement>uncheckedCast(el(id)));
  }

  private static void clear(HTMLInputElement input) {
    input.value = "";
    input.dispatchEvent(new Event("input"));
  }

  private static void setAndInput(String id, String value) {
    HTMLInputElement input = Js.uncheckedCast(el(id));
    input.value = value;
    input.dispatchEvent(new Event("input"));
  }

  /** Leaving a field that was typed into fires change. */
  private static void leave(String id) {
    el(id).dispatchEvent(new Event("change"));
  }

  /** Selects or deselects the option with the value, as Selenium's Select does, then fires change. */
  private static void select(String id, String value, boolean selected) {
    HTMLSelectElement select = Js.uncheckedCast(el(id));
    for (HTMLOptionElement option : options(select)) {
      if (option.value.equals(value)) {
        option.selected = selected;
      } else if (selected && !select.multiple) {
        option.selected = false;
      }
    }
    select.dispatchEvent(new Event("change"));
  }

  private static List<String> selectedValues(String id) {
    List<String> values = new ArrayList<>();
    for (HTMLOptionElement option : options(Js.uncheckedCast(el(id)))) {
      if (option.selected) {
        values.add(option.value);
      }
    }
    return values;
  }

  private static List<HTMLOptionElement> options(HTMLSelectElement select) {
    return all(select, "option");
  }

  private static List<HTMLInputElement> memberInputs() {
    return all(el("members-list"), ".member-name");
  }

  private static List<String> listItems() {
    List<String> items = new ArrayList<>();
    for (HTMLElement li : BindingScenarios.<HTMLElement>all(el("tags-list"), "li")) {
      items.add(li.textContent.trim());
    }
    return items;
  }

  private static <E> List<E> all(Element parent, String selector) {
    NodeList<Element> nodes = parent.querySelectorAll(selector);
    List<E> result = new ArrayList<>();
    for (int i = 0; i < nodes.length; i++) {
      result.add(Js.uncheckedCast(nodes.item(i)));
    }
    return result;
  }

  private static void eq(Object expected, Object actual, String what) {
    if (!Objects.equals(expected, actual)) {
      throw new IllegalStateException(what + ": expected <" + expected + "> but was <" + actual
          + ">");
    }
  }
}
