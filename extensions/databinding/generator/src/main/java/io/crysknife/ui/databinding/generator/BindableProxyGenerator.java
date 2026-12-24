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
package io.crysknife.ui.databinding.generator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.logger.TreeLogger;
import io.crysknife.ui.databinding.annotation.Bindable;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import io.crysknife.util.TypeSource;

/**
 * Generates {@code *_BindableProxy} subclasses for each {@code @Bindable} model class. The proxy
 * overrides setter methods to intercept property changes and notify the
 * {@link io.crysknife.ui.databinding.internal.BindingAgent}, and delegates every other method
 * callable on it to the wrapped model, publishing the property changes the method made (see
 * {@link ModelMethods}).
 *
 * <p>Also registers each proxy with {@link BindableProxyRegistry} in the bean factory constructor
 * so that {@link io.crysknife.ui.databinding.api.DataBinder#forType(Class)} can find them.
 *
 * @author Dmitrii Tikhomirov
 */
@Generator(platforms = {"j2cl", "jre", "gwt2"})
public class BindableProxyGenerator extends IOCGenerator<BeanDefinition> {

  private final FreemarkerTemplateGenerator templateGenerator =
      new FreemarkerTemplateGenerator("bindable-proxy.ftlh");

  /**
   * Observable wrappers for properties declared with these interface types. Mutations through the
   * getter of such a property are published; for other collection and map types only the changes
   * made by delegated model methods are.
   */
  private static final Map<String, String> OBSERVABLE_WRAPPERS = Map.of(
      "java.util.List", "io.crysknife.ui.databinding.internal.ObservableList",
      "java.util.Set", "io.crysknife.ui.databinding.internal.ObservableSet",
      "java.util.Collection", "io.crysknife.ui.databinding.internal.ObservableCollection",
      "java.util.Map", "io.crysknife.ui.databinding.internal.ObservableMap");

  private final Set<String> processedTypes = new java.util.HashSet<>();

  public BindableProxyGenerator(TreeLogger treeLogger, IOCContext iocContext) {
    super(treeLogger, iocContext);
  }

  @Override
  public void register() {
    iocContext.register(Bindable.class, WiringElementType.CLASS_DECORATOR, this);
  }

  @Override
  public void generate(ClassMetaInfo classMetaInfo, BeanDefinition beanDefinition) {
    TypeElement typeElement = MoreTypes.asTypeElement(beanDefinition.getType());
    String qualifiedName = typeElement.getQualifiedName().toString();

    if (processedTypes.contains(qualifiedName)) {
      return;
    }
    processedTypes.add(qualifiedName);

    validate(typeElement);
    ModelMethods modelMethods = new ModelMethods(elements, types, typeElement);
    modelMethods.validate();

    Set<ExecutableElement> accessors = new HashSet<>();
    List<PropertyInfo> properties = extractProperties(typeElement, accessors);
    generateProxyClass(typeElement, properties, modelMethods, accessors);

    String proxyFqn = proxyName(typeElement);
    classMetaInfo.addImport(BindableProxyRegistry.class);
    classMetaInfo.addImport(proxyFqn);
    classMetaInfo.addToFactoryConstructor(() -> String.format(
        "io.crysknife.ui.databinding.internal.BindableProxyRegistry.register(%s.class, "
            + "%s::new, model -> new %s((%s) model));",
        qualifiedName, qualifiedName, proxyFqn, qualifiedName));
  }

  /**
   * Fully qualified name of the generated proxy. The proxy is a top-level class in the model's
   * package; for a nested model {@code Outer.Inner} it is {@code Outer_Inner_BindableProxy}.
   */
  static String proxyName(TypeElement typeElement) {
    String packageName = MoreElements.getPackage(typeElement).getQualifiedName().toString();
    String qualifiedName = typeElement.getQualifiedName().toString();
    String nested = packageName.isEmpty() ? qualifiedName
        : qualifiedName.substring(packageName.length() + 1);
    String simpleName = nested.replace('.', '_') + "_BindableProxy";
    return packageName.isEmpty() ? simpleName : packageName + "." + simpleName;
  }

