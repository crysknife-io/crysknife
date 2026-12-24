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
package io.crysknife.tests.gwt2.client;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

import com.google.gwt.core.client.EntryPoint;
import elemental2.core.Function;
import elemental2.dom.DomGlobal;
import elemental2.dom.Element;
import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLScriptElement;
import io.crysknife.annotation.Application;
import io.crysknife.client.BeanManager;
import io.crysknife.client.ManagedInstance;
import io.crysknife.tests.gwt2.client.Beans.AppScoped;
import io.crysknife.tests.gwt2.client.Beans.Child;
import io.crysknife.tests.gwt2.client.Beans.Counted;
import io.crysknife.tests.gwt2.client.Beans.CtorBean;
import io.crysknife.tests.gwt2.client.Beans.CycleA;
import io.crysknife.tests.gwt2.client.Beans.DependentBean;
import io.crysknife.tests.gwt2.client.Beans.Handle;
import io.crysknife.tests.gwt2.client.Beans.HasDefault;
import io.crysknife.tests.gwt2.client.Beans.LazyHolder;
import io.crysknife.tests.gwt2.client.Beans.Lifecycle;
import io.crysknife.tests.gwt2.client.Beans.Ping;
import io.crysknife.tests.gwt2.client.Beans.PingObserver;
import io.crysknife.tests.gwt2.client.Beans.SingletonBean;
import io.crysknife.tests.gwt2.client.Beans.Trace;
import io.crysknife.tests.gwt2.client.Beans.TracedBean;
import io.crysknife.tests.gwt2.client.Beans.UnreadField;
import io.crysknife.tests.gwt2.client.Beans.ValidatedOrder;
import io.crysknife.tests.gwt2.client.Beans.ValidatedOrders;
import io.crysknife.tests.gwt2.client.BindingBeans.Smoke;
import io.crysknife.tests.gwt2.client.TemplateBeans.FromFile;
import io.crysknife.tests.gwt2.client.binding.BindingScenarios;
import io.crysknife.tests.gwt2.client.binding.DataBindingPage;
import io.crysknife.tests.gwt2.client.TemplateBeans.Guarded;
import io.crysknife.tests.gwt2.client.TemplateBeans.Handlers;
import io.crysknife.tests.gwt2.client.TemplateBeans.InjectedField;
import io.crysknife.tests.gwt2.client.TemplateBeans.Parent;
import io.crysknife.tests.gwt2.client.TemplateBeans.PrivateFields;
import io.crysknife.tests.gwt2.client.TemplateBeans.Proxied;
import io.crysknife.tests.gwt2.client.TemplateBeans.Translated;
import io.crysknife.tests.gwt2.client.TemplateBeans.WithElemento;
import io.crysknife.tests.gwt2.client.UiBeans.ElementHolder;
import io.crysknife.tests.gwt2.client.UiBeans.Observed;
import io.crysknife.tests.gwt2.client.UiBeans.ProxiedRooted;
import io.crysknife.tests.gwt2.client.UiBeans.Rooted;
import io.crysknife.ui.common.client.SafeHtmlUtils;
import jsinterop.base.Js;

/**
 * Runs each scenario once the application is initialized and writes its result into the page,
 * {@code <div id="scenario">PASS</div>} or {@code FAIL: ...}; {@code #done} marks the end.
 */
@Application
public class App implements EntryPoint {

  @Inject
  BeanManager beanManager;

  @Inject
  Event<Ping> ping;

  @Inject
  ManagedInstance<Lifecycle> lifecycles;

  @Inject
  TestMessages messages;

  @Override
  public void onModuleLoad() {
    new AppBootstrap(this).initialize();
  }

