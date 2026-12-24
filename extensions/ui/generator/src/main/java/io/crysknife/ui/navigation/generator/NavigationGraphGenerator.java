/*
 * Copyright (C) 2015 Red Hat, Inc. and/or its affiliates.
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

package io.crysknife.ui.navigation.generator;

import java.io.IOException;
import java.io.PrintWriter;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.inject.Specializes;
import jakarta.inject.Inject;
import javax.annotation.processing.FilerException;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.MirroredTypesException;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.tools.JavaFileObject;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.google.auto.common.MoreElements;
import io.crysknife.client.BeanManager;
import io.crysknife.client.IsElement;
import io.crysknife.client.internal.collections.BiMap;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.GenerationContext;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.ui.navigation.client.DefaultPage;
import io.crysknife.ui.navigation.client.HistoryToken;
import io.crysknife.ui.navigation.client.LoginPage;
import io.crysknife.ui.navigation.client.NavigationEvent;
import io.crysknife.ui.navigation.client.SecurityError;
import io.crysknife.ui.navigation.client.UniquePageRole;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.navigation.client.annotation.PageHidden;
import io.crysknife.ui.navigation.client.annotation.PageHiding;
import io.crysknife.ui.navigation.client.annotation.PageShowing;
import io.crysknife.ui.navigation.client.annotation.PageShown;
import io.crysknife.ui.navigation.client.annotation.PageState;
import io.crysknife.ui.navigation.client.annotation.PageUpdate;
import io.crysknife.ui.navigation.client.internal.AbstractPageNode;
import io.crysknife.ui.navigation.client.internal.NavigationControl;
import io.crysknife.ui.navigation.client.internal.NavigationGraph;
import io.crysknife.ui.navigation.client.internal.PageNode;
import io.crysknife.ui.security.SecurityContext;
import io.crysknife.util.GenerationUtils;
import io.crysknife.util.TypeSource;

/**
 * Generates the GeneratedNavigationGraph class based on {@code @Page} annotations.
 *
 * @author Jonathan Fuerth <jfuerth@gmail.com>
 */
// TODO this class must be refactored
public class NavigationGraphGenerator {

    public static final String PACKAGE_NAME = NavigationGraph.class.getPackage().getName();
    public static final String CLASS_NAME = "GeneratedNavigationGraph";
    private final Set<TypeElement> pages;
    private BiMap<String, TypeElement> pageNames = new BiMap<>();
    private final Map<String, TypeElement> pagePaths = new HashMap<>();
    private final Map<String, TypeElement> uniqueRoles = new HashMap<>();
    private IOCContext context;
    private CompilationUnit compilationUnit;

    private GenerationUtils generationUtils;

    private TypeMirror navigationGraph;

    NavigationGraphGenerator(IOCContext context, Set<TypeElement> pages) {
        this.context = context;
        this.generationUtils = new GenerationUtils(context);
        this.navigationGraph = context.getTypeMirror(NavigationGraph.class.getCanonicalName());
        this.pages = pages;
    }

    protected String generate(TreeLogger logger) {
        final String fqcn = PACKAGE_NAME + "." + CLASS_NAME;
        return generateSource(fqcn, logger);
    }