  private void validate(TypeElement typeElement) {
    if (typeElement.getModifiers().contains(Modifier.FINAL)) {
      throw new io.crysknife.exception.GenerationException(
          "@Bindable class must not be final: " + typeElement.getQualifiedName());
    }
    if (typeElement.getModifiers().contains(Modifier.PRIVATE)) {
      throw new io.crysknife.exception.GenerationException(
          "@Bindable class must not be private: " + typeElement.getQualifiedName());
    }
    if (typeElement.getNestingKind().isNested()
        && !typeElement.getModifiers().contains(Modifier.STATIC)) {
      throw new io.crysknife.exception.GenerationException(
          "@Bindable class must not be an inner (non-static nested) class: "
              + typeElement.getQualifiedName());
    }
    // The proxy is generated in the model's package and calls both super() and new Model().
    boolean hasNoArgConstructor = javax.lang.model.util.ElementFilter
        .constructorsIn(typeElement.getEnclosedElements()).stream()
        .anyMatch(c -> c.getParameters().isEmpty() && !c.getModifiers().contains(Modifier.PRIVATE));
    if (!hasNoArgConstructor) {
      throw new io.crysknife.exception.GenerationException(
          "@Bindable class must have a non-private no-arg constructor: "
              + typeElement.getQualifiedName());
    }

    // private methods are not among the members of the model, a superclass's least of all
    for (TypeElement type = typeElement; type != null; type = superclass(type)) {
      for (ExecutableElement method : javax.lang.model.util.ElementFilter
          .methodsIn(type.getEnclosedElements())) {
        if (method.getModifiers().contains(Modifier.PRIVATE)
            && !method.getModifiers().contains(Modifier.STATIC) && isSetter(method)) {
          throw new io.crysknife.exception.GenerationException(
              "@Bindable class has private setter which cannot be overridden: "
                  + type.getQualifiedName() + "." + method.getSimpleName());
        }
      }
    }

    for (ExecutableElement method : getAllSetters(typeElement)) {
      if (method.getModifiers().contains(Modifier.FINAL)) {
        throw new io.crysknife.exception.GenerationException(
            "@Bindable class has final setter which cannot be overridden: "
                + typeElement.getQualifiedName() + "." + method.getSimpleName());
      }

      TypeMirror paramType = memberType(typeElement, method).getParameterTypes().get(0);
      if (paramType.getKind() == TypeKind.ARRAY) {
        throw new io.crysknife.exception.GenerationException(
            "@Bindable class has array property which is not supported: "
                + typeElement.getQualifiedName() + "." + method.getSimpleName());
      }
    }
  }

  private void generateProxyClass(TypeElement typeElement, List<PropertyInfo> properties,
      ModelMethods modelMethods, Set<ExecutableElement> accessors) {
    String packageName = MoreElements.getPackage(typeElement).getQualifiedName().toString();
    String proxyFqn = proxyName(typeElement);
    String proxySimpleName = proxyFqn.substring(proxyFqn.lastIndexOf('.') + 1);

    Map<String, Object> root = new HashMap<>();
    root.put("package", packageName);
    root.put("bean", typeElement.getQualifiedName().toString());
    root.put("proxy", proxySimpleName);
    root.put("properties", properties);
    root.put("delegates", modelMethods.delegates(accessors));
    root.put("overridesEquals", modelMethods.overridesEquals());
    root.put("overridesHashCode", modelMethods.overridesHashCode());

    String source = templateGenerator.toSource(root);
    writeJavaFile(proxyFqn, source);
  }

