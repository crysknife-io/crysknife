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
package io.crysknife.ui.databinding.internal;

import java.util.function.Function;

import io.crysknife.ui.databinding.api.Converter;

/**
 * Built-in converters applied when a binding has no explicit {@link Converter}. They translate the
 * string value of text-like elements into numeric and boolean model properties.
 *
 * <p>An empty (or blank) widget value becomes {@code null} for wrapper types and the default value
 * for primitives. An unparsable value makes {@link Converter#toModelValue} throw
 * {@link NumberFormatException}; the binding then leaves the model unchanged.
 *
 * @author Dmitrii Tikhomirov
 */
public final class DefaultConverters {

  private DefaultConverters() {
  }

  /**
   * Returns a default converter for the given property type, or {@code null} if the value can be
   * passed through as is.
   */
  public static Converter<?, ?> forType(Class<?> type) {
    if (type == null) {
      return null;
    }
    if (type == Integer.class || type == int.class) {
      return new ParsingConverter(Integer::valueOf, type == int.class ? 0 : null);
    }
    if (type == Long.class || type == long.class) {
      return new ParsingConverter(Long::valueOf, type == long.class ? 0L : null);
    }
    if (type == Short.class || type == short.class) {
      return new ParsingConverter(Short::valueOf, type == short.class ? (short) 0 : null);
    }
    if (type == Byte.class || type == byte.class) {
      return new ParsingConverter(Byte::valueOf, type == byte.class ? (byte) 0 : null);
    }
    if (type == Double.class || type == double.class) {
      return new ParsingConverter(Double::valueOf, type == double.class ? 0d : null);
    }
    if (type == Float.class || type == float.class) {
      return new ParsingConverter(Float::valueOf, type == float.class ? 0f : null);
    }
    if (type == Boolean.class || type == boolean.class) {
      return new ParsingConverter(Boolean::valueOf, type == boolean.class ? false : null);
    }
    return null;
  }

  private static final class ParsingConverter implements Converter<Object, Object> {

    private final Function<String, Object> parser;
    private final Object emptyValue;

    private ParsingConverter(Function<String, Object> parser, Object emptyValue) {
      this.parser = parser;
      this.emptyValue = emptyValue;
    }

    @Override
    public Object toModelValue(Object widgetValue) {
      if (!(widgetValue instanceof String)) {
        return widgetValue;
      }
      String text = ((String) widgetValue).trim();
      if (text.isEmpty()) {
        return emptyValue;
      }
      return parser.apply(text);
    }

    @Override
    public Object toWidgetValue(Object modelValue) {
      return modelValue;
    }
  }
}
