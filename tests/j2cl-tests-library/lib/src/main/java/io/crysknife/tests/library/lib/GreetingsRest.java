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

package io.crysknife.tests.library.lib;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Named;

import io.crysknife.tests.library.shared.GreetingApi;
import org.treblereel.gwt.rest.client.RestConfig;

/**
 * The REST configuration of the library: its beans inject {@code @Named("greetings") Caller<X>} and
 * get a caller that sends the header the server asks for. The library has no {@code @Application};
 * the application's pass finds this producer and writes the callers.
 */
@ApplicationScoped
public class GreetingsRest {

  public static final String NAME = "greetings";

  @Produces
  @Named(NAME)
  public RestConfig config() {
    return RestConfig.builder().header(GreetingApi.HEADER, GreetingApi.HEADER_VALUE).build();
  }
}