  /** Called on the proxy of the application: its fields are injected on first read. */
  @PostConstruct
  private void run() {
    scenario("scopes", () -> {
      check(lookup(AppScoped.class) == lookup(AppScoped.class), "@ApplicationScoped differs");
      check(lookup(SingletonBean.class) == lookup(SingletonBean.class), "@Singleton differs");
      check(lookup(DependentBean.class) != lookup(DependentBean.class), "@Dependent is shared");
    });
    scenario("constructorInjection", () -> {
      CtorBean bean = lookup(CtorBean.class);
      check(bean.dep() != null && "ok".equals(bean.dep().ping()), "constructor not injected");
    });
    scenario("lazyFieldInjection", () -> {
      LazyHolder holder = lookup(LazyHolder.class);
      int before = Counted.created;
      Counted first = holder.counted();
      check(first != null, "field not injected");
      check(Counted.created == before + 1, "created " + (Counted.created - before));
      check(holder.counted() == first, "injected twice");
      check(Counted.created == before + 1, "created again");
    });
    scenario("fieldCycle", () -> {
      CycleA a = lookup(CycleA.class);
      check(a.b() != null && a.b().a() == a, "cycle through fields broken");
    });
    scenario("privatePostConstructAndPreDestroy", () -> {
      int constructs = Lifecycle.postConstructs;
      int destroys = Lifecycle.preDestroys;
      Lifecycle bean = lookup(Lifecycle.class);
      check(Lifecycle.postConstructs == constructs + 1, "@PostConstruct did not run");
      beanManager.destroyBean(bean);
      check(Lifecycle.preDestroys == destroys + 1, "@PreDestroy did not run");
    });
    scenario("inheritedPrivatePostConstruct",
        () -> check(lookup(Child.class).isInitialized(), "inherited @PostConstruct did not run"));
    scenario("observers", () -> {
      PingObserver observer = lookup(PingObserver.class);
      ping.fire(new Ping("hi"));
      check("hi".equals(observer.received()), "received " + observer.received());
    });
    scenario("producersAndDisposes", () -> {
      Handle handle = lookup(Handle.class);
      check(handle != null, "not produced");
      beanManager.destroyBean(handle);
      check(handle.closeCalls == 1, "disposed " + handle.closeCalls + " times");
    });
    scenario("subclassInterception", () -> {
      String result = lookup(TracedBean.class).hello("gwt");
      check("[hello gwt]".equals(result), "returned " + result);
      check("gwt".equals(lookup(Trace.class).seen), "interceptor saw " + lookup(Trace.class).seen);
    });
    scenario("methodValidation", () -> {
      ValidatedOrders orders = lookup(ValidatedOrders.class);
      check("saved a".equals(orders.save(new ValidatedOrder("a"), "ok")), "valid call failed");
      check("save.order.name".equals(violationPath(() -> orders.save(new ValidatedOrder(""), "ok"))),
          "cascaded argument: " + violationPath(() -> orders.save(new ValidatedOrder(""), "ok")));
      check("find.<return value>".equals(violationPath(() -> orders.find(2))),
          "return value: " + violationPath(() -> orders.find(2)));
      check("tag.label".equals(violationPath(() -> orders.tag("a b c"))),
          "custom constraint: " + violationPath(() -> orders.tag("a b c")));
      check("must have at most 2 words".equals(violationMessage(() -> orders.tag("a b c"))),
          "custom message: " + violationMessage(() -> orders.tag("a b c")));
    });
    scenario("circularDependencyGenericDefault", () -> {
      HasDefault<String> bean = lookup(CircularBean.class);
      Integer five = bean.echo(5);
      check(five == 5, "echo returned " + five);
      check("a".equals(bean.self("a")), "self returned " + bean.self("a"));
    });
    scenario("unreadFieldDoesNotBreakStartup",
        () -> check("ok".equals(lookup(UnreadField.class).ping()), "bean broken"));
    scenario("managedInstance", () -> {
      int constructs = Lifecycle.postConstructs;
      int destroys = Lifecycle.preDestroys;
      Lifecycle first = lifecycles.get();
      check(first != null && first != lifecycles.get(), "not a new @Dependent per get()");
      check(Lifecycle.postConstructs == constructs + 2, "@PostConstruct did not run");
      lifecycles.destroy(first);
      check(Lifecycle.preDestroys == destroys + 1, "@PreDestroy did not run on destroy");
    });
    scenario("safeHtmlScriptSrc", () -> {
      HTMLScriptElement script =
          (HTMLScriptElement) DomGlobal.document.createElement("script");
      SafeHtmlUtils.setScriptSrc(script, "probe.js");
      check(script.src.endsWith("/probe.js"), "src is " + script.src);
    });
    scenario("injectedElements", () -> {
      ElementHolder holder = lookup(ElementHolder.class);
      check("DIV".equals(holder.div.tagName), "div is " + holder.div.tagName);
      check("SECTION".equals(holder.section.tagName), "section is " + holder.section.tagName);
    });
    // the result arrives from Observed.attached once the element is in the document
    DomGlobal.document.body.appendChild(lookup(Observed.class).root);
    scenario("isElementRoot", () -> {
      Rooted bean = lookup(Rooted.class);
      HTMLDivElement div = (HTMLDivElement) DomGlobal.document.createElement("div");
      Js.asPropertyMap(bean).set("__root_element__", div);
      check(bean.getElement() == div, "getElement() did not return the root");
    });
    scenario("isElementRootThroughProxy", () -> {
      ProxiedRooted bean = lookup(ProxiedRooted.class);
      HTMLDivElement div = (HTMLDivElement) DomGlobal.document.createElement("div");
      Js.asPropertyMap(bean).set("__root_element__", div);
      check(bean.getElement() == div, "getElement() did not return the root");
    });
    scenario("isElementWithoutRootThrows", () -> {
      Rooted bean = lookup(Rooted.class);
      try {
        bean.getElement();
      } catch (Throwable e) {
        check(String.valueOf(e.getMessage()).contains("must be implemented"),
            "threw " + e.getMessage());
        return;
      }
      throw new IllegalStateException("getElement() did not throw");
    });
    templateScenarios();
    bindingScenarios();
    // the messages themselves: the test compares them per locale
    report("greeting", messages.greeting("Bob", "5"));
    report("reordered", messages.reordered("one", "two"));
    report("escapedHtml", messages.escapedHtml("<em>Billy</em>"));
    report("unescapedHtml", messages.unescapedHtml("&amp;"));
    report("apostrophe", messages.apostrophe("x"));
    report("braces", messages.braces("x"));
    report("dropped", messages.dropped("3"));
    report("done", "PASS");
  }

