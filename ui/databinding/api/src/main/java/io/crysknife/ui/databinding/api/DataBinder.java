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
package io.crysknife.ui.databinding.api;

import java.util.Objects;
import java.util.Set;

import elemental2.dom.HTMLElement;
import io.crysknife.ui.databinding.internal.BindableProxy;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import io.crysknife.ui.databinding.internal.BindingAgent;

/**
 * Two-way data binder that synchronises a Java model object with UI elements.
 *
 * <p>Typical programmatic usage:
 * <pre>{@code
 * DataBinder<User> binder = DataBinder.forType(User.class);
 * binder.bind(nameInput, "name");
 * User user = binder.getModel();
 * user.setName("John"); // nameInput.value is updated automatically
 * }</pre>
 *
 * <p>Declarative usage with {@code @Inject}:
 * <pre>{@code
 * @Inject DataBinder<User> binder;
 * @Bound(property = "name") HTMLInputElement nameInput;
 * }</pre>
 *
 * @param <T> the model type
 * @author Dmitrii Tikhomirov
 */
public class DataBinder<T> {

  private final BindableProxy<T> proxy;
  private final BindingAgent agent;

  private DataBinder(BindableProxy<T> proxy) {
    this.proxy = proxy;
    this.agent = proxy.getBindingAgent();
  }

  @SuppressWarnings("unchecked")
  public static <T> DataBinder<T> forType(Class<T> modelType) {
    BindableProxy<T> proxy = (BindableProxy<T>) BindableProxyRegistry.create(modelType);
    return new DataBinder<>(proxy);
  }

  /**
   * Creates a binder for an existing model instance. A proxy obtained from another binder is
   * unwrapped first. The model's class itself must be {@code @Bindable}: for an instance of a
   * non-bindable subclass, use {@link #forType(Class)} with the bindable superclass and
   * {@link #setModel(Object)}.
   *
   * @throws NullPointerException if {@code model} is {@code null}
   * @throws IllegalArgumentException if no proxy is generated for the model's class
   */
  @SuppressWarnings("unchecked")
  public static <T> DataBinder<T> forModel(T model) {
    T raw = unwrap(Objects.requireNonNull(model, "model must not be null"));
    return new DataBinder<>((BindableProxy<T>) BindableProxyRegistry.wrap(raw));
  }

  @SuppressWarnings("unchecked")
  private static <T> T unwrap(T model) {
    return model instanceof BindableProxy ? ((BindableProxy<T>) model).unwrap() : model;
  }

  @SuppressWarnings("unchecked")
  public T getModel() {
    return (T) proxy;
  }

  public void setModel(T model) {
    setModel(model, StateSync.FROM_MODEL);
  }

  /**
   * Replaces the model behind the binder's proxy. A proxy obtained from another binder is
   * unwrapped first.
   *
   * @throws NullPointerException if {@code model} is {@code null}
   */
  public void setModel(T model, StateSync initialState) {
    proxy.setTarget(unwrap(Objects.requireNonNull(model, "model must not be null")));
    if (initialState == StateSync.FROM_MODEL) {
      agent.updateAllElements();
    } else {
      agent.refreshPathWatchers();
    }
  }

  public DataBinder<T> bind(HTMLElement element, String property) {
    agent.bind(element, property, null);
    return this;
  }

  public DataBinder<T> bind(HTMLElement element, String property, Converter<?, ?> converter) {
    agent.bind(element, property, converter);
    return this;
  }

  /**
   * Binds a component that holds a typed value. The component's value is passed to the model as is,
   * without the default conversions applied to DOM elements.
   */
  public DataBinder<T> bind(HasValue<?> component, String property) {
    agent.bind(component, property, null);
    return this;
  }

  public DataBinder<T> bind(HasValue<?> component, String property, Converter<?, ?> converter) {
    agent.bind(component, property, converter);
    return this;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  public DataBinder<T> bindList(ListComponent<?> component, String property) {
    agent.bindList((ListComponent) component, property);
    return this;
  }

  public DataBinder<T> unbind(String property) {
    agent.unbind(property);
    return this;
  }

  public DataBinder<T> unbind() {
    agent.unbindAll();
    return this;
  }

  public Set<String> getBoundProperties() {
    return agent.getBoundProperties();
  }

  public PropertyChangeUnsubscribeHandle addPropertyChangeHandler(
      PropertyChangeHandler<?> handler) {
    return agent.addPropertyChangeHandler(handler);
  }

  public PropertyChangeUnsubscribeHandle addPropertyChangeHandler(String property,
      PropertyChangeHandler<?> handler) {
    return agent.addPropertyChangeHandler(property, handler);
  }
}