    public String generateSource(final String fqcn, TreeLogger logger) {
        logger.log(TreeLogger.Type.DEBUG, "generating " + fqcn);
        compilationUnit = new CompilationUnit();
        compilationUnit.setPackageDeclaration(PACKAGE_NAME);
        ClassOrInterfaceDeclaration classDeclaration =
                compilationUnit.addClass(CLASS_NAME).setPublic(true);
        compilationUnit.addImport(NavigationGraph.class);
        compilationUnit.addImport(PageNode.class);
        compilationUnit.addImport(DefaultPage.class);
        compilationUnit.addImport(NavigationEvent.class);
        compilationUnit.addImport(BeanManager.class);
        compilationUnit.addImport(Event.class);
        compilationUnit.addImport(Inject.class);
        compilationUnit.addImport(ApplicationScoped.class);
        compilationUnit.addImport(Specializes.class);

        classDeclaration.getExtendedTypes().add(new ClassOrInterfaceType().setName("NavigationGraph"));
        classDeclaration.addAnnotation(ApplicationScoped.class);
        classDeclaration.addAnnotation(Specializes.class);


        ConstructorDeclaration constructorDeclaration =
                classDeclaration.addConstructor(Modifier.Keyword.PUBLIC);
        generatePages(constructorDeclaration);

        constructorDeclaration.addAnnotation(Inject.class);
        constructorDeclaration.addParameter(BeanManager.class, "beanManager");
        constructorDeclaration.addParameter("Event<NavigationEvent>", "event");


        try {
            String fileName = fqcn;
            String source = compilationUnit.toString();
            build(fileName, source, context.getGenerationContext());
        } catch (javax.annotation.processing.FilerException e1) {
            // just ignore it
        } catch (IOException e1) {
            throw new GenerationException(e1);
        }

        return classDeclaration.toString();
    }

    private void generatePages(ConstructorDeclaration constructorDeclaration) {
        // in a fixed order, so that the generated source does not change from build to build
        pages.stream().sorted(Comparator.comparing(page -> page.getQualifiedName().toString()))
                .forEach(page -> generatePage(page, constructorDeclaration));
    }

    protected void build(String fileName, String source, GenerationContext context)
            throws IOException {
        JavaFileObject builderFile =
                context.getProcessingEnvironment().getFiler().createSourceFile(fileName);
        try (PrintWriter out = new PrintWriter(builderFile.openWriter())) {
            out.append(source);
        } catch (FilerException e) {
            throw new GenerationException(e);
        }
    }

    private void generatePage(TypeElement page, ConstructorDeclaration ctor) {
        if (!(isAssignable(page.asType(), IsElement.class))) {
            throw new GenerationException("Class " + page
                    + " is annotated with @Page, so it must implement io.crysknife.client.IsElement");
        }
        Page annotation = page.getAnnotation(Page.class);
        String pageName = getPageName(page);

        Set<String> annotatedPageRoles = getRoles(annotation);
        TypeMirror uniquePageRole = getTypeMirror(UniquePageRole.class);
        for (String role : annotatedPageRoles) {
            TypeElement roleType = context.getGenerationContext().getElements().getTypeElement(role);
            if (roleType != null && isAssignable(roleType.asType(), uniquePageRole)) {
                TypeElement prevPageWithThisRole = uniqueRoles.put(role, page);
                if (prevPageWithThisRole != null) {
                    throw new GenerationException("The role " + roleType.getSimpleName()
                            + " is unique, but both " + prevPageWithThisRole + " and " + page
                            + " have it");
                }
            }
        }

        TypeElement prevPageWithThisName = pageNames.put(pageName, page);
        if (prevPageWithThisName != null) {
            throw new GenerationException("Page names must be unique, but " + prevPageWithThisName
                    + " and " + page + " are both named [" + pageName + "]");
        }

        // the matcher strips a leading slash, and parameter names do not change what matches
        String path = getPageURL(page, pageName).replaceFirst("^/", "")
                .replaceAll("\\{[^}]+\\}", "{}");
        TypeElement prevPageWithThisPath = pagePaths.put(path, page);
        if (prevPageWithThisPath != null) {
            throw new GenerationException("Page paths must be unique, but " + prevPageWithThisPath
                    + " and " + page + " have the same path [" + path + "]");
        }

        String nodeClass = generatePageNode(page, pageName);
        String pageImplStmt = toLowerCase(page);
        ctor.getBody().addStatement(StaticJavaParser.parseStatement("PageNode<?> " + pageImplStmt
                + " = new " + nodeClass + "(beanManager, event);"));
        if (annotatedPageRoles.contains(DefaultPage.class.getCanonicalName())) {
            // need to assign the page impl to a variable and add it to the map twice
            if (!"".equals(annotation.path())) {
                throw new GenerationException("Default Page must not contain any path parameters.");
            }

            ctor.getBody().addStatement(new MethodCallExpr(new NameExpr("pagesByName"), "put")
                    .addArgument(literal("")).addArgument(toLowerCase(page)));

            ctor.getBody()
                    .addStatement(new MethodCallExpr(new NameExpr("pagesByRole"), "put")
                            .addArgument(new NameExpr(DefaultPage.class.getSimpleName()) + ".class")
                            .addArgument(toLowerCase(page)));
        } else if (pageName.equals("")) {
            throw new GenerationException("Page " + page + " has an empty path. Only the"
                    + " page with the role DefaultPage is permitted to have an empty path.");
        }

        ctor.getBody().addStatement(new MethodCallExpr(new NameExpr("pagesByName"), "put")
                .addArgument(literal(pageName)).addArgument(toLowerCase(page)));

        for (String role : annotatedPageRoles) {
            if (!role.equals(DefaultPage.class.getCanonicalName())) {
                String simpleRoleName = role.substring(role.lastIndexOf('.') + 1);
                compilationUnit.addImport(role);
                ctor.getBody()
                        .addStatement(new MethodCallExpr(new NameExpr("pagesByRole"), "put")
                                .addArgument(new NameExpr(simpleRoleName + ".class"))
                                .addArgument(toLowerCase(page)));
            }
        }
    }

