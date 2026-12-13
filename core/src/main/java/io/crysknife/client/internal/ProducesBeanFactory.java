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

package io.crysknife.client.internal;

import java.util.function.Consumer;
import java.util.function.Supplier;

import jakarta.enterprise.context.Dependent;

import io.crysknife.client.BeanManager;

/**
 * Creates the instances of a producer method. If the producer has a disposer method
 * ({@code @Disposes}), each instance is registered with the bean manager, so that destroying it
 * (with its owner, by {@link BeanManager#destroyBean(Object)} or a {@code ManagedInstance}) calls
 * the disposer once.
 *
 * @author Dmitrii Tikhomirov Created by treblereel 9/29/21
 */
public class ProducesBeanFactory<T> extends BeanFactory<T> {

  private final Supplier<T> producer;

  private final Consumer<T> disposer;

  public ProducesBeanFactory(BeanManager beanManager, Supplier<T> producer) {
    this(beanManager, producer, null);
  }

  public ProducesBeanFactory(BeanManager beanManager, Supplier<T> producer,
      Consumer<T> disposer) {
    super(beanManager);
    this.producer = producer;
    this.disposer = disposer;
  }

  @Override()
  public T createInstance() {
    this.instance = produce();
    return instance;
  }

  @Override()
  public T getInstance() {
    if (beanDef.getScope().equals(Dependent.class)) {
      return produce();
    } else {
      if (instance == null) {
        instance = produce();
      }
      return instance;
    }
  }

  private T produce() {
    T produced = producer.get();
    if (disposer != null && produced != null) {
      beanManager.addBeanInstanceToPool(produced, this);
    }
    return produced;
  }

  @Override
  protected void onDestroy(T instance) {
    if (disposer != null) {
      disposer.accept(instance);
    }
  }

  @Override
  public void initInstance(T instance) {

  }

  @Override
  protected void doInitInstance(T instance) {

  }
}
