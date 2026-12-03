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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;

import elemental2.dom.EventListener;
import elemental2.dom.HTMLElement;
import io.crysknife.ui.databinding.api.Converter;
import io.crysknife.ui.databinding.api.HasValue;
import io.crysknife.ui.databinding.api.ListComponent;
import io.crysknife.ui.databinding.api.PropertyChangeEvent;
import io.crysknife.ui.databinding.api.PropertyChangeHandler;
import io.crysknife.ui.databinding.api.PropertyChangeUnsubscribeHandle;
import io.crysknife.ui.databinding.api.StateSync;

/**
 * Manages all bindings for a single model proxy. Responsible for:
 * <ul>
 *   <li>Maintaining the map of property → bound elements</li>
 *   <li>Listening for DOM events and propagating UI → model changes</li>
 *   <li>Pushing model → UI changes when properties are set via the proxy</li>
 *   <li>Firing {@link PropertyChangeHandler}s on property changes</li>
 *   <li>Supporting dot-notation of any depth for nested {@code @Bindable} bean properties</li>
 * </ul>
 *
 * @author Dmitrii Tikhomirov
 */
public class BindingAgent {

  private final BindableProxy<?> proxy;
  private final BiConsumer<String, Object> propertySetter;
  private final Map<String, List<Binding>> bindings = new HashMap<>();
  private final Map<String, PathWatcher> pathWatchers = new HashMap<>();
  private final List<HandlerRegistration> globalHandlers = new ArrayList<>();
  private final Map<String, List<HandlerRegistration>> propertyHandlers = new HashMap<>();
  private final Map<String, List<HandlerRegistration>> internalHandlers = new HashMap<>();
  private final Map<String, ListComponent<?>> listBindings = new HashMap<>();

  /** The binding whose element is currently pushing its value into the model, if any. */
  private boolean paused;
  private Binding activeSource;
  /** The model value {@link #activeSource} produced; the source is refreshed only if it differs. */
  private Object activeSourceValue;

  /**
   * @param proxy the bindable proxy this agent is attached to
   * @param propertySetter a function that sets a property value on the proxy by name — generated
   *     code provides a dispatch that calls the correct setter method
   */
  public BindingAgent(BindableProxy<?> proxy, BiConsumer<String, Object> propertySetter) {
    this.proxy = proxy;
    this.propertySetter = propertySetter;
  }

  public void bind(HTMLElement element, String property, Converter<?, ?> converter) {
    bind(element, property, converter, ElementAccessors.forElement(element));
  }

  /**
   * Binds an element; with {@code onKeyUp == false}, text inputs and text areas update the model on
   * {@code change} (when the user commits the value) instead of on every keystroke.
   */
  public void bind(HTMLElement element, String property, Converter<?, ?> converter,
      boolean onKeyUp) {
    ElementAccessor accessor = ElementAccessors.forElement(element);
    bind(element, property, converter,
        onKeyUp ? accessor : ElementAccessors.updateOnChange(accessor));
  }

  /**
   * Binds an element using an explicit accessor. If {@code converter} is {@code null}, a default
   * converter matching the property type is used (see {@link DefaultConverters}).
   */
  public void bind(HTMLElement element, String property, Converter<?, ?> converter,
      ElementAccessor accessor) {
    Converter<?, ?> effective = converter;
    if (effective == null) {
      effective = proxy.getDefaultConverter(property);
    }
    if (effective == null) {
      effective = DefaultConverters.forType(proxy.getPropertyType(property));
    }
    addBinding(element, property, effective, accessor);
  }

  /**
   * Binds a {@link HasValue} component. Unlike elements, components get no default converter: their
   * value is typed, so it is passed to the model as is unless {@code converter} is given.
   */
  public void bind(HasValue<?> component, String property, Converter<?, ?> converter) {
    Objects.requireNonNull(component, "component must not be null");
    addBinding(null, property, converter, new HasValueAccessor(component));
  }

