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
package io.crysknife.demo.client.validation;

import java.util.List;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.validation.ConstraintViolationException;

import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLInputElement;
import elemental2.dom.MouseEvent;
import io.crysknife.client.IsElement;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

/** Method validation: each call either returns, or throws the violations it found. */
@Singleton
@Page
@Templated("validationdemo.html")
public class ValidationDemo implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  @DataField
  HTMLInputElement usernameInput;

  @Inject
  @DataField
  HTMLInputElement ageInput;

  @Inject
  @DataField
  HTMLButtonElement registerBtn;

  @Inject
  @DataField
  HTMLDivElement registerOutput;

  @Inject
  @DataField
  HTMLInputElement productInput;

  @Inject
  @DataField
  HTMLInputElement quantityInput;

  @Inject
  @DataField
  HTMLButtonElement placeBtn;

  @Inject
  @DataField
  HTMLButtonElement placeNullBtn;

  @Inject
  @DataField
  HTMLDivElement orderOutput;

  @Inject
  @DataField
  HTMLInputElement codeInput;

  @Inject
  @DataField
  HTMLButtonElement couponBtn;

  @Inject
  @DataField
  HTMLDivElement couponOutput;

  @Inject
  SignupService signupService;

  @Inject
  OrderService orderService;

  @Inject
  CouponService couponService;

  @EventHandler("registerBtn")
  private void onRegister(@ForEvent("click") MouseEvent event) {
    show(registerOutput, () -> signupService.register(usernameInput.value, number(ageInput)));
  }

  @EventHandler("placeBtn")
  private void onPlace(@ForEvent("click") MouseEvent event) {
    show(orderOutput, () -> orderService.place(
        new Order(productInput.value, number(quantityInput))));
  }

  @EventHandler("placeNullBtn")
  private void onPlaceNull(@ForEvent("click") MouseEvent event) {
    show(orderOutput, () -> orderService.place(null));
  }

  @EventHandler("couponBtn")
  private void onCoupon(@ForEvent("click") MouseEvent event) {
    show(couponOutput, () -> "Coupon: " + couponService.coupon(codeInput.value));
  }

  private interface Call {
    String run();
  }

  /** The result of the call, or each violation as its path and message. */
  private static void show(HTMLDivElement output, Call call) {
    try {
      output.textContent = "OK: " + call.run();
    } catch (ConstraintViolationException e) {
      List<String> lines = e.getConstraintViolations().stream()
          .map(v -> v.getPropertyPath() + ": " + v.getMessage()).sorted()
          .collect(Collectors.toList());
      output.textContent = "ConstraintViolationException\n" + String.join("\n", lines);
    }
  }

  /** The number typed in the input, 0 if there is none. */
  private static int number(HTMLInputElement input) {
    try {
      return Integer.parseInt(input.value.trim());
    } catch (NumberFormatException e) {
      return 0;
    }
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
