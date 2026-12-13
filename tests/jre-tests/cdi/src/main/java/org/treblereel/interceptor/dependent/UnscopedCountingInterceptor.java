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
package org.treblereel.interceptor.dependent;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;

/** An interceptor that declares no scope: it is {@code @Dependent}. */
@Interceptor
@UnscopedCounted
public class UnscopedCountingInterceptor {

  @Inject
  CountLog log;

  public int calls;

  @PostConstruct
  void init() {
    log.unscopedCreated.add(this);
  }

  @PreDestroy
  void destroy() {
    log.unscopedDestroyed.add(this);
  }

  @AroundInvoke
  public Object count(InvocationContext ctx) throws Exception {
    calls++;
    return ctx.proceed();
  }
}
