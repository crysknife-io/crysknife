/*
 * Copyright (C) 2021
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

import java.lang.annotation.Annotation;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Predicate;

import jakarta.enterprise.context.Dependent;

import io.crysknife.client.BeanManager;
import io.crysknife.client.InstanceFactory;
import io.crysknife.client.ManagedInstance;
import io.crysknife.client.SyncBeanDef;
import io.crysknife.client.internal.weak.WeakMap;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 9/25/21
 */
public abstract class BeanFactory<T> implements InstanceFactory<T> {

  protected AbstractBeanManager beanManager;

  protected SyncBeanDef<T> beanDef;

  protected T instance;
  private T incompleteInstance;
  private boolean initialized = false;

  /**
   * The {@code @Dependent} dependencies of each instance, destroyed with it. Weak in the instance,
   * like the bean manager's pool: an instance that is never destroyed is not kept alive here.
   */
  private final WeakMap<T, Set<Object>> dependentBeans = new WeakMap<>();

  protected BeanFactory(BeanManager beanManager) {
    this.beanManager = (AbstractBeanManager) beanManager;
  }

  public T getIncompleteInstance() {
    return incompleteInstance;
  }

  protected void setIncompleteInstance(final T instance) {
    incompleteInstance = instance;
  }

  public abstract T getInstance();

  public void initInstance(T instance) {
    if (beanDef.getScope().equals(Dependent.class) || !initialized) {
      doInitInstance(instance);
      initialized = true;
    }
  }

  protected void doInitInstance(T instance) {

  }

  protected T createInstance() {
    throw new UnsupportedOperationException(
        "The factory, " + getClass().getSimpleName() + ", only supports contextual instances.");
  }

  protected T createInstanceInternal() {
    T instance = createInstance();
    return addBeanInstanceToPool(instance, this);
  }

  public T createContextualInstance(final Class<?>[] typeArgs, final Annotation[] qualifiers) {
    throw new UnsupportedOperationException(
        "The factory, " + getClass().getSimpleName() + ", does not support contextual instances.");
  }

  protected void onDestroy(T instance) {

  }

  /**
   * The instance that {@code ref}, the object the bean manager handed out, stands for: the one the
   * factory initialized and destroys.
   */
  protected T destroyTarget(T ref) {
    return ref;
  }

  void onDestroyInternal(T ref) {
    T instance = destroyTarget(ref);
    onDestroy(instance);
    Set<Object> deps = dependentBeans.get(instance);
    dependentBeans.delete(instance);
    if (deps != null) {
      for (Object dependentBean : deps) {
        beanManager.destroyBean(dependentBean);
      }
    }
    this.instance = null;
    this.initialized = false;
  }

  private T addBeanInstanceToPool(T instance, BeanFactory<T> factory) {
    return beanManager.addBeanInstanceToPool(instance, factory);
  }

  private final Predicate<InstanceFactory> isDependent = factory -> {
    if (factory instanceof SyncBeanDef) {
      SyncBeanDef<?> beanDef = (SyncBeanDef<?>) factory;
      return beanDef.getFactory().isPresent() && beanDef.getScope().equals(Dependent.class);
    }
    return false;
  };

  public <D> D addDependencyConstructor(InstanceFactory<D> factory, Set<Object> deps) {
    D instance = factory.getInstance();
    if (isDependent.test(factory)) {
      deps.add(instance);
    } else if (instance instanceof ManagedInstance) {
      deps.add(instance);
    }
    return instance;
  }

  public void addDependencyConstructor(T instance, Set<Object> deps) {
    if (!deps.isEmpty()) {
      dependenciesOf(instance).addAll(deps);
    }
  }

  public <D> D addDependencyField(T instance, InstanceFactory<D> factory) {
    D depInstance = factory.getInstance();
    if (isDependent.test(factory) || depInstance instanceof ManagedInstance) {
      dependenciesOf(instance).add(depInstance);
    }
    return depInstance;
  }


  private Set<Object> dependenciesOf(T instance) {
    Set<Object> deps = dependentBeans.get(instance);
    if (deps == null) {
      deps = Collections.newSetFromMap(new IdentityHashMap<>());
      dependentBeans.set(instance, deps);
    }
    return deps;
  }
}
