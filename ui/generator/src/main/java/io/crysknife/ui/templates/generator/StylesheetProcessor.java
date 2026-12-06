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

import java.io.IOException;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.Locale;

import javax.lang.model.element.TypeElement;

import com.google.auto.common.MoreElements;
import com.google.common.base.Strings;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.context.IOCContext;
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

    private static final String IMPORT_UNSUPPORTED = "@import is not supported in template "
            + "stylesheets (found in %s): template CSS is installed as an adopted stylesheet, where "
            + "browsers ignore @import; inline the imported CSS or load it with a <link> element";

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
            URL file = findResource(type, beanName);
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
            try {
                URL url = findResource(type, templated.stylesheet());
                if (url != null) {
                    return new StyleSheet(templated.stylesheet(), url);
                }
            } catch (IllegalArgumentException e1) {
                // fall through to error
            }
            throw messages.abort(type, "Cannot find stylesheet \"%s/%s\". Please make sure the "
                            + "stylesheet exists.",
                    MoreElements.getPackage(type).getQualifiedName().toString().replace('.', '/'),
                    templated.stylesheet());
        }

        return null;
    }

    private URL findResource(TypeElement type, String name) {
        return iocContext.getGenerationContext().getResourceOracle()
                .findResource(MoreElements.getPackage(type), name);
    }

    void processStylesheet(TypeElement type, ClassMetaInfo builder, TemplateContext templateContext,
                           TemplateDefinition templateDefinition) {
        if (templateContext.getStylesheet() == null) {
            return;
        }
        builder.addImport(StyleInjector.class);

        try {
            String content = new String(
                    templateContext.getStylesheet().getFile().openStream().readAllBytes(),
                    Charset.defaultCharset());
            if (IMPORT.matcher(COMMENT.matcher(content).replaceAll("")).find()) {
                throw messages.abort(type, IMPORT_UNSUPPORTED,
                        templateContext.getStylesheet().getStyle());
            }

            templateDefinition.setCss(TemplatedGeneratorUtils.javaStringExpression(content));
        } catch (IOException e) {
            throw messages.abort(type, "Unable to read stylesheet \"%s\": %s",
                    templateContext.getStylesheet().getStyle(), e.getMessage());
        }
    }
}
