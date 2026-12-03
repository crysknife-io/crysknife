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
package io.crysknife.ui.databinding.internal;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * A wrapper around a {@link Set} that notifies the owning {@link BindingAgent} whenever the set is
 * mutated. Mutations that leave the set unchanged notify nothing.
 *
 * @param <E> element type
 * @author Dmitrii Tikhomirov
 */
public class ObservableSet<E> extends ObservableCollection<E> implements Set<E> {

  public ObservableSet(Set<E> delegate, String propertyName, Consumer<String> changeNotifier) {
    super(delegate, propertyName, changeNotifier);
  }

  public ObservableSet(Set<E> delegate, String propertyName, Consumer<String> changeNotifier,
      UnaryOperator<Object> elementProxies) {
    super(delegate, propertyName, changeNotifier, elementProxies);
  }

  @Override
  public Set<E> unwrap() {
    return (Set<E>) super.unwrap();
  }

  @Override
  public boolean equals(Object o) {
    return unwrap().equals(o);
  }

  @Override
  public int hashCode() {
    return unwrap().hashCode();
  }
}
