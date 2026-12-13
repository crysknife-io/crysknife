/*
 * Copyright © 2026 Treblereel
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
package io.crysknife.definition;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeMirror;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A method definition is looked up by its method, not by the method's type: two methods of one
 * class can have the same type, and under Turbine their type mirrors are equal.
 */
public class MethodDefinitionFactoryTest {

  private final MethodDefinitionFactory factory = new MethodDefinitionFactory(null, null);

  @Test
  public void methodsWithTheSameTypeGetTheirOwnDefinitions() {
    BeanDefinition bean = new BeanDefinition(mock(TypeMirror.class));
    // one type mirror for both methods, as Turbine's structurally equal (MutationRecord)void
    ExecutableType sharedType = mock(ExecutableType.class);
    ExecutableElement onAttach = method(sharedType);
    ExecutableElement onDetach = method(sharedType);

    MethodDefinition attach = factory.getOrCreate(bean, onAttach);
    MethodDefinition detach = factory.getOrCreate(bean, onDetach);

    assertNotSame(attach, detach);
    assertSame(onAttach, attach.getExecutableElement());
    assertSame(onDetach, detach.getExecutableElement());
    assertEquals(2, bean.getMethods().size());
  }

  @Test
  public void theSameMethodReusesItsDefinition() {
    BeanDefinition bean = new BeanDefinition(mock(TypeMirror.class));
    ExecutableElement onAttach = method(mock(ExecutableType.class));

    MethodDefinition first = factory.getOrCreate(bean, onAttach);
    MethodDefinition second = factory.getOrCreate(bean, onAttach);

    assertSame(first, second);
    assertEquals(1, bean.getMethods().size());
  }

  @Test
  public void anExistingDefinitionIsFound() {
    BeanDefinition bean = new BeanDefinition(mock(TypeMirror.class));
    ExecutableElement onAttach = method(mock(ExecutableType.class));
    MethodDefinition existing = factory.of(bean, onAttach);

    assertSame(existing, factory.getOrCreate(bean, onAttach));
    assertEquals(1, bean.getMethods().size());
  }

  private static ExecutableElement method(ExecutableType type) {
    ExecutableElement method = mock(ExecutableElement.class);
    when(method.asType()).thenReturn(type);
    return method;
  }
}