    /** A Java string literal of the value, with quotes, backslashes and line breaks escaped. */
    private static StringLiteralExpr literal(String value) {
        return new StringLiteralExpr().setString(value);
    }

    /**
     * Generates the {@link PageNode} of a page: a subclass of {@link AbstractPageNode} in the
     * package of the page, so that it sets {@code @PageState} fields and calls lifecycle methods
     * that are not private directly.
     *
     * @return the qualified name of the generated class
     */
    private String generatePageNode(TypeElement page, String pageName) {
        String pkg = MoreElements.getPackage(page).getQualifiedName().toString();
        String pageType = page.getQualifiedName().toString();
        String flatName = pageType.substring(pkg.isEmpty() ? 0 : pkg.length() + 1).replace('.', '_');
        String nodeName = flatName + "_PageNode";

        CompilationUnit unit = new CompilationUnit();
        if (!pkg.isEmpty()) {
            unit.setPackageDeclaration(pkg);
        }
        unit.addImport(AbstractPageNode.class);
        unit.addImport(BeanManager.class);
        unit.addImport(Event.class);
        unit.addImport(HistoryToken.class);
        unit.addImport(NavigationControl.class);
        unit.addImport(NavigationEvent.class);

        ClassOrInterfaceDeclaration node = unit.addClass(nodeName).setPublic(true);
        node.addExtendedType("AbstractPageNode<" + pageType + ">");
        node.setJavadocComment("The navigation node of {@link " + pageType + "}.");

        boolean dependent = page.getAnnotation(jakarta.inject.Singleton.class) == null
                && page.getAnnotation(ApplicationScoped.class) == null;
        node.addConstructor(Modifier.Keyword.PUBLIC)
                .addParameter(BeanManager.class.getSimpleName(), "beanManager")
                .addParameter("Event<NavigationEvent>", "event")
                .setBody(new BlockStmt().addStatement(StaticJavaParser.parseStatement(
                        "super(beanManager, event, " + literal(pageName) + ", "
                                + literal(getPageURL(page, pageName)) + ", " + pageType + ".class, "
                                + dependent + ");")));

        String state = stateInjection(page, unit);
        if (!state.isEmpty()) {
            override(node, "protected", "injectState", pageType, state, "HistoryToken state");
        }
        lifecycle(node, page, pageType, PageShowing.class, "protected", "showing", true,
                "HistoryToken state", "NavigationControl control");
        lifecycle(node, page, pageType, PageShown.class, "protected", "shown", false,
                "HistoryToken state");
        lifecycle(node, page, pageType, PageUpdate.class, "protected", "updated", false,
                "HistoryToken state");
        lifecycle(node, page, pageType, PageHiding.class, "public", "pageHiding", true,
                "NavigationControl control");
        lifecycle(node, page, pageType, PageHidden.class, "public", "pageHidden", false);
        deniedRedirect(node, page, unit);

        String fqcn = pkg.isEmpty() ? nodeName : pkg + "." + nodeName;
        try {
            build(fqcn, unit.toString(), context.getGenerationContext());
        } catch (FilerException e) {
            // already generated in an earlier round
        } catch (IOException e) {
            throw new GenerationException(e);
        }
        return fqcn;
    }

