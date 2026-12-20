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

import jakarta.enterprise.context.Dependent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A constraint on the return value: checked after the method returns. */
@Dependent
public class CouponService {

  /** {@code null} for an unknown code, a too short coupon for "short". */
  public @NotNull @Size(min = 6) String coupon(String code) {
    switch (code) {
      case "spring":
        return "SPRING-10";
      case "short":
        return "S-5";
      default:
        return null;
    }
  }
}
