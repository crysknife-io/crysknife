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

package io.crysknife.ui.templates.generator;

import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Compile-time behaviour of the {@code @Templated} generator: templates and beans that are legal
 * must generate code that compiles, and misuse must be reported against the offending element.
 */
public class TemplateGeneratorTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Page page; }\n";

  private static final String IMPORTS = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import jakarta.inject.Named;\n"
      + "import jakarta.inject.Singleton;\n"
      + "import elemental2.dom.*;\n"
      + "import io.crysknife.client.IsElement;\n"
      + "import io.crysknife.ui.templates.client.annotation.*;\n";

  /** A page whose root is an injected {@code div} field named {@code root}. */
  private static String page(String templated, String members) {
    return page(templated, "@DataField", "HTMLDivElement", members);
  }

  /** A page whose root is an injected field named {@code root} of the given type. */
  private static String page(String templated, String rootAnnotations, String rootType,
      String members) {
    return IMPORTS + "@Singleton " + templated + "\n"
        + "public class Page implements IsElement<" + rootType + "> {\n"
        + "  @Inject " + rootAnnotations + " " + rootType + " root;\n"
        + members + "\n"
        + "  @Override public " + rootType + " getElement() { return root; }\n"
        + "}\n";
  }

  private static String inline(String html) {
    return "@Templated(inline = \"" + html.replace("\"", "\\\"") + "\")";
  }

  private static TemplateTestCompiler.Result compile(String pageSource) {
    return TemplateTestCompiler.compile(Map.of("App", APP, "Page", pageSource));
  }

  // ------------------------------------------------------------------ baseline

  @Test
  public void plainTemplateCompiles() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'><span data-field='label'>x</span></div>"),
        "@Inject @DataField @Named(\"span\") HTMLElement label;"));
    assertTrue(result.toString(), result.success);
  }

  // ------------------------------------------------------------------ template shapes

  /** A root with text but no child elements used to crash FreeMarker (html was null). */
  @Test
  public void rootWithTextOnlyCompilesAndKeepsText() {
    TemplateTestCompiler.Result result =
        compile(page(inline("<div data-field='root'>Just text</div>"), ""));
    assertTrue(result.toString(), result.success);
    assertTrue("template text must be emitted",
        result.generatedSources().contains("Just text"));
  }

  /**
   * Template HTML reaches the DOM only through CompiledTemplate (the path the Trusted Types policy
   * accepts), parsed once per factory and cloned per instance.
   */
  @Test
  public void templateHtmlGoesThroughCompiledTemplateOnce() {
    TemplateTestCompiler.Result result =
        compile(page(inline("<div data-field='root'><p>Compiled</p></div>"), ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains(
        "io.crysknife.ui.common.client.CompiledTemplate.compile(\"<p>Compiled</p>\")"));
    assertTrue(generated, generated.contains("if (compiledTemplate == null)"));
    assertTrue(generated, generated.contains("compiledTemplate.renderInto(instance.getElement())"));
    assertFalse(generated, generated.contains("setInnerHTML"));
  }

  // ------------------------------------------------------------------ large templates

  /** Writes a resource next to the test templates, where the generator looks them up. */
  private static void resource(String name, String content) throws Exception {
    java.nio.file.Path dir = java.nio.file.Paths
        .get(TemplateGeneratorTest.class.getResource("/test/q/Page.html").toURI()).getParent();
    java.nio.file.Files.writeString(dir.resolve(name), content);
  }

  /** javac rejects a string constant of more than 65535 bytes ("constant string too long"). */
  @Test
  public void stylesheetOverSixtyFourKilobytesCompiles() throws Exception {
    StringBuilder css = new StringBuilder();
    for (int i = 0; css.length() < 200_000; i++) {
      css.append(".rule-").append(i).append(" { content: \"\u00e9\u20ac\ud83d\ude00 \\\\ \"; }\n");
    }
    resource("Big.css", css.toString());
    TemplateTestCompiler.Result result = compile(page(
        "@Templated(inline = \"<div data-field='root'></div>\", stylesheet = \"Big.css\")", ""));
    assertTrue(result.toString(), result.success);
  }

  @Test
  public void templateOverSixtyFourKilobytesCompiles() throws Exception {
    StringBuilder html = new StringBuilder("<div data-field=\"root\">");
    for (int i = 0; html.length() < 200_000; i++) {
      html.append("<p class=\"row\">row ").append(i).append(" \u00e9\u20ac\ud83d\ude00</p>\n");
    }
    resource("Big.html", html.append("</div>").toString());
    TemplateTestCompiler.Result result = compile(page("@Templated(\"Big.html\")", ""));
    assertTrue(result.toString(), result.success);
  }

  /** The parts of a long string are literals that fit the class file and add up to the string. */
  @Test
  public void longStringsAreSplitIntoLiteralsThatFit() {
    StringBuilder text = new StringBuilder();
    for (int i = 0; text.length() < 150_000; i++) {
      text.append(i).append("\u0000\u00e9\u20ac\ud83d\ude00\n\"\\");
    }
    List<String> parts = TemplatedGeneratorUtils.splitForLiterals(text.toString());
    assertTrue(parts.size() > 1);
    assertEquals(text.toString(), String.join("", parts));
    for (String part : parts) {
      // a class file stores a constant as modified UTF-8 with a 16-bit length
      java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
      try {
        new java.io.DataOutputStream(bytes).writeUTF(part);
      } catch (java.io.IOException e) {
        throw new AssertionError("part does not fit a class file constant", e);
      }
      assertFalse("a surrogate pair must not be split",
          Character.isHighSurrogate(part.charAt(part.length() - 1)));
    }
  }

  @Test
  public void shortStringStaysOneLiteral() {
    assertEquals("\"a\\\"b\"", TemplatedGeneratorUtils.javaStringExpression("a\"b"));
    assertEquals("\"\"", TemplatedGeneratorUtils.javaStringExpression(""));
  }

  // ------------------------------------------------------------------ whitespace

  /**
   * The template HTML is emitted as written: runs of whitespace are kept (they show under
   * {@code white-space: pre}), and no line breaks are added between block elements.
   */
  @Test
  public void inlineTemplateKeepsWhitespace() {
    TemplateTestCompiler.Result result = compile(
        page(inline("<div data-field='root'><code>a    b</code><p>one</p><p>two</p></div>"), ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains(
        "CompiledTemplate.compile(\"<code>a    b</code><p>one</p><p>two</p>\")"));
  }

  /** Only the first element would be used: a second one at the top level is an error. */
  @Test
  public void secondInlineRootIsReported() {
    TemplateTestCompiler.Result result = compile(
        page(inline("<div data-field='root'></div><p>dropped</p>"), ""));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("2 top-level elements"));
  }

  @Test
  public void secondFileRootIsReported() {
    TemplateTestCompiler.Result result = compile(page("@Templated(\"TwoRoots.html\")", ""));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("TwoRoots.html"));
    assertTrue(result.toString(), result.hasError("<p>"));
  }

  /** A file selected by fragment may have other elements, and a preview script is ignored. */
  @Test
  public void fragmentAndPreviewScriptAreNotSecondRoots() {
    assertTrue(compile(page("@Templated(\"TwoRoots.html#root\")", "")).success);
    TemplateTestCompiler.Result result = compile(page("@Templated(\"Preview.html\")", ""));
    assertTrue(result.toString(), result.success);
  }

  /** Templates have no {@code ${...}} expressions: such text is content and is kept as is. */
  @Test
  public void dollarBraceTextIsContent() {
    TemplateTestCompiler.Result result = compile(
        page(inline("<div data-field='root'><code>${a ${b}</code><i>${c}</i></div>"), ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains(
        "CompiledTemplate.compile(\"<code>${a ${b}</code><i>${c}</i>\")"));
  }

  @Test
  public void fileFragmentKeepsWhitespace() {
    TemplateTestCompiler.Result result = compile(page("@Templated(\"Spaced.html#root\")", ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains(
        "CompiledTemplate.compile(\"<code>a    b</code><p>one</p><p>two</p>\")"));
  }

  /** Table parts are parsed in a table context, on another path than other roots. */
  @Test
  public void tableRowRootKeepsWhitespace() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<tr data-field='root'><td>a    b</td><td><p>one</p><p>two</p></td></tr>"),
        "@DataField @Named(\"tr\")", "HTMLTableRowElement", ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains(
        "CompiledTemplate.compile(\"<td>a    b</td><td><p>one</p><p>two</p></td>\")"));
  }

  /** Line breaks and indentation of a template file are part of its content. */
  @Test
  public void lineBreaksOfTemplateAreKept() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'>\\n  <span>x</span>\\n</div>"), ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains(
        "CompiledTemplate.compile(\"\\n  <span>x</span>\\n\")"));
  }

  @Test
  public void emptyRootCompiles() {
    TemplateTestCompiler.Result result =
        compile(page(inline("<div data-field='root'></div>"), ""));
    assertTrue(result.toString(), result.success);
  }

  /** {@code "#fragment"} selects a fragment of the default template file (Page.html). */
  @Test
  public void fragmentOfDefaultFile() {
    TemplateTestCompiler.Result result = compile(page("@Templated(\"#root\")", ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("Default file fragment"));
    assertFalse(generated, generated.contains("Other fragment"));
  }

  /** The first element matching a fragment selector is the template, not the last one. */
  @Test
  public void fragmentSelectorPicksFirstMatch() {
    TemplateTestCompiler.Result result = compile(
        page("@Templated(\"Fragments.html#sec\")", "@DataField(\"sec\")", "HTMLDivElement", ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("first-match"));
    assertFalse(generated, generated.contains("second-match"));
  }

  /** A fragment can be selected by id even when the element also has a data-field. */
  @Test
  public void fragmentSelectorMatchesIdOfElementWithDataField() {
    TemplateTestCompiler.Result result = compile(page("@Templated(\"Fragments.html#by-id\")",
        "@DataField(\"named\")", "HTMLDivElement", ""));
    assertTrue(result.toString(), result.success);
    assertTrue(result.generatedSources().contains("Matched by id"));
  }

  @Test
  public void emptyFragmentNameIsReported() {
    TemplateTestCompiler.Result result = compile(page("@Templated(\"Fragments.html#\")", ""));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("names no fragment"));
  }

  /** The element type of a field is checked whether the field is matched by data-field or id. */
  @Test
  public void wrongElementMatchedByIdIsReported() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'><span id='box'>x</span></div>"),
        "@Inject @DataField HTMLInputElement box;"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("wrong HTML element"));
  }

  /** IsElement<E> declared by a superclass, directly or through a type variable, is checked. */
  @Test
  public void generatedRootMustMatchInheritedIsElementType() {
    String base = IMPORTS + "public abstract class Base implements IsElement<HTMLDivElement> {}\n";
    String source = IMPORTS + "@Singleton " + inline("<form><input></form>") + "\n"
        + "public class Page extends Base {}\n";
    TemplateTestCompiler.Result result =
        TemplateTestCompiler.compile(Map.of("App", APP, "Base", base, "Page", source));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("does not match IsElement<elemental2.dom.HTMLDivElement>"));

    base = IMPORTS + "public abstract class Base<E extends HTMLElement> implements IsElement<E> {}\n";
    source = IMPORTS + "@Singleton " + inline("<form><input></form>") + "\n"
        + "public class Page extends Base<HTMLDivElement> {}\n";
    result = TemplateTestCompiler.compile(Map.of("App", APP, "Base", base, "Page", source));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("does not match IsElement<elemental2.dom.HTMLDivElement>"));
  }

  /** A bean that is still generic in its element type is not checked, and does not crash. */
  @Test
  public void genericIsElementTypeIsNotChecked() {
    String source = IMPORTS + "@Singleton " + inline("<form><input></form>") + "\n"
        + "public class Page<E extends HTMLElement> implements IsElement<E> {}\n";
    TemplateTestCompiler.Result result = compile(source);
    assertFalse(result.toString(), result.hasError("does not match IsElement"));
    assertFalse(result.toString(), result.toString().contains("ClassCastException"));
  }

  /** A root created by the generator gets the template's tag, which must fit IsElement<E>. */
  @Test
  public void generatedRootMustMatchIsElementType() {
    String source = IMPORTS + "@Singleton " + inline("<form><input></form>") + "\n"
        + "public class Page implements IsElement<HTMLDivElement> {}\n";
    TemplateTestCompiler.Result result = compile(source);
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("does not match IsElement"));
  }

  @Test
  public void generatedRootUsesTemplateTag() {
    String source = IMPORTS + "@Singleton " + inline("<form><input></form>") + "\n"
        + "public class Page implements IsElement<HTMLFormElement> {}\n";
    TemplateTestCompiler.Result result = compile(source);
    assertTrue(result.toString(), result.success);
    assertTrue(result.generatedSources().contains("createElement(\"form\")"));
  }

  /** jsoup's HTML parser drops a {@code <tr>} or {@code <td>} outside a table. */
  @Test
  public void tableRowRootCompiles() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<tr data-field='root'><td data-field='cell'>cell text</td></tr>"),
        "@DataField @Named(\"tr\")", "HTMLTableRowElement",
        "@Inject @DataField @Named(\"td\") HTMLTableCellElement cell;"));
    assertTrue(result.toString(), result.success);
    assertTrue(result.generatedSources().contains("cell text"));
  }

  @Test
  public void tableRowAfterCommentsAndDoctypeIsFound() {
    List<org.jsoup.nodes.Element> elements = TemplateParser.topLevelElements(
        "  <!-- a <td> in a comment -->\n<!-- another -->\n<!doctype html>\n<TR><td>x</td></TR>");
    assertEquals(1, elements.size());
    assertEquals("tr", elements.get(0).normalName());
  }

  /** Finding the first tag must not recurse once for each comment before it. */
  @Test
  public void tableRowAfterThousandsOfCommentsIsFound() {
    List<org.jsoup.nodes.Element> elements = TemplateParser.topLevelElements(
        "<!-- note -->\n".repeat(20000) + "<tr><td>x</td></tr>");
    assertEquals(1, elements.size());
    assertEquals("tr", elements.get(0).normalName());
  }

  /** Comments that never reach a tag have many ways to be split; none may be tried twice. */
  @Test(timeout = 10000)
  public void commentsWithoutATagAreScannedOnce() {
    String comments = "<!--" + "--><!--".repeat(20000);
    assertTrue(TemplateParser.topLevelElements(comments).isEmpty());
    assertTrue(TemplateParser.topLevelElements(comments + "--> text").isEmpty());
  }

  // ------------------------------------------------------------------ stylesheets

  @Test
  public void cssStylesheetIsInjected() {
    TemplateTestCompiler.Result result = compile(page(
        "@Templated(inline = \"<div data-field='root'></div>\", stylesheet = \"Styled.css\")", ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("#styled { color: red; }"));
    assertTrue(generated, generated.contains("StyleInjector"));
  }

  private static final String STYLED =
      "@Templated(inline = \"<div data-field='root'></div>\", stylesheet = \"Styled.css\")";

  /**
   * Template CSS goes into a cascade layer, so the page's own (unlayered) rules override component
   * rules without a more specific selector.
   */
  @Test
  public void stylesheetIsWrappedInTheComponentsLayer() {
    TemplateTestCompiler.Result result = compile(page(STYLED, ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("@layer crysknife.components {\\n#styled { color: red; }"));
  }

  @Test
  public void layerNameIsTakenFromTheProcessorOption() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(
        Map.of("App", APP, "Page", page(STYLED, "")), List.of("-Acrysknife.cssLayer=app.widgets"));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("@layer app.widgets {\\n#styled { color: red; }"));
    assertFalse(result.toString(), result.hasWarning("crysknife.cssLayer"));
  }

  @Test
  public void layerNoneLeavesTheStylesheetUnlayered() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(
        Map.of("App", APP, "Page", page(STYLED, "")), List.of("-Acrysknife.cssLayer=none"));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("#styled { color: red; }"));
    assertFalse(generated, generated.contains("@layer"));
  }

  @Test
  public void invalidLayerNameIsReported() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(
        Map.of("App", APP, "Page", page(STYLED, "")), List.of("-Acrysknife.cssLayer=1bad name"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("crysknife.cssLayer"));
    assertTrue(result.toString(), result.hasError("1bad name"));
  }

  private static final String NAMESPACED =
      "@Templated(inline = \"<div data-field='root'></div>\", stylesheet = \"Namespaced.css\")";

  /**
   * {@code @namespace} is only valid at the top level of a stylesheet, before other rules: inside
   * the layer the browser drops it, and the rules with its prefix with it. The rules are moved
   * above the layer, where they still apply to the rules inside it.
   */
  @Test
  public void namespaceRulesStayAboveTheLayer() {
    TemplateTestCompiler.Result result = compile(page(NAMESPACED, ""));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains(
        "@namespace svg url(http://www.w3.org/2000/svg);\\n"
            + "@NAMESPACE url(\\\"http://www.w3.org/1999/xhtml\\\");\\n"
            + "@layer crysknife.components {\\n"
            + "/* @namespace html url(http://www.w3.org/1999/xhtml); stays in the comment */\\n"));
    assertTrue(generated, generated.contains("svg|a { fill: green; }"));
  }

  @Test
  public void namespaceRulesAreKeptWithoutALayer() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(
        Map.of("App", APP, "Page", page(NAMESPACED, "")), List.of("-Acrysknife.cssLayer=none"));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("/* @namespace html url(http://www.w3.org/1999/xhtml);"
        + " stays in the comment */\\n@namespace svg url(http://www.w3.org/2000/svg);"));
    assertFalse(generated, generated.contains("@layer"));
  }

  /**
   * Template CSS is installed as a constructed stylesheet (adoptedStyleSheets), where browsers drop
   * {@code @import} rules: report it instead of losing the import silently.
   */
  @Test
  public void importInTemplateCssIsReported() {
    TemplateTestCompiler.Result result = compile(page(
        "@Templated(inline = \"<div data-field='root'></div>\", stylesheet = \"Imported.css\")", ""));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("@import"));
    assertTrue(result.toString(), result.hasError("Imported.css"));
  }

  /** A missing stylesheet is reported at the bean, with the file it looked for. */
  @Test
  public void missingStylesheetIsReported() {
    TemplateTestCompiler.Result result = compile(page(
        "@Templated(inline = \"<div data-field='root'></div>\", stylesheet = \"Missing.css\")", ""));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("Page.java"));
    assertTrue(result.toString(), result.hasError("test/q/Missing.css"));
  }

  /** LESS support was dropped: a .less stylesheet must fail the build, not be skipped silently. */
  @Test
  public void lessStylesheetIsReported() {
    TemplateTestCompiler.Result result = compile(page(
        "@Templated(inline = \"<div data-field='root'></div>\", stylesheet = \"Styled.less\")", ""));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("LESS stylesheets are no longer supported"));
  }

  /** A {@code <Class>.less} next to the bean used to be picked up implicitly; now it is an error. */
  @Test
  public void implicitLessStylesheetIsReported() {
    String app = "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "import io.crysknife.annotation.Application;\n"
        + "@Application public class App { @Inject public Legacy legacy; }\n";
    String legacy = IMPORTS + "@Singleton " + inline("<div data-field='root'></div>") + "\n"
        + "public class Legacy implements IsElement<HTMLDivElement> {\n"
        + "  @Inject @DataField HTMLDivElement root;\n"
        + "  @Override public HTMLDivElement getElement() { return root; }\n"
        + "}\n";
    TemplateTestCompiler.Result result =
        TemplateTestCompiler.compile(Map.of("App", app, "Legacy", legacy));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("Legacy.less"));
  }

  /** GSS was only ever served as plain CSS: a .gss stylesheet must fail the build. */
  @Test
  public void gssStylesheetIsReported() {
    TemplateTestCompiler.Result result = compile(page(
        "@Templated(inline = \"<div data-field='root'></div>\", stylesheet = \"Styled.gss\")", ""));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("GSS stylesheets are no longer supported"));
  }

  /** A {@code <Class>.gss} next to the bean used to be picked up implicitly; now it is an error. */
  @Test
  public void implicitGssStylesheetIsReported() {
    String app = "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "import io.crysknife.annotation.Application;\n"
        + "@Application public class App { @Inject public Closure closure; }\n";
    String closure = IMPORTS + "@Singleton " + inline("<div data-field='root'></div>") + "\n"
        + "public class Closure implements IsElement<HTMLDivElement> {\n"
        + "  @Inject @DataField HTMLDivElement root;\n"
        + "  @Override public HTMLDivElement getElement() { return root; }\n"
        + "}\n";
    TemplateTestCompiler.Result result =
        TemplateTestCompiler.compile(Map.of("App", app, "Closure", closure));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("Closure.gss"));
  }

  // ------------------------------------------------------------------ data fields

  /**
   * A data field of a type that is neither HTMLElement nor IsElement used to be dropped silently
   * (only a warning): it must either be wired into the template or fail the build.
   */
  @Test
  public void elementTypedDataFieldIsWiredOrRejected() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'><i data-field='icon'></i></div>"),
        "@DataField Element icon = DomGlobal.document.createElement(\"i\");"));
    if (result.success) {
      assertTrue("icon must be wired", result.generatedSources().contains("\"icon\""));
    } else {
      assertTrue(result.toString(), result.hasError("icon"));
    }
  }

  /** Values put into Java string literals must not be HTML-escaped by FreeMarker. */
  @Test
  public void dataFieldNameIsNotHtmlEscaped() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'><span data-field='a&amp;b'>x</span></div>"),
        "@Inject @DataField(\"a&b\") @Named(\"span\") HTMLElement amp;"));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("\"a&b\""));
    assertFalse(generated, generated.contains("\"a&amp;b\""));
  }

  @Test
  public void ifRoleValueIsNotHtmlEscaped() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'><button data-field='btn'>x</button></div>"),
        "@Inject @DataField @io.crysknife.ui.security.IfRole(\"r&d\") HTMLButtonElement btn;"));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("\"r&d\""));
    assertFalse(generated, generated.contains("\"r&amp;d\""));
  }

  @Test
  public void duplicateDataFieldIsReported() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'><span data-field='label'>1</span>"
            + "<span data-field='label'>2</span></div>"),
        "@Inject @DataField @Named(\"span\") HTMLElement label;"));
    assertTrue(result.toString(), result.hasWarning("label"));
  }

  @Test
  public void missingDataFieldIsReportedAsCompileError() {
    TemplateTestCompiler.Result result = compile(page(inline("<div data-field='root'></div>"),
        "@Inject @DataField @Named(\"span\") HTMLElement missing;"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("missing"));
  }

  /**
   * Two fields for one template element: the second replacement finds the element already gone,
   * so its bean would silently never reach the DOM.
   */
  @Test
  public void twoDataFieldsForOneElementAreReported() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'><span data-field='label'>x</span></div>"),
        "@Inject @DataField @Named(\"span\") HTMLElement label;\n"
            + "@Inject @DataField(\"label\") @Named(\"span\") HTMLElement other;"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("same template element"));
    assertTrue(result.toString(), result.hasError("label") && result.hasError("other"));
  }

  /** One element reached by its data-field from one field and by its id from another. */
  @Test
  public void dataFieldAndIdOfOneElementAreReported() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'><span data-field='label' id='caption'>x</span></div>"),
        "@Inject @DataField @Named(\"span\") HTMLElement label;\n"
            + "@Inject @DataField @Named(\"span\") HTMLElement caption;"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("same template element"));
  }

  /** A data field typed by a type variable of a superclass gets the bean's type argument. */
  @Test
  public void genericInheritedDataFieldCompiles() {
    String base = IMPORTS + "public abstract class Base<T extends HTMLElement> {\n"
        + "  @DataField protected T box;\n"
        + "}\n";
    String source = IMPORTS + "@Singleton " + inline(
        "<div data-field='root'><input data-field='box'></div>") + "\n"
        + "public class Page extends Base<HTMLInputElement> implements IsElement<HTMLDivElement> {\n"
        + "  @Inject @DataField HTMLDivElement root;\n"
        + "  @Override public HTMLDivElement getElement() { return root; }\n"
        + "}\n";
    TemplateTestCompiler.Result result =
        TemplateTestCompiler.compile(Map.of("App", APP, "Base", base, "Page", source));
    assertTrue(result.toString(), result.success);
  }

  /** The type argument is checked against the template tag like any field type. */
  @Test
  public void genericInheritedDataFieldWithWrongTagIsReported() {
    String base = IMPORTS + "public abstract class Base<T extends HTMLElement> {\n"
        + "  @DataField protected T box;\n"
        + "}\n";
    String source = IMPORTS + "@Singleton " + inline(
        "<div data-field='root'><span data-field='box'></span></div>") + "\n"
        + "public class Page extends Base<HTMLInputElement> implements IsElement<HTMLDivElement> {\n"
        + "  @Inject @DataField HTMLDivElement root;\n"
        + "  @Override public HTMLDivElement getElement() { return root; }\n"
        + "}\n";
    TemplateTestCompiler.Result result =
        TemplateTestCompiler.compile(Map.of("App", APP, "Base", base, "Page", source));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("wrong HTML element"));
  }

  /** A private field of a superclass and a field of the bean with the same name. */
  @Test
  public void inheritedDataFieldForTheSameElementIsReported() {
    String base = IMPORTS + "public abstract class Base {\n"
        + "  @Inject @DataField @Named(\"span\") private HTMLElement label;\n"
        + "}\n";
    String source = IMPORTS + "@Singleton " + inline(
        "<div data-field='root'><span data-field='label'>x</span></div>") + "\n"
        + "public class Page extends Base implements IsElement<HTMLDivElement> {\n"
        + "  @Inject @DataField HTMLDivElement root;\n"
        + "  @Inject @DataField @Named(\"span\") HTMLElement label;\n"
        + "  @Override public HTMLDivElement getElement() { return root; }\n"
        + "}\n";
    TemplateTestCompiler.Result result =
        TemplateTestCompiler.compile(Map.of("App", APP, "Base", base, "Page", source));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("same template element"));
  }

  /** Same data-field on two elements, but the fields name different ones through their ids. */
  @Test
  public void fieldsForDifferentElementsCompile() {
    TemplateTestCompiler.Result result = compile(page(
        inline("<div data-field='root'><span id='a'>1</span><span id='b'>2</span></div>"),
        "@Inject @DataField @Named(\"span\") HTMLElement a;\n"
            + "@Inject @DataField @Named(\"span\") HTMLElement b;"));
    assertTrue(result.toString(), result.success);
  }

  // ------------------------------------------------------------------ i18n

  private static String bundle(String pkg) {
    return "package " + pkg + ";\n"
        + "import io.crysknife.ui.translation.client.annotation.*;\n"
        + "@TranslationBundle public interface Msgs {\n"
        + "  @TranslationKey(defaultValue = \"Hi\") String hi();\n"
        + "}\n";
  }

  private static TemplateTestCompiler.Result compileWithBundles(String pageSource,
      String... packages) {
    Map<String, String> sources = new java.util.HashMap<>();
    sources.put("App", APP);
    sources.put("Page", pageSource);
    for (int i = 0; i < packages.length; i++) {
      sources.put(packages[i].replace('.', '/') + "/Msgs", bundle(packages[i]));
    }
    return TemplateTestCompiler.compile(sources);
  }

  /** Translated text is set in the fresh template copy, before nested components come in. */
  @Test
  public void i18nTextIsSetBeforeReplacements() {
    TemplateTestCompiler.Result result = compileWithBundles(page(
        inline("<div data-field='root'><span id='hello' data-i18n-key='Msgs.hi'>x</span></div>"),
        ""), "test.q");
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    int render = generated.indexOf("compiledTemplate.renderInto(instance.getElement())");
    int text = generated.indexOf(".textContent = _i18n0.hi()");
    int resolve = generated.indexOf("TemplateUtil.resolveAll(");
    assertTrue(generated, render >= 0 && text > render && resolve > text);
  }

  @Test
  public void ambiguousBundleNameIsReported() {
    TemplateTestCompiler.Result result = compileWithBundles(page(
        inline("<div data-field='root'><span id='hello' data-i18n-key='Msgs.hi'>x</span></div>"),
        ""), "test.q", "test.r");
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("test.q.Msgs") && result.hasError("test.r.Msgs"));
  }

  @Test
  public void qualifiedBundleNameResolvesAmbiguity() {
    TemplateTestCompiler.Result result = compileWithBundles(page(
        inline("<div data-field='root'>"
            + "<span id='hello' data-i18n-key='test.r.Msgs.hi'>x</span></div>"), ""),
        "test.q", "test.r");
    assertTrue(result.toString(), result.success);
    assertTrue(result.generatedSources().contains("new test.r.MsgsImpl()"));
  }

  @Test
  public void i18nIdentifierIsEscaped() {
    TemplateTestCompiler.Result result = compileWithBundles(page(
        inline("<div data-field='root'>"
            + "<span id='say \"hi\" \\\\ back' data-i18n-key='Msgs.hi'>x</span></div>"), ""),
        "test.q");
    assertTrue(result.toString(), result.success);
  }

  /** The root has no data-field or id of its own once it is the bean's element. */
  @Test
  public void i18nKeyOnRootTranslatesTheRoot() {
    TemplateTestCompiler.Result result = compileWithBundles(page(
        inline("<div data-field='root' data-i18n-key='Msgs.hi'>x</div>"), ""), "test.q");
    assertTrue(result.toString(), result.success);
    assertTrue(result.generatedSources(),
        result.generatedSources().contains("instance.getElement().textContent = _i18n0.hi()"));
  }

  @Test
  public void unknownI18nMethodIsReportedOnTheBean() {
    TemplateTestCompiler.Result result = compileWithBundles(page(
        inline("<div data-field='root'><span id='hello' data-i18n-key='Msgs.nope'>x</span></div>"),
        ""), "test.q");
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("nope"));
  }

  // ------------------------------------------------------------------ event handlers

  private static final String BUTTON =
      inline("<div data-field='root'><button data-field='btn'>x</button></div>");
  private static final String BUTTON_FIELD = "@Inject @DataField HTMLButtonElement btn;\n";

  @Test
  public void eventHandlerWithoutParameterIsReported() {
    TemplateTestCompiler.Result result = compile(page(BUTTON,
        BUTTON_FIELD + "@EventHandler(\"btn\") public void onClick() {}"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("must have one parameter"));
    assertFalse(result.toString(), result.failure.contains("IndexOutOfBounds"));
  }

  @Test
  public void eventHandlerWithPrimitiveParameterIsReported() {
    TemplateTestCompiler.Result result = compile(page(BUTTON,
        BUTTON_FIELD + "@EventHandler(\"btn\") public void onClick(@ForEvent(\"click\") int e) {}"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("must be an elemental2.dom.Event"));
  }

  /** An annotated override of an annotated superclass handler is registered once. */
  @Test
  public void overriddenEventHandlerIsRegisteredOnce() {
    String base = IMPORTS + "public abstract class Base {\n"
        + "  @EventHandler(\"btn\") protected void onClick(@ForEvent(\"click\") MouseEvent e) {}\n"
        + "}\n";
    String source = IMPORTS + "@Singleton " + inline(
        "<div data-field='root'><button data-field='btn'>x</button></div>") + "\n"
        + "public class Page extends Base implements IsElement<HTMLDivElement> {\n"
        + "  @Inject @DataField HTMLDivElement root;\n" + BUTTON_FIELD
        + "  @Override @EventHandler(\"btn\") protected void onClick("
        + "@ForEvent(\"click\") MouseEvent e) {}\n"
        + "  @Override public HTMLDivElement getElement() { return root; }\n"
        + "}\n";
    TemplateTestCompiler.Result result =
        TemplateTestCompiler.compile(Map.of("App", APP, "Base", base, "Page", source));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    int first = generated.indexOf("new EventHandlerHolder(\"click\"");
    assertTrue(generated, first >= 0);
    assertEquals(generated, -1, generated.indexOf("new EventHandlerHolder(\"click\"", first + 1));
  }

  @Test
  public void eventHandlerOnUnknownDataFieldIsReported() {
    TemplateTestCompiler.Result result = compile(page(BUTTON, BUTTON_FIELD
        + "@EventHandler(\"nope\") public void onClick(@ForEvent(\"click\") MouseEvent e) {}"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("nope"));
  }
}