  private List<PropertyInfo> extractProperties(TypeElement typeElement,
      Set<ExecutableElement> accessors) {
    List<PropertyInfo> properties = new ArrayList<>();
    // Declaration order keeps the generated code and the order of change events deterministic.
    Map<String, ExecutableElement> getters = new LinkedHashMap<>();
    Map<String, List<ExecutableElement>> setters = new LinkedHashMap<>();

    for (ExecutableElement method : getAllMethods(typeElement)) {
      String name = method.getSimpleName().toString();
      if (isGetter(typeElement, method)) {
        String propName = extractPropertyName(name, isBoolean(typeElement, method));
        getters.put(propName, method);
      } else if (isSetter(method)) {
        String propName = extractPropertyNameFromSetter(name);
        setters.computeIfAbsent(propName, k -> new ArrayList<>()).add(method);
      }
    }

    for (Map.Entry<String, List<ExecutableElement>> entry : setters.entrySet()) {
      String propName = entry.getKey();
      ExecutableElement getter = getters.get(propName);
      if (getter != null) {
        // types as seen from the model: an inherited Entity<ID>.getId() returns the actual type
        TypeMirror getterType = memberType(typeElement, getter).getReturnType();
        ExecutableElement setter = matchingSetter(typeElement, getterType, entry.getValue());
        if (setter == null) {
          throw new io.crysknife.exception.GenerationException("@Bindable property "
              + typeElement.getQualifiedName() + "." + propName + ": no setter takes the type "
              + getterType + " returned by " + getter.getSimpleName() + "()");
        }
        accessors.add(getter);
        accessors.add(setter);
        TypeMirror propType = memberType(typeElement, setter).getParameterTypes().get(0);
        String typeStr = TypeSource.of(propType);
        String getterName = getter.getSimpleName().toString();
        String capitalizedName =
            propName.substring(0, 1).toUpperCase() + propName.substring(1);

        boolean isBindable = false;
        boolean isList = false;
        String proxyType = null;
        String observable = null;
        boolean isCollection = false;
        boolean isMap = false;
        boolean isEnum = false;
        TypeMirror erasedType = types.erasure(propType);
        if (erasedType.getKind() == TypeKind.DECLARED) {
          TypeElement propTypeElement = MoreTypes.asTypeElement(erasedType);
          isBindable = propTypeElement.getAnnotation(Bindable.class) != null;
          if (isBindable) {
            proxyType = proxyName(propTypeElement);
          }
          String qualified = propTypeElement.getQualifiedName().toString();
          isEnum = propTypeElement.getKind() == javax.lang.model.element.ElementKind.ENUM;
          isList = qualified.equals("java.util.List");
          observable = OBSERVABLE_WRAPPERS.get(qualified);
          isCollection = types.isAssignable(erasedType, erasure("java.util.Collection"));
          isMap = types.isAssignable(erasedType, erasure("java.util.Map"));
          if ((isCollection || isMap) && observable == null) {
            throw new io.crysknife.exception.GenerationException("@Bindable property "
                + typeElement.getQualifiedName() + "." + propName + " has type " + propType
                + ", whose mutations cannot be tracked: declare it as java.util."
                + (isMap ? "Map" : "List, java.util.Set or java.util.Collection"));
          }
        }

        String typeLiteral = TypeSource.of(erasedType);
        boolean elementBindable = isCollection && isElementBindable(propType);
        String elementType = elementBindable
            ? TypeSource.erasure(types, MoreTypes.asDeclared(propType).getTypeArguments().get(0))
            : null;
        String defaultConverter = null;
        if (isEnum) {
          defaultConverter = DEFAULT_CONVERTERS + ".forEnum(" + typeLiteral + ".values())";
        } else if (isCollection) {
          defaultConverter = DEFAULT_CONVERTERS + ".forCollection("
              + elementConverter(propType) + ", " + typeLiteral.equals("java.util.Set") + ")";
        }

        properties
            .add(new PropertyInfo(propName, typeStr, TypeSource.of(getterType), typeLiteral, proxyType,
                getterName,
                capitalizedName, isBindable, isList, observable, isCollection, isMap,
                defaultConverter, elementBindable, elementType));
      }
    }

    return properties;
  }

  private static final String DEFAULT_CONVERTERS =
      "io.crysknife.ui.databinding.internal.DefaultConverters";

  private static final Set<String> CONVERTIBLE_ELEMENT_TYPES = new HashSet<>(Arrays.asList(
      "java.lang.Integer", "java.lang.Long", "java.lang.Short", "java.lang.Byte",
      "java.lang.Double", "java.lang.Float", "java.lang.Boolean", "java.lang.Character",
      "java.math.BigDecimal"));