    /** Adds a method with the given body that overrides one of {@link AbstractPageNode}. */
    private static void override(ClassOrInterfaceDeclaration node, String modifier, String name,
                                 String pageType, String body, String... parameters) {
        StringBuilder method = new StringBuilder("@Override ").append(modifier).append(" void ")
                .append(name).append("(").append(pageType).append(" instance");
        for (String parameter : parameters) {
            method.append(", ").append(parameter);
        }
        method.append(") {").append(body).append("}");
        node.addMember(StaticJavaParser.parseBodyDeclaration(method.toString()));
    }

    /**
     * Overrides the method of {@link AbstractPageNode} that calls the page's lifecycle method for
     * {@code annotation}, if the page has one. Its parameters may be those of the overridden
     * method, in any order. Unless it takes the {@link NavigationControl}, navigation proceeds
     * right after it.
     */
    private void lifecycle(ClassOrInterfaceDeclaration node, TypeElement page, String pageType,
                           Class<? extends Annotation> annotation, String modifier, String name,
                           boolean controlled, String... parameters) {
        Class<?>[] allowed = Arrays.stream(parameters)
                .map(parameter -> parameter.startsWith("HistoryToken") ? HistoryToken.class
                        : NavigationControl.class)
                .toArray(Class<?>[]::new);
        ExecutableElement method = checkMethod(page, annotation, allowed);
        if (method == null) {
            return;
        }
        boolean takesControl = false;
        List<com.github.javaparser.ast.expr.Expression> args = new ArrayList<>();
        for (VariableElement parameter : method.getParameters()) {
            boolean control = isType(parameter, NavigationControl.class);
            takesControl |= control;
            args.add(new NameExpr(control ? "control" : "state"));
        }
        String call;
        if (method.getModifiers().contains(javax.lang.model.element.Modifier.PRIVATE)) {
            call = generationUtils.generateMethodCall(page.asType(), method,
                    args.toArray(new com.github.javaparser.ast.expr.Expression[0])).toString();
        } else {
            call = "instance." + method.getSimpleName() + "(" + args.stream()
                    .map(Object::toString).collect(Collectors.joining(", ")) + ");";
        }
        if (controlled && !takesControl) {
            call += " control.proceed();";
        }
        override(node, modifier, name, pageType, call, parameters);
    }

    /** The statements that set the {@code @PageState} fields of a page from {@code state}. */
    private String stateInjection(TypeElement page, CompilationUnit unit) {
        StringBuilder body = new StringBuilder();
        for (VariableElement field : findPageStateFields(page)) {
            PageState annotation = field.getAnnotation(PageState.class);
            String parameter = annotation.value().isEmpty()
                    ? field.getSimpleName().toString() : annotation.value();
            String fieldName = field.getSimpleName().toString();
            String values = "_" + fieldName + "_values";
            unit.addImport(List.class);
            body.append("List<String> ").append(values).append(" = state.getState().get(")
                    .append(literal(parameter)).append(");");

            String value;
            if (isListType(field)) {
                String parse = SUPPORTED_LIST_ELEMENT_TYPES.get(getListElementType(field));
                if (parse == null) {
                    value = values;
                } else {
                    unit.addImport(Collectors.class);
                    value = values + ".stream().map(" + parse + ").collect(Collectors.toList())";
                }
            } else {
                String typeName = TypeSource.of(field.asType());
                String defaultValue = annotation.defaultValue();
                // without a default, an absent parameter resets the field: a page that is shown
                // again, or updated, must not keep the value of an earlier address
                String absent = PageState.DEFAULT_VALUE_UNSET.equals(defaultValue)
                        ? absentValue(field.asType())
                        : wrapWithConversion(literal(defaultValue).toString(), typeName);
                value = values + ".isEmpty() ? " + absent + " : "
                        + wrapWithConversion(values + ".get(0)", typeName);
            }
            body.append("instance.").append(fieldName).append(" = ").append(value).append(";");
        }
        return body.toString();
    }

