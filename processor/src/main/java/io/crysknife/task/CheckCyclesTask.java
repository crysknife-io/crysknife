/*
 * Copyright © 2021 Treblereel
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
package io.crysknife.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.enterprise.context.Dependent;
import javax.lang.model.element.Modifier;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;

import com.google.auto.common.MoreTypes;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectionParameterDefinition;
import io.crysknife.definition.ProducesBeanDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.exception.UnableToCompleteException;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;

/**
 * Reports cycles of beans that need each other to be constructed.
 *
 * <p>A bean needs, before its constructor runs, the beans injected into its constructor, and the
 * bean declaring the producer method of a produced constructor parameter, unless the method is
 * static. Fields and {@code Instance<T>} are resolved lazily, so they do not close a cycle.
 *
 * <p>Such a cycle never completes: each factory asks for a bean the other one is still creating.
 * It is accepted only when every bean of it is a {@code @CircularDependency} with a normal scope:
 * their proxies are handed out before the beans are created.
 */
public class CheckCyclesTask implements Task {

  private static final Comparator<BeanDefinition> BY_NAME =
      Comparator.comparing(BeanDefinition::getQualifiedName);

  private final IOCContext context;
  private final TreeLogger logger;

  private final Map<BeanDefinition, Set<BeanDefinition>> edges = new LinkedHashMap<>();

  private List<BeanDefinition> beans;

  public CheckCyclesTask(IOCContext iocContext, TreeLogger logger) {
    this.context = iocContext;
    this.logger = logger;
  }

  @Override
  public void execute() throws UnableToCompleteException {
    beans = context.getBeans().values().stream()
        .filter(bean -> !(bean instanceof ProducesBeanDefinition)).distinct().sorted(BY_NAME)
        .collect(Collectors.toList());
    for (BeanDefinition bean : beans) {
      Set<BeanDefinition> needed = new LinkedHashSet<>();
      for (InjectionParameterDefinition param : bean.getConstructorParams()) {
        constructedBefore(param).ifPresent(needed::add);
      }
      edges.put(bean, needed);
    }

    List<String> errors = new ArrayList<>();
    for (Set<BeanDefinition> component : new Tarjan(beans).components) {
      BeanDefinition first = component.stream().min(BY_NAME).get();
      if (component.size() == 1 && !edges.get(first).contains(first)) {
        continue;
      }
      check(component, first).ifPresent(message -> {
        context.getGenerationContext().getProcessingEnvironment().getMessager()
            .printMessage(Diagnostic.Kind.ERROR, message, MoreTypes.asTypeElement(first.getType()));
        errors.add(message);
      });
    }
    if (!errors.isEmpty()) {
      errors.forEach(error -> logger.log(TreeLogger.Type.ERROR, error));
      throw new GenerationException(String.join("\n", errors));
    }
  }

  /** The bean that has to exist before the constructor receives this parameter, if any. */
  private Optional<BeanDefinition> constructedBefore(InjectionParameterDefinition param) {
    BeanDefinition target = param.getImplementation().orElse(null);
    if (target == null) {
      // a produced type is not set as the implementation of the point
      TypeMirror type = context.getGenerationContext().getProcessingEnvironment().getTypeUtils()
          .erasure(param.getVariableElement().asType());
      target = context.getBeans().get(type);
    }
    if (target instanceof ProducesBeanDefinition) {
      ProducesBeanDefinition produced = (ProducesBeanDefinition) target;
      if (produced.getMethod().getModifiers().contains(Modifier.STATIC)) {
        return Optional.empty();
      }
      String producer = produced.getProducer().getQualifiedName().toString();
      return beans.stream().filter(bean -> bean.getQualifiedName().equals(producer))
          .findFirst();
    }
    return Optional.ofNullable(target);
  }

