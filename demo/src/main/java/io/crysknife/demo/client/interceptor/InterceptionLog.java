/*
 * Copyright © 2024 Treblereel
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
package io.crysknife.demo.client.interceptor;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * What the {@link LoggingInterceptor} instances logged: an interceptor is {@code @Dependent}, one
 * instance per intercepted bean instance, so it cannot keep the log of the whole application.
 */
@ApplicationScoped
public class InterceptionLog {

  private final List<String> entries = new ArrayList<>();

  public void add(String entry) {
    entries.add(entry);
  }

  public List<String> getEntries() {
    return entries;
  }

  public void clear() {
    entries.clear();
  }
}