    /**
     * The security check of a page with {@code @DenyAll} or {@code @RolesAllowed}: the page role to
     * show instead, or null. Navigation asks before it creates the page or hides the current one.
     */
    private void deniedRedirect(ClassOrInterfaceDeclaration node, TypeElement page,
                                CompilationUnit unit) {
        DenyAll denyAll = page.getAnnotation(DenyAll.class);
        PermitAll permitAll = page.getAnnotation(PermitAll.class);
        RolesAllowed rolesAllowed = page.getAnnotation(RolesAllowed.class);
        if ((denyAll == null && rolesAllowed == null) || permitAll != null) {
            return;
        }
        unit.addImport(UniquePageRole.class);
        unit.addImport(SecurityError.class);
        String body;
        if (denyAll != null) {
            body = "return SecurityError.class;";
        } else {
            unit.addImport(SecurityContext.class);
            unit.addImport(LoginPage.class);
            String roles = Arrays.stream(rolesAllowed.value())
                    .map(role -> literal(role).toString()).collect(Collectors.joining(", "));
            // as in Jakarta, any one of the roles is enough
            body = "SecurityContext _secCtx = beanManager.lookupBean(SecurityContext.class)"
                    + ".getInstance();"
                    + "if (!_secCtx.isLoggedIn()) { return LoginPage.class; }"
                    + "if (!_secCtx.isUserInAnyRole(" + roles + ")) { return SecurityError.class; }"
                    + "return null;";
        }
        node.addMember(StaticJavaParser.parseBodyDeclaration(
                "@Override public Class<? extends UniquePageRole> deniedRedirect() {" + body + "}"));
    }

    private boolean isAssignable(TypeMirror subType, Class<?> baseType) {
        return isAssignable(subType, getTypeMirror(baseType));
    }

    private String getPageName(TypeElement pageClass) {
        return pageClass.getSimpleName().toString();
    }

    private Set<String> getRoles(Page annotation) {
        try {
            annotation.role();
        } catch (MirroredTypesException e) {
            return e.getTypeMirrors().stream().map(elm -> elm.toString()).collect(Collectors.toSet());
        }

        return null;
    }


    private boolean isAssignable(TypeMirror subType, TypeMirror baseType) {
        return context.getGenerationContext().getTypes().isAssignable(
                context.getGenerationContext().getTypes().erasure(subType),
                context.getGenerationContext().getTypes().erasure(baseType));
    }

    private TypeMirror getTypeMirror(Class<?> c) {
        return context.getGenerationContext().getElements().getTypeElement(c.getName()).asType();
    }

    private String toLowerCase(TypeElement page) {
        return Character.toLowerCase(page.getSimpleName().toString().charAt(0))
                + page.getSimpleName().toString().substring(1);
    }












    private String getPageURL(TypeElement pageClass, String pageName) {
        Page pageAnnotation = pageClass.getAnnotation(Page.class);
        String path = pageAnnotation.path();
        if (path.equals("")) {
            return pageName;
        }

        return path;
    }

    private static final Map<String, String> SUPPORTED_TYPES = new HashMap<>();