  private Optional<String> check(Set<BeanDefinition> component, BeanDefinition first) {
    List<String> notCircular = component.stream().filter(bean -> !bean.isProxy()).sorted(BY_NAME)
        .map(BeanDefinition::getQualifiedName).collect(Collectors.toList());
    List<String> dependent = component.stream().filter(BeanDefinition::isProxy)
        .filter(bean -> bean.getScope().annotationType().equals(Dependent.class)).sorted(BY_NAME)
        .map(BeanDefinition::getQualifiedName).collect(Collectors.toList());
    if (notCircular.isEmpty() && dependent.isEmpty()) {
      return Optional.empty();
    }
    StringBuilder message = new StringBuilder("Circular dependency between constructors: ")
        .append(path(component, first).stream().map(BeanDefinition::getQualifiedName)
            .collect(Collectors.joining(" -> ")))
        .append(". ");
    if (!notCircular.isEmpty()) {
      message.append(String.join(", ", notCircular))
          .append(notCircular.size() == 1 ? " is" : " are")
          .append(" not annotated with @CircularDependency. ");
    }
    if (!dependent.isEmpty()) {
      message.append(String.join(", ", dependent))
          .append(dependent.size() == 1 ? " is" : " are")
          .append(" @Dependent, and a @CircularDependency must be @ApplicationScoped or"
              + " @Singleton. ");
    }
    message.append("Inject one of the beans into a field or through Instance<T>, or annotate"
        + " every bean of the cycle with @CircularDependency.");
    return Optional.of(message.toString());
  }

  /** The shortest cycle from {@code first} back to it, within the component. */
  private List<BeanDefinition> path(Set<BeanDefinition> component, BeanDefinition first) {
    Map<BeanDefinition, BeanDefinition> previous = new HashMap<>();
    Deque<BeanDefinition> queue = new ArrayDeque<>();
    queue.add(first);
    while (!queue.isEmpty()) {
      BeanDefinition current = queue.poll();
      for (BeanDefinition next : sorted(edges.get(current))) {
        if (!component.contains(next)) {
          continue;
        }
        if (next.equals(first)) {
          List<BeanDefinition> path = new ArrayList<>();
          path.add(first);
          for (BeanDefinition step = current; step != first; step = previous.get(step)) {
            path.add(1, step);
          }
          path.add(first);
          return path;
        }
        if (!previous.containsKey(next)) {
          previous.put(next, current);
          queue.add(next);
        }
      }
    }
    throw new IllegalStateException("no cycle through " + first.getQualifiedName());
  }

  private static List<BeanDefinition> sorted(Set<BeanDefinition> beans) {
    return beans.stream().sorted(BY_NAME).collect(Collectors.toList());
  }

  /** Strongly connected components, by Tarjan's algorithm. */
  private final class Tarjan {

    private final List<Set<BeanDefinition>> components = new ArrayList<>();
    private final Map<BeanDefinition, Integer> index = new HashMap<>();
    private final Map<BeanDefinition, Integer> lowLink = new HashMap<>();
    private final Deque<BeanDefinition> stack = new ArrayDeque<>();
    private final Set<BeanDefinition> onStack = new LinkedHashSet<>();

    private Tarjan(List<BeanDefinition> beans) {
      for (BeanDefinition bean : beans) {
        if (!index.containsKey(bean)) {
          visit(bean);
        }
      }
    }

    private void visit(BeanDefinition bean) {
      index.put(bean, index.size());
      lowLink.put(bean, index.get(bean));
      stack.push(bean);
      onStack.add(bean);
      for (BeanDefinition next : edges.getOrDefault(bean, Set.of())) {
        if (!edges.containsKey(next)) {
          continue;
        }
        if (!index.containsKey(next)) {
          visit(next);
          lowLink.put(bean, Math.min(lowLink.get(bean), lowLink.get(next)));
        } else if (onStack.contains(next)) {
          lowLink.put(bean, Math.min(lowLink.get(bean), index.get(next)));
        }
      }
      if (lowLink.get(bean).equals(index.get(bean))) {
        Set<BeanDefinition> component = new LinkedHashSet<>();
        BeanDefinition member;
        do {
          member = stack.pop();
          onStack.remove(member);
          component.add(member);
        } while (!member.equals(bean));
        components.add(component);
      }
    }
  }
}
