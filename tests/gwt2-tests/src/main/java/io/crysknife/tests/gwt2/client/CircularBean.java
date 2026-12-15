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
package io.crysknife.tests.gwt2.client;

import jakarta.enterprise.context.ApplicationScoped;

import io.crysknife.annotation.CircularDependency;
import io.crysknife.tests.gwt2.client.Beans.HasDefault;

/**
 * Its proxy overrides generic default methods. A top-level class: a nested one gets a proxy named
 * {@code ProxyBeans.CircularBean}, which does not compile on any platform.
 */
@CircularDependency
@ApplicationScoped
public class CircularBean implements HasDefault<String> {
}