  /**
   * Returns the Java expression of the default converter for the elements of a collection
   * property, used when it is bound to an element with several values ({@code <select multiple>}),
   * or {@code "null"} if the elements are passed through (strings, other types, type variables).
   */
  private String elementConverter(TypeMirror collectionType) {
    if (collectionType.getKind() != TypeKind.DECLARED) {
      return "null";
    }
    List<? extends TypeMirror> args = MoreTypes.asDeclared(collectionType).getTypeArguments();
    if (args.size() != 1 || args.get(0).getKind() != TypeKind.DECLARED) {
      return "null";
    }
    TypeElement element = MoreTypes.asTypeElement(args.get(0));
    String qualified = element.getQualifiedName().toString();
    if (element.getKind() == javax.lang.model.element.ElementKind.ENUM) {
      return DEFAULT_CONVERTERS + ".forEnum(" + qualified + ".values())";
    }
    if (CONVERTIBLE_ELEMENT_TYPES.contains(qualified)) {
      return DEFAULT_CONVERTERS + ".forType(" + qualified + ".class)";
    }
    return "null";
  }

  /** Whether the single type argument of a collection type is a {@code @Bindable} class. */
  private boolean isElementBindable(TypeMirror collectionType) {
    if (collectionType.getKind() != TypeKind.DECLARED) {
      return false;
    }
    List<? extends TypeMirror> args = MoreTypes.asDeclared(collectionType).getTypeArguments();
    return args.size() == 1 && args.get(0).getKind() == TypeKind.DECLARED
        && MoreTypes.asTypeElement(args.get(0)).getAnnotation(Bindable.class) != null;
  }

  private ExecutableType memberType(TypeElement model, ExecutableElement method) {
    return (ExecutableType) types.asMemberOf((DeclaredType) model.asType(), method);
  }

  /**
   * The setter whose parameter has the getter's type, or the same type boxed or unboxed
   * ({@code int getAge()} with {@code setAge(Integer)}); other overloads are model methods.
   */
  private ExecutableElement matchingSetter(TypeElement model, TypeMirror getterType,
      List<ExecutableElement> candidates) {
    ExecutableElement boxedMatch = null;
    for (ExecutableElement setter : candidates) {
      TypeMirror paramType = memberType(model, setter).getParameterTypes().get(0);
      if (types.isSameType(paramType, getterType)) {
        return setter;
      }
      if (boxedMatch == null && types.isSameType(boxed(paramType), boxed(getterType))) {
        boxedMatch = setter;
      }
    }
    return boxedMatch;
  }

  private TypeMirror boxed(TypeMirror type) {
    return type.getKind().isPrimitive() ? types.boxedClass((PrimitiveType) type).asType() : type;
  }

  private TypeMirror erasure(String qualifiedName) {
    return types.erasure(elements.getTypeElement(qualifiedName).asType());
  }

  /** The superclass of the type, or null if that is {@code Object} or there is none. */
  private static TypeElement superclass(TypeElement type) {
    TypeMirror superclass = type.getSuperclass();
    if (superclass.getKind() != TypeKind.DECLARED) {
      return null;
    }
    TypeElement element = MoreTypes.asTypeElement(superclass);
    return element.getQualifiedName().contentEquals("java.lang.Object") ? null : element;
  }

  private List<ExecutableElement> getAllMethods(TypeElement typeElement) {
    return javax.lang.model.util.ElementFilter.methodsIn(elements.getAllMembers(typeElement))
        .stream()
        .filter(m -> !m.getModifiers().contains(Modifier.STATIC))
        .filter(m -> !m.getModifiers().contains(Modifier.PRIVATE))
        .filter(m -> !m.getEnclosingElement().toString().equals("java.lang.Object"))
        .collect(Collectors.toList());
  }

  private List<ExecutableElement> getAllSetters(TypeElement typeElement) {
    return getAllMethods(typeElement).stream().filter(this::isSetter).collect(Collectors.toList());
  }

  private boolean isGetter(TypeElement model, ExecutableElement method) {
    String name = method.getSimpleName().toString();
    return method.getParameters().isEmpty()
        && method.getReturnType().getKind() != TypeKind.VOID
        && ((name.startsWith("get") && name.length() > 3)
            || (name.startsWith("is") && name.length() > 2 && isBoolean(model, method)));
  }

