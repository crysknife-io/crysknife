/*
 * Copyright © 2023 Treblereel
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;

import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import com.google.common.base.Strings;
import elemental2.dom.HTMLElement;
import io.crysknife.client.IsElement;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.context.oracle.Resource;
import io.crysknife.ui.templates.client.annotation.Templated;
import org.jboss.gwt.elemento.processor.TemplateSelector;
import org.jboss.gwt.elemento.processor.context.RootElementInfo;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Node;
import org.jsoup.parser.Parser;

public class TemplateParser {

    private final IOCContext iocContext;
    private final TemplateMessages messages;

    TemplateParser(IOCContext iocContext, TemplateMessages messages) {
        this.iocContext = iocContext;
        this.messages = messages;
    }

    TemplateSelector getTemplateSelector(TypeElement type, Templated templated) {
        boolean hasValue = Strings.emptyToNull(templated.value()) != null;
        boolean hasInline = Strings.emptyToNull(templated.inline()) != null;

        if (hasValue && hasInline) {
            throw messages.abort(type,
                    "@Templated must not specify both value() and inline() at the same time");
        }

        if (hasInline) {
            return TemplateSelector.ofInline(templated.inline());
        }

        if (!hasValue) {
            return new TemplateSelector(type.getSimpleName().toString() + ".html");
        }

        String value = templated.value();
        int hash = value.indexOf('#');
        if (hash >= 0) {
            // "file.html#fragment"; "#fragment" means a fragment of the default template file
            String file = value.substring(0, hash).trim();
            String selector = value.substring(hash + 1).trim();
            if (selector.isEmpty()) {
                throw messages.abort(type, "@Templated(\"%s\") names no fragment after '#'", value);
            }
            return new TemplateSelector(
                    file.isEmpty() ? type.getSimpleName().toString() + ".html" : file, selector);
        }
        return new TemplateSelector(value);
    }

    org.jsoup.nodes.Element parseTemplate(TypeElement type, TemplateSelector templateSelector) {
        if (templateSelector.inline) {
            return parseInlineTemplate(type, templateSelector.template);
        }
        return parseFileTemplate(type, templateSelector);
    }

    private org.jsoup.nodes.Element parseInlineTemplate(TypeElement type, String html) {
        List<org.jsoup.nodes.Element> roots = topLevelElements(html);
        if (roots.isEmpty()) {
            throw messages.abort(type, "No content found in inline template");
        }
        return singleRoot(type, roots, "the inline template");
    }

    /**
     * The root of a template without a fragment selector: its only top-level element. Others would
     * be dropped without a trace, so they are an error; {@code <script>} and {@code <style>}, which
     * template files often carry for previews, are ignored.
     */
    private org.jsoup.nodes.Element singleRoot(TypeElement type,
                                               List<org.jsoup.nodes.Element> roots, String where) {
        List<org.jsoup.nodes.Element> extra = roots.subList(1, roots.size()).stream()
                .filter(e -> !e.normalName().equals("script") && !e.normalName().equals("style"))
                .collect(Collectors.toList());
        if (!extra.isEmpty()) {
            throw messages.abort(type, "%s has %d top-level elements (<%s> and <%s>); a template "
                            + "has one root element. Wrap them in one element, or select one with "
                            + "@Templated(\"file.html#data-field\")", where, extra.size() + 1,
                    roots.get(0).normalName(), extra.get(0).normalName());
        }
        return roots.get(0);
    }

    /**
     * The top-level elements of a template, in order. Table parts ({@code <tr>}, {@code <td>}, ...)
     * are parsed in a table context, since the HTML parser drops them anywhere else.
     */
    static List<org.jsoup.nodes.Element> topLevelElements(String html) {
        String context = tableContext(firstTagName(html));
        if (context == null) {
            Document document = Jsoup.parse(html);
            return document.body() == null ? List.of() : new ArrayList<>(document.body().children());
        }
        Document holder = Jsoup.parse("<table><tbody><tr></tr></tbody></table>");
        org.jsoup.nodes.Element contextElement = holder.selectFirst(context);
        List<org.jsoup.nodes.Element> elements = new ArrayList<>();
        for (Node node : Parser.parseFragment(html, contextElement, "")) {
            if (node instanceof org.jsoup.nodes.Element) {
                // detach from the parser's context so it has no unrelated parents
                org.jsoup.nodes.Element element = (org.jsoup.nodes.Element) node;
                element.remove();
                elements.add(element);
            }
        }
        return elements;
    }

    /**
     * The first tag after leading comments and a doctype. A comment ends at its first
     * {@code -->} and nothing matched is given back, so the template is scanned once.
     */
    private static final Pattern FIRST_TAG = Pattern.compile(
            "^\\s*+(?:(?><!--.*?-->)\\s*+|<!DOCTYPE[^>]*+>\\s*+)*+<([a-zA-Z][a-zA-Z0-9-]*)",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    private static String firstTagName(String html) {
        Matcher matcher = FIRST_TAG.matcher(html);
        return matcher.find() ? matcher.group(1).toLowerCase(Locale.ROOT) : "";
    }

    private static String tableContext(String tag) {
        switch (tag) {
            case "tr":
                return "tbody";
            case "td":
            case "th":
                return "tr";
            case "tbody":
            case "thead":
            case "tfoot":
            case "caption":
            case "colgroup":
                return "table";
            default:
                return null;
        }
    }

    private org.jsoup.nodes.Element parseFileTemplate(TypeElement type,
                                                      TemplateSelector templateSelector) {
        org.jsoup.nodes.Element root = null;
        String fqTemplate =
                MoreElements.getPackage(type).getQualifiedName().toString().replace('.', '/') + "/"
                        + templateSelector.template;

        try {
            Resource resource = iocContext.getGenerationContext().getResourceOracle()
                    .findResource(type, templateSelector.template);
            if (resource == null) {
                throw messages.abort(type,
                        "Cannot find template \"%s\". Please make sure the template exists.", fqTemplate);
            }
            String html = resource.readUtf8();
            if (templateSelector.hasSelector()) {
                root = getRoot(Jsoup.parse(html), templateSelector.selector);
                if (root == null) {
                    throw messages.abort(type,
                            "Unable to select HTML from \"%s\": no element with data-field or id \"%s\"",
                            templateSelector.template, templateSelector.selector);
                }
            } else {
                List<org.jsoup.nodes.Element> roots = topLevelElements(html);
                if (roots.isEmpty()) {
                    throw messages.abort(type, "No content found in the <body> of \"%s\"",
                            templateSelector.template);
                }
                root = singleRoot(type, roots, "\"" + templateSelector.template + "\"");
            }
        } catch (GenerationException e) {
            throw messages.abort(type, "Unable to read template \"%s\": %s", fqTemplate,
                    e.getMessage());
        }
        return root;
    }

    RootElementInfo createRootElementInfo(org.jsoup.nodes.Element root, String subclass) {
        List<Attribute> attributes = root.attributes().asList().stream()
                .filter(attribute -> !attribute.getKey().equals("data-field")).collect(Collectors.toList());

        java.util.Optional<Attribute> dataField = root.attributes().asList().stream()
                .filter(attribute -> attribute.getKey().equals("data-field")).findFirst();

        writeAsParsed(root);
        // text-only roots keep their text; an empty root has no content to set
        String html = root.childNodeSize() == 0 ? null : root.html();

        return new RootElementInfo(root.tagName(), dataField, subclass.toLowerCase() + "_root_element",
                attributes, html);
    }

    /**
     * Makes jsoup write the HTML of {@code root} as it was parsed. By default it pretty-prints:
     * runs of whitespace collapse (visible under {@code white-space: pre}) and line breaks appear
     * between block elements, so the browser would get other text nodes than the template has.
     */
    private static void writeAsParsed(org.jsoup.nodes.Element root) {
        Document owner = root.ownerDocument();
        if (owner == null) {
            // a root parsed as a fragment has no document, and the output settings live there
            owner = new Document("");
            owner.appendChild(root);
        }
        owner.outputSettings().prettyPrint(false);
    }

    /**
     * The element type {@code E} of the bean's {@code IsElement<E>}, found through superclasses and
     * superinterfaces with their type arguments applied. {@code HTMLElement}, which every root tag
     * fits, if the bean does not resolve it to a class (it is still a type variable).
     */
    String getIsElementTypeParameter(TypeMirror type) {
        Types types = iocContext.getGenerationContext().getProcessingEnvironment().getTypeUtils();
        java.util.Deque<TypeMirror> pending = new java.util.ArrayDeque<>(List.of(type));
        java.util.Set<String> seen = new java.util.HashSet<>();
        while (!pending.isEmpty()) {
            TypeMirror current = pending.poll();
            if (!seen.add(current.toString())) {
                continue;
            }
            if (current.getKind() == TypeKind.DECLARED && MoreTypes.isTypeOf(IsElement.class, current)) {
                List<? extends TypeMirror> arguments = MoreTypes.asDeclared(current).getTypeArguments();
                if (!arguments.isEmpty() && arguments.get(0).getKind() == TypeKind.DECLARED) {
                    return MoreTypes.asTypeElement(arguments.get(0)).getQualifiedName().toString();
                }
                return HTMLElement.class.getCanonicalName();
            }
            pending.addAll(types.directSupertypes(current));
        }
        return HTMLElement.class.getCanonicalName();
    }

    private org.jsoup.nodes.Element getRoot(Document document, String selector) {
        RootNodeVisitor visitor = new RootNodeVisitor(selector);
        org.jsoup.select.NodeTraversor.traverse(visitor, document);
        return visitor.result;
    }

}
