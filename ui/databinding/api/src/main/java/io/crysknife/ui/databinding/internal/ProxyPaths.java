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

import java.util.function.Consumer;

import io.crysknife.ui.databinding.api.PropertyChangeUnsubscribeHandle;

/**
 * Reads, writes and watches dotted property paths ({@code address.street.name}) directly on
 * proxies, so that no binder or agent of the intermediate beans is involved.
 *
 * @author Dmitrii Tikhomirov
 */
final class ProxyPaths {

  private ProxyPaths() {
  }

  /** Returns the value at {@code path}, or {@code null} if a bean on the path is {@code null}. */
  static Object resolve(BindableProxy<?> proxy, String path) {
    int dot = path.indexOf('.');
    if (dot < 0) {
      return proxy.getPropertyValue(path);
    }
    Object nested = proxy.getPropertyValue(path.substring(0, dot));
    return nested instanceof BindableProxy
        ? resolve((BindableProxy<?>) nested, path.substring(dot + 1))
        : null;
  }

  /** Sets the value at {@code path}; does nothing while a bean on the path is {@code null}. */
  static void set(BindableProxy<?> proxy, String path, Object value) {
    int dot = path.indexOf('.');
    if (dot < 0) {
      proxy.setPropertyValue(path, value);
      return;
    }
    Object nested = proxy.getPropertyValue(path.substring(0, dot));
    if (nested instanceof BindableProxy) {
      set((BindableProxy<?>) nested, path.substring(dot + 1), value);
    }
  }

  /**
   * Calls {@code onChange} with the new value at {@code path} whenever it may have changed: when
   * the last property changes, or when a bean on the path is replaced (the watch then follows the
   * new bean).
   */
  static PropertyChangeUnsubscribeHandle watch(BindableProxy<?> proxy, String path,
      Consumer<Object> onChange) {
    Watch watch = new Watch(proxy, path, onChange);
    return watch::dispose;
  }

  private static final class Watch implements PropertyListener {

    private final BindableProxy<?> proxy;
    private final String path;
    private final String head;
    private final String tail;
    private final Consumer<Object> onChange;
    private PropertyChangeUnsubscribeHandle inner;

    Watch(BindableProxy<?> proxy, String path, Consumer<Object> onChange) {
      int dot = path.indexOf('.');
      this.proxy = proxy;
      this.path = path;
      this.head = dot < 0 ? path : path.substring(0, dot);
      this.tail = dot < 0 ? null : path.substring(dot + 1);
      this.onChange = onChange;
      proxy.addPropertyListener(this);
      subscribeInner();
    }

    @Override
    public void onPropertyChanged(BindableProxy<?> source, String property, Object oldValue,
        Object newValue) {
      if (!head.equals(property)) {
        return;
      }
      if (tail == null) {
        onChange.accept(newValue);
      } else {
        subscribeInner();
        onChange.accept(resolve(proxy, path));
      }
    }

    private void subscribeInner() {
      if (tail == null) {
        return;
      }
      unsubscribeInner();
      Object nested = proxy.getPropertyValue(head);
      if (nested instanceof BindableProxy) {
        inner = watch((BindableProxy<?>) nested, tail, onChange);
      }
    }

    private void unsubscribeInner() {
      if (inner != null) {
        inner.unsubscribe();
        inner = null;
      }
    }

    void dispose() {
      proxy.removePropertyListener(this);
      unsubscribeInner();
    }
  }
}