  private void addBinding(HTMLElement element, String property, Converter<?, ?> effective,
      ElementAccessor accessor) {
    Binding binding = new Binding(element, property, accessor, effective);
    bindings.computeIfAbsent(property, k -> new ArrayList<>()).add(binding);

    watchPathIfNested(property);

    binding.updateElement(resolvePropertyValue(property));

    EventListener listener = evt -> onElementChanged(binding);
    binding.setDomListener(listener);
    accessor.addChangeListener(element, listener);
  }

  /**
   * Binds a {@link ListComponent} to a {@code List} property. Dot-notation paths of any depth are
   * supported; the component is re-rendered when the list is mutated or replaced, or when a bean
   * on the path is replaced, and is cleared while the path resolves to {@code null}.
   */
  public void bindList(ListComponent<?> component, String property) {
    listBindings.put(property, component);
    watchPathIfNested(property);
    updateListComponent(property);
  }

  /**
   * Removes the element and list bindings of {@code property} and the handlers registered for it.
   * Handlers registered without a property are kept.
   */
  public void unbind(String property) {
    List<Binding> removed = bindings.remove(property);
    if (removed != null) {
      for (Binding b : removed) {
        removeDomListener(b);
      }
    }
    PathWatcher watcher = pathWatchers.remove(property);
    if (watcher != null) {
      watcher.dispose();
    }
    listBindings.remove(property);
    propertyHandlers.remove(property);
  }

  public void unbindAll() {
    for (List<Binding> list : bindings.values()) {
      for (Binding b : list) {
        removeDomListener(b);
      }
    }
    bindings.clear();

    for (PathWatcher watcher : pathWatchers.values()) {
      watcher.dispose();
    }
    pathWatchers.clear();

    listBindings.clear();

    globalHandlers.clear();
    propertyHandlers.clear();
  }

  /**
   * Returns a read-only snapshot of the properties bound to elements or list components.
   */
  public Set<String> getBoundProperties() {
    Set<String> bound = new HashSet<>(bindings.keySet());
    bound.addAll(listBindings.keySet());
    return Collections.unmodifiableSet(bound);
  }

  /**
   * Pushes the current model state into every bound element and re-attaches nested path listeners.
   * Called after the proxy target has been replaced.
   */
  public void updateAllElements() {
    refreshPathWatchers();
    if (paused) {
      return;
    }

    for (Map.Entry<String, List<Binding>> entry : bindings.entrySet()) {
      Object value = resolvePropertyValue(entry.getKey());
      for (Binding b : entry.getValue()) {
        b.updateElement(value);
      }
    }

    for (String property : listBindings.keySet()) {
      updateListComponent(property);
    }
  }

  /**
   * Re-attaches nested path listeners to the beans currently reachable from the proxy, without
   * touching bound elements. Must be called whenever the proxy target is replaced.
   */
  /**
   * Copies the value of every two-way element into the model, as if the user had just entered it.
   * Elements without a value (unchecked radio buttons) and invalid input are skipped.
   */
  public void updateModelFromElements() {
    refreshPathWatchers();
    if (paused) {
      return;
    }
    for (List<Binding> bound : new ArrayList<>(bindings.values())) {
      for (Binding binding : new ArrayList<>(bound)) {
        if (binding.getAccessor().readsUserInput()
            && binding.getAccessor().hasValue(binding.getElement())) {
          onElementChanged(binding);
        }
      }
    }
  }

  /**
   * Stops synchronising the model and the UI: model changes do not reach the elements or the
   * property change handlers, and user input does not reach the model, until {@link #resume}.
   */
  public void pause() {
    paused = true;
  }

  /**
   * Resumes synchronisation. Changes made while paused are not replayed as events; instead the
   * model and the UI are brought in line once, in the given direction.
   */
  public void resume(StateSync direction) {
    paused = false;
    if (direction == StateSync.FROM_UI) {
      updateModelFromElements();
    } else {
      updateAllElements();
    }
  }

  public boolean isPaused() {
    return paused;
  }

