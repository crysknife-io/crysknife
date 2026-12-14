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

package io.crysknife.generator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.Definition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.definition.MethodDefinition;
import io.crysknife.definition.MethodDefinitionFactory;
import io.crysknife.definition.VariableDefinition;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.GenerationContext;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.platform.AbstractBeanFactoryWriter;
import io.crysknife.platform.j2cl.J2clPlatform;
import io.crysknife.task.FireAfterTask;
import io.crysknife.task.FireBeforeTask;
import io.crysknife.task.InitAndRegisterGeneratorsTask;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ClassInfoList;
import io.github.classgraph.ScanResult;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class GeneratorOrderingTest {

  private static final List<String> ORDER = List.of("Early", "Alpha", "Zulu", "Late");

  private IOCContext context;
  private Elements elements;
  private Types types;
  private ScanResult scanResult;

  @Before
  public void setUp() {
    GenerationContext generationContext = mock(GenerationContext.class);
    ProcessingEnvironment environment = mock(ProcessingEnvironment.class);
    elements = mock(Elements.class);
    types = mock(Types.class);
    scanResult = mock(ScanResult.class);
    when(environment.getElementUtils()).thenReturn(elements);
    when(environment.getTypeUtils()).thenReturn(types);
    when(generationContext.getProcessingEnvironment()).thenReturn(environment);
    when(generationContext.getElements()).thenReturn(elements);
    when(generationContext.getTypes()).thenReturn(types);
    when(generationContext.getPlatform()).thenReturn(new J2clPlatform());
    when(generationContext.getScanResult()).thenReturn(scanResult);
    context = new IOCContext(generationContext);
  }

  @Test
  public void testRegistrationOrderDoesNotDependOnDiscoveryOrder() throws Exception {
    for (int seed = 0; seed < 12; seed++) {
      List<Class<?>> classes = new ArrayList<>(List.of(Late.class, Zulu.class, Alpha.class,
          Early.class));
      Collections.shuffle(classes, new Random(seed));
      ClassInfoList discovered = new ClassInfoList();
      for (Class<?> type : classes) {
        ClassInfo info = mock(ClassInfo.class);
        when(info.getName()).thenReturn(type.getName());
        discovered.add(info);
        when(elements.getTypeElement(type.getName())).thenReturn(mock(TypeElement.class));
      }
      when(scanResult.getClassesWithAnnotation(Generator.class.getCanonicalName()))
          .thenReturn(discovered);
      context.getBuildIn().clear();

      new InitAndRegisterGeneratorsTask(context, TreeLogger.NULL).execute();

      assertEquals(List.of("construct:Early", "register:Early", "construct:Alpha",
          "register:Alpha", "construct:Zulu", "register:Zulu", "construct:Late",
          "register:Late"), context.getBuildIn());
    }
  }

  @Test
  public void testLookupSelectsLowestPriorityRegardlessOfRegistrationOrder() {
    for (int seed = 0; seed < 12; seed++) {
      context.getGenerators().clear();
      List<IOCGenerator<Definition>> generators = generators(seed);
      generators.forEach(IOCGenerator::register);

      IOCGenerator<?> expected = generators.stream().filter(g -> g instanceof Early)
          .findFirst().get();
      assertSame(expected, context.getGenerator(First.class.getCanonicalName(), null,
          WiringElementType.BEAN).get());
    }
  }

  @Test
  public void testLookupBreaksPriorityTiesByClassName() {
    Zulu<Definition> zulu = new Zulu<>(TreeLogger.NULL, context);
    Alpha<Definition> alpha = new Alpha<>(TreeLogger.NULL, context);
    zulu.register();
    alpha.register();

    assertSame(alpha, context.getGenerator(First.class.getCanonicalName(), null,
        WiringElementType.BEAN).get());
  }

  @Test
  public void testExactTypeRegistrationSelectsLowestPriority() {
    assertExactTypeSelection(false);
  }

  @Test
  public void testClassRegistrationSelectsLowestPriority() {
    assertExactTypeSelection(true);
  }

  private void assertExactTypeSelection(boolean registerClass) {
    TypeElement type = mock(TypeElement.class);
    TypeMirror mirror = mock(TypeMirror.class);
    when(type.asType()).thenReturn(mirror);
    when(types.erasure(mirror)).thenReturn(mirror);
    when(elements.getTypeElement(String.class.getCanonicalName())).thenReturn(type);

    for (int seed = 0; seed < 12; seed++) {
      context.getGenerators().clear();
      BeanDefinition bean = new BeanDefinition(mirror);
      context.getBeans().put(mirror, bean);
      List<IOCGenerator<BeanDefinition>> generators = generators(seed);
      for (IOCGenerator<BeanDefinition> generator : generators) {
        if (registerClass) {
          context.register(First.class, String.class, WiringElementType.BEAN, generator);
        } else {
          context.register(First.class, type, WiringElementType.BEAN, generator);
        }
      }

      IOCGenerator<?> expected = generators.stream().filter(g -> g instanceof Early)
          .findFirst().get();
      assertSame(expected, bean.getIocGenerator().get());
      assertSame(expected, context.getGenerator(First.class.getCanonicalName(), type,
          WiringElementType.BEAN).get());
    }
  }

  @Test
  public void testBeforeRunsOncePerGeneratorInOrder() throws Exception {
    for (int seed = 0; seed < 12; seed++) {
      registerForTwoAnnotations(seed);

      new FireBeforeTask(context, TreeLogger.NULL).execute();

      assertEquals(ORDER, context.getBuildIn());
    }
  }

  @Test
  public void testAfterRunsOncePerGeneratorInOrder() throws Exception {
    for (int seed = 0; seed < 12; seed++) {
      registerForTwoAnnotations(seed);

      new FireAfterTask(context, TreeLogger.NULL).execute();

      assertEquals(ORDER, context.getBuildIn());
    }
  }

  @Test
  public void testClassDecoratorsUsePriorityThenClassName() {
    DecoratorWriter owner = new DecoratorWriter(context);
    BeanDefinition bean = new BeanDefinition(mock(TypeMirror.class));
    for (int seed = 0; seed < 12; seed++) {
      bean.getDecorators().clear();
      bean.getDecorators().addAll(this.<BeanDefinition>generators(seed));
      ClassMetaInfo metadata = new ClassMetaInfo();

      owner.classDecorators(bean, metadata);

      assertEquals(ORDER, metadata.getDoInitInstance());
    }
  }

  @Test
  public void testMethodDecoratorsUsePriorityThenClassName() {
    DecoratorWriter owner = new DecoratorWriter(context);
    BeanDefinition bean = new BeanDefinition(mock(TypeMirror.class));
    MethodDefinition method = new MethodDefinitionFactory(context, TreeLogger.NULL)
        .of(bean, mock(ExecutableElement.class));
    for (int seed = 0; seed < 12; seed++) {
      method.getDecorators().clear();
      method.getDecorators().addAll(this.<MethodDefinition>generators(seed));
      ClassMetaInfo metadata = new ClassMetaInfo();

      owner.methodDecorators(bean, metadata);

      assertEquals(ORDER, metadata.getDoInitInstance());
    }
  }

  @Test
  public void testInjectedFieldDecoratorsUsePriorityThenClassName() {
    BeanDefinition bean = new BeanDefinition(mock(TypeMirror.class));
    InjectableVariableDefinition field =
        new InjectableVariableDefinition(bean, mock(VariableElement.class));
    bean.getFields().add(field);
    assertFieldDecoratorOrder(bean, field);
  }

  @Test
  public void testNonInjectedFieldDecoratorsUsePriorityThenClassName() {
    BeanDefinition bean = new BeanDefinition(mock(TypeMirror.class));
    VariableDefinition field = new VariableDefinition(bean, mock(VariableElement.class));
    bean.getDecoratedFields().add(field);
    assertFieldDecoratorOrder(bean, field);
  }

  private void assertFieldDecoratorOrder(BeanDefinition bean, VariableDefinition field) {
    DecoratorWriter owner = new DecoratorWriter(context);
    for (int seed = 0; seed < 12; seed++) {
      field.getDecorators().clear();
      field.getDecorators().addAll(this.<VariableDefinition>generators(seed));
      ClassMetaInfo metadata = new ClassMetaInfo();

      owner.fieldDecorators(bean, metadata);

      assertEquals(ORDER, metadata.getDoInitInstance());
    }
  }

  /** Calls the decorators the way every platform's factory writer does. */
  private static final class DecoratorWriter extends AbstractBeanFactoryWriter {

    private DecoratorWriter(IOCContext iocContext) {
      super(iocContext);
    }

    @Override
    protected void platformData(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo,
        Map<String, Object> root) {}

    @Override
    protected void classDecorators(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo) {
      super.classDecorators(beanDefinition, classMetaInfo);
    }

    @Override
    protected void methodDecorators(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo) {
      super.methodDecorators(beanDefinition, classMetaInfo);
    }

    @Override
    protected void fieldDecorators(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo) {
      super.fieldDecorators(beanDefinition, classMetaInfo);
    }
  }

  private void registerForTwoAnnotations(int seed) {
    context.getGenerators().clear();
    for (IOCGenerator<?> generator : generators(seed)) {
      generator.register();
      context.register(Second.class, (TypeElement) null, WiringElementType.FIELD_DECORATOR,
          generator);
    }
    context.getBuildIn().clear();
  }

  private <T extends Definition> List<IOCGenerator<T>> generators(int seed) {
    List<IOCGenerator<T>> generators = new ArrayList<>(List.of(
        new Zulu<>(TreeLogger.NULL, context), new Late<>(TreeLogger.NULL, context),
        new Alpha<>(TreeLogger.NULL, context), new Early<>(TreeLogger.NULL, context)));
    Collections.shuffle(generators, new Random(seed));
    return generators;
  }

  private @interface First {}

  private @interface Second {}

  public abstract static class RecordingGenerator<T extends Definition> extends IOCGenerator<T> {

    RecordingGenerator(TreeLogger logger, IOCContext context) {
      super(logger, context);
      context.getBuildIn().add("construct:" + getClass().getSimpleName());
    }

    @Override
    public void register() {
      iocContext.getBuildIn().add("register:" + getClass().getSimpleName());
      iocContext.register(First.class, (TypeElement) null, WiringElementType.BEAN, this);
    }

    @Override
    public void before() {
      iocContext.getBuildIn().add(getClass().getSimpleName());
    }

    @Override
    public void after() {
      iocContext.getBuildIn().add(getClass().getSimpleName());
    }

    @Override
    public void generate(ClassMetaInfo metadata, T definition) {
      metadata.addToDoInitInstance(() -> getClass().getSimpleName());
    }
  }

  @Generator(priority = Integer.MIN_VALUE)
  public static final class Early<T extends Definition> extends RecordingGenerator<T> {

    public Early(TreeLogger logger, IOCContext context) {
      super(logger, context);
    }
  }

  @Generator
  public static final class Alpha<T extends Definition> extends RecordingGenerator<T> {

    public Alpha(TreeLogger logger, IOCContext context) {
      super(logger, context);
    }
  }

  @Generator
  public static final class Zulu<T extends Definition> extends RecordingGenerator<T> {

    public Zulu(TreeLogger logger, IOCContext context) {
      super(logger, context);
    }
  }

  @Generator(priority = Integer.MAX_VALUE)
  public static final class Late<T extends Definition> extends RecordingGenerator<T> {

    public Late(TreeLogger logger, IOCContext context) {
      super(logger, context);
    }
  }
}
