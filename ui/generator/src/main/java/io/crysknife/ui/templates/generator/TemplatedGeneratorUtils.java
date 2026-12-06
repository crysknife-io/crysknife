/*
 * Copyright © 2021 Treblereel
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
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.type.TypeMirror;

import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import elemental2.dom.HTMLElement;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.IOCContext;
import org.jboss.gwt.elemento.processor.context.DataElementInfo;
import org.jboss.gwt.elemento.processor.context.TemplateContext;

public class TemplatedGeneratorUtils {

  private ProcessingEnvironment processingEnvironment;

  public TemplatedGeneratorUtils(IOCContext iocContext) {
    this.processingEnvironment = iocContext.getGenerationContext().getProcessingEnvironment();
  }

  public String getGetRootElementMethodName(DataElementInfo.Kind kind) {
    if (kind.equals(DataElementInfo.Kind.IsElement)) {
      return "getElement";
    } else if (kind.equals(DataElementInfo.Kind.ElementoIsElement)) {
      return "element";
    }
    throw new GenerationException("Unable to find type of " + kind);
  }


  public Expression getInstanceMethodName(DataElementInfo.Kind kind) {
    return new MethodCallExpr(new NameExpr("instance"), getGetRootElementMethodName(kind));
  }


  public Expression getInstanceCallExpression(TemplateContext templateContext) {
    DataElementInfo.Kind kind = getDataElementInfoKind(templateContext.getDataElementType());
    return getInstanceMethodName(kind);
  }

  public DataElementInfo.Kind getDataElementInfoKind(TypeMirror dataElementType) {
    if (isAssignable(dataElementType, HTMLElement.class)) {
      return DataElementInfo.Kind.HTMLElement;
    } else if (isAssignable(dataElementType, io.crysknife.client.IsElement.class)) {
      return DataElementInfo.Kind.IsElement;
    } else if (isAssignableToElementoIsElement(dataElementType)) {
      return DataElementInfo.Kind.ElementoIsElement;
    } else {
      return DataElementInfo.Kind.Custom;
    }
  }

  private boolean isAssignableToElementoIsElement(TypeMirror dataElementType) {
    javax.lang.model.element.TypeElement elementoIsElement =
        processingEnvironment.getElementUtils().getTypeElement("org.jboss.elemento.IsElement");
    return elementoIsElement != null
        && isAssignable(dataElementType, elementoIsElement.asType());
  }


  public boolean isAssignable(TypeMirror subType, Class<?> baseType) {
    return isAssignable(subType, getTypeMirror(baseType));
  }

  public boolean isAssignable(TypeMirror subType, TypeMirror baseType) {
    return processingEnvironment.getTypeUtils().isAssignable(
        processingEnvironment.getTypeUtils().erasure(subType),
        processingEnvironment.getTypeUtils().erasure(baseType));
  }

  private TypeMirror getTypeMirror(Class<?> c) {
    return processingEnvironment.getElementUtils().getTypeElement(c.getName()).asType();
  }

  /**
   * The most bytes a part of {@link #splitForLiterals(String)} takes in a class file. A class file
   * stores a string constant as modified UTF-8 with a 16-bit length, so javac rejects a longer one
   * with "constant string too long".
   */
  private static final int MAX_LITERAL_BYTES = 60000;

  /**
   * Splits {@code text} into parts that each fit a string constant of a class file. Joined, the
   * parts are the text; a surrogate pair is never split.
   */
  public static java.util.List<String> splitForLiterals(String text) {
    java.util.List<String> parts = new java.util.ArrayList<>();
    int start = 0;
    int bytes = 0;
    for (int i = 0, n = text.length(); i < n;) {
      int chars = Character.isHighSurrogate(text.charAt(i)) && i + 1 < n
          && Character.isLowSurrogate(text.charAt(i + 1)) ? 2 : 1;
      int size = 0;
      for (int k = i; k < i + chars; k++) {
        size += modifiedUtf8Size(text.charAt(k));
      }
      if (bytes + size > MAX_LITERAL_BYTES) {
        parts.add(text.substring(start, i));
        start = i;
        bytes = 0;
      }
      bytes += size;
      i += chars;
    }
    parts.add(text.substring(start));
    return parts;
  }

  private static int modifiedUtf8Size(char c) {
    if (c >= 0x0001 && c <= 0x007F) {
      return 1;
    }
    // NUL takes two bytes in modified UTF-8, and a surrogate is written as a char of its own
    return c <= 0x07FF ? 2 : 3;
  }

  /** The text of a template resource: always UTF-8, whatever the JVM's default charset. */
  static String readUtf8(URL url) throws IOException {
    try (InputStream in = url.openStream()) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  /**
   * A Java expression of generated code whose value is {@code text}: a string literal, or
   * {@code String.join} of several literals if the text does not fit one. The literals are not
   * concatenated with {@code +}, which javac would fold back into one constant.
   */
  public static String javaStringExpression(String text) {
    java.util.List<String> parts = splitForLiterals(text);
    if (parts.size() == 1) {
      return "\"" + escapeJavaString(parts.get(0)) + "\"";
    }
    StringBuilder expression = new StringBuilder("String.join(\"\"");
    for (String part : parts) {
      expression.append(",\n            \"").append(escapeJavaString(part)).append('"');
    }
    return expression.append(")").toString();
  }

  public String escape(String unescaped) {
    return escapeJavaString(unescaped);
  }

  /**
   * Escapes {@code unescaped} for use inside a double-quoted Java string literal of generated code:
   * backslashes, double quotes, line breaks and NUL characters are escaped, so the literal holds
   * exactly the original text.
   */
  public static String escapeJavaString(String unescaped) {
    int extra = 0;
    for (int in = 0, n = unescaped.length(); in < n; ++in) {
      switch (unescaped.charAt(in)) {
        case '\0':
        case '\n':
        case '\r':
        case '\"':
        case '\\':
          ++extra;
          break;
      }
    }

    if (extra == 0) {
      return unescaped;
    }

    char[] oldChars = unescaped.toCharArray();
    char[] newChars = new char[oldChars.length + extra];
    for (int in = 0, out = 0, n = oldChars.length; in < n; ++in, ++out) {
      char c = oldChars[in];
      switch (c) {
        case '\0':
          newChars[out++] = '\\';
          c = '0';
          break;
        case '\n':
          newChars[out++] = '\\';
          c = 'n';
          break;
        case '\r':
          newChars[out++] = '\\';
          c = 'r';
          break;
        case '\"':
          newChars[out++] = '\\';
          c = '"';
          break;
        case '\\':
          newChars[out++] = '\\';
          c = '\\';
          break;
      }
      newChars[out] = c;
    }

    return String.valueOf(newChars);
  }
}
