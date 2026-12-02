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
package org.treblereel.databinding;

import java.math.BigDecimal;

import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.internal.BindableProxy;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class DefaultConverterBindingTest extends AbstractTest {

  private final FakeInputAccessor accessor = new FakeInputAccessor();

  private Account model() {
    return app.accountBinder.getModel();
  }

  private HTMLInputElement bindInput(String property) {
    HTMLInputElement input = new HTMLInputElement();
    ((BindableProxy<?>) model()).getBindingAgent().bind(input, property, null, accessor);
    return input;
  }

  // --- char ---

  @Test
  public void testPrimitiveCharDefaultIsShownAsEmpty() {
    HTMLInputElement input = bindInput("initial");
    assertEquals("", input.value);

    model().setInitial('Q');
    assertEquals("Q", input.value);
  }

  @Test
  public void testPrimitiveCharFromInput() {
    HTMLInputElement input = bindInput("initial");

    accessor.type(input, "x");
    assertEquals('x', model().getInitial());

    accessor.type(input, "xy");
    assertEquals('x', model().getInitial());

    accessor.type(input, "");
    assertEquals('\0', model().getInitial());
  }

  @Test
  public void testCharacterKeepsWhitespaceAndMapsEmptyToNull() {
    HTMLInputElement input = bindInput("grade");

    accessor.type(input, " ");
    assertEquals(Character.valueOf(' '), model().getGrade());

    accessor.type(input, "");
    assertNull(model().getGrade());
  }

  // --- enum ---

  @Test
  public void testEnumIsShownByName() {
    HTMLInputElement input = bindInput("role");
    assertEquals("", input.value);

    model().setRole(Role.ADMIN);
    assertEquals("ADMIN", input.value);
  }

  @Test
  public void testEnumFromInput() {
    HTMLInputElement input = bindInput("role");

    accessor.type(input, " USER ");
    assertEquals(Role.USER, model().getRole());

    accessor.type(input, "Regular user");
    assertEquals(Role.USER, model().getRole());

    accessor.type(input, "");
    assertNull(model().getRole());
  }

  // --- BigDecimal ---

  @Test
  public void testBigDecimalIsShownWithoutExponent() {
    HTMLInputElement input = bindInput("balance");
    assertEquals("", input.value);

    model().setBalance(new BigDecimal("1E+3"));
    assertEquals("1000", input.value);
  }

  @Test
  public void testBigDecimalFromInput() {
    HTMLInputElement input = bindInput("balance");

    accessor.type(input, " 12.50 ");
    assertEquals(new BigDecimal("12.50"), model().getBalance());

    accessor.type(input, "abc");
    assertEquals(new BigDecimal("12.50"), model().getBalance());

    accessor.type(input, "");
    assertNull(model().getBalance());
  }
}
