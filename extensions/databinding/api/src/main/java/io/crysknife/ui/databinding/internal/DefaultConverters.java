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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.function.Function;

import io.crysknife.ui.databinding.api.Converter;

/**
 * Built-in converters applied when a binding has no explicit {@link Converter}. They translate the
 * string value of text-like elements into numeric, boolean, {@code char}, enum, {@link BigDecimal}
 * and {@link Date} model properties.
 *
 * <p>An empty widget value becomes {@code null} for reference types and the default value for
 * primitives. Values are trimmed, except for {@code char}/{@link Character}, where whitespace is a
 * valid value. An unparsable value makes {@link Converter#toModelValue} throw an
 * {@link IllegalArgumentException}; the binding then leaves the model unchanged.
 *
 * <ul>
 *   <li>{@code char}: the input must be exactly one character; the default {@code '\0'} is shown as
 *   an empty value</li>
 *   <li>enums: parsed and shown by {@link Enum#name()}, not {@code toString()}</li>
 *   <li>{@link BigDecimal}: shown with {@link BigDecimal#toPlainString()}, without exponent</li>
 *   <li>{@link Date}: a local date as {@code yyyy-MM-dd}, the value format of
 *   {@code <input type="date">}; the time of day is dropped</li>
 * </ul>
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
    if (type == Character.class || type == char.class) {
      return new CharConverter(type == char.class);
    }
    if (type == Date.class) {
      return new DateConverter();
    }
    if (type == BigDecimal.class) {
      return new ParsingConverter(BigDecimal::new, null) {
        @Override
        public Object toWidgetValue(Object modelValue) {
          return modelValue instanceof BigDecimal ? ((BigDecimal) modelValue).toPlainString()
              : modelValue;
        }
      };
    }
    return null;
  }

  /**
   * Returns the converter for an enum property. The constants are passed in (the generated proxy
   * uses {@code values()}) because J2CL does not support {@code Enum.valueOf(Class, String)}.
   */
  public static Converter<?, ?> forEnum(Enum<?>[] constants) {
    return new EnumConverter(constants);
  }

  /**
   * Returns the converter for a {@code List}, {@code Set} or {@code Collection} property bound to an
   * element with several values, such as a {@code <select multiple>}. Each element is converted with
   * {@code elementConverter} (if not {@code null}), and the model gets a new {@code LinkedHashSet}
   * for a {@code Set} property, else an {@code ArrayList}. Values that are not collections are
   * passed through.
   */
  public static Converter<?, ?> forCollection(Converter<?, ?> elementConverter, boolean set) {
    return new CollectionConverter(elementConverter, set);
  }

  private static class ParsingConverter implements Converter<Object, Object> {

    private final Function<String, Object> parser;
    private final Object emptyValue;

    ParsingConverter(Function<String, Object> parser, Object emptyValue) {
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

  private static final class EnumConverter extends ParsingConverter {

    EnumConverter(Enum<?>[] constants) {
      super(name -> {
        for (Enum<?> constant : constants) {
          if (constant.name().equals(name)) {
            return constant;
          }
        }
        throw new IllegalArgumentException("No enum constant " + name);
      }, null);
    }

    @Override
    public Object toWidgetValue(Object modelValue) {
      return modelValue instanceof Enum ? ((Enum<?>) modelValue).name() : modelValue;
    }
  }

  private static final class CollectionConverter implements Converter<Object, Object> {

    private final Converter<Object, Object> elementConverter;
    private final boolean set;

    @SuppressWarnings("unchecked")
    CollectionConverter(Converter<?, ?> elementConverter, boolean set) {
      this.elementConverter = (Converter<Object, Object>) elementConverter;
      this.set = set;
    }

    @Override
    public Object toModelValue(Object widgetValue) {
      if (!(widgetValue instanceof Collection)) {
        return widgetValue;
      }
      Collection<Object> result = set ? new LinkedHashSet<>() : new ArrayList<>();
      for (Object item : (Collection<?>) widgetValue) {
        result.add(elementConverter == null ? item : elementConverter.toModelValue(item));
      }
      return result;
    }

    @Override
    public Object toWidgetValue(Object modelValue) {
      if (!(modelValue instanceof Collection)) {
        return modelValue;
      }
      Collection<Object> result = new ArrayList<>();
      for (Object item : (Collection<?>) modelValue) {
        result.add(elementConverter == null ? item : elementConverter.toWidgetValue(item));
      }
      return result;
    }
  }

  /**
   * {@code java.util.Date} as a local date in {@code yyyy-MM-dd}. J2CL has no {@code java.time}, so
   * this is the date type that works in the browser.
   */
  @SuppressWarnings("deprecation")
  private static final class DateConverter extends ParsingConverter {

    DateConverter() {
      super(DateConverter::parse, null);
    }

    private static Date parse(String text) {
      if (text.length() != 10 || text.charAt(4) != '-' || text.charAt(7) != '-') {
        throw new IllegalArgumentException("Expected a date as yyyy-MM-dd: " + text);
      }
      int year = digits(text, 0, 4);
      int month = digits(text, 5, 7);
      int day = digits(text, 8, 10);
      Date date = new Date(year - 1900, month - 1, day);
      if (date.getYear() != year - 1900 || date.getMonth() != month - 1 || date.getDate() != day) {
        throw new IllegalArgumentException("No such date: " + text);
      }
      return date;
    }

    private static int digits(String text, int from, int to) {
      int value = 0;
      for (int i = from; i < to; i++) {
        char c = text.charAt(i);
        if (c < '0' || c > '9') {
          throw new IllegalArgumentException("Expected a date as yyyy-MM-dd: " + text);
        }
        value = value * 10 + (c - '0');
      }
      return value;
    }

    @Override
    public Object toWidgetValue(Object modelValue) {
      if (!(modelValue instanceof Date)) {
        return modelValue;
      }
      Date date = (Date) modelValue;
      return pad(date.getYear() + 1900, 4) + "-" + pad(date.getMonth() + 1, 2) + "-"
          + pad(date.getDate(), 2);
    }

    private static String pad(int value, int width) {
      StringBuilder text = new StringBuilder(String.valueOf(value));
      while (text.length() < width) {
        text.insert(0, '0');
      }
      return text.toString();
    }
  }

  private static final class CharConverter implements Converter<Object, Object> {

    private static final Character DEFAULT = '\0';

    private final boolean primitive;

    CharConverter(boolean primitive) {
      this.primitive = primitive;
    }

    @Override
    public Object toModelValue(Object widgetValue) {
      if (!(widgetValue instanceof String)) {
        return widgetValue;
      }
      String text = (String) widgetValue;
      if (text.isEmpty()) {
        return primitive ? DEFAULT : null;
      }
      if (text.length() != 1) {
        throw new IllegalArgumentException("Expected a single character: " + text);
      }
      return text.charAt(0);
    }

    @Override
    public Object toWidgetValue(Object modelValue) {
      return primitive && DEFAULT.equals(modelValue) ? "" : modelValue;
    }
  }
}
