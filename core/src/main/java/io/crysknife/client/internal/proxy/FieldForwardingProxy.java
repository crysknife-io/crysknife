/*
 * Copyright © 2020 Treblereel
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
package io.crysknife.client.internal.proxy;

import jsinterop.annotations.JsMethod;
import jsinterop.annotations.JsPackage;
import jsinterop.base.Js;
import jsinterop.base.JsPropertyMap;

/**
 * Wraps the proxy of a circular dependency so that its fields are the fields of the bean it
 * delegates to (J2CL only).
 *
 * <p>The proxy is handed out before the bean exists and forwards only method calls. Once
 * {@link #setDelegate(Object)} is called, reading or writing a property that the bean has as its
 * own, that is a field, goes to the bean, through the bean's own interceptors. Methods are still
 * looked up on the proxy, which forwards them in Java.
 *
 * <p>Field access from Java code works only in J2CL: in the JRE the proxy's fields stay empty.
 */
public final class FieldForwardingProxy {

  private final Object proxy;

  private Object delegate;

  public FieldForwardingProxy(Object target) {
    JsPropertyMap<Object> handler = JsPropertyMap.of();
    handler.set("get", (GetFN) (object, key, receiver) -> Js.asPropertyMap(owner(object, key))
        .get(key));
    handler.set("set", (SetFN) (object, key, value) -> {
      Js.asPropertyMap(owner(object, key)).set(key, value);
      return true;
    });
    proxy = new Proxy(target, handler);
  }

  /**
   * The bean, unless the property belongs to the proxy itself: a method of its class, or a field
   * that only the proxy has, such as its reference to the bean. A field the compiler did not
   * initialize is on neither object yet, and goes to the bean, whose interceptors may inject it.
   */
  private Object owner(Object target, String key) {
    if (delegate == null || hasOwn(delegate, key)) {
      return delegate != null ? delegate : target;
    }
    return Js.asPropertyMap(target).has(key) ? target : delegate;
  }

  public void setDelegate(Object delegate) {
    this.delegate = delegate;
  }

  public <T> T getProxy() {
    return Js.uncheckedCast(proxy);
  }

  @JsMethod(namespace = JsPackage.GLOBAL, name = "Object.hasOwn")
  private static native boolean hasOwn(Object object, String key);
}
