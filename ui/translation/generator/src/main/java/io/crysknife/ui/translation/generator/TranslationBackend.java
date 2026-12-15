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

package io.crysknife.ui.translation.generator;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Writer;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.annotation.processing.FilerException;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;
import javax.tools.FileObject;
import javax.tools.JavaFileObject;
import javax.tools.StandardLocation;

import com.google.javascript.jscomp.JsMessage;
import com.google.javascript.jscomp.JsMessageVisitor;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.ui.translation.client.annotation.TranslationKey;

/**
 * Writes what a platform needs for translation bundles: the bundle implementations and the
 * messages in the platform's own format. {@link TranslationBundleGenerator} validates the bundles,
 * loads their translation files and picks one backend per compilation by platform name.
 */
abstract class TranslationBackend {

  protected final IOCContext iocContext;
  protected final Elements elements;

  TranslationBackend(IOCContext iocContext) {
    this.iocContext = iocContext;
    this.elements = iocContext.getGenerationContext().getElements();
  }

  /** Writes the implementation and messages of one validated bundle. */
  abstract void generate(TypeElement bundle, List<ExecutableElement> methods);

  /**
   * Writes the translations, once, after every bundle: locale ({@code ""} for a file without a
   * suffix) to qualified message key ({@code pkg.Bundle.key}) to the message as written.
   * {@code origins} has the same keys and gives the file name each translation came from.
   */
  abstract void after(Map<String, Map<String, String>> translations,
      Map<String, Map<String, String>> origins);

  static String implSimpleName(TypeElement bundle) {
    return io.crysknife.util.TypeUtils.getFlatName(bundle) + "Impl";
  }

  /** Placeholder names as written in the message ({@code userName} for {@code {$userName}}). */
  static List<String> placeholders(String message) {
    return parseMessageParts(message).stream()
        .filter(JsMessage.Part::isPlaceholder)
        .map(JsMessage.Part::getJsPlaceholderName)
        .distinct()
        .collect(Collectors.toList());
  }

  /** The parameter a placeholder stands for: same name, or the same name ignoring case. */
  static String parameterOf(ExecutableElement method, String placeholder) {
    String match = null;
    for (javax.lang.model.element.VariableElement param : method.getParameters()) {
      String name = param.getSimpleName().toString();
      if (name.equals(placeholder)) {
        return name;
      }
      if (match == null && name.equalsIgnoreCase(placeholder)) {
        match = name;
      }
    }
    return match;
  }

  /**
   * The message's key across all bundles: the bundle's qualified name and the key, so bundles of
   * one name in different packages do not share translations.
   */
  static String messageKey(TypeElement bundle, ExecutableElement method) {
    return bundle.getQualifiedName() + "." + simpleKey(method);
  }

  /** The key as written in translation files: {@code key}, or the method name by default. */
  static String simpleKey(ExecutableElement method) {
    TranslationKey annotation = method.getAnnotation(TranslationKey.class);
    return annotation.key().equals("<auto>") ? method.getSimpleName().toString()
        : annotation.key();
  }

  /** The {@code MSG_} variable of a message: a JavaScript identifier, whatever the key holds. */
  static String messageVariable(String messageKey) {
    return "MSG_" + messageKey.replaceAll("[^A-Za-z0-9_$]", "_");
  }

  static List<JsMessage.Part> parseMessageParts(String text) {
    try {
      return JsMessageVisitor.parseJsMessageTextIntoParts(text);
    } catch (JsMessage.PlaceholderFormatException e) {
      throw new GenerationException("Invalid placeholder format in message: " + text, e);
    }
  }

  /** Writes a Java source once the round's generation is done, as {@code IOCGenerator} does. */
  protected void writeJavaFile(String qualifiedName, String source) {
    iocContext.addTask(() -> {
      try {
        JavaFileObject file = iocContext.getGenerationContext().getProcessingEnvironment()
            .getFiler().createSourceFile(qualifiedName);
        try (Writer writer = file.openWriter()) {
          writer.write(source);
        }
      } catch (FilerException e) {
        // already written in an earlier round
      } catch (IOException e) {
        throw new GenerationException(e);
      }
    });
  }

  /** Writes a UTF-8 resource once the round's generation is done. */
  protected void writeResource(StandardLocation location, String pkg, String filename,
      String content) {
    iocContext.addTask(() -> {
      try {
        FileObject file = iocContext.getGenerationContext().getProcessingEnvironment()
            .getFiler().createResource(location, pkg, filename);
        try (PrintWriter pw =
            new PrintWriter(new OutputStreamWriter(file.openOutputStream(), "UTF-8"))) {
          pw.print(content);
        }
      } catch (IOException e) {
        throw new GenerationException(
            "Failed to write resource: " + pkg + "/" + filename, e);
      }
    });
  }
}