  /** {@code @Templated} beans, ported from j2cl-tests-templates. */
  private void templateScenarios() {
    scenario("templateFileTemplate", () -> {
      FromFile bean = lookup(FromFile.class);
      HTMLElement root = bean.getElement();
      check("SECTION".equals(root.tagName), "root is " + root.tagName);
      check(bean.text != null && "File template".equals(bean.text.textContent),
          "text is " + (bean.text == null ? null : bean.text.textContent));
      DomGlobal.document.body.appendChild(root);
      // window.getComputedStyle, which this elemental2 does not declare
      Function computedStyle =
          Js.uncheckedCast(Js.asPropertyMap(DomGlobal.window).get("getComputedStyle"));
      String color = Js.asPropertyMap(computedStyle.call(DomGlobal.window, bean.text))
          .getAsAny("color").asString();
      root.remove();
      check("rgb(1, 2, 3)".equals(color), "stylesheet not applied, color " + color);
    });
    scenario("templatePageCssOverridesComponent", () -> {
      // template CSS is in a cascade layer: a page rule of the same specificity wins
      FromFile bean = lookup(FromFile.class);
      HTMLElement root = bean.getElement();
      DomGlobal.document.body.appendChild(root);
      Element style = DomGlobal.document.createElement("style");
      style.textContent = ".gwt2-file-template p { color: rgb(4, 5, 6); }";
      DomGlobal.document.head.appendChild(style);
      Function computedStyle =
          Js.uncheckedCast(Js.asPropertyMap(DomGlobal.window).get("getComputedStyle"));
      String color = Js.asPropertyMap(computedStyle.call(DomGlobal.window, bean.text))
          .getAsAny("color").asString();
      style.remove();
      root.remove();
      check("rgb(4, 5, 6)".equals(color), "component rule won over the page, color " + color);
    });
    scenario("templatePrivateDataField", () -> {
      PrivateFields bean = lookup(PrivateFields.class);
      check(bean.input() != null, "data field not set");
      check(bean.input() == bean.getElement().querySelector("input"),
          "data field is not the template's input");
    });
    scenario("templateUnreferencedDataField", () -> {
      // Java never reads the field: the @IfRole guard can only find the element through the
      // field's accessor, so a hidden element proves the field was wired
      HTMLElement unused = (HTMLElement) lookup(PrivateFields.class).getElement()
          .querySelector("[data-field=unused]");
      check(unused != null, "unread data field missing from the template");
      check("none".equals(unused.style.display), "unread data field was not wired");
    });
    scenario("templateInjectedDataField", () -> {
      InjectedField bean = lookup(InjectedField.class);
      check("SPAN".equals(bean.label.tagName), "label is " + bean.label.tagName);
      check(bean.getElement().contains(bean.label), "injected element is not in the template");
      check(bean.getElement().querySelector("div") == null, "template element was not replaced");
    });
    scenario("templateInheritedDataField", () -> {
      Handlers bean = lookup(Handlers.class);
      check(bean.title != null && bean.title == bean.getElement().querySelector("h1"),
          "inherited data field is not the template's h1");
    });
    scenario("templatePrivateEventHandler", () -> {
      Handlers bean = lookup(Handlers.class);
      bean.button().click();
      check(bean.clicks == 1, "handler ran " + bean.clicks + " times");
    });
    scenario("templateInheritedPrivateEventHandler", () -> {
      Handlers bean = lookup(Handlers.class);
      bean.baseButton.click();
      check(bean.baseClicks == 1, "inherited handler ran " + bean.baseClicks + " times");
    });
    scenario("templateRootEventHandler", () -> {
      Handlers bean = lookup(Handlers.class);
      bean.getElement().click();
      check(bean.rootClicks == 1, "root handler ran " + bean.rootClicks + " times");
    });
    scenario("templateNestedComponent", () -> {
      Parent bean = lookup(Parent.class);
      HTMLElement child = bean.child.getElement();
      check(child.parentElement == bean.getElement(), "child is not where data-field was");
      check("child".equals(child.textContent), "child text is " + child.textContent);
      child.click();
      check(bean.childClicks == 1, "child handler ran " + bean.childClicks + " times");
    });
    scenario("templateProxiedBean", () -> {
      Proxied bean = lookup(Proxied.class);
      check(bean.bold() != null && bean.bold() == bean.getElement().querySelector("b"),
          "data field not set through the proxy");
      check(bean.counted() != null, "lazy field not injected");
    });
    scenario("templateI18nKey", () -> {
      Translated bean = lookup(Translated.class);
      // the test compares the text per locale
      report("templateHello", bean.hello.textContent);
      String expected = messages.templateHello();
      check(expected.equals(bean.hello.textContent),
          "text is " + bean.hello.textContent + ", expected " + expected);
    });
    scenario("templateIfRole", () -> {
      Guarded bean = lookup(Guarded.class);
      check("none".equals(bean.admin.style.display),
          "element for a missing role is shown: " + bean.admin.style.display);
    });
    scenario("templateElementoDataField", () -> {
      WithElemento bean = lookup(WithElemento.class);
      HTMLElement bold = bean.label.element();
      check(bold.parentElement == bean.getElement(), "elemento element is not where data-field was");
      check(bean.getElement().querySelector("i") == null, "template element was not replaced");
    });
    scenario("templateDestroyClearsHandlers", () -> {
      Handlers bean = lookup(Handlers.class);
      HTMLButtonElement button = bean.button();
      button.click();
      check(bean.clicks == 1, "handler ran " + bean.clicks + " times");
      beanManager.destroyBean(bean);
      button.click();
      check(bean.clicks == 1, "handler still runs after destroy");
    });
  }