  public void refreshPathWatchers() {
    for (PathWatcher watcher : pathWatchers.values()) {
      watcher.refresh();
    }
  }

  public void onPropertyChanged(Object source, String property, Object oldValue, Object newValue) {
    updateBindings(property, newValue);
    updateListComponent(property);
    fireHandlers(property, oldValue, newValue);
  }

  public PropertyChangeUnsubscribeHandle addPropertyChangeHandler(
      PropertyChangeHandler<?> handler) {
    HandlerRegistration reg = new HandlerRegistration(handler);
    globalHandlers.add(reg);
    return () -> globalHandlers.remove(reg);
  }

  public PropertyChangeUnsubscribeHandle addPropertyChangeHandler(String property,
      PropertyChangeHandler<?> handler) {
    return addHandler(propertyHandlers, property, handler);
  }

  public void onCollectionChanged(String propertyName) {
    Object currentValue = proxy.getPropertyValue(propertyName);
    onPropertyChanged(proxy, propertyName, currentValue, currentValue);
  }

  /**
   * Watches a (possibly dotted) property path. The callback receives the previous and the new value
   * of the path whenever the leaf property or any intermediate bean on the path changes. Used by a
   * parent agent to follow paths that go through this agent's model.
   */
  PropertyChangeUnsubscribeHandle watch(String path, BiConsumer<Object, Object> callback) {
    if (path.indexOf('.') < 0) {
      return addHandler(internalHandlers, path,
          event -> callback.accept(event.getOldValue(), event.getNewValue()));
    }
    PathWatcher watcher = new PathWatcher(path, callback);
    return watcher::dispose;
  }

  Object resolvePropertyValue(String property) {
    int dot = property.indexOf('.');
    if (dot < 0) {
      return proxy.getPropertyValue(property);
    }
    Object nested = proxy.getPropertyValue(property.substring(0, dot));
    if (nested instanceof BindableProxy) {
      return ((BindableProxy<?>) nested).getBindingAgent()
          .resolvePropertyValue(property.substring(dot + 1));
    }
    return null;
  }

  void setModelProperty(String property, Object value) {
    int dot = property.indexOf('.');
    if (dot < 0) {
      propertySetter.accept(property, value);
      return;
    }
    Object nested = proxy.getPropertyValue(property.substring(0, dot));
    if (nested instanceof BindableProxy) {
      ((BindableProxy<?>) nested).getBindingAgent()
          .setModelProperty(property.substring(dot + 1), value);
    }
  }

  private void watchPathIfNested(String path) {
    if (path.indexOf('.') >= 0 && !pathWatchers.containsKey(path)) {
      pathWatchers.put(path,
          new PathWatcher(path, (oldValue, newValue) -> onPathChanged(path, oldValue, newValue)));
    }
  }

  private void onElementChanged(Binding binding) {
    if (activeSource != null || paused) {
      return;
    }
    Object uiValue;
    try {
      uiValue = binding.readElement();
    } catch (IllegalArgumentException invalidInput) {
      // e.g. NumberFormatException: keep the model unchanged until the input becomes valid
      return;
    }
    activeSource = binding;
    activeSourceValue = uiValue;
    try {
      setModelProperty(binding.getProperty(), uiValue);
    } finally {
      activeSource = null;
      activeSourceValue = null;
    }
  }

  private void onPathChanged(String path, Object oldValue, Object newValue) {
    updateBindings(path, newValue);
    updateListComponent(path);
    fireHandlers(path, oldValue, newValue);
  }

