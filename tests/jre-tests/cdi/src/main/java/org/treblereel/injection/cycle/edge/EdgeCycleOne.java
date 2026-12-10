/*
 * Copyright © 2021 Treblereel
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
package org.treblereel.injection.cycle.edge;

import java.io.IOException;
import java.util.List;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import io.crysknife.annotation.CircularDependency;

@ApplicationScoped
@CircularDependency
public class EdgeCycleOne extends CycleBase<String> {

  public static int destroyed;

  private final EdgeCycleTwo two;

  @Inject
  public EdgeCycleOne(EdgeCycleTwo two) {
    this.two = two;
  }

  public EdgeCycleTwo two() {
    return two;
  }

  public EdgeCycleOne self() {
    return this;
  }

  @Override
  public String describe() {
    return "edge";
  }

  public <E> E firstOf(List<E> list) {
    return list.get(0);
  }

  public <N extends Number & Comparable<N>> N max(N left, N right) {
    return left.compareTo(right) >= 0 ? left : right;
  }

  public String load(String name) throws IOException {
    if (name.isEmpty()) {
      throw new IOException("empty name");
    }
    return "loaded " + name;
  }

  @PreDestroy
  void destroy() {
    destroyed++;
  }
}