  /** Data binding, ported from j2cl-tests-databinding. */
  private void bindingScenarios() {
    scenario("bindingSmoke", () -> {
      Smoke bean = lookup(Smoke.class);
      bean.name.value = "Ann";
      bean.name.dispatchEvent(new elemental2.dom.Event("input"));
      check("Ann".equals(bean.binder.getModel().getName()),
          "model name is " + bean.binder.getModel().getName());
      bean.binder.getModel().setName("Bob");
      check("Bob".equals(bean.name.value), "input value is " + bean.name.value);
    });
    BindingScenarios.run(App::scenario, () -> lookup(DataBindingPage.class),
        beanManager::destroyBean);
  }

  private <T> T lookup(Class<T> type) {
    return beanManager.lookupBean(type).getInstance();
  }

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new IllegalStateException(message);
    }
  }

  /** The path of the only violation the call throws, or what happened instead. */
  private static String violationPath(Runnable call) {
    try {
      call.run();
      return "no violation";
    } catch (jakarta.validation.ConstraintViolationException e) {
      if (e.getConstraintViolations().size() != 1) {
        return e.getConstraintViolations().size() + " violations";
      }
      return e.getConstraintViolations().iterator().next().getPropertyPath().toString();
    }
  }

  /** The message of the first violation the call throws, or what happened instead. */
  private static String violationMessage(Runnable call) {
    try {
      call.run();
      return "no violation";
    } catch (jakarta.validation.ConstraintViolationException e) {
      return e.getConstraintViolations().iterator().next().getMessage();
    }
  }

  private static void scenario(String name, Runnable scenario) {
    String result;
    try {
      scenario.run();
      result = "PASS";
    } catch (Throwable e) {
      result = "FAIL: " + e;
    }
    report(name, result);
  }

  static void report(String name, String result) {
    HTMLElement div = (HTMLElement) DomGlobal.document.createElement("div");
    div.id = name;
    div.textContent = result;
    DomGlobal.document.getElementById("results").appendChild(div);
  }
}
