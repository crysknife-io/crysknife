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
package io.crysknife.client.internal.gwt2;

import java.util.function.Supplier;

import io.crysknife.client.InstanceFactory;
import io.crysknife.client.internal.BeanFactory;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings({"rawtypes", "unchecked"})
public class Gwt2OnFieldAccessedTest {

  /** Stands for a bean instance whose field the generated JSNI accessors read and write. */
  private static final class Holder {
    private Object field;
  }

  @Test
  public void injectsOnFirstReadOnly() {
    Holder holder = new Holder();
    BeanFactory beanFactory = mock(BeanFactory.class);
    InstanceFactory instanceFactory = mock(InstanceFactory.class);
    when(beanFactory.addDependencyField(any(), any())).thenReturn("dep");
    Supplier<InstanceFactory> supplier = mock(Supplier.class);
    when(supplier.get()).thenReturn(instanceFactory);

    Gwt2OnFieldAccessed onFieldAccessed = new Gwt2OnFieldAccessed(beanFactory, holder, supplier,
        t -> ((Holder) t).field, (t, v) -> ((Holder) t).field = v);

    assertEquals("dep", onFieldAccessed.apply(holder, "ignored"));
    assertEquals("dep", onFieldAccessed.apply(holder, "ignored"));
    verify(supplier, times(1)).get();
    verify(beanFactory, times(1)).addDependencyField(holder, instanceFactory);
  }

  @Test
  public void keepsAValueAlreadySet() {
    Holder holder = new Holder();
    holder.field = "x";
    BeanFactory beanFactory = mock(BeanFactory.class);
    Supplier<InstanceFactory> supplier = mock(Supplier.class);

    Gwt2OnFieldAccessed onFieldAccessed = new Gwt2OnFieldAccessed(beanFactory, holder, supplier,
        t -> ((Holder) t).field, (t, v) -> ((Holder) t).field = v);

    assertEquals("x", onFieldAccessed.apply(holder, "ignored"));
    verify(beanFactory, never()).addDependencyField(any(), any());
  }
}
