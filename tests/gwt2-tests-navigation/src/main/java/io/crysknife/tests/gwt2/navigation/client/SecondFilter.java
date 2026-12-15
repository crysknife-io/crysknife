/*
 * Copyright © 2025 Treblereel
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
package io.crysknife.tests.gwt2.navigation.client;

import jakarta.enterprise.context.ApplicationScoped;

import io.crysknife.ui.navigation.client.NavigationFilter;
import io.crysknife.ui.navigation.client.NavigationRequest;
import io.crysknife.ui.navigation.client.Redirect;

/** Asked after {@link FirstFilter}. */
@ApplicationScoped
public class SecondFilter implements NavigationFilter {


  @Override
  public int priority() {
    return 10;
  }

  @Override
  public Redirect filter(NavigationRequest request) {
    if (request.getPageType() != FilteredPage.class) {
      return null;
    }
    NavigationTestLogger.log("[Filter] second");
    return null;
  }
}