  /**
   * Updates every element bound to {@code property}. The element the change came from is skipped
   * while the value is the one it produced (so typing is not disturbed), but is refreshed when a
   * handler replaced it (e.g. normalisation).
   */
  private void updateBindings(String property, Object value) {
    if (paused) {
      return;
    }
    List<Binding> bound = bindings.get(property);
    if (bound != null) {
      for (Binding b : new ArrayList<>(bound)) {
        if (b != activeSource || !Objects.equals(value, activeSourceValue)) {
          b.updateElement(value);
        }
      }
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private void updateListComponent(String property) {
    if (paused) {
      return;
    }
    ListComponent component = listBindings.get(property);
    if (component != null) {
      Object value = resolvePropertyValue(property);
      if (value instanceof List) {
        component.setItems((List) value);
      } else if (value == null) {
        component.setItems(null);
      }
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private void fireHandlers(String property, Object oldValue, Object newValue) {
    PropertyChangeEvent event = new PropertyChangeEvent(proxy, property, oldValue, newValue);

    // Copies: a handler may unsubscribe itself (or others) while the event is dispatched.
    // internal handlers keep nested path watchers attached, also while paused
    notifyAll(internalHandlers.get(property), event);
    if (paused) {
      return;
    }
    notifyAll(globalHandlers, event);
    notifyAll(propertyHandlers.get(property), event);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void notifyAll(List<HandlerRegistration> registrations,
      PropertyChangeEvent event) {
    if (registrations == null || registrations.isEmpty()) {
      return;
    }
    for (HandlerRegistration reg : new ArrayList<>(registrations)) {
      ((PropertyChangeHandler) reg.handler).onPropertyChange(event);
    }
  }

  private static PropertyChangeUnsubscribeHandle addHandler(
      Map<String, List<HandlerRegistration>> handlers, String property,
      PropertyChangeHandler<?> handler) {
    HandlerRegistration reg = new HandlerRegistration(handler);
    handlers.computeIfAbsent(property, k -> new ArrayList<>()).add(reg);
    return () -> {
      List<HandlerRegistration> list = handlers.get(property);
      if (list != null) {
        list.remove(reg);
        if (list.isEmpty()) {
          handlers.remove(property);
        }
      }
    };
  }

  private void removeDomListener(Binding binding) {
    EventListener listener = binding.getDomListener();
    if (listener != null) {
      binding.getAccessor().removeChangeListener(binding.getElement(), listener);
    }
  }

  private static class HandlerRegistration {
    final PropertyChangeHandler<?> handler;

    HandlerRegistration(PropertyChangeHandler<?> handler) {
      this.handler = handler;
    }
  }

  /**
   * Follows a dotted path {@code head.tail}: listens for changes of {@code head} on this agent and,
   * recursively, for changes of {@code tail} on the agent of the bean currently stored in
   * {@code head}. Re-subscribes whenever the intermediate bean is replaced.
   */
  private final class PathWatcher {
    private final String path;
    private final String head;
    private final String tail;
    private final BiConsumer<Object, Object> callback;
    private final PropertyChangeUnsubscribeHandle headHandle;
    private PropertyChangeUnsubscribeHandle innerHandle;
    private Object lastValue;

    PathWatcher(String path, BiConsumer<Object, Object> callback) {
      int dot = path.indexOf('.');
      this.path = path;
      this.head = path.substring(0, dot);
      this.tail = path.substring(dot + 1);
      this.callback = callback;
      this.headHandle = addHandler(internalHandlers, head, event -> {
        subscribeInner();
        changed(resolvePropertyValue(this.path));
      });
      subscribeInner();
      this.lastValue = resolvePropertyValue(path);
    }

    /** Re-attaches to the current intermediate bean without notifying (target replaced). */
    void refresh() {
      subscribeInner();
      lastValue = resolvePropertyValue(path);
    }

    void dispose() {
      headHandle.unsubscribe();
      unsubscribeInner();
    }

    private void subscribeInner() {
      unsubscribeInner();
      Object nested = proxy.getPropertyValue(head);
      if (nested instanceof BindableProxy) {
        innerHandle = ((BindableProxy<?>) nested).getBindingAgent()
            .watch(tail, (oldValue, newValue) -> changed(newValue));
      }
    }

    private void unsubscribeInner() {
      if (innerHandle != null) {
        innerHandle.unsubscribe();
        innerHandle = null;
      }
    }

    private void changed(Object newValue) {
      Object oldValue = lastValue;
      lastValue = newValue;
      callback.accept(oldValue, newValue);
    }
  }
}
