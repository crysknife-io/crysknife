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
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;

/** A {@code @Dependent} interceptor with state: one instance per intercepted bean instance. */
@Dependent
@Interceptor
@Counted
public class CountingInterceptor {

  @Inject
  CountLog log;

  public int calls;

  @PostConstruct
  void init() {
    log.created.add(this);
  }

  @PreDestroy
  void destroy() {
    log.destroyed.add(this);
  }

  @AroundInvoke
  public Object count(InvocationContext ctx) throws Exception {
    calls++;
    Object result = ctx.proceed();
    return result instanceof Integer ? calls : result;
  }
}
