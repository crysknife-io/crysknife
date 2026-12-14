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

import elemental2.core.Function;
import jsinterop.annotations.JsFunction;
import jsinterop.base.Js;
import jsinterop.base.JsPropertyMap;

/**
 * Bridges methods of a circular dependency proxy that J2CL leaves to an inherited default method.
 *
 * <p>When a bean inherits a default method of a generic interface, such as {@code getElement()} of
 * {@code IsElement<HTMLDivElement>}, J2CL gives the bean one JS method per signature, both calling
 * the default method. The proxy overrides only the signature with the type argument, so a call
 * through the erased signature would still run the default method on the proxy. This class makes
 * that call go to the delegate instead.
 */
public final class ProxyBridge {

  private ProxyBridge() {}

  /**
   * Makes the method {@code name} of {@code proxy} call the method of that name of
   * {@code delegate}, through the delegate's interceptors. The delegate's method is looked up on
   * each call, so interceptors added to the delegate later are used too.
   *
   * @param name the J2CL name of the method, as renamed by the compiler
   */
  public static void forward(Object proxy, Object delegate, String name) {
    JsPropertyMap<Object> target = Js.asPropertyMap(delegate);
    Js.asPropertyMap(proxy).set(name, (Forwarder) args -> {
      Object[] callArgs = new Object[args.length + 1];
      callArgs[0] = delegate;
      System.arraycopy(args, 0, callArgs, 1, args.length);
      Function method = Js.uncheckedCast(target.get(name));
      return method.call(callArgs);
    });
  }

  @JsFunction
  private interface Forwarder {
    Object call(Object... args);
  }
}
