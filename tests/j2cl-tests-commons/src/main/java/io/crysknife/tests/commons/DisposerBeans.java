/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package io.crysknife.tests.commons;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;

/** Producers with disposer methods ({@code @Disposes}), for {@code DisposesTest}. */
public class DisposerBeans {

  /** Created by the producer only: it has no no-arg or {@code @Inject} constructor. */
  public static class Handle {

    public int closeCalls;

    public Handle(int unused) {}
  }

  @ApplicationScoped
  public static class HandleProducer {

    public final List<Handle> disposed = new ArrayList<>();

    @Produces
    @Dependent
    public Handle handle() {
      return new Handle(0);
    }

    public void close(@Disposes Handle handle) {
      handle.closeCalls++;
      disposed.add(handle);
    }
  }

  @Dependent
  public static class HandleOwner {

    @Inject
    public Handle handle;

    public final Handle constructorHandle;

    @Inject
    public HandleOwner(Handle constructorHandle) {
      this.constructorHandle = constructorHandle;
    }
  }
}