  private boolean isSetter(ExecutableElement method) {
    String name = method.getSimpleName().toString();
    return name.startsWith("set") && name.length() > 3 && method.getParameters().size() == 1
        && method.getReturnType().getKind() == TypeKind.VOID;
  }

  private boolean isBoolean(TypeElement model, ExecutableElement method) {
    TypeMirror returnType = memberType(model, method).getReturnType();
    return returnType.getKind() == TypeKind.BOOLEAN
        || TypeSource.of(returnType).equals("java.lang.Boolean");
  }

  private String extractPropertyName(String getterName, boolean isBooleanGetter) {
    String raw;
    if (isBooleanGetter && getterName.startsWith("is")) {
      raw = getterName.substring(2);
    } else {
      raw = getterName.substring(3);
    }
    return raw.substring(0, 1).toLowerCase() + raw.substring(1);
  }

  private String extractPropertyNameFromSetter(String setterName) {
    String raw = setterName.substring(3);
    return raw.substring(0, 1).toLowerCase() + raw.substring(1);
  }

  /**
   * Data class passed to the Freemarker template for each property.
   */
  public static class PropertyInfo {
    private final String name;
    private final String type;
    private final String getterType;
    private final String typeLiteral;
    private final String proxyType;
    private final String getterName;
    private final String capitalizedName;
    private final boolean bindable;
    private final boolean list;
    private final String observable;
    private final boolean collection;
    private final boolean map;
    private final String defaultConverter;
    private final boolean elementBindable;
    private final String elementType;

    public PropertyInfo(String name, String type, String getterType, String typeLiteral,
        String proxyType,
        String getterName, String capitalizedName, boolean bindable, boolean list,
        String observable, boolean collection, boolean map, String defaultConverter,
        boolean elementBindable, String elementType) {
      this.name = name;
      this.type = type;
      this.getterType = getterType;
      this.typeLiteral = typeLiteral;
      this.proxyType = proxyType;
      this.getterName = getterName;
      this.capitalizedName = capitalizedName;
      this.bindable = bindable;
      this.list = list;
      this.observable = observable;
      this.collection = collection;
      this.map = map;
      this.defaultConverter = defaultConverter;
      this.elementBindable = elementBindable;
      this.elementType = elementType;
    }

    public String getName() {
      return name;
    }

    /** The setter's parameter type, which is the property type. */
    public String getType() {
      return type;
    }

    /** The getter's return type: the property type, or it boxed or unboxed. */
    public String getGetterType() {
      return getterType;
    }

    /**
     * Erased type usable in a class literal ({@code int}, {@code java.util.List}).
     */
    public String getTypeLiteral() {
      return typeLiteral;
    }

    /**
     * Fully qualified name of the nested proxy for {@code @Bindable} properties, else {@code null}.
     */
    public String getProxyType() {
      return proxyType;
    }

    public String getGetterName() {
      return getterName;
    }

    public String getCapitalizedName() {
      return capitalizedName;
    }

    public boolean isBindable() {
      return bindable;
    }

    public boolean isList() {
      return list;
    }

    /**
     * Observable wrapper class returned by the getter, or {@code null} if the property is not
     * wrapped.
     */
    public String getObservable() {
      return observable;
    }

    /** Whether the property type is a {@code java.util.Collection}. */
    public boolean isCollection() {
      return collection;
    }

    /** Whether the property type is a {@code java.util.Map}. */
    public boolean isMap() {
      return map;
    }

    /**
     * Java expression creating the property's default converter (enums, collections), or
     * {@code null} if {@code DefaultConverters.forType} decides at runtime.
     */
    public String getDefaultConverter() {
      return defaultConverter;
    }

    /** Whether the elements of this collection property are {@code @Bindable}. */
    public boolean isElementBindable() {
      return elementBindable;
    }

    /** Erased element type of a collection of {@code @Bindable} elements, else {@code null}. */
    public String getElementType() {
      return elementType;
    }
  }
}