    static {
        SUPPORTED_TYPES.put("java.lang.String", null);
        SUPPORTED_TYPES.put("int", "Integer.parseInt");
        SUPPORTED_TYPES.put("java.lang.Integer", "Integer.parseInt");
        SUPPORTED_TYPES.put("long", "Long.parseLong");
        SUPPORTED_TYPES.put("java.lang.Long", "Long.parseLong");
        SUPPORTED_TYPES.put("boolean", "Boolean.parseBoolean");
        SUPPORTED_TYPES.put("java.lang.Boolean", "Boolean.parseBoolean");
        SUPPORTED_TYPES.put("double", "Double.parseDouble");
        SUPPORTED_TYPES.put("java.lang.Double", "Double.parseDouble");
        SUPPORTED_TYPES.put("float", "Float.parseFloat");
        SUPPORTED_TYPES.put("java.lang.Float", "Float.parseFloat");
        SUPPORTED_TYPES.put("short", "Short.parseShort");
        SUPPORTED_TYPES.put("java.lang.Short", "Short.parseShort");
        SUPPORTED_TYPES.put("byte", "Byte.parseByte");
        SUPPORTED_TYPES.put("java.lang.Byte", "Byte.parseByte");
    }

    private static final Map<String, String> SUPPORTED_LIST_ELEMENT_TYPES = new HashMap<>();

    static {
        SUPPORTED_LIST_ELEMENT_TYPES.put("java.lang.String", null);
        SUPPORTED_LIST_ELEMENT_TYPES.put("java.lang.Integer", "Integer::parseInt");
        SUPPORTED_LIST_ELEMENT_TYPES.put("java.lang.Long", "Long::parseLong");
        SUPPORTED_LIST_ELEMENT_TYPES.put("java.lang.Boolean", "Boolean::parseBoolean");
        SUPPORTED_LIST_ELEMENT_TYPES.put("java.lang.Double", "Double::parseDouble");
        SUPPORTED_LIST_ELEMENT_TYPES.put("java.lang.Float", "Float::parseFloat");
        SUPPORTED_LIST_ELEMENT_TYPES.put("java.lang.Short", "Short::parseShort");
        SUPPORTED_LIST_ELEMENT_TYPES.put("java.lang.Byte", "Byte::parseByte");
    }

    private List<VariableElement> findPageStateFields(TypeElement pageClass) {
        List<VariableElement> fields = pageClass.getEnclosedElements().stream()
                .filter(elm -> elm.getKind().equals(ElementKind.FIELD))
                .map(elm -> MoreElements.asVariable(elm))
                .filter(elm -> elm.getAnnotation(PageState.class) != null)
                .collect(Collectors.toList());

        for (VariableElement field : fields) {
            if (field.getModifiers().contains(javax.lang.model.element.Modifier.PRIVATE)) {
                throw new GenerationException("@PageState field [" + field.getSimpleName()
                        + "] in " + pageClass.getQualifiedName() + " must not be private");
            }
            if (field.getModifiers().contains(javax.lang.model.element.Modifier.FINAL)) {
                throw new GenerationException("@PageState field [" + field.getSimpleName()
                        + "] in " + pageClass.getQualifiedName() + " must not be final");
            }
            String typeName = TypeSource.of(field.asType());
            if (isListType(field)) {
                String elementType = getListElementType(field);
                if (!SUPPORTED_LIST_ELEMENT_TYPES.containsKey(elementType)) {
                    throw new GenerationException("@PageState field [" + field.getSimpleName()
                            + "] in " + pageClass.getQualifiedName()
                            + " has unsupported List element type " + elementType
                            + ". Supported: List<String>, List<Integer>, List<Long>,"
                            + " List<Boolean>, List<Double>, List<Float>, List<Short>,"
                            + " List<Byte>");
                }
                String defaultValue = field.getAnnotation(PageState.class).defaultValue();
                if (!PageState.DEFAULT_VALUE_UNSET.equals(defaultValue)) {
                    throw new GenerationException("@PageState field [" + field.getSimpleName()
                            + "] in " + pageClass.getQualifiedName()
                            + ": defaultValue is not supported for List fields");
                }
            } else if (!SUPPORTED_TYPES.containsKey(typeName)) {
                throw new GenerationException("@PageState field [" + field.getSimpleName()
                        + "] in " + pageClass.getQualifiedName()
                        + " has unsupported type " + typeName
                        + ". Supported: String, int, long, boolean, double, float, short, byte,"
                        + " their boxed equivalents, and List<BoxedType>");
            }
        }
        return fields;
    }

