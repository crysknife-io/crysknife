/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.crysknife.generator.api;

import java.util.Comparator;

/** Shared ordering for generator discovery, selection and execution. */
public final class GeneratorOrder {

  public static final Comparator<Class<?>> TYPE_COMPARATOR = Comparator
      .comparingInt((Class<?> type) -> type.getAnnotation(Generator.class).priority())
      .thenComparing(Class::getName);

  public static final Comparator<IOCGenerator<?>> COMPARATOR =
      Comparator.comparing(IOCGenerator::getClass, TYPE_COMPARATOR);

  private GeneratorOrder() {}
}
