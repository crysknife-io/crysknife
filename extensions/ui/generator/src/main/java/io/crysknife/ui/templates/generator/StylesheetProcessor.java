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

import java.util.Locale;

import javax.lang.model.element.TypeElement;

import com.google.auto.common.MoreElements;
import com.google.common.base.Strings;
import io.crysknife.ApplicationProcessor;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.context.oracle.Resource;
import io.crysknife.ui.common.client.injectors.StyleInjector;
import io.crysknife.ui.templates.client.annotation.Templated;
import io.crysknife.ui.templates.generator.dto.TemplateDefinition;
import org.jboss.gwt.elemento.processor.context.StyleSheet;
import org.jboss.gwt.elemento.processor.context.TemplateContext;

public class StylesheetProcessor {

    private static final String LESS = ".less";

    private static final String LESS_UNSUPPORTED = "LESS stylesheets are no longer supported "
            + "(found %s); convert it to plain CSS and reference the .css file instead";

    private static final String GSS = ".gss";

    private static final String GSS_UNSUPPORTED = "GSS stylesheets are no longer supported "
            + "(found %s); it was only ever served as plain CSS, so rename it to .css and replace "
            + "any Closure Stylesheets syntax with standard CSS";

    /** {@code @import} outside comments; browsers drop it from adopted (constructed) stylesheets. */
    private static final java.util.regex.Pattern IMPORT =
            java.util.regex.Pattern.compile("@import\\b", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern COMMENT =
            java.util.regex.Pattern.compile("/\\*.*?\\*/", java.util.regex.Pattern.DOTALL);

    /**
     * A comment, or an {@code @namespace} rule outside comments: a rule only valid at the top level
     * of a stylesheet, before any other rule but {@code @charset} and {@code @import}.
     */
    private static final java.util.regex.Pattern COMMENT_OR_NAMESPACE = java.util.regex.Pattern
            .compile("/\\*.*?\\*/|@namespace\\b[^;]*;",
                    java.util.regex.Pattern.DOTALL | java.util.regex.Pattern.CASE_INSENSITIVE);

    private static final String IMPORT_UNSUPPORTED = "@import is not supported in template "
            + "stylesheets (found in %s): template CSS is installed as an adopted stylesheet, where "
            + "browsers ignore @import; inline the imported CSS or load it with a <link> element";

    /** The layer template CSS goes into unless {@code -Acrysknife.cssLayer} names another. */
    static final String DEFAULT_LAYER = "crysknife.components";

    private static final String NO_LAYER = "none";

    /** A CSS layer name: identifiers joined by dots. */
    private static final java.util.regex.Pattern LAYER_NAME = java.util.regex.Pattern.compile(
            "-?[_a-zA-Z][_a-zA-Z0-9-]*(\\.-?[_a-zA-Z][_a-zA-Z0-9-]*)*");

    private static final String INVALID_LAYER = "Invalid -A" + ApplicationProcessor.CSS_LAYER_OPTION
            + " '%s': expected a CSS layer name (identifiers joined by dots, e.g. "
            + DEFAULT_LAYER + ") or '" + NO_LAYER + "'";

    private final IOCContext iocContext;
    private final TemplatedGeneratorUtils templatedGeneratorUtils;
    private final TemplateMessages messages;

    StylesheetProcessor(IOCContext iocContext, TemplatedGeneratorUtils templatedGeneratorUtils,
                        TemplateMessages messages) {
        this.iocContext = iocContext;
        this.templatedGeneratorUtils = templatedGeneratorUtils;
        this.messages = messages;
    }

    StyleSheet resolveStylesheet(TypeElement type, Templated templated) {
        if (Strings.emptyToNull(templated.stylesheet()) == null) {
            String beanName = type.getSimpleName() + ".css";
            Resource file = findResource(type, beanName);
            if (file != null) {
                return new StyleSheet(beanName, file);
            }
            String legacy = type.getSimpleName() + GSS;
            if (findResource(type, legacy) != null) {
                throw messages.abort(type, GSS_UNSUPPORTED, legacy);
            }
            legacy = type.getSimpleName() + LESS;
            if (findResource(type, legacy) != null) {
                throw messages.abort(type, LESS_UNSUPPORTED, legacy);
            }
        } else {
            if (templated.stylesheet().toLowerCase(Locale.ROOT).endsWith(LESS)) {
                throw messages.abort(type, LESS_UNSUPPORTED, templated.stylesheet());
            }
            if (templated.stylesheet().toLowerCase(Locale.ROOT).endsWith(GSS)) {
                throw messages.abort(type, GSS_UNSUPPORTED, templated.stylesheet());
            }
            Resource resource = findResource(type, templated.stylesheet());
            if (resource != null) {
                return new StyleSheet(templated.stylesheet(), resource);
            }
            throw messages.abort(type, "Cannot find stylesheet \"%s/%s\". Please make sure the "
                            + "stylesheet exists.",
                    MoreElements.getPackage(type).getQualifiedName().toString().replace('.', '/'),
                    templated.stylesheet());
        }

        return null;
    }

    private Resource findResource(TypeElement type, String name) {
        return iocContext.getGenerationContext().getResourceOracle()
                .findResource(MoreElements.getPackage(type), name);
    }

    void processStylesheet(TypeElement type, ClassMetaInfo builder, TemplateContext templateContext,
                           TemplateDefinition templateDefinition) {
        if (templateContext.getStylesheet() == null) {
            return;
        }
        builder.addImport(StyleInjector.class);

        String content = templateContext.getStylesheet().getFile().readUtf8();
        if (IMPORT.matcher(COMMENT.matcher(content).replaceAll("")).find()) {
            throw messages.abort(type, IMPORT_UNSUPPORTED,
                    templateContext.getStylesheet().getStyle());
        }

        String layer = layer(type);
        if (layer != null) {
            content = inLayer(layer, content);
        }
        templateDefinition.setCss(TemplatedGeneratorUtils.javaStringExpression(content));
    }

    /**
     * The stylesheet inside the layer, but for its {@code @namespace} rules: in a layer block the
     * browser drops them, and every rule that uses their prefixes. Above the layer, as the first
     * rules of the stylesheet, they apply to the rules inside it.
     */
    static String inLayer(String layer, String content) {
        StringBuilder namespaces = new StringBuilder();
        StringBuilder rest = new StringBuilder();
        java.util.regex.Matcher matcher = COMMENT_OR_NAMESPACE.matcher(content);
        int last = 0;
        while (matcher.find()) {
            if (matcher.group().startsWith("/*")) {
                continue;
            }
            rest.append(content, last, matcher.start());
            namespaces.append(matcher.group()).append('\n');
            last = matcher.end();
        }
        rest.append(content.substring(last));
        return namespaces + "@layer " + layer + " {\n" + rest + "\n}\n";
    }

    /**
     * The cascade layer for template CSS, or {@code null} for none: page styles outside layers
     * then override component styles whatever their specificity.
     */
    private String layer(TypeElement type) {
        String option = iocContext.getGenerationContext().getProcessingEnvironment().getOptions()
                .get(ApplicationProcessor.CSS_LAYER_OPTION);
        if (option == null) {
            return DEFAULT_LAYER;
        }
        String layer = option.trim();
        if (NO_LAYER.equals(layer)) {
            return null;
        }
        if (!LAYER_NAME.matcher(layer).matches()) {
            throw messages.abort(type, INVALID_LAYER, option);
        }
        return layer;
    }
}