    private String wrapWithConversion(String rawExpr, String typeName) {
        String parseMethod = SUPPORTED_TYPES.get(typeName);
        if (parseMethod == null) {
            return rawExpr;
        }
        return parseMethod + "(" + rawExpr + ")";
    }

    private boolean isListType(VariableElement field) {
        TypeMirror type = field.asType();
        if (!(type instanceof DeclaredType)) {
            return false;
        }
        DeclaredType dt = (DeclaredType) type;
        TypeMirror erasure = context.getGenerationContext().getTypes().erasure(type);
        TypeElement listElement =
                context.getGenerationContext().getElements().getTypeElement("java.util.List");
        TypeMirror listErasure =
                context.getGenerationContext().getTypes().erasure(listElement.asType());
        return context.getGenerationContext().getTypes().isSameType(erasure, listErasure)
                && dt.getTypeArguments().size() == 1;
    }

    private String getListElementType(VariableElement field) {
        DeclaredType dt = (DeclaredType) field.asType();
        return TypeSource.of(dt.getTypeArguments().get(0));
    }






    /** The value of a {@code @PageState} field without its parameter and without a default. */
    private static String absentValue(TypeMirror type) {
        switch (type.getKind()) {
            case BOOLEAN:
                return "false";
            case CHAR:
                return "'\\0'";
            case LONG:
                return "0L";
            case FLOAT:
                return "0f";
            case DOUBLE:
                return "0d";
            case BYTE:
                return "(byte) 0";
            case SHORT:
                return "(short) 0";
            case INT:
                return "0";
            default:
                return "null";
        }
    }

    private static boolean isType(VariableElement parameter, Class<?> type) {
        return TypeSource.of(parameter.asType()).equals(type.getCanonicalName());
    }

    private ExecutableElement checkMethod(TypeElement pageClass,
                                          Class<? extends Annotation> annotation,
                                          Class<?>... allowed) {
        List<ExecutableElement> annotatedMethods = pageClass.getEnclosedElements().stream()
                .filter(elm -> elm.getKind().equals(ElementKind.METHOD))
                .map(elm -> MoreElements.asExecutable(elm))
                .filter(elm -> elm.getAnnotation(annotation) != null).collect(Collectors.toList());

        if (annotatedMethods.size() > 1) {
            throw new UnsupportedOperationException(
                    "A @Page can have at most 1 " + createAnnotationName(annotation) + " method, but "
                            + pageClass + " has " + annotatedMethods.size());
        }

        if (annotatedMethods.size() == 1) {
            ExecutableElement method = annotatedMethods.get(0);

            if (!method.getReturnType().getKind().equals(TypeKind.VOID)) {
                throw new UnsupportedOperationException(createAnnotationName(annotation)
                        + " methods must have a void return type, but " + method.getEnclosingElement() + "."
                        + method.getSimpleName() + " returns " + method.getReturnType());
            }

            java.util.Set<String> seen = new java.util.HashSet<>();
            for (VariableElement parameter : method.getParameters()) {
                boolean ok = java.util.Arrays.stream(allowed).anyMatch(type -> isType(parameter, type));
                if (!ok || !seen.add(TypeSource.of(parameter.asType()))) {
                    String expected = allowed.length == 0 ? "no parameters"
                            : "only parameters of the types " + java.util.Arrays.stream(allowed)
                                    .map(Class::getSimpleName).collect(Collectors.joining(" and "))
                                    + ", each at most once";
                    throw new UnsupportedOperationException(
                            "Method " + method.getEnclosingElement() + "." + method.getSimpleName()
                                    + " annotated with " + createAnnotationName(annotation)
                                    + " may have " + expected);
                }
            }

            return method;
        }
        return null;
    }

    private String createAnnotationName(Class<? extends Annotation> annotation) {
        return "@" + annotation.getSimpleName();
    }

    protected boolean isRelevantClass(TypeElement clazz) {
        return null != clazz.getAnnotation(Page.class);
    }

}
