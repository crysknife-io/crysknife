[![GitHub license](https://img.shields.io/github/license/crysknife-io/crysknife)](https://github.com/crysknife-io/crysknife/blob/main/LICENSE)
![Maven Central](https://img.shields.io/maven-central/v/io.crysknife/crysknife-core?style=plastic)
[![Join the chat at https://gitter.im/vertispan/j2cl](https://img.shields.io/badge/GITTER-join%20chat-green.svg)](https://gitter.im/vertispan/j2cl?utm_source=badge)

# Crysknife is a Jakarta CDI like framework for J2CL.

- [1. Introduction](#1-introduction)
    - [1.1. Motivation](#11-motivation)
    - [1.2. Required software](#12-required-software)
    - [1.3. Getting Started with Crysknife](#13-getting-started-with-crysknife)
        - [1.3.1. Technology Primer](#131-technology-primer)
           - [1.3.1.1. J2CL](#1311-j2cl)
           - [1.3.1.2 Closure Compiler](#1312-closure-compiler)
           - [1.3.1.3 J2CL Maven Plugin](#1313-j2cl-maven-plugin)
           - [1.3.1.4 Jakarta CDI](#1314-jakarta-cdi)
        - [1.3.2. Creating your first project](#132-creating-your-first-project)
    - [1.4. Artifacts](#14-artifacts)
- [2. A Gentle Introduction to CDI](#2-a-gentle-introduction-to-cdi)
    - [2.1. What is CDI?](#21-what-is-cdi)
    - [2.2. What is a Bean?](#22-what-is-a-bean)
    - [2.3. Scopes](#23-scopes)
    - [2.4. Injection Points](#24-injection-points)
      - [2.4.1 Parameterized types](#241-parameterized-types)
      - [2.4.2 Circular dependencies](#242-circular-dependencies)
    - [2.5 Qualifiers](#25-qualifiers)
      - [2.5.1 @Qualifier](#251-qualifier)
      - [2.5.2 @Named](#252-named)
      - [2.5.3 @Typed](#253-typed)
      - [2.5.4 @Alternative](#254-alternative)
      - [2.5.5 @Default](#255-default)
      - [2.5.6 @Specializes](#256-specializes)
    - [2.6. Producers](#26-producers)
    - [2.7. Events](#27-events)
    - [2.8 Lifecycle](#28-lifecycle)
      - [2.8.1 @PostConstruct](#281-postconstruct)
      - [2.8.2 @PreDestroy](#282-predestroy)
      - [2.8.3 @Startup](#283-startup)
    - [2.9 Interceptors](#29-interceptors)
      - [2.9.1 @InterceptorBinding](#291-interceptorbinding)
      - [2.9.2 @AroundInvoke](#292-aroundinvoke)
      - [2.9.3 Interceptor ordering](#293-interceptor-ordering)
      - [2.9.4 Limitations](#294-limitations)
    - [2.10 Decorators](#210-decorators)
      - [2.10.1 @Decorator + @Delegate](#2101-decorator--delegate)
      - [2.10.2 Decorator Chains](#2102-decorator-chains)
      - [2.10.3 Limitations](#2103-limitations)
    - [2.11 BeanManager](#211-beanmanager)
      - [2.11.1 ManagedInstance and Instance](#2111-managedinstance-and-instance)
    - [2.12 Providers](#212-providers)
- [3.0 UI Components](#30-ui-components)
- [3.1. Basic templated bean](#31-basic-templated-bean)
- [3.2. Custom template names](#32-custom-template-names)
- [3.3. Create an HTML template](#33-create-an-html-template)
  - [3.3.1. Using an HTML fragment as a template](#331-using-an-html-fragment-as-a-template)
  - [3.3.2. Select a fragment from a larger HTML template](#332-select-a-fragment-from-a-larger-html-template)
  - [3.3.3. Using a single component instance](#333-using-a-single-component-instance)
  - [3.3.4. Adding behaviour to your components](#334-adding-behaviour-to-your-components)
    - [3.3.4.1. Annotate Elements in the template with @DataField](#3341-annotate-elements-in-the-template-with-datafield)
    - [3.3.4.2. Allowed DataField types](#3342-allowed-datafield-types)
    - [3.3.4.3. Event handlers](#3343-event-handlers)
    - [3.3.4.4. Mutation observers: @OnAttach and @OnDetach](#3344-mutation-observers-onattach-and-ondetach)
  - [3.3.5. Content Security Policy and Trusted Types](#335-content-security-policy-and-trusted-types)
- [3.4. Crysknife UI Navigation](#34-crysknife-ui-navigation)
  - [3.4.1. Declaring a Page](#341-declaring-a-page)
  - [3.4.2. The Default (Starting) Page](#342-the-default-starting-page)
  - [3.4.3. Page Roles](#343-page-roles)
  - [3.4.4. Page Lifecycle](#344-page-lifecycle)
  - [3.4.5. Following a Manual Link](#345-following-a-manual-link)
  - [3.4.6. Page State (URL Parameters)](#346-page-state-url-parameters)
  - [3.4.7. Page Security](#347-page-security)
    - [3.4.7.1. SecurityContext](#3471-securitycontext)
    - [3.4.7.2. @RolesAllowed, @DenyAll and @PermitAll](#3472-rolesallowed-denyall-and-permitall)
    - [3.4.7.3. LoginPage and SecurityError Roles](#3473-loginpage-and-securityerror-roles)
    - [3.4.7.4. @IfRole — Element-Level Security](#3474-ifrole--element-level-security)
  - [3.4.8. Navigation Filters](#348-navigation-filters)
- [3.5. Internationalization (i18n)](#35-internationalization-i18n)
  - [3.5.1. Defining a Translation Bundle](#351-defining-a-translation-bundle)
  - [3.5.2. Providing Translations](#352-providing-translations)
  - [3.5.3. Injecting a Bundle](#353-injecting-a-bundle)
  - [3.5.4. Template Translation with data-i18n-key](#354-template-translation-with-data-i18n-key)
  - [3.5.5. Building with a Locale](#355-building-with-a-locale)
- [3.6. Data Binding](#36-data-binding)
  - [3.6.1. @Bindable Models](#361-bindable-models)
  - [3.6.2. @Bound Fields](#362-bound-fields)
  - [3.6.3. Nested Bean Properties (Dot-Notation)](#363-nested-bean-properties-dot-notation)
  - [3.6.4. Programmatic Binding with DataBinder](#364-programmatic-binding-with-databinder)
  - [3.6.5. Property Change Handlers](#365-property-change-handlers)
  - [3.6.6. Collection Binding with ListComponent](#366-collection-binding-with-listcomponent)
  - [3.6.7. Converters](#367-converters)
  - [3.6.8. Limitations](#368-limitations)
- [3.7. REST Client](#37-rest-client)
  - [3.7.1. Dependencies](#371-dependencies)
  - [3.7.2. Defining a JAX-RS Service Interface](#372-defining-a-jax-rs-service-interface)
  - [3.7.3. Configuring the REST Endpoint](#373-configuring-the-rest-endpoint)
  - [3.7.4. Injecting and Using the Caller](#374-injecting-and-using-the-caller)
  - [3.7.5. Using Qualifiers for Multiple Endpoints](#375-using-qualifiers-for-multiple-endpoints)
- [3.8. WebSocket Client](#38-websocket-client)
  - [3.8.1. Dependencies](#381-dependencies)
  - [3.8.2. Defining a Client Endpoint](#382-defining-a-client-endpoint)
  - [3.8.3. Connecting](#383-connecting)
  - [3.8.4. Sending Messages via Session](#384-sending-messages-via-session)
  - [3.8.5. Dual @OnMessage — Text and Binary](#385-dual-onmessage--text-and-binary)
  - [3.8.6. Lifecycle Callbacks](#386-lifecycle-callbacks)
  - [3.8.7. Limitations](#387-limitations)
- [3.9. Bean Validation](#39-bean-validation)
  - [3.9.1. Dependencies](#391-dependencies)
  - [3.9.2. Constraints on Bean Methods](#392-constraints-on-bean-methods)
  - [3.9.3. Handling Violations](#393-handling-violations)
  - [3.9.4. Which Methods Are Validated](#394-which-methods-are-validated)
  - [3.9.5. Limitations](#395-limitations)
- [4. Contributing to Crysknife](#4-contributing-to-crysknife)
- [5. Crysknife License](#5-crysknife-license)



# 1. Introduction
   Crysknife is a J2CL-based web framework that allows you to write your web application in Java, and compile it into JavaScript. It is designed to be used with the J2CL transpiler, and is not compatible with the GWT. Crysknife is a relaxed implementation of Jakarta CDI specification that also has html templating engine and a set of helper processors that can speed up J2CL development by generating boiler-plate code.

## 1.1. Motivation

The goal of this project is to create an Red Hat Errai-like framework for J2CL. So many parts of it should be familiar to you if you have used Errai before. 

## 1.2. Required software

Crysknife requires the following software in order to run:

* Java 21 or later
* Maven 3.9.0 or later
* Basic knowledge of J2Cl and Maven
* j2cl-maven-plugin 0.22 or later


## 1.3. Getting Started with Crysknife

Crysknife is a framework which allows you to write large web-based applications entirely in Java with a minimum knowledge of Javascript. Jakarta CDI ( Contexts and Dependency Injection for the Java EE platform) is a set of services that allow you to inject dependencies into your Java code in a type-safe way. We believe that it helps to write more modular and reusable code, speeding up development time and reducing the number of errors that can be introduced.  

### 1.3.1. Technology Primer

Crysknife is designed to be used with Google's J2CL (Java to javascript transpiler) and Google's Closure Compiler. Native environment for that tools is Google's Bazel, but we recommend to use Maven as a build tool.

#### 1.3.1.1. J2CL

J2CL is a Google's Java to Closure Javascript transpiler, it means, it generates Javascript code that is compatible with Google's Closure Compiler and must be compiled to executable javascript by it at the end. J2CL java emulation has some limitations. For example, it does not support reflection, multithreading, concurrency, filesystem io and some other features. To check the full list of limitations, please visit J2CL limitations page (https://github.com/google/j2cl/blob/master/docs/limitations.md).
J2CL allows us to work with Javascript API's from the Java, to read more take a looks at J2CL JsInterop documentation ( https://github.com/google/j2cl/blob/master/docs/jsinterop-by-example.md).

#### 1.3.1.2. Closure Compiler

Closure Compiler is a tool for making JavaScript download and run faster. It is a true compiler for JavaScript. Instead of compiling from a source language to machine code, it compiles from JavaScript to better JavaScript. It parses your JavaScript, analyzes it, removes dead code and rewrites and minimizes what's left. It also checks syntax, variable references, and types, and warns about common JavaScript pitfalls.

In j2cl-maven-plugin (and in a bazel of course), Closure Compiler is used to compiler Closure annotated javascript, produced by J2CL, to executable javascript. To read more about Closure Compiler, please visit official documentation (https://developers.google.com/closure/compiler).

#### 1.3.1.3. J2CL Maven Plugin

J2CL Maven Plugin is a Maven plugin that allows you to compile your J2CL project to executable javascipt application. It's a community driven project, not supported by Google. To read more about J2CL Maven Plugin, please visit official documentation (https://github.com/Vertispan/j2clmavenplugin)

#### 1.3.1.4. Jakarta CDI

Jakarta CDI helps in creating clean, decoupled, and maintainable code by promoting a well-defined programming model based around beans, contexts, and dependency injection. Crysknife is a relaxed implementation of Jakarta CDI specification. It's means that it does not support all features of Jakarta CDI, but it's enough to write a large web-based applications entirely in Java with a minimum knowledge of Javascript.

To read more about Jakarta CDI, please visit official documentation (https://jakarta.ee/specifications/cdi/2.0/cdi-spec-2.0.html)

### 1.3.2. Creating your first project

* pre-requisites: working maven j2cl application. If you don't have one, please follow the instructions in the J2CL Maven Plugin documentation (https://github.com/Vertispan/j2clmavenplugin). 

tip : clone application from https://github.com/treblereel/j2cl-tests, use demo or generate it from j2cl-maven-plugin archetype.

* add crysknife  dependencies to your pom.xml

```xml

<dependency>
    <groupId>io.crysknife</groupId>
    <artifactId>crysknife-core</artifactId>
    <version>current-version</version>
</dependency>

<dependency>
    <groupId>io.crysknife</groupId>
    <artifactId>crysknife-processor</artifactId>
    <scope>provided</scope>
    <version>current-version</version>
</dependency>

```

in case you want to have html templating engine and set of useful tools, add the following dependency:

```xml

<dependency>
    <groupId>io.crysknife.ui</groupId>
    <artifactId>crysknife-ui-core</artifactId>
    <version>current-version</version>
</dependency>

<dependency>
    <groupId>io.crysknife.ui</groupId>
    <artifactId>crysknife-ui-generator</artifactId>
    <scope>provided</scope>
    <version>current-version</version>
</dependency>

```

* add @Application annotation to your entry point class
* you can combine it with @GWT3EntryPoint (gwt3-processors project) annotation to make sure that your entry point class will be executed once the page loads.
* Crysknife will generate a bootstrap class (in the form of ${CLASSNAME}+Boostrap) that will initialize your application.
* now all you need your to do is to call the initialize method of the generated bootstrap class.
* Field injection points are injected after the application is initialized.
* @PostConstruct annotated method will be called after the application is initialized.
* Application is ready to use.

tip: to speedup the build, you can reduce the scope of package scanning by specifying the packages attribute of the @Application annotation.

tip: Crysknife generates code for J2CL, for GWT 2 when `gwt-user` is on the classpath (see [GWT 2](#133-gwt-2)), or for the JVM when AspectJ is on the classpath (used by the JRE tests). To choose explicitly, pass the processor option `-Acrysknife.platform=j2cl` (or `gwt2`, or `jre`) in the `compilerArgs` of `maven-compiler-plugin`.

```java
package io.crysknife.demo.client;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import io.crysknife.annotation.Application;
import org.treblereel.j2cl.processors.annotations.GWT3EntryPoint;

@Application(packages = {"io.crysknife"})
public class App {

    @Inject
    private MyBean myBean;
    
    @GWT3EntryPoint
    public void onModuleLoad() {
        new AppBootstrap(this).initialize();
    }

    @PostConstruct
    public void init() {
        
    }

}

```

How to compile and run your application and how to run development mode, please read in the J2CL Maven Plugin documentation.

## 1.3.3. GWT 2

Crysknife also generates code for GWT 2 (tested with 2.13.1):

* the DI core: beans, scopes, injection, producers and disposers, events, lifecycle callbacks, interceptors and `@CircularDependency`;
* translations (`@TranslationBundle`, see below);
* from the UI runtime, injection of elemental2 elements (`@Inject HTMLDivElement`) and `@OnAttach`/`@OnDetach` (see [UI runtime on GWT 2](#ui-runtime-on-gwt-2));
* `@Templated` beans: data fields (private ones too), event handlers, `data-i18n-key`, stylesheets and `@IfRole`;
* data binding: `DataBinder`, `@Bindable`, `@Bound`, converters, `ListComponent` and `ComponentList` (see [Data binding on GWT 2](#data-binding-on-gwt-2));
* navigation: `@Page`, `Navigation`, `TransitionTo`, `@PageState`, lifecycle methods, filters and security redirects (see [UI runtime on GWT 2](#ui-runtime-on-gwt-2));
* REST callers: `Caller<T>` over `@Path` interfaces with JSON-B models (see [REST on GWT 2](#rest-on-gwt-2));
* WebSocket client endpoints: `@ClientEndpoint` and `WebSocketConnector<T>` (see [WebSocket on GWT 2](#websocket-on-gwt-2)).

A generator that does not support GWT 2 is skipped, with a compiler note naming it (a note, not a warning, so builds that fail on warnings keep compiling).

* Write the application code for Java 17, the newest level GWT 2.13 reads. Build it with JDK 21 or newer, which the processor needs.
* Inherit the core in your module descriptor:

```xml
<inherits name="io.crysknife.Crysknife"/>
```

* Add `crysknife-processor` to the `annotationProcessorPaths` of `maven-compiler-plugin`. The processor picks GWT 2 when `gwt-user` is on the classpath; to say so explicitly, pass `-Acrysknife.platform=gwt2` in its `compilerArgs`.
* Call the generated bootstrap from your entry point, as on J2CL:

```java
@Application
public class App implements EntryPoint {

    @Override
    public void onModuleLoad() {
        new AppBootstrap(this).initialize();
    }
}
```

* Compile with the GWT compiler, any style (`OBFUSCATED` included). Only production compiles are tested; SuperDevMode is not. Classic DevMode is not supported: the generated code uses JSNI accessors and JS proxies that only exist in compiled JavaScript.

`tests/gwt2-tests` is a complete example: an `OBFUSCATED` build run in Chrome. `tests/gwt2-tests-navigation` is one for navigation, `tests/gwt2-tests-rest` for REST and `tests/gwt2-tests-websocket` for WebSocket (a GWT 2 client served by a Quarkus server).

The PatternFly showcase in `demo/` builds for both platforms from the same pages (`demo/common`): `demo/j2cl` with J2CL and `demo/gwt2` with GWT 2. `cd demo && mvn clean install` writes both versions to `demo/target/site/`; each one links to the other.

### UI runtime on GWT 2

To inject elemental2 elements, use `@OnAttach`/`@OnDetach` or write `@Templated` beans:

* depend on `io.crysknife.ui:crysknife-ui-core`, and inherit its module:

```xml
<inherits name="io.crysknife.ui.CrysknifeUI"/>
```

* add `io.crysknife.ui:crysknife-ui-generator` to the `annotationProcessorPaths`;
* to inject `TransitionTo`, `TransitionToRole`, `TransitionAnchor` or `TransitionAnchorFactory`, add `crysknife-ui-core` to the `annotationProcessorPaths` too: the processor finds their providers there. Without it the build stops with `Unable to find Bean [io.crysknife.ui.navigation.client.TransitionTo]`.

Templates and pages are written as on J2CL (see [Basic templated bean](#31-basic-templated-bean)); nothing else needs configuring.

Data fields typed as elemento's `org.jboss.elemento.IsElement` work too; inherit `org.jboss.elemento.Core` (tested with elemento 2.6.0).

On GWT 2 the Trusted Types settings `crysknife.trustedtype.policy.name` and `crysknife.trustedtype.script.url.allowlist` are configuration properties. Set them in your module descriptor:

```xml
<set-configuration-property name="crysknife.trustedtype.policy.name" value="myapp"/>
```

### Data binding on GWT 2

Data binding is written as on J2CL (see [Data Binding](#36-data-binding)):

* depend on `io.crysknife.ui:crysknife-ui-databinding-api`, and inherit its module:

```xml
<inherits name="io.crysknife.ui.databinding.CrysknifeDataBinding"/>
```

* add `io.crysknife.ui:crysknife-ui-databinding-generator` **and** `crysknife-ui-databinding-api` to the `annotationProcessorPaths`: the processor finds the `DataBinder` and `ComponentList` providers there. Without the api the build stops with `Unable to find Bean [io.crysknife.ui.databinding.api.DataBinder]`.
* bound elements that are injected (`@Inject @Bound HTMLInputElement name`) or are data fields of a `@Templated` bean also need the [UI runtime on GWT 2](#ui-runtime-on-gwt-2) setup.

### REST on GWT 2

REST callers are written as on J2CL (see [REST Client](#37-rest-client)):

* depend on `io.crysknife.extensions:crysknife-rest-api`, and inherit its module (it brings the REST client and the JSON mapper):

```xml
<inherits name="io.crysknife.ui.rest.CrysknifeRest"/>
```

* add `io.crysknife.extensions:crysknife-rest-generator` **and** `crysknife-rest-api` to the `annotationProcessorPaths`: the processor finds the default `RestConfig` there. Without the api the build passes but the application fails at startup with `No beans matched org.treblereel.gwt.rest.client.RestConfig`.
* the models and `@Path` interfaces are GWT sources: a shared module ships its `.java` files and a module descriptor with `<source path=""/>`.
* JSON numbers are JavaScript numbers: a `long` above 2^53 loses precision, as on J2CL.

### WebSocket on GWT 2

Endpoints are written as on J2CL (see [WebSocket Client](#38-websocket-client)):

* depend on `io.crysknife.extensions:crysknife-websocket-api`, and inherit its module:

```xml
<inherits name="io.crysknife.ui.websocket.CrysknifeWebSocket"/>
```

* add `io.crysknife.extensions:crysknife-websocket-generator` to the `annotationProcessorPaths`.

### Translations on GWT 2

`@TranslationBundle` interfaces and their `.properties`/`.json` files are written as on J2CL (see [Internationalization](#35-internationalization-i18n)), and the bundles return the same strings. On GWT 2 they are built on GWT's own i18n: each bundle gets a generated `com.google.gwt.i18n.client.Messages` interface, and GWT compiles one permutation per language.

* Depend on `crysknife-translation-api` (the annotations and their GWT module), or on `crysknife-ui-core`, which includes it:

```xml
<dependency>
    <groupId>io.crysknife.extensions</groupId>
    <artifactId>crysknife-translation-api</artifactId>
</dependency>
```

* Add `crysknife-translation-generator` to the `annotationProcessorPaths`, next to `crysknife-processor`; `crysknife-ui-generator` brings it too.
* Inherit the translations and declare each language with its own `extend-property`:

```xml
<inherits name="io.crysknife.ui.translation.CrysknifeTranslation"/>
<extend-property name="locale" values="ru"/>
<extend-property name="locale" values="de"/>
```

A language that has a `Msgs_de.properties` file but no `extend-property` is never selected, and GWT reports no error: the page shows the default messages.

* The language is picked when the page loads: `?locale=ru` in the URL, or `<meta name="gwt:property" content="locale=ru">` in the host page. `ru_RU` falls back to `ru`, then to the default messages.
* A file without a language suffix (`Msgs.properties`) is not used, as on J2CL: the default messages are the `defaultValue`s of `@TranslationKey`.

## 1.4. Artifacts

Each extension of the DI core is an API for the application and a generator for the `annotationProcessorPaths`:

| Group | Artifacts |
|---|---|
| `io.crysknife` | `crysknife-annotations`, `crysknife-core`, `crysknife-processor` |
| `io.crysknife.ui` | `crysknife-ui-core`, `crysknife-ui-generator`, `crysknife-ui-databinding-api`, `crysknife-ui-databinding-generator` |
| `io.crysknife.extensions` | `crysknife-translation-api`, `crysknife-translation-generator`, `crysknife-rest-api`, `crysknife-rest-generator`, `crysknife-websocket-api`, `crysknife-websocket-generator`, `crysknife-security-api`, `crysknife-validation-generator` |

The `bom` (`io.crysknife:bom`) manages the versions of all of them.

Translations, REST, WebSocket and security used to be published as `io.crysknife.ui:crysknife-ui-*`: switch to the new coordinates when you upgrade. Only the coordinates changed; the packages and the GWT module names (`io.crysknife.ui.rest.CrysknifeRest`, ...) are the same.

# 2. A Gentle Introduction to CDI

## 2.1. What is CDI?

CDI stands for Contexts and Dependency Injection. Dependency Injection is a design pattern that allows us to remove the hard-coded dependencies and make our application loosely coupled, extendable and maintainable. Crysknife doesn't support transactions. 

Crysknife implements a subset of CDI. Not supported: `@Nonbinding`, `@Stereotype`, `@Vetoed`, `@ObservesAsync`, `@RequestScoped`/`@SessionScoped`/`@ConversationScoped` and custom scopes, `beans.xml`.

tip: It's important to note that Crysknife provides lazy initialization of beans. It means that the bean is created only when it is needed.

## 2.2. What is a Bean?

In CDI context, bean is a class that is managed by the container. It means that the container is responsible for creating, destroying and injecting beans. 

tip: Crysknife uses annotation processing and classGraph to find all beans in the classpath. Annotate your beans with @ApplicationScoped/@Singleton or @Dependent to make them managed by the container; what happens to a class without a scope is described in [2.3](#23-scopes).

## 2.3. Scopes

CDI defines a set of scopes that define the lifecycle of a bean. The following scopes are supported by Crysknife:

* @ApplicationScoped/Singleton - the bean lives as long as the application lives. It means that the bean is created when the application is initialized and destroyed when the application is destroyed.

* @Dependent - the bean lives as long as the bean that injected it lives. It means that the bean is created when the bean that injected it is created and destroyed when the bean that injected it is destroyed.

```java

@ApplicationScoped
public class MyBean {
}
```
Remember, CDI beans must be public, never final/abstract, and have a default constructor or a constructor annotated @Inject.

`@Singleton` is `jakarta.inject.Singleton`; `jakarta.ejb.Singleton` is accepted too and means the same.

A public, non-abstract class without a scope annotation can still be injected by its own type. It is not a managed bean: every injection point gets a new instance created with the public no-argument constructor, its `@Inject` fields are not injected, and `@PostConstruct`/`@PreDestroy` are not called.

```java
public class Helper { // no scope
}

@ApplicationScoped
public class MyBean {

    @Inject
    private Helper helper; // new Helper()
}
```


## 2.4. Injection Points

Injection points are the points where the dependencies are injected. Crysknife supports the following injection points:

* Field injection - the dependencies are injected into the fields of the bean. The field must be annotated with @Inject annotation.
* Constructor injection - the dependencies are injected into the constructor of the bean. The constructor must be annotated with @Inject annotation.

Here is a simple example of a bean with a field injection point and a constructor injection point:

```java
@ApplicationScoped
public class MyBean {

    @Inject
    private MyDependentBean myDependentBean;

    @Inject
    public MyBean(MyOtherBean myOtherBean) {
        
    }

}
```

### 2.4.1 Parameterized types

When the injection point type is a parameterized interface or abstract class, the type arguments take part in resolution, for fields and constructor parameters alike. A bean matches if it is assignable to the parameterized type; a generic bean class (e.g. `AnyStore<T> implements Store<T>`) matches any type argument. Type variables of a generic superclass are resolved from the bean that inherits the injection point.

An injection point whose type is itself a type variable (`@Inject T box;` in `Base<T>`, or a constructor parameter `T box`) is a definition error, as in CDI: the build fails with an error at that field or parameter, even if every subclass gives `T` a concrete type. A type variable as a type argument (`Store<T>`) is allowed and resolved as described above.

```java
public interface Store<T> {}

@Dependent
public class StringStore implements Store<String> {}

@Dependent
public class IntStore implements Store<Integer> {}

@ApplicationScoped
public class MyBean {

    @Inject
    public MyBean(Store<String> store) { // StringStore is injected
    }
}
```

As for other types, beans with a qualifier are not candidates for an unqualified injection point, `@Typed` restricts the candidates, a `@Specializes` bean replaces the bean it specializes, and a single `@Alternative` wins over other candidates. If no bean matches, or more than one does, the build fails with an "Unsatisfied dependency" or "Ambiguous dependency" error.

### 2.4.2 Circular dependencies

Beans that need each other to be constructed form a cycle that can never complete, so it is a compile error, reported with the path of the cycle: `Circular dependency between constructors: a.A -> a.B -> a.A`. A bean needs the beans injected into its constructor, and the bean declaring the producer method of a produced constructor parameter, unless that method is static. Field injection and `Instance<T>` are resolved lazily and do not close a cycle, so the usual way out is to inject one side into a field or through `Instance<T>`.

**Note:** `@CircularDependency` is deprecated and should not be used in new code. A cycle between beans is a design problem: break it by moving the shared logic into a third bean, or by decoupling the two beans with an event. The annotation is described here for existing code that still relies on it.

Two `@ApplicationScoped` or `@Singleton` beans that inject each other through their constructors are allowed when both are annotated with `@io.crysknife.annotation.CircularDependency`. Every bean of the cycle must be annotated: with only some of them, beans of the cycle would be created twice. Each is injected and looked up as a generated subclass, a proxy that forwards method calls to the bean, which is created once the cycle is resolved.

```java
@ApplicationScoped
@CircularDependency
public class Orders {
    @Inject
    public Orders(Customers customers) { ... }
}

@ApplicationScoped
@CircularDependency
public class Customers {
    @Inject
    public Customers(Orders orders) { ... }
}
```

The proxy forwards the bean's non-private methods, its inherited ones included, generic methods and methods that throw checked exceptions alike, and `equals` and `hashCode`: the proxy is equal to itself and to the bean. `BeanManager.destroyBean` takes the proxy and destroys the bean, calling its `@PreDestroy` methods; the next lookup creates a new proxy and bean.

Everything the factory does to a bean is done to the bean, not to the proxy: field injection, interceptors, and for a `@Templated` bean its template, data fields and event handlers. Such a bean may also be a `@Page`. In J2CL the proxy's fields are the bean's fields: reading or writing a field through an injected reference reaches the bean. In the JRE they stay empty, so read the bean's fields through its methods there.

Final methods cannot be forwarded and run on the proxy, whose fields are not initialized: avoid them in such beans. Neither can protected and package-private methods declared in a superclass in another package. Inside the bean, `this` is the bean, not the proxy: the bean's own `equals` compares with the proxy as written, by identity unless it is overridden.

## 2.5 Qualifiers

Qualifiers in CDI are annotations that help to disambiguate beans and injections points, especially when there are multiple implementations or instances of a bean type. They provide a way to differentiate or qualify which bean you want to be injected in a particular use case.


### 2.5.1 @Qualifier

Suppose you have an interface PaymentService, and there are two implementations, CreditCardPaymentService and PayPalPaymentService. If you have a code piece where you want to inject a PaymentService, you would face an ambiguity as to which implementation to use. Qualifiers help resolve such ambiguities.

```java
public interface PaymentService {
    void pay(BigDecimal amount);
}

@CreditCard
@ApplicationScoped
public class CreditCardPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // Implementation for credit card payment
    }
}

@PayPal
@ApplicationScoped
public class PayPalPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // Implementation for PayPal payment
    }
}
```

Here, @CreditCard and @PayPal are qualifiers. You define these qualifiers as annotations:

```java
@Qualifier
@Retention(RUNTIME)
@Target({TYPE, METHOD, FIELD, PARAMETER})
public @interface CreditCard {}

@Qualifier
@Retention(RUNTIME)
@Target({TYPE, METHOD, FIELD, PARAMETER})
public @interface PayPal {}
```

Now you can use these qualifiers to specify which implementation you want to be injected:

```java
public class PaymentProcessor {
    
    @Inject
    @CreditCard
    private PaymentService creditCardPaymentService;
    
    @Inject
    @PayPal
    private PaymentService payPalPaymentService;

    public void processCreditCardPayment(BigDecimal amount) {
        creditCardPaymentService.pay(amount);
    }

    public void processPayPalPayment(BigDecimal amount) {
        payPalPaymentService.pay(amount);
    }
}
```

When the injection point type is an interface or an abstract class, the candidates are its bean implementations that carry every qualifier of the injection point (and, for a parameterized type, are assignable to it). If no bean matches, the build fails with an "Unsatisfied dependency" error; an unqualified implementation is never injected in its place. If more than one bean matches, the build fails with an "Ambiguous dependency" error, unless exactly one of them is an `@Alternative` or the others are specialized with `@Specializes`.

Qualifiers are also honoured when the injection point type is a concrete class: the container picks, among the class itself and its bean subclasses, the bean that carries the qualifier (or the matching `@Named` value). If no bean matches, or more than one does, the build fails with an "Unsatisfied dependency" or "Ambiguous dependency" error.

```java
@Dependent
public class Notifier {}

@CreditCard
@Dependent
public class CreditCardNotifier extends Notifier {}

@Inject
@CreditCard
private Notifier notifier; // CreditCardNotifier is injected
```

Qualifier members take part in resolution, both at injection points and in programmatic lookups (`BeanManager.lookupBean`, `Instance.select`): two qualifiers match only if all their member values are equal, with default values applied. Members of primitive types, `String`, enums, `Class` and arrays of these are supported; annotation-typed members are not. `@Nonbinding` is not supported, so every member is binding.

```java
@Qualifier
@Retention(RUNTIME)
@Target({TYPE, METHOD, FIELD, PARAMETER})
public @interface Payment {
    Kind value() default Kind.CARD;
}

@Payment(Kind.PAYPAL)
@ApplicationScoped
public class PayPalPaymentService implements PaymentService { ... }

@Inject
@Payment(Kind.PAYPAL)
private PaymentService paymentService; // PayPalPaymentService is injected
```

### 2.5.2 @Named

The @Named annotation in CDI (Context and Dependency Injection) is a special kind of qualifier that allows a bean to be accessed by string name, rather than by type.

```java
import jakarta.inject.Named;

@Named("creditCardPaymentService")
@ApplicationScoped
public class CreditCardPaymentService implements PaymentService {
    // ...
}

@Named("payPalPaymentService")
@ApplicationScoped
public class PayPalPaymentService implements PaymentService {
    // ...
}
```

Now you can use these qualifiers to specify which implementation you want to be injected:

```java
public class PaymentProcessor {
    
    @Inject
    @Named("creditCardPaymentService")
    private PaymentService creditCardPaymentService;
    
    @Inject
    @Named("payPalPaymentService")
    private PaymentService payPalPaymentService;

    public void processCreditCardPayment(BigDecimal amount) {
        creditCardPaymentService.pay(amount);
    }

    public void processPayPalPayment(BigDecimal amount) {
        payPalPaymentService.pay(amount);
    }
}
```

### 2.5.3 @Typed

The @Typed annotation in CDI is used to restrict the set of bean types a bean has, limiting the types for which the bean is eligible for injection. By default, a bean is eligible for injection for all its types, which include the bean's class and all its superclasses and interfaces.

Suppose you have an interface PaymentService and two classes CreditCardPaymentService and PayPalPaymentService that implement this interface. Additionally, suppose CreditCardPaymentService extends a class called AbstractPaymentService:

```java
public interface PaymentService {
    void pay(BigDecimal amount);
}

public class AbstractPaymentService {
    // Some common payment processing code...
}

@Singleton
public class CreditCardPaymentService extends AbstractPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // Credit card payment implementation
    }
}

@Singleton
public class PayPalPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // PayPal payment implementation
    }
}
```

Now, if you wish to limit the CreditCardPaymentService bean to only be injectable as a CreditCardPaymentService (and not as an AbstractPaymentService or PaymentService), you would use the @Typed annotation like so:

```java
@Typed(CreditCardPaymentService.class)
@Singleton
public class CreditCardPaymentService extends AbstractPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // Credit card payment implementation
    }
}
```

With this @Typed annotation, CreditCardPaymentService will only be eligible for injection at injection points of type CreditCardPaymentService. It won't be eligible for injection at injection points of type AbstractPaymentService or PaymentService. This can be useful when you want to control the types of a bean that are exposed for injection, especially in scenarios where there might be ambiguity or potential conflicts with other beans in the CDI container.

Here's an injection point that would work with the above @Typed annotation:

```java
@Inject
private CreditCardPaymentService creditCardPaymentService;
```

Here's an injection point that would not work with the above @Typed annotation:

```java
@Inject
private PaymentService paymentService;
```

### 2.5.4 @Alternative
The @Alternative annotation is used to specify alternative implementations of beans.

This feature is particularly useful in scenarios where you have multiple implementations of an interface, and you want to choose at deployment time which implementation should be used. It can also be handy in a development vs. production scenario where you might have a mock or stub implementation for testing and a real implementation for production.

Suppose you have an interface PaymentService and two implementations: CreditCardPaymentService and PayPalPaymentService.

```java
public interface PaymentService {
    void pay(BigDecimal amount);
}

@ApplicationScoped
public class CreditCardPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // Credit card payment implementation
    }
}

@Alternative
@ApplicationScoped
public class PayPalPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // PayPal payment implementation
    }
}
```
In the above example, PayPalPaymentService is marked as an alternative implementation of PaymentService with the @Alternative annotation.

Now, wherever a PaymentService is injected, the PayPalPaymentService will be used:

```java
@Inject
private PaymentService paymentService;  // PayPalPaymentService will be injected
```

This mechanism allows for a great deal of flexibility, enabling you to switch implementations in a type-safe and configuration-driven manner, which can be very handy in a variety of situations such as testing, different deployment scenarios, etc.

**Note:** unlike Jakarta CDI, an `@Alternative` is always enabled: it needs neither `@Priority` nor `beans.xml`, and it replaces the other implementations wherever its type is injected. To switch back, remove the annotation or exclude the class from the build.

### 2.5.5 @Default

The @Default annotation is a built-in qualifier that gets implicitly applied to all beans if no other qualifier is specified. This annotation marks a bean as the default implementation for a certain type, making it the implementation that gets injected when no other qualifier is used at an injection point.

Suppose you have an interface PaymentService and two implementations: CreditCardPaymentService and PayPalPaymentService.

```java
public interface PaymentService {
    void pay(BigDecimal amount);
}

@Default  // This annotation is optional here, as @Default is implied if no other qualifier is specified.
public class CreditCardPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // Credit card payment implementation
    }
}

@PayPalQualifier
public class PayPalPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // PayPal payment implementation
    }
}
```

In this setup, CreditCardPaymentService is the default implementation of PaymentService due to the @Default annotation (or simply because no other qualifier is specified). Whenever you inject a PaymentService without specifying a qualifier, CreditCardPaymentService will be used:

```java
@Inject
private PaymentService paymentService;  // CreditCardPaymentService will be injected
```

This setup allows you to control which implementation is used by default and which implementations require explicit qualifiers, providing a clean and type-safe mechanism to manage dependencies in your application.

### 2.5.6 @Specializes

A bean annotated with `@Specializes` replaces the bean it directly extends: wherever the parent is injected or looked up, the specializing bean is used. Only the direct superclass is specialized.

```java
@ApplicationScoped
public class PaymentService {
}

@ApplicationScoped
@Specializes
public class AuditedPaymentService extends PaymentService {
}
```

```java
@Inject
private PaymentService paymentService; // AuditedPaymentService is injected

beanManager.lookupBean(PaymentService.class).getInstance(); // AuditedPaymentService too
```

At an injection point of an interface or abstract class with several implementations, the specializing bean wins over the bean it specializes, so the dependency is not ambiguous.


## 2.6. Producers

CDI Producers are a powerful feature that allows for custom instantiation of beans. They are methods annotated with the @Produces annotation, and they can be used to programmatically create bean instances, or produce a value to be injected, instead of letting the CDI container do the instantiation automatically. This is especially useful when the bean you want to inject requires some custom initialization logic or when you want to inject an object that isn't a bean.

```java
public class PaymentProducer {

    @Produces
    @ApplicationScoped
    public PaymentService createPaymentService() {
        return new CreditCardPaymentService("my-credentials");
    }
}
```

In the example above, a producer method createPaymentService is defined which creates and returns a new instance of CreditCardPaymentService. The @Produces annotation tells CDI that this method should be used to create instances of PaymentService. Now, whenever a PaymentService is injected elsewhere in the application, this producer method will be called to obtain an instance:

```java
    @Inject
    private PaymentService paymentService;  // CreditCardPaymentService will be injected
```

Producer methods can also be parameterized, taking advantage of CDI’s ability to inject values into methods.

```java
@ApplicationScoped
public class PaymentProducer {

    @Inject
    private PaymentConfig paymentConfig;

    @Produces
    @ApplicationScoped
    public PaymentService createPaymentService() {
        return new CreditCardPaymentService(paymentConfig.getCredentials());
    }
}
```
tip: You can use qualifiers to disambiguate between multiple producer methods that produce the same type of bean.

A producer method may be `static`; the class that declares it then needs no scope:

```java
public class PaymentProducer {

    @Produces
    public static PaymentService createPaymentService() {
        return new CreditCardPaymentService("my-credentials");
    }
}
```

Only producer methods are supported, not `@Produces` on a field.

### 2.6.1 Disposer methods

A disposer method releases what a producer method created: a `WebSocket`, an observer, a timer, any object whose class you do not own and so cannot give a `@PreDestroy` method. It is a method of the same class as the producer, with one parameter annotated `@Disposes`:

```java
@ApplicationScoped
public class SocketProducer {

    @Produces
    @Dependent
    public WebSocket socket() {
        return new WebSocket("wss://example.com/updates");
    }

    public void close(@Disposes WebSocket socket) {
        socket.close();
    }
}
```

The disposer is called once for each produced instance, when that instance is destroyed:

* a `@Dependent` instance, together with the bean it was injected into;
* any instance, by `BeanManager.destroyBean(instance)` or `ManagedInstance.destroy(instance)` / `destroyAll()`. A normal-scoped (`@ApplicationScoped`, `@Singleton`) product is produced again on the next lookup.

A disposer disposes the producers of its own class whose type is assignable to the `@Disposes` parameter and whose qualifiers (`@Named` included) are those of the parameter. It may be `static`. The processor reports a build error when a disposer:

* is not `public`;
* has more than one `@Disposes` parameter, or other parameters (injecting them is not supported yet);
* matches no producer method, or a producer that already has a disposer;
* disposes `String`, `Boolean` or `Double`: J2CL represents them as JS primitives, which cannot be tracked.

## 2.7. Events

CDI (Context and Dependency Injection) Events are a part of the CDI that allows for decoupled event handling within an application. They allow different components of an application to communicate with each other in a loosely coupled way. This is done through a publish-subscribe model where beans can fire events and other beans can observe and react to these events.

* Event Objects: These are instances of any Java class or type that serve as a carrier for information related to an event.
* Event Producers: These are the parts of the code that generate or fire events. Events are fired using an Event object, which is injected into the bean that wants to fire the event.
* Event Observers: These are methods in other beans that are annotated with the @Observes annotation. They listen for and react to events of a particular type.

```java
// Define an event object
public class PaymentEvent {
    private BigDecimal amount;

    // constructor, getters, and setters
}

// A bean that fires events
@ApplicationScoped
public class PaymentService {

    @Inject
    private Event<PaymentEvent> paymentEvent;

    public void makePayment(BigDecimal amount) {
        // business logic
        paymentEvent.fire(new PaymentEvent(amount));
    }
}

// A bean that observes events
@ApplicationScoped
public class PaymentAuditService {

    public void onPayment(@Observes PaymentEvent paymentEvent) {
        // logic to audit payment
        BigDecimal amount = paymentEvent.getAmount();
        System.out.println("Payment made: " + amount);
    }
}
```

* PaymentEvent is a simple POJO (Plain Old Java Object) that encapsulates information about a payment.
* PaymentService is a bean that makes payments and fires PaymentEvent events using the injected Event object.
* PaymentAuditService is a bean that observes PaymentEvent events. Its onPayment method is annotated with @Observes and will be called whenever a PaymentEvent is fired, allowing it to react to payments by logging them.

This example demonstrates how CDI Events allow for a clean, decoupled communication between different parts of an application. Beans can fire events without needing to know anything about what other beans might be observing those events, and beans can observe events without needing to know where those events come from.

tip: If PaymentAuditService is @ApplicationScoped/@Singleton and this bean has never been injected, new instance of PaymentAuditService will be created and the onPayment method will be called.

The event types are the runtime class of the event object together with all its superclasses and interfaces, whatever type the `Event<T>` was declared with. An observer is notified if the type it observes is one of them: `@Observes PaymentEvent` receives a `CardPaymentEvent` fired through an `Event<PaymentEvent>`, and so does an observer of an interface the event implements. Observers of the runtime class and its superclasses are notified first, most specific first, then observers of interfaces.

```java
public interface Auditable {}

public class CardPaymentEvent extends PaymentEvent implements Auditable { ... }

@ApplicationScoped
public class AuditLog {
    public void onAuditable(@Observes Auditable event) { ... } // notified for CardPaymentEvent
}
```

Events can be qualified by the qualifiers of the injected `Event`. An event has those qualifiers plus `@Any`, and `@Default` if it has no qualifier other than `@Named`. An observer with qualifiers is notified only for events that have all of them, member values included; an observer without qualifiers (or with only `@Any`) observes every event of its type, and `@Observes @Default` only unqualified events.

```java
@Inject
@Urgent
Event<PaymentEvent> urgentPayments;

public void onUrgent(@Observes @Urgent PaymentEvent event) { ... } // urgentPayments only
public void onPlain(@Observes @Default PaymentEvent event) { ... } // unqualified events only
public void onAll(@Observes PaymentEvent event) { ... }            // every PaymentEvent
```

`Event.select(...)` is not available, since the `Event` API in use offers only `fire`: inject one `Event` per set of qualifiers instead.

Observers are notified by ascending `@Priority` of the event parameter, across beans; an observer without `@Priority` has the default priority `APPLICATION + 500` (2500). Observers with equal priority have no defined order.

```java
public void first(@Observes @Priority(10) PaymentEvent event) { ... }   // notified first
public void last(@Observes @Priority(3000) PaymentEvent event) { ... }  // after observers without @Priority
```

An observer method is called on bean instances that already exist. A `@Dependent` instance receives events until it is destroyed or no longer referenced: the event registry does not keep it alive. An `@ApplicationScoped` or `@Singleton` bean is created by the first event it observes, and again by the next event after `BeanManager.destroyBean` destroyed it.

## 2.8 Lifecycle

The lifecycle of a bean includes its instantiation, initialization, use, and destruction.

Methods that Crysknife calls for you (`@PostConstruct`, `@PreDestroy`, observer methods, `@EventHandler` methods and the lifecycle methods of a page) may be private. There is one exception. When the annotation processors run under Turbine, which is the default of the J2CL Maven plugin (`annotationProcessorMode` `MAVEN`), the processor is given the classes of jar dependencies without their private methods. A private method of this kind that is declared in a class from a jar, in the bean itself or in one of its superclasses, cannot be called, and the build fails with an error that names the method. Make the method package-private or `protected`, or run the processors with javac (`annotationProcessorMode` `IGNORE_MAVEN`).

For a class from another module of the same build Crysknife cannot detect this: under Turbine such a private method is skipped without an error, so do not make these methods private there.

### 2.8.1 @PostConstruct

@PostConstruct is an annotation in Java used to mark a method for post-construction callback. The method annotated with @PostConstruct is called by the container once the bean has been constructed and dependency injection has been performed, but before the bean is made available for use. This allows the bean to perform any necessary initialization before it is used. The method annotated with @PostConstruct must return void, and take no parameters.
        
```java
@Dependent
public class MyBean {

    private String message;

    @PostConstruct
    private void init() {
        message = "Hello, World!";
    }

    public String getMessage() {
        return message;
    }
}
```

### 2.8.2 @PreDestroy

@PreDestroy is an annotation in Java that marks a method for pre-destruction callback. The method annotated with @PreDestroy is called by the container just before the bean is about to be destroyed. This gives the bean a chance to clean up any resources it has acquired during its lifecycle.

```java
@Dependent
public class MyBean {

    // Some resources
    private SomeResource resource;

    // ... other methods ...

    @PreDestroy
    public void cleanup() {
        resource.release();
    }
}
```

tip: If this bean has dependencies and are have @Dependent scope, they will be destroyed after the @PreDestroy method is called.

A `@Dependent` bean that is never destroyed (for example one obtained with `beanManager.lookupBean(...).getInstance()` and then dropped) is not kept alive by the container: once the application holds no reference to it, it is garbage-collected together with its `@Dependent` dependencies, its template DOM listeners and its `@IfRole` guards. Its `@PreDestroy` methods do not run in that case, so a bean that must release something outside itself (a timer, a subscription to another bean) still has to be destroyed explicitly or obtained through a `ManagedInstance`.

### 2.8.3 @Startup

@Startup (`jakarta.ejb.Startup`) is an annotation in Java that marks a bean for eager initialization. The bean annotated with @Startup will be initialized when the application starts up, rather than when it is first used. This is useful for beans that need to be initialized before they are used, such as beans that perform some initialization logic or setup some resources that are needed by other beans.


```java
import jakarta.ejb.Startup;

@Startup
@ApplicationScoped
public class MyBean {

    @Inject
    private SomeResource someResource;

    @PostConstruct
    public void init() {
        // Initialize someResource
    }
}
```
A bean, annotated with @Startup, must be a @ApplicationScoped/@Singleton bean. If it is not, the container will throw an exception.

## 2.9 Interceptors

Crysknife supports Jakarta Interceptors, allowing you to intercept method invocations using `@InterceptorBinding` and `@AroundInvoke` annotations. A bean with intercepted methods is created as a subclass generated at compile time, in J2CL and in the JRE alike. The subclass overrides each intercepted method to call the interceptors, which then call the bean's method. The interceptors are part of every call, so the Closure Compiler keeps a call even when its result is unused or the method has no other effect.

### 2.9.1 @InterceptorBinding

To create an interceptor, first define a custom interceptor binding annotation:

```java
@InterceptorBinding
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface Logged {}
```

Then create the interceptor class annotated with `@Interceptor` and your binding annotation:

```java
@Dependent
@Interceptor
@Logged
public class LoggingInterceptor {

    @AroundInvoke
    public Object intercept(InvocationContext ctx) throws Exception {
        System.out.println("Before: " + ctx.getParameters().length + " args");
        Object result = ctx.proceed();
        System.out.println("After: result = " + result);
        return result;
    }
}
```

An interceptor is `@Dependent` (CDI 4.0, 9.2): each instance of an intercepted bean gets its own instance of the interceptor, created with it, used for all its intercepted calls and destroyed with it, with its `@PreDestroy` method. Keep state shared by all the intercepted instances in a bean the interceptor injects, such as an `@ApplicationScoped` one. An interceptor that declares another scope, such as `@ApplicationScoped` or `@Singleton`, is a compile error.

### 2.9.2 @AroundInvoke

Apply the interceptor binding annotation to individual methods or to the entire class. A binding of the class applies to all its non-private, non-static, non-final methods, including those it inherits from its superclasses, except the methods of `Object` it does not override. A binding of a superclass applies too when the binding annotation is `@Inherited`. A binding placed on a method of a superclass applies to that method in every bean that inherits it.

A private, static or final method cannot be intercepted, nor can a package-private method of a superclass in another package. A class-level binding skips such methods; a binding placed on such a method itself is a compile error. The `@AroundInvoke` method of the interceptor must not be private either.

A bean with intercepted methods must not be final and must have a non-private constructor. Calls made by the bean to its own intercepted methods are intercepted too, but calls made while its constructor runs are not. The intercepted instance is that subclass, so `getClass()` returns it, not the bean class.

Method-level binding:

```java
@ApplicationScoped
public class GreetingService {

    @Logged
    public String greet(String name) {
        return "Hello, " + name + "!";
    }

    // This method is NOT intercepted
    public String notIntercepted() {
        return "No interception here";
    }
}
```

Class-level binding:

```java
@Logged
@ApplicationScoped
public class FullyInterceptedService {

    // All public business methods are intercepted
    public void doWork() { }

    public String process(String input) {
        return input.toUpperCase();
    }
}
```

The `InvocationContext` passed to the `@AroundInvoke` method provides:

* `getTarget()` — the bean instance being intercepted
* `getParameters()` — the method arguments (mutable array)
* `setParameters(Object[])` — replace the method arguments before proceeding
* `proceed()` — invoke the next interceptor in the chain or the original method
* `getContextData()` — a `Map<String, Object>` for passing data between interceptors in the chain

### 2.9.3 Interceptor ordering

When several interceptors apply to a method, they are called by ascending `@Priority` of the interceptor class: the lowest value is called first and is the outermost, the highest is the closest to the method. An interceptor without `@Priority` has `Interceptor.Priority.APPLICATION` (2000).

```java
@Dependent
@Interceptor
@Logged
@Priority(100)
public class LoggingInterceptor { ... }   // called first

@Dependent
@Interceptor
@Secured
@Priority(200)
public class SecurityInterceptor { ... }  // called by LoggingInterceptor's ctx.proceed()
```

### 2.9.4 Limitations

Because J2CL does not support `java.lang.reflect`, the following `InvocationContext` methods are **not available** and will throw `UnsupportedOperationException`:

* `getMethod()` — cannot return `java.lang.reflect.Method` in J2CL
* `getConstructor()` — cannot return `java.lang.reflect.Constructor` in J2CL

These methods are marked `@GwtIncompatible` in the Jakarta Interceptors API and are stripped by the J2CL transpiler. In JRE mode `getMethod()` returns the intercepted method, as declared by the bean class or by the superclass it inherits it from.

Additionally:
* Private, `static` and `final` methods cannot be intercepted
* `@PostConstruct` and `@PreDestroy` lifecycle methods are excluded from interception
* Interceptor classes must be `@Dependent`, or declare no scope

## 2.10 Decorators

CDI Decorators allow you to transparently wrap a bean's interface with additional behavior. Unlike interceptors (which are generic and cross-cutting), decorators are aware of the bean's business semantics — they implement the same interface and can selectively override methods.

### 2.10.1 @Decorator + @Delegate

To create a decorator, annotate a class with `@Decorator` and implement the same interface as the bean you want to decorate. Use `@Inject @Delegate` on a field to hold a reference to the original (or next) bean in the chain:

```java
public interface PaymentService {
    void pay(BigDecimal amount);
}

@ApplicationScoped
public class CreditCardPaymentService implements PaymentService {
    public void pay(BigDecimal amount) {
        // process credit card payment
    }
}

@Dependent
@Decorator
@Priority(1000)
public class LoggingPaymentDecorator implements PaymentService {

    @Inject
    @Delegate
    PaymentService delegate;

    public void pay(BigDecimal amount) {
        System.out.println("Payment of " + amount);
        delegate.pay(amount);
    }
}
```

When you inject `PaymentService`, the container returns the decorator. The decorator's `@Delegate` field receives the original bean:

```java
@Inject
PaymentService paymentService; // returns LoggingPaymentDecorator

@Inject
CreditCardPaymentService directService; // returns the original bean
```

A decorator is `@Dependent` (CDI 4.0, 10.1): an instance of the decorator is bound to an instance of the bean it decorates. The decorator of an `@ApplicationScoped` or `@Singleton` bean has one instance, like the bean; each instance of a `@Dependent` bean gets its own decorator, destroyed with it. A decorator that declares another scope is a compile error.

### 2.10.2 Decorator Chains

Multiple decorators for the same interface are ordered by `@Priority` (lowest value = innermost, closest to the original bean):

```java
@Decorator @Priority(1000)
public class LoggingDecorator implements PaymentService { ... }

@Decorator @Priority(2000)
public class SecurityDecorator implements PaymentService { ... }
```

Call chain: `SecurityDecorator → LoggingDecorator → CreditCardPaymentService`

### 2.10.3 Limitations

* Only interface-based decoration is supported — you cannot decorate a concrete class directly
* Decorator classes must be `@Dependent`, or declare no scope
* Each decorator must have exactly one `@Inject @Delegate` field

## 2.11 BeanManager

is a fundamental interface that provides access to the CDI container. It allows developers to programmatically interact with the CDI container to obtain beans or destroy them. This is especially useful in scenarios where dynamic lookup or programmatic interactions with the CDI container are required.

Here some useful cases:

* Obtaining a bean instance by its type and qualifiers
* Obtaining all beans of a certain type and qualifiers
* Destroying a bean instance

```java
@ApplicationScoped
public class MyBean {

    @Inject
    private BeanManager beanManager;

    public void doSomething() {
        // Obtain a bean instance by its type
        MyOtherBean myOtherBean = beanManager.lookupBean(MyOtherBean.class).get();

        // Obtain a bean instance by its type and qualifiers
        MyOtherBean myOtherBean = beanManager.lookupBean(MyOtherBean.class, MyQualifier.class).get();

        // Obtain all beans of a certain type and qualifiers
        Set<MyOtherBean> myOtherBeans = beanManager.lookupBeans(MyOtherBean.class);

        // Destroy a bean instance
        beanManager.destroyBean(myOtherBean);
    }
}
```

### 2.11.1 ManagedInstance and Instance

In the context of CDI Instance<T> is a part of the CDI API that provides a way to obtain instances of a certain bean type T dynamically at runtime. It acts as a programmatic client for beans;

```java
@ApplicationScoped
public class MyBean {

    @Inject
    private Instance<MyOtherBean> myOtherBeanInstance;

    public void doSomething() {
        MyOtherBean myOtherBean = myOtherBeanInstance.get();

    }
}
```

ManagedInstance<T> do pretty much the same thing as Instance<T>, but it also allows you to destroy the bean instance when you are done with it. This is useful in scenarios where you want to obtain a bean instance dynamically, use it, and then destroy it.

Both Instance<T> and ManagedInstance<T> are iterable, allowing you to iterate over all the beans of a certain type.

With `@Any` the iteration covers every bean of the type whatever its qualifiers, beans from producer methods included. `@Any` together with a qualifier narrows it to the beans that carry that qualifier.

```java
@Inject
@Any
private Instance<PaymentService> all;      // every PaymentService: unqualified, @PayPal, produced

@Inject
@Any
@PayPal
private Instance<PaymentService> payPal;   // only the @PayPal beans
```

## 2.12 Providers

`@io.crysknife.client.ioc.IOCProvider` makes a type injectable that is not a bean itself: the provider class creates the instances. The class must be public, not abstract, and implement one of two interfaces.

`jakarta.inject.Provider<T>`: `get()` returns the instance.

```java
@Singleton
@IOCProvider
public class ClockProvider implements Provider<Clock> {

    private final Clock clock = new Clock();

    @Override
    public Clock get() {
        return clock;
    }
}

@Inject
private Clock clock; // ClockProvider.get()
```

`io.crysknife.client.ioc.ContextualTypeProvider<T>`: `provide` also receives the type arguments and the qualifiers of the injection point, so one provider can serve differently parameterized or qualified points.

```java
@IOCProvider
public class StoreProvider implements ContextualTypeProvider<Store> {

    @Override
    public Store provide(Class<?>[] typeargs, Annotation[] qualifiers) {
        return new Store(typeargs[0]);
    }
}

@Inject
private Store<Order> orders;        // typeargs = {Order.class}

@Inject
@Named("archive")
private Store<Order> archive;       // qualifiers contain @Named("archive")
```

The provided type can be injected into fields and constructor parameters. The provider is a managed bean: it can have a scope and its own `@Inject` fields. It is called for every injection point, so a provider that must hand out a single instance keeps it in a field, as `ClockProvider` does.

# 3.0 UI Components

disclaimer: HTML Templated engine is re-implementation of Errai UI templated engine. It's not 100% compatible with Errai UI templated engine.
Some of parts of the documentation are taken from Errai UI documentation. All credits goes to Errai UI team.

A Crysknife component consists of a Java class (the templated bean), an HTML file (the template), and an optional CSS file (the template stylesheet). The template and template stylesheet describe the look of your component. The templated bean uses the @DataField annotation to declare mappings between fields in the templated bean and elements in the template.

## 3.1. Basic templated bean

Here is a basic templated bean with no Java fields mapped to UI elements. Templated bean must implement IsElement interface.

```java
@Templated
@Dependent
public class LoginForm implements IsElement {

}
```
Annotating the type with @Templated and no argument declares that this bean should have a template file LoginForm.html and optionally a stylesheet LoginForm.css in the same package as LoginForm.java

The stylesheet can also be named explicitly with `@Templated(stylesheet = "login.css")`. It is
installed once per bean class, as a constructed stylesheet in `document.adoptedStyleSheets`
(supported by Chrome 73+, Firefox 101+, Safari 16.4+), not as a `<style>` element. This has three
consequences:

* a strict `style-src` Content Security Policy does not block it, no `'unsafe-inline'` or nonce is needed;
* the stylesheet is wrapped in the cascade layer `@layer crysknife.components { ... }`, so the page's own CSS outside layers (a theme, application styles) overrides component rules whatever their specificity, with no need for a more specific selector; `@namespace` rules, which are only valid at the top level, are moved above the layer, where they still apply to the rules inside it;
* `@import` is not allowed in template stylesheets (browsers ignore it in adopted stylesheets), and the build fails if one is found. Inline the imported CSS or load it with a `<link>` element.

Cascade layers are supported by Chrome 99+, Firefox 97+ and Safari 15.4+, all older than the adopted
stylesheet requirement above. Things to know about the layer:

* `!important` works the other way round in layers: an `!important` declaration of a component beats
  an `!important` declaration of the page outside layers;
* if the page uses layers of its own, it can place the component layer among them with a layer
  statement before its other CSS, e.g. `@layer reset, crysknife.components, theme;`. Without one,
  `crysknife.components` comes after every layer the page declares, so it overrides them;
* the processor option `-Acrysknife.cssLayer=<name>` (in the `compilerArgs` of `maven-compiler-plugin`)
  picks another layer name, such as `app.widgets`; `-Acrysknife.cssLayer=none` installs template
  stylesheets without a layer, as before 0.14, where component rules win over page rules of the same
  specificity.

Template stylesheets are plain CSS. LESS (`.less`) and Closure Stylesheets (`.gss`) files are not
supported: the build fails if one is named in `@Templated` or found next to the bean. Rename the file
to `.css` and use standard CSS (custom properties, nesting) in place of preprocessor syntax.

## 3.2. Custom template names
When no argument is provided to @Templated, Crysknife looks in the current package for a template file having the simple class name of the templated bean, suffixed with .html. But @Templated accepts an argument to define an alternatively named or located template, as in the proceeding example.

```java
@Templated("my-template.html")
@Dependent
public class LoginForm implements IsElement {
    /* Looks for my-template.html in LoginForm's package */
}
```

The processor looks for template and stylesheet files, in this order, with the class loader of the annotation processor, then in the `Filer` locations `SOURCE_PATH`, `SOURCE_OUTPUT`, `CLASS_PATH`, `CLASS_OUTPUT` and `ANNOTATION_PROCESSOR_PATH`; the first match wins. A location the compiler does not support is skipped: Turbine, which the J2CL Maven plugin runs unless `annotationProcessorMode` is `IGNORE_MAVEN`, has no `SOURCE_PATH`. Files are read as UTF-8 from wherever they are found, a jar included. A file that exists but cannot be read fails the build.

A template generated by another annotation processor is found only if it exists before Crysknife's processor runs. With Turbine, a file another processor creates becomes visible in the next processing round, and creating only resources starts no new round, so such a template is not found.

## 3.3. Create an HTML template

Templates in Errai UI may be designed either as an HTML snippet or as a full HTML document. You can even take an existing HTML page and use it as a template. With either approach, the id, class, and data-field attributes in the template identify elements by name. These elements and their children are used in the component to add behavior, and use additional components to add functionality to the template. There is no limit to how many templated beans may share a given HTML template.

### 3.3.1. Using an HTML fragment as a template

Here is a simple HTML fragment for a login form to accompany our @Templated LoginForm bean.

```html
<form>
  <legend>Log in to your account</legend>
  <label for="username">Username</label>
  <input id="username" type="text" placeholder="Username">
  <label for="password">Password</label>
  <input id="password" type="password" placeholder="Password">
  <button>Log in</button>
  <button>Cancel</button>
</form>
```
This fragment can be used with our previous @Templated LoginForm declaration as is.

Without a fragment selector, the template has exactly one top-level element, its root. A second
top-level element fails the build instead of being dropped; `<script>` and `<style>` elements next
to the root (handy for previewing the file) are ignored.

The content of the root element reaches the DOM as it is written in the template: whitespace, line
breaks and indentation included. Text under `white-space: pre` keeps its spaces, and whitespace
between elements becomes text nodes, exactly as if the browser had parsed the file itself.

### 3.3.2. Select a fragment from a larger HTML template

You can also use a full HTML document that is more easily previewed during design. When doing this you must specify the location of the component’s root DOM Element within the template file using a "data-field" or id attribute matching the part of the @Templated value after `#`. The first matching element in the document is used. `@Templated("#login-form")`, without a file name, selects the fragment from the default template file (`LoginForm.html`). There is no limit to how many templated beans may share a single HTML template.

```java
@Templated("my-template.html#login-form")
@Dependent
public class LoginForm implements IsElement {
   /* Specifies that <... id="login-form"> be used as the root Element of this component */
}
```

```html
<!DOCTYPE html>
<html lang="en">
<head>
    <title>A full HTML document</title>
</head>
<body>
    <div>
        <form id="login-form"> 
          <legend>Log in to your account</legend>
          <label for="username">Username</label>
          <input id="username" type="text" placeholder="Username">
          <label for="username">Password</label>
          <input id="password" type="password" placeholder="Password">
          <button>Log in</button>
          <button>Cancel</button>
        </form>
    </div>
    <hr>
    <footer id="theme-footer">
        <p>(c) Company 2023</p>
    </footer>
</body>
</html>
```

The HTML id value of this form Element matches the #login-from part from the @Templated("my-template.html#login-from") declaration. That means that this element will be used as the root of the component defined by LoginForm.java. Note that we could also have used data-field="login-form" to the same effect.

Multiple components may use the same template, specifying any elements as a their root elements. In particular, note that two or more components may declare the same DOM element of this template file as their root elements; there is no conflict because are each components instantiated with a unique copy of the template DOM rooted at the specified element at runtime (or from the root element if a fragment is not specified.)

For example, the component below also uses the same template file by referencing the template name, and specifying a fragment.
```java
@Templated("my-template.html#theme-footer")
@ApplicationScoped
public class Footer implements IsElement {
   /* Specifies that <... id="theme-footer"> be used as the root Element of this Widget */
}
```

### 3.3.3. Using a single component instance

As with most other features of Crysknife, dependency injection with CDI is the programming model of choice, so when interacting with components defined using Crysknife UI, you should always @Inject references to your components.

In this example we use a single Crysknife UI component by injecting it and adding it to the DOM.

```java
@Application
public class Application {

   @Inject
   private TemplatedBean component;

    @GWT3EntryPoint
    public void onModuleLoad() {
        new ApplicationBootstrap(this).initialize();
    }

   @PostConstruct
   public void init() {
     DomGlobal.body.appendChild(component.getElement());
   }

}
```

### 3.3.4. Adding behaviour to your components

Now that we know how to create a @Templated bean and an HTML template, we can start wiring in functionality and behavior; this is done by annotating fields and methods to replace specific sub-elements of the template DOM. We can even replace portions of the template with other Errai UI components!

#### 3.3.4.1. Annotate Elements in the template with @DataField

In order to substitute elements into the template DOM you must annotate fields in your templated bean with @DataField and mark the HTML template element with a correspondingly named data-field or id attribute. All replacements happen while the component is being constructed; thus, fields annotated with @DataField must either be @Injected or manually initialized when the templated bean is instantiated. A @DataField field that is `null` at that point receives the template element itself.

Names are compared as plain strings, so any value works (`data-field="1st"`, `data-field="a.b"`). The first element with a matching data-field is used, then the first with a matching id; a name that matches several elements is reported as a warning, a name that matches none fails the build. The type of a field must fit the tag of its element (an `HTMLInputElement` field needs an `<input>`), whether the element is matched by data-field or by id. A field of a superclass typed by its type variable (`@DataField T box` in `Base<T extends HTMLElement>`) has the type the bean gives it: `HTMLInputElement` in `Page extends Base<HTMLInputElement>`. Each template element belongs to one @DataField: two fields that end up at the same element (the same name twice, also through a superclass, or one field by the data-field and another by the id of that element) fail the build. All template elements are located before any of them is replaced, so a data field of the outer template is never taken from the markup of a nested component, even if that component uses the same data-field names.

```java
/*
* Here the template file is implicitly LoginForm.html.
* The root element has id or data-field "form".
*/
@Dependent
@Templated("#form")
public class LoginForm implements IsElement {

   // This is the root element of the template, for adding this component to the DOM.
   @Inject
   @DataField
   private HTMLFormElement form;

   // If not otherwise specified, the name to match in the HTML template defaults
   // to the name of the field; in this case, the name would be "username"
   @Inject
   @DataField
   private HTMLInputElement username;

   // The name to reference in the template can also be specified manually
   @Inject
   @DataField("pass")
   private HTMLInputElement password;

   // We can also choose to instantiate our own data fields. Injection is not required.
   @DataField
   private HTMLButtonElement submit = (HTMLButtonElement) document.createElement("button");

   @PostConstruct
   public void init() {
       password.type = "password";
   }
}
```

#### 3.3.4.2. Allowed DataField types

The following types are allowed for @DataField fields:
* HTMLElement and its subtypes
* IsElement and its subtypes
* other elemental2 `Element` types, such as `SVGElement`

A field of any other type fails the build.

`@DataField` fields and `@EventHandler` methods may be declared in superclasses of the templated bean, private ones included, and `getElement()` may be inherited too. A superclass handler that a subclass overrides with another `@EventHandler` method is registered once.

##### Replacing template elements

The bean's element takes the place of the template element:

* with `@DataField(strategy = ConflictStrategy.USE_TEMPLATE)` (the default) it gets every attribute of the template element, overwriting its own;
* with `ConflictStrategy.USE_BEAN` it keeps its own attributes and only gets the ones it lacks;
* `class` is the exception under both strategies: the classes of the template element are added to the bean's own, so a component keeps the classes it styles itself with (for example a PatternFly component's) and the template can add layout classes;
* in both cases the children of the template element are moved into the bean's element only if that element is empty. A nested component keeps its own markup; placeholder text in the outer template is dropped.

##### The root element

If the templated bean implements `getElement()`, its result is the root of the component, usually a `@DataField` bound to the template's root. Otherwise the root is created from the template's root tag (a `<form>` template gives an `HTMLFormElement`), and the tag must fit the type argument of `IsElement<E>`, or the build fails. `IsElement<E>` may also come from a superclass, `E` included (`class Page extends Base<HTMLDivElement>`); a bean that leaves `E` a type variable is not checked. Table parts (`<tr>`, `<td>`, `<tbody>`, ...) can be template roots too.

#### 3.3.4.3. Event handlers

It's very handy to bind a user or DOM event handlers to your components. Crysknife UI provides a set of annotations to make this easy.

```java
@Dependent
@Templated
public class WidgetAndElementHandlerComponent implements IsElement<HTMLDivElement> {

   @Inject
   @DataField
   private HTMLDivElement root;

   @EventHandler("input")
   public HTMLDivElement getElement() {
        return root;
   }
   // Handles dblclick events for the element in the
   // template with id/class/data-field="button".
   @EventHandler("button")
   public void onClick(@ForEvent("dblclick") MouseEvent e) {
     // do something
   }

}
```

Note: MouseEvent is a elemental2 class.

An event handler method takes exactly one parameter, an `elemental2.dom.Event` (or a subtype)
annotated with `@ForEvent`, and returns `void`. Each name in `@EventHandler` must be a
`@DataField` of the bean; `@EventHandler` without a name binds to the root element. Violations are
reported as compile errors on the method. The data field can be any element, SVG ones included: an
`<svg>` or `<circle>` of the template is bound to a field of type `elemental2.dom.Element`.

#### 3.3.4.4. Mutation observers: @OnAttach and @OnDetach

A method annotated with `@OnAttach` or `@OnDetach` is called when an element of the bean is added to or removed from the document. The annotation value is the name of the field that holds the element.

```java
@Dependent
@Templated
public class Panel implements IsElement<HTMLDivElement> {

    @Inject
    @DataField
    protected HTMLDivElement content;

    @OnAttach("content")
    protected void onAttach(MutationRecord record) {
        // content is in the document now
    }

    @OnDetach("content")
    protected void onDetach(MutationRecord record) {
        // content has been removed from the document
    }
}
```

The method takes exactly one parameter of type `elemental2.dom.MutationRecord` and must not be private or static. The field must not be private or static either, and its type must be `HTMLElement` or a subtype. The listeners are removed when the bean is destroyed. The same listeners can be added and removed by hand through an injected `io.crysknife.ui.mutationobserver.client.MutationObserver`.

### 3.3.5. Content Security Policy and Trusted Types

Trusted Types are opt-in. A page without a Content Security Policy, or with one that does not
mention Trusted Types, needs no configuration: templates render as usual.

Crysknife templates also work on pages that enforce [Trusted Types](https://developer.mozilla.org/en-US/docs/Web/API/Trusted_Types_API).
The HTML of every `@Templated` bean is inserted through a Trusted Types policy named `crysknife`.
If the page enforces Trusted Types and restricts the allowed policies with the `trusted-types`
directive, it has to list that name:

```
Content-Security-Policy: require-trusted-types-for 'script'; trusted-types crysknife
```

| Content-Security-Policy | Result |
|---|---|
| none, or no Trusted Types directives | templates render, the policy is used where the browser supports it |
| `trusted-types other-policy` (names restricted, nothing enforced) | templates render with plain assignments |
| `require-trusted-types-for 'script'; trusted-types crysknife` | templates render through the policy |
| `require-trusted-types-for 'script'; trusted-types other-policy` | rendering a template throws an `IllegalStateException` that names the missing `trusted-types crysknife` |

The policy is not a pass-through:

* `createHTML` accepts only template HTML, while a generated factory parses it. Each template is
  parsed once into a `<template>` element, and every bean instance gets a copy of its content.
  No public API passes a runtime string to `innerHTML`.
* `createScript` is not defined, so `ScriptInjector.fromString(...)` is rejected under
  enforcement. Load scripts with `ScriptInjector.fromUrl(...)` instead.
* `createScriptURL` (used by `ScriptInjector.fromUrl` and `SafeHtmlUtils.setScriptSrc`) accepts
  http(s) URLs of the page's own origin, plus URLs under one of the comma-separated entries of the
  `crysknife.trustedtype.script.url.allowlist` define. An entry is an absolute URL; a script URL is
  under it if it has the same origin (scheme, host and port) and its path is the entry's path or
  below it, compared by whole segments. So `https://cdn.example.com` allows everything on that
  host but not `https://cdn.example.com.evil.example/`, and `https://cdn.example.com/v1` allows
  `/v1/lib.js` but not `/v1-other/lib.js`. Other URLs are assigned as plain strings, which only
  an enforcing page rejects.

Both names can be changed with defines of the `j2cl-maven-plugin`:

```xml
<defines>
  <crysknife.trustedtype.policy.name>my-policy</crysknife.trustedtype.policy.name>
  <crysknife.trustedtype.script.url.allowlist>https://cdn.example.com/</crysknife.trustedtype.script.url.allowlist>
</defines>
```

With a custom policy name, the directive must list that name instead: `trusted-types my-policy`.

A policy name can be created only once per page unless the directive allows duplicates. When two
Crysknife applications share a page, either give each its own policy name (and list both), or add
`'allow-duplicates'`: `trusted-types crysknife 'allow-duplicates'`. Otherwise the second
application's templates fail to render under enforcement, with an `IllegalStateException` that
says so.

Template stylesheets are adopted stylesheets (see [3.1](#31-basic-templated-bean)), so they work
under a strict `style-src` as well. A `style="..."` attribute in template HTML is still an inline
style, which `style-src` without `'unsafe-inline'` blocks; move such styles into the stylesheet.

## 3.4. Crysknife UI Navigation
Crysknfife offers a system for creating applications that have multiple bookmarkable pages.

### 3.4.1. Declaring a Page

To declare a page, annotate any subclass of IsElement templated component with the @Page annotation:

```java
@Page
@Templated
@Dependent
public class ComponentPage implements IsElement {
  // Anything goes...
}
```

By default, the name of a page is the simple name of the class that declares it. In the above example, ComponentPage will be displayed when the location bar ends with #ComponentPage. If you prefer a different page name, use the @Page annotation’s path attribute:
```java
@Page(path = "my-page")
@Templated
@Dependent
public class ComponentPage implements IsElement {
  // Anything goes...
}
```

A path may hold path parameters in braces, such as `items/{id}/detail`. Every other character matches only itself, so `v1.0` does not match `v1x0`. Two pages may not have the same path: paths that differ only in a leading slash or in the names of their parameters (`items/{id}` and `/items/{key}`) are reported at compile time. When several paths match a URL, the most specific one wins: the one with fewer parameters, so `items/new` is chosen over `items/{id}`, and then the one with the longer text before its first parameter.

### 3.4.2. The Default (Starting) Page
Each application must have exactly one default page. This requirement is enforced at compile time. This default page is displayed when there is no fragment ID present in the browser’s location bar.

Use the role = DefaultPage.class attribute to declare the default starting page, like this:

```java
@Page(role = DefaultPage.class)
@Templated
@ApplicationScoped
public class WelcomePage implements IsElement {
  // Anything goes...
}
```

Pages are looked up as CDI beans, so you can inject other CDI beans into fields or a constructor. Pages can also have @PostConstruct and @PreDestroy CDI methods.

### 3.4.3. Page Roles

DefaultPage is just one example of a page role. A page role is simply an interface used to mark @Page types. The main uses for page roles:

Using the Navigation singleton, you can look up all pages that have a specific role.
If a role is unique (as is the case with DefaultPage) then it should extend UniquePageRole, making it possible to navigate to the page by its role. At most one page may have a unique role; a second one is reported at compile time.

The built-in unique roles are `DefaultPage`, `PageNotFound` (shown for a URL or page name that matches no page; without one the default page is shown), `LoginPage` and `SecurityError` (see 3.4.7.3).

To go to a page by its role, inject a `TransitionToRole`:

```java
@Inject TransitionToRole<LoginPage> toLogin;

void onSessionExpired() {
  toLogin.go();
}
```

### 3.4.4. Page Lifecycle

There are five annotations related to page lifecycle events: @PageShowing, @PageShown, @PageHiding, @PageHidden and @PageUpdate. These annotations designate methods so a page widget can be notified when it is displayed, hidden, or its state is updated with `Navigation.updateState(...)`:

```java
@Page
@Templated
@ApplicationScoped
public class ItemPage implements IsElement {

  @PageShowing
  private void preparePage() {
  }

  @PageHiding
  private void unpreparePage() {
  }
  // Anything goes...
}
```

A page has at most one method of each kind; it returns `void` and may take these optional parameters, in any order:

| Annotation | Parameters |
|---|---|
| `@PageShowing` | `HistoryToken`, `NavigationControl` |
| `@PageShown`, `@PageUpdate` | `HistoryToken` |
| `@PageHiding` | `NavigationControl` |
| `@PageHidden` | none |

The `HistoryToken` is the address the page is shown or updated with, handy for keys not known at compile time. A method that takes the `NavigationControl` decides when navigation goes on: the page is shown (or hidden) only once it calls `control.proceed()`, so it can wait for data or ask the user first. Without that parameter navigation proceeds right after the method returns.

While a `@PageHiding` method holds the navigation, the URL keeps showing the current page, also when the user opened another URL; it changes once the method calls `control.proceed()`. A method that never proceeds keeps the user on the page. The requested page is created before `@PageHiding` is called; if it is `@Dependent` and is not shown after all, it is destroyed: when another navigation takes the place of the held one, whose control then does nothing, or when the method redirects or interrupts.

`Navigation.updateState(state)` changes the state of the current page without showing it again: it calls `@PageUpdate` and puts the new state in the URL, in a new history entry, so a reload keeps it.

Every navigation fires a CDI `NavigationEvent` right before `@PageShowing`. Its `PageRequest` holds the page name and the state: a key with one value maps to that value, a key with several to the list of them.

```java
void onNavigation(@Observes NavigationEvent event) {
    analytics.track(event.getPageRequest().getPageName(), event.getPageRequest().getState());
}
```

### 3.4.5. Following a Manual Link

To follow a manual link, simply call the go() method on an injected TransitionTo object. For example:

```java
@Page(role = DefaultPage.class)
@Templated
@ApplicationScoped
public class WelcomePage implements IsElement {

  @Inject TransitionTo<ItemListPage> startButtonClicked;

  public void onStartButtonPressed(ClickEvent e) {
    startButtonClicked.go();
  }

}
```

`go()` adds an entry to the browser history. `replace()` puts the page in place of the current entry instead, so the back button skips the page shown now. Use it after a step that should not be visited again, such as a submitted form. `Navigation` offers the same as `replace(Class, Multimap)` and `replaceWithRole(Class)`.

```java
@Inject TransitionTo<OrderDonePage> done;

void onOrderSubmitted() {
  done.replace();
}
```

A link to a page is a `TransitionAnchor`: an `<a>` element whose `href` is the URL of the page. A plain click navigates within the application; a click with Ctrl, Cmd, Shift or Alt, or with the middle button, is left to the browser, which opens the URL in a new tab or window. `TransitionAnchorFactory` makes links with state:

```java
@Inject TransitionAnchorFactory<ItemPage> itemLinks;

HTMLAnchorElement linkTo(Item item) {
  HTMLAnchorElement link = itemLinks.get("id", item.getId()).getElement();
  link.textContent = item.getName();
  return link;
}
```

When the navigation goes elsewhere on its own, it replaces the entry too. This happens when a security check or a navigation filter redirects a URL the user opened, when `@PageShowing` redirects with `control.redirect(...)` or `control.redirectToRole(...)`, or when an invalid URL leads to the not-found or default page. Going back then does not land on the URL that redirects again.

### 3.4.6. Page State (URL Parameters)

Use the `@PageState` annotation to bind fields in a `@Page` bean to URL query parameters. The navigation framework automatically injects values from the hash fragment before `@PageShowing` is called, and re-injects on `@PageUpdate` when the URL changes while staying on the same page. They are not injected again before `@PageShown`, so a value changed in `@PageShowing` stays.

#### Supported types

**Scalar types:** `String`, `int`/`Integer`, `long`/`Long`, `boolean`/`Boolean`, `double`/`Double`, `float`/`Float`, `short`/`Short`, `byte`/`Byte`.

**List types** (for multi-valued parameters): `List<String>`, `List<Integer>`, `List<Long>`, `List<Boolean>`, `List<Double>`, `List<Float>`, `List<Short>`, `List<Byte>`.

#### Basic usage

```java
@Page(path = "search")
@Templated
@ApplicationScoped
public class SearchPage implements IsElement<HTMLDivElement> {

    @PageState
    String query;              // #search?query=hello

    @PageState
    int page;                  // #search?page=2

    @PageState
    List<String> tags;         // #search?tags=java&tags=j2cl → ["java", "j2cl"]

    @PageState
    List<Integer> ids;         // #search?ids=1&ids=2&ids=3 → [1, 2, 3]

    @PageShown
    void onShown() {
        // query = "hello", page = 2, tags = ["java", "j2cl"], ids = [1, 2, 3]
    }
}
```

#### Custom parameter names

By default, the query parameter name matches the field name. Use the `value` attribute to map to a different name:

```java
@PageState("q")
String query;  // reads from ?q=...
```

#### Default values

Use `defaultValue` to provide a fallback when the parameter is absent:

```java
@PageState(defaultValue = "1")
int page;  // defaults to 1 when ?page is missing

@PageState(defaultValue = "true")
boolean active;
```

If no default is specified and the parameter is absent, scalar fields are reset to `null` (`0` or `false` for primitives) and list fields receive an empty list, so a page that is shown again, or updated, never keeps the value of an earlier address.

**Note:** `defaultValue` is not supported for `List` fields — this is enforced at compile time.

#### Navigating with state

Pass page state through `TransitionTo` using a `Multimap`:

```java
@Inject
TransitionTo<SearchPage> toSearch;

public void search(String query, List<String> tags) {
    Multimap<String, String> state = ImmutableMultimap.of();
    state.put("query", query);
    tags.forEach(tag -> state.put("tags", tag));
    toSearch.go(state);
}
```

Keys and values are percent-encoded in the URL the way `encodeURIComponent` encodes them, so a value may hold spaces, non-ASCII characters or `? / & = %`: `{"query": "a&b c"}` becomes `#search?query=a%26b%20c`. Values read from the URL, including a URL typed by hand, are decoded before they reach `@PageState` fields and path parameters.

### 3.4.7. Page Security

Crysknife integrates Jakarta Security annotations with the navigation system to protect pages based on user roles. Security guards are generated at compile time and check the `SecurityContext` before allowing navigation to a page.

Add the security dependency:

```xml
<dependency>
    <groupId>io.crysknife.extensions</groupId>
    <artifactId>crysknife-security-api</artifactId>
    <version>${crysknife.version}</version>
</dependency>
```

#### 3.4.7.1. SecurityContext

`SecurityContext` is an `@ApplicationScoped` bean that holds the current user's identity and roles. Populate it after authentication (e.g., from an OIDC/REST endpoint):

```java
@Inject
SecurityContext securityContext;

void onLoginComplete(String username, String[] roles) {
    securityContext.setUser(new UserImpl(username, roles));
}
```

Key methods:
* `isLoggedIn()` — returns `true` if a non-anonymous user is set
* `isUserInRole(String role)` — checks if the user has a specific role
* `isUserInAllRoles(String... roles)` — checks if the user has all specified roles
* `getUser()` — returns the current `User`
* `setUser(User user)` — sets the authenticated user
* `reset()` — clears the user (logout)
* `addChangeListener(Runnable listener)` — registers a callback invoked whenever `setUser()` is called (useful for reactive UI updates)

#### 3.4.7.2. @RolesAllowed, @DenyAll and @PermitAll

Annotate `@Page` classes with Jakarta Security annotations to restrict access:

```java
@Page(path = "admin")
@RolesAllowed("admin")
@Templated
@Singleton
public class AdminPage implements IsElement<HTMLDivElement> {
    // Only accessible to users with the "admin" role
}

@Page(path = "dashboard")
@RolesAllowed({"user", "admin"})
@Templated
@Singleton
public class DashboardPage implements IsElement<HTMLDivElement> {
    // Requires the "user" OR the "admin" role
}

@Page(path = "disabled")
@DenyAll
@Templated
@Singleton
public class DisabledPage implements IsElement<HTMLDivElement> {
    // Always blocked, redirects to SecurityError page
}
```

When a user navigates to a protected page:
1. If not logged in → redirects to the page with `LoginPage` role
2. If logged in but without any of the listed roles → redirects to the page with `SecurityError` role. As in Jakarta, one of the roles is enough; `@IfRole` (below) differs and requires all of its roles
3. `@DenyAll` → always redirects to `SecurityError`, regardless of authentication

The check runs before anything else: the protected page is not created (no `@PostConstruct`), and the page shown so far stays until the redirect target replaces it.

Pages without security annotations (or with `@PermitAll`) are accessible to everyone. `@PermitAll` wins over `@RolesAllowed` and `@DenyAll` on the same page: such a page is not checked.

#### 3.4.7.3. LoginPage and SecurityError Roles

You must define pages with `LoginPage` and `SecurityError` roles to handle security redirects:

```java
@Page(role = LoginPage.class)
@Templated
@Singleton
public class MyLoginPage implements IsElement<HTMLDivElement> {
    // Shown when an unauthenticated user tries to access a protected page
}

@Page(role = SecurityError.class)
@Templated
@Singleton
public class AccessDeniedPage implements IsElement<HTMLDivElement> {
    // Shown when a user lacks the required roles
}
```

`LoginPage` and `SecurityError` are `UniquePageRole` markers from `io.crysknife.ui.navigation.client`. Each application using security guards must have exactly one page for each role.

#### 3.4.7.4. @IfRole — Element-Level Security

While `@RolesAllowed` and `@DenyAll` protect entire pages, `@IfRole` provides fine-grained control over individual DOM elements within a page. It hides or shows `@DataField` elements based on the current user's roles.

```java
@Page(path = "home")
@Templated
@Singleton
public class HomePage implements IsElement<HTMLDivElement> {

    @Inject @DataField @IfRole("user")
    HTMLDivElement userSection;

    @Inject @DataField @IfRole("admin")
    HTMLDivElement adminPanel;

    @Inject @DataField @IfRole({"user", "admin"})
    HTMLDivElement superSection;  // requires ALL listed roles
}
```

How it works:
* At compile time, the annotation processor generates a `SecurityContext` role check for each `@IfRole`-annotated `@DataField`
* The element's `style.display` is set to `"none"` when the user lacks the required roles; when the user gets them, the inline `display` the element had before (for example `style="display: flex"` of the template) is restored. An element the user may see from the start is not touched
* A change listener is registered on `SecurityContext` so visibility updates reactively when the user logs in or out — no page reload required; it is removed when the bean is destroyed
* The data field can be an element (HTML or SVG, e.g. a field of type `elemental2.dom.Element`) or a component (`IsElement`); for a component its root element is shown or hidden
* Multiple roles use AND semantics (all roles must be present), consistent with `@RolesAllowed`

The `@IfRole` annotation targets fields only:

```java
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface IfRole {
    String[] value();
}
```

**Why `@IfRole` instead of `@RolesAllowed`?** The Jakarta `@RolesAllowed` annotation can only target `TYPE` and `METHOD`, not `FIELD`. `@IfRole` fills this gap for element-level security in templates.

**Note:** `@IfRole` hides elements via CSS (`display: none`). The element remains in the DOM — this is a UI convenience, not a security boundary. Sensitive data should still be protected server-side.

### 3.4.8. Navigation Filters

A navigation filter decides whether a navigation goes on before the page is created. Every bean that implements `NavigationFilter` takes part. Filters run after the page's own security check, ordered by `priority()` with lower values first (the default is 0):

```java
@ApplicationScoped
public class AccessFilter implements NavigationFilter {

  @Inject Session session;

  @Override
  public Redirect filter(NavigationRequest request) {
    if (request.getPageType() == AdminPage.class && !session.isAdmin()) {
      return Redirect.toRole(LoginPage.class);
    }
    if (session.isLocked()) {
      return Redirect.stay();
    }
    return null; // go on
  }
}
```

`NavigationRequest` gives the page about to be shown (`getPageName()`, `getPageType()`), its state (`getState()`), and the page shown now (`getCurrentPageName()`, or null on the first navigation).

Returning `null` lets the next filter decide. The first filter that returns a `Redirect` ends the round:

- `Redirect.to(Page.class)` or `Redirect.to(Page.class, state)` goes to another page.
- `Redirect.toRole(Role.class)` goes to the page with that unique role.
- `Redirect.stay()` cancels the navigation. The current page stays and is not hidden, and a URL the user opened is changed back to it. If no page is shown yet, nothing is shown.

In every case the requested page is not created and the current page gets no `@PageHiding`. Filters are asked once per navigation, so a redirect target is filtered too: a filter that always redirects ends in a `RedirectLoopException`. To ask the user before leaving a page, use `@PageHiding` with a `NavigationControl` instead (see 3.4.4).

## 3.5. Internationalization (i18n)

Crysknife provides compile-time internationalization using Closure Compiler's `goog.getMsg()` and XTB translation files. Translations are resolved at compile time — no runtime lookups or Map-based dictionaries. Each locale produces a separate JS bundle with all strings baked in.

### 3.5.1. Defining a Translation Bundle

Create a Java interface annotated with `@TranslationBundle`. Each method represents a translatable message, annotated with `@TranslationKey`:

```java
@TranslationBundle
public interface AppMessages {

  @TranslationKey(defaultValue = "Welcome")
  String welcome();

  @TranslationKey(defaultValue = "Save")
  String save();

  @TranslationKey(defaultValue = "Hello {$name}, you have {$count} messages")
  String greeting(String name, String count);

  @TranslationKey(defaultValue = "Delete", key = "btn_delete")
  String deleteButton();
}
```

- `defaultValue` — the default (English) text returned when no locale is active
- `key` — optional custom message key (defaults to the method name); the key used in the `.properties` files. Any characters are allowed (`btn-delete`), but two keys of one bundle that differ only in characters other than letters, digits, `_` and `$` (`btn-delete` and `btn_delete`) fail the build
- Parameterized messages use `{$paramName}` placeholders named like the method parameters (`{$userName}` for `String userName`; a placeholder that differs only in case also matches)

### 3.5.2. Providing Translations

Place a `.properties` (or `.json`) file alongside the interface, named after the bundle with the locale suffix: `AppMessages_ru.properties`, `AppMessages_pt_BR.properties`. A file such as `AppMessagesAdmin_ru.properties` belongs to a bundle named `AppMessagesAdmin`, not to `AppMessages`. Bundles of the same name in different packages keep their own translations:

```
# AppMessages_ru.properties
welcome=Добро пожаловать
save=Сохранить
greeting=Привет {$name}, у тебя {$count} сообщений
btn_delete=Удалить
```

The annotation processor generates:
- `AppMessagesImpl.java` — a Java stub implementing the interface
- `AppMessagesImpl.native.js` — JavaScript with `goog.getMsg()` calls
- `gwt3_message_bundle_ru.xtb` — XTB file for Closure Compiler

### 3.5.3. Injecting a Bundle

Inject the bundle interface via CDI:

```java
@Inject
AppMessages messages;
```

Call methods to get translated strings:

```java
String text = messages.welcome(); // "Welcome" or "Добро пожаловать"
String greeting = messages.greeting("World", "5");
```

### 3.5.4. Template Translation with data-i18n-key

In `@Templated` HTML, use the `data-i18n-key` attribute to translate element text content at initialization. The element must also have a `data-field` or `id` attribute, unless it is the template root:

```html
<div>
    <span data-field="welcomeLabel" data-i18n-key="AppMessages.welcome">placeholder</span>
    <span data-field="saveBtn" data-i18n-key="AppMessages.save">placeholder</span>
    <span data-field="deleteBtn" data-i18n-key="AppMessages.deleteButton">placeholder</span>
</div>
```

The format is `BundleName.methodName`, where `BundleName` is the simple or the qualified name of the `@TranslationBundle` interface; if two bundles share a simple name, the build fails and asks for the qualified one (`com.example.AppMessages.welcome`). Only zero-parameter methods are supported in `data-i18n-key`.

The generated code sets each element's `textContent` to the translated value in the bean's copy of the template, before any `@DataField` is replaced and before `@PostConstruct`. So a nested component that uses the same `data-field` or `id` never receives the text, and an element replaced by an injected element passes the text on like other template content (it is moved only into an empty element).

The component does not need fields for translated elements; here they are `@DataField`s for use in code:

```java
@Singleton
@Templated("MyComponent.html")
public class MyComponent implements IsElement<HTMLDivElement> {

  @DataField
  HTMLElement welcomeLabel;

  @DataField
  HTMLElement saveBtn;

  @DataField
  HTMLElement deleteBtn;
}
```

### 3.5.5. Building with a Locale

Each J2CL build targets one locale. Configure the locale and XTB auto-discovery in the j2cl-maven-plugin:

```xml
<plugin>
    <groupId>org.kie.j2cl.tools</groupId>
    <artifactId>j2cl-maven-plugin</artifactId>
    <configuration>
        <defines>
            <goog.LOCALE>ru</goog.LOCALE>
        </defines>
        <translationsFile>
            <auto>true</auto>
        </translationsFile>
    </configuration>
</plugin>
```

Without `goog.LOCALE`, `goog.getMsg()` returns the `defaultValue` strings (English). With a locale and matching XTB file, Closure Compiler substitutes the translated text at compile time.

## 3.6. Data Binding

Crysknife provides a two-way data binding system that automatically synchronizes model properties with UI elements. When a user types into a bound input field, the model updates automatically. When the model changes programmatically, the UI reflects the new values. Inspired by Errai Data Binding.

### 3.6.1. @Bindable Models

To make a model class eligible for data binding, annotate it with `@Bindable`. The annotation processor generates a proxy subclass that wraps the model instance and fires property change events when its properties change (see below). Each model object has exactly one proxy, shared by every binder, nested getter and list that reaches it, so a change made through any of them is seen by all.

```java
@Bindable
public class Contact {
    private String name = "";
    private String email = "";
    private boolean active = true;
    private Address address = new Address();
    private List<String> tags = new ArrayList<>();

    // Standard getters and setters required
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Address getAddress() { return address; }
    public void setAddress(Address address) { this.address = address; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
}
```

Requirements for `@Bindable` classes (checked at compile time unless noted):
* Must not be `final`, `abstract` or generic
* Must have a non-private no-arg constructor
* A nested class must be `static` and not `private`
* Instance fields must be `private`, and methods callable from outside must not be `final` (see below)
* Setters must not be `private`: a private non-static `void setX(value)` method, also one declared in a superclass, fails the build, because the proxy cannot override it
* Needs no scope annotation: a `@Bindable` class without one is a `@Dependent` bean, whose factory registers the proxy
* Properties follow JavaBean convention (getter/setter pairs), also when inherited from a generic superclass (`Entity<Long>` gives a `Long id`). The setter must take the getter's type, boxed or unboxed (`int getAge()` with `setAge(Integer)` is fine); other overloads of the setter (`setAge(String)`) are ordinary model methods, and a getter with setters none of which matches fails the build

The generated proxy is a subclass of the model that forwards every call to the wrapped model instance:
* setters publish the change to bound elements and handlers;
* other methods (business methods such as `rename(...)` or `addTag(...)`) run on the real model, and the property changes they make are published when they return, also when they throw. Changes are detected by comparing every property before and after the call (`equals()` for values, reference and content for lists);
* an argument of a model method that may be the model's type (`copyFrom(Contact other)`, `Object`, a type variable) is unwrapped if it is a proxy, so code that reads `other.name` directly sees the real state;
* `toString()` always runs on the model; `equals()` and `hashCode()` too if the model overrides them (the argument of `equals()` is unwrapped if it is a proxy).

This is why fields must be private and methods non-final: a field read or a final method called on the proxy would see the proxy's own, unused copy of the state. The model's constructor also runs once for the proxy itself (Java requires the `super()` call), so keep it free of side effects. The model's own code cannot tell a proxy from the model either: `model.equals(proxy)` is false when the model's `equals()` compares classes or fields of the argument, so compare through the proxy or unwrap first.

Methods called on a nested bean or list obtained through a non-getter method (e.g. `Address primary()`) are not tracked: use getters to reach nested beans. Getters return the shared proxy of a nested bean (created for the object's own `@Bindable` class, so a `HomeAddress` read through `Address getAddress()` is the same proxy that `DataBinder.forModel(home)` returns), and lists, sets and collections of `@Bindable` beans hand out the shared proxies of their elements (they still store the raw objects).

Collection and map properties:
* must be declared as `List`, `Set`, `Collection` or `Map`. Their getter wraps the value, so mutations through it (`getModel().getRoles().add("admin")`, `getScores().merge(...)`, removals from a map's `keySet()`/`values()`/`entrySet()`, `Map.Entry.setValue`) are published as a change of the property. Mutations that leave the content unchanged publish nothing;
* any other collection or map type (`ArrayList`, `TreeMap`, `SortedSet`, `Deque`, ...) fails the build, since mutations through its getter could not be tracked;
* array-typed properties fail the build too (use a `List`); arrays as parameters or results of model methods are fine.

### 3.6.2. @Bound Fields

Use the `@Bound` annotation on `@DataField` elements in a `@Templated` bean to bind them to model properties. The `DataBinder` is injected and manages the binding lifecycle.

```java
@Singleton
@Templated("contact-form.html")
public class ContactForm implements IsElement<HTMLDivElement> {

    @Inject
    @DataField
    HTMLDivElement root;

    @Inject
    DataBinder<Contact> binder;

    @Inject
    @DataField
    @Bound(property = "name")
    HTMLInputElement nameInput;

    @Inject
    @DataField
    @Bound(property = "email")
    HTMLInputElement emailInput;

    @Inject
    @DataField
    @Bound
    HTMLInputElement active;  // property name defaults to field name "active"

    @EventHandler("saveBtn")
    private void onSave(@ForEvent("click") MouseEvent event) {
        Contact model = binder.getModel();
        // model.getName() already contains the current input value
    }

    @Override
    public HTMLDivElement getElement() { return root; }
}
```

When `property` is not specified in `@Bound`, the field name is used as the property name.

The property must be one the model's proxy has: a getter (`getX()`, or `isX()` returning a boolean) and a setter, named after them with a lower-case first letter, such as `uRL` for `getURL()` and `setURL()`. A bean with `@Bound` fields has exactly one `DataBinder` field, which they are bound by. Both are checked at compile time.

A `@Bound` field must be an elemental2 `HTMLElement`, a `ListComponent` (see below) or a component implementing `HasValue` (checked at compile time). Elements are read and written according to their kind:

| Element | Value | Updates the model on |
|---|---|---|
| `<input>` (text, email, number, date, ...) | `value` | every keystroke (`input`), or `change` with `onKeyUp = false` |
| `<input type="checkbox">` | `checked` (`boolean`) | `change` |
| `<input type="radio" value="...">` | the `value` of the checked button of the group | `change` |
| `<input type="radio">` without `value` | `checked` (`boolean`) | `change` |
| `<select>` | `value` of the selected option | `change` |
| `<select multiple>` | values of the selected options, for a `List`, `Set` or `Collection` property | `change` |
| `<textarea>` | `value` | every keystroke (`input`), or `change` with `onKeyUp = false` |
| any other element | `textContent`, model to UI only | — |

With `@Bound(property = "bio", onKeyUp = false)`, a text input or text area updates the model only when the user commits the value (the `change` event: on blur or Enter), not on every keystroke. Programmatically: `binder.bind(element, "bio", false)`.

To bind a radio group, bind each button to the same property. A button is checked when the property's value equals its `value` attribute, and checking it sets the property:

```java
@Inject @DataField @Bound(property = "role")
HTMLInputElement roleAdmin;   // <input type="radio" name="role" value="ADMIN">

@Inject @DataField @Bound(property = "role")
HTMLInputElement roleUser;    // <input type="radio" name="role" value="USER">

@Inject @DataField @Bound(property = "permissions")
HTMLSelectElement permissions; // <select multiple>, bound to a Set<Role>
```

#### Binding components with HasValue

Any component can be bound like an element by implementing `HasValue<T>`. It reports user changes to the listeners added with `addValueChangeListener`, and `setValue` shows a model value without notifying them. (`HasValue` extends `TakesValue<T>`, the `getValue`/`setValue` pair that row components of a `ComponentList` implement.) A component that also implements `IsElement` can be a `@DataField`:

```java
public class Stepper implements HasValue<Integer>, IsElement<HTMLDivElement> {
    private final List<Consumer<Integer>> listeners = new ArrayList<>();
    private int value;

    public Integer getValue() { return value; }
    public void setValue(Integer value) { this.value = value == null ? 0 : value; render(); }

    public Registration addValueChangeListener(Consumer<Integer> listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    private void onIncrement() {   // called on user input
        value++;
        render();
        listeners.forEach(l -> l.accept(value));
    }
    // getElement(), render() ...
}

@DataField
@Bound(property = "age")
Stepper ageStepper = new Stepper();   // or binder.bind(ageStepper, "age")
```

A component's value is typed, so it is passed to the model as is: the default conversions (see [Converters](#367-converters)) do not apply, and the component's value type should match the property type unless a `Converter` is given. As with elements, the component the user changed keeps its value; other elements and components of the property are updated.

### 3.6.3. Nested Bean Properties (Dot-Notation)

Bind to properties of nested beans using dot-notation, at any depth (`address.street.name`). Every bean on the path must be annotated with `@Bindable`:

```java
@Bindable
public class Address {
    private String city = "";
    private String zip = "";
    // getters and setters
}
```

```java
@Inject
@DataField
@Bound(property = "address.city")
HTMLInputElement cityInput;

@Inject
@DataField
@Bound(property = "address.zip")
HTMLInputElement zipInput;
```

Changes to `cityInput` will call `getModel().getAddress().setCity(...)` automatically, and calling `getModel().getAddress().setCity("Boston")` will update `cityInput`. Replacing an intermediate bean (`getModel().setAddress(other)`) or the whole model (`binder.setModel(...)`) re-attaches the binding to the new bean. While an intermediate bean is `null`, the element shows an empty value and user input is ignored.

When several elements are bound to the same property, typing into one of them updates the others.

### 3.6.4. Programmatic Binding with DataBinder

In addition to declarative `@Bound` annotations, you can bind elements programmatically:

```java
@Inject
DataBinder<Contact> binder;

@Inject
@DataField
HTMLInputElement phoneInput;

@PostConstruct
public void init() {
    binder.bind(phoneInput, "phone");
}
```

Key `DataBinder` methods:

```java
// Set or replace the model — all bound UI elements update immediately
binder.setModel(contact);

// Get the current (proxied) model — reflects latest UI input values.
// After setModel() it is the proxy of the new model: call getModel() again
// instead of keeping an earlier result.
Contact model = binder.getModel();

// setModel(null) and forModel(null) throw NullPointerException.
// Every binder of the same object shares that object's proxy, so binders see
// each other's changes; a proxy passed to setModel()/forModel() is used as is.
// Because of that a binder stays subscribed to its model until it is unbound:
// binders injected into fields are unbound when their bean is destroyed; call
// unbind() yourself (e.g. in @PreDestroy) on a constructor-injected binder or
// one created with forModel()/forType() once you discard it.
// forModel() needs the model's own class to be @Bindable; for an instance of a
// non-bindable subclass, bind the superclass instead:
DataBinder<Contact> b = DataBinder.forType(Contact.class);
b.setModel(new VipContact());

// Replace the model but keep what the user entered: the element values are
// copied into the new model (unchecked radio buttons and invalid input are skipped);
// list components show the new model's lists
binder.setModel(contact, StateSync.FROM_UI);

// Bind / unbind programmatically
binder.bind(element, "propertyName");
binder.bind(element, "propertyName", false);  // update on change, not on every keystroke
binder.unbind("propertyName");
binder.unbind();  // unbind all

// Change the model in several steps without intermediate UI updates
binder.pause();       // model and UI are no longer kept in sync
model.setName("A");   // no element update, no property change event
model.setEmail("b@c");
binder.resume();      // elements show the current model; no events for the paused changes
binder.resume(StateSync.FROM_UI);  // or: copy the element values into the model instead
```

While paused, user input does not reach the model either. `setModel()` during a pause takes effect on `resume()`.

### 3.6.5. Property Change Handlers

Listen for property changes on the model. Handlers fire whenever a property changes, whether from user input or programmatic updates. Setting a property to its current value fires nothing: values are compared with `equals()`, nested `@Bindable` beans and lists by reference (so replacing a list with an equal copy still fires):

```java
// Listen to all properties
binder.addPropertyChangeHandler(event -> {
    System.out.println(event.getPropertyName() + ": "
        + event.getOldValue() + " -> " + event.getNewValue());
});

// Listen to a specific property
PropertyChangeUnsubscribeHandle handle =
    binder.addPropertyChangeHandler("name", event -> {
        validateName(event.getNewValue());
    });

// Unsubscribe when no longer needed
handle.unsubscribe();
```

### 3.6.6. Collection Binding with ListComponent

`ListComponent<M>` renders the items of a bound list as child DOM elements and keeps them in sync with the list: adding, removing, replacing or reordering items updates only the affected rows. For rows that are components with their own fields and bindings, see [Row components with ComponentList](#row-components-with-componentlist) below.

Basic usage with default renderer (uses `toString()`):

```java
@DataField
@Bound(property = "tags")
ListComponent<String> tagsList = ListComponent.simple("ul", "li");
```

Custom renderer:

```java
@DataField
@Bound(property = "tags")
ListComponent<String> tagsList = ListComponent.create("ul", "li",
    (tag, el) -> {
        el.textContent = tag;
        el.classList.add("badge");
    });
```

The `ListComponent` implements `IsElement` so it integrates with `@DataField` as a template element replacement. No `@Inject` is needed — the field initializer creates the component.

Mutations made through the getter are tracked automatically:

```java
// These mutations update the list component
binder.getModel().getTags().add("new-tag");
binder.getModel().getTags().remove(0);
```

The bound property must be declared as `java.util.List` (checked at compile time); `Set`, `Collection` and `Map` properties publish change events but cannot be bound to a `ListComponent` or `ComponentList`. Lists of nested beans can be bound with dot-notation, e.g. `@Bound(property = "address.tags")`: the component follows mutations of the nested list as well as replacement of the list or of any bean on the path, and is cleared while the path resolves to `null`.

Rows are kept by the identity of their item: when the list changes, only rows of new items are rendered and only rows of removed items are removed, so the other rows keep their element; reordering moves as few rows as possible. The renderer receives the raw item. The row of a `@Bindable` item is rendered again whenever the item changes, from any binder or through the list (a list of `@Bindable` beans hands out the beans' shared proxies). Unbinding the property removes the rows.

To render into an existing container element (for example one from a template), subclass `ListComponent` and use its protected `ListComponent(HTMLElement container, String itemTag, BiConsumer<M, HTMLElement> renderer)` constructor.

#### Row components with ComponentList

For lists whose rows are components with their own fields and bindings, for example editable rows, use `ComponentList<M, C>`. Each item gets a row component `C`: a `@Dependent` bean (typically `@Templated`) that implements `IsElement` and `TakesValue<M>`:

```java
@Dependent
@Templated
public class PersonRow implements TakesValue<Person>, IsElement<HTMLElement> {

    @Inject @DataField @Named("li")
    HTMLElement root;

    @Inject
    DataBinder<Person> binder;

    @Inject @DataField @Bound(property = "name")
    HTMLInputElement nameInput;

    public Person getValue() { return binder.getModel(); }
    public void setValue(Person person) { binder.setModel(person); }
    public HTMLElement getElement() { return root; }
}
```

```java
@Inject
@DataField
@Named("ul")                  // the container's tag, "div" by default
@Bound(property = "people")
ComponentList<Person, PersonRow> people;
```

* Rows are kept by the identity of their item. Adding, removing or reordering items creates rows only for new items, destroys only the rows of removed items (their `@PreDestroy` runs, and a `DataBinder` injected into a field of the row is unbound) and moves only rows that are out of place, so a row keeps its element, focus and input while its item stays in the list. The same object listed twice gets two rows. Unbinding the list destroys every row.
* `setValue` receives the item's proxy. Proxies are shared: every binder of an object, and every list that contains it, uses the same proxy. So typing into a row updates the item in the outer model, and `binder.getModel().getPeople().get(0).setName("x")` updates the row.
* A change of an item's property is not a change of the list property: handlers of `people` on the outer binder are not notified.
* Several list components may show the same property, e.g. a `ComponentList` for editing and a `ListComponent` summary of the same items.
* The row type must be `@Dependent` (checked at compile time for every injected or `@Bound` `ComponentList`): a singleton row would be one instance shared by all rows.
* Reordering moves as few rows as possible: the longest run of rows already in the right order stays in place.
* `ComponentList(HTMLElement container, Supplier<C> rowFactory, Consumer<C> rowDestroyer)` creates one programmatically; bind it with `binder.bindList(list, "people")`.

### 3.6.7. Converters

Properties of the following types bound to text-like elements (`<input>`, `<select>`, `<textarea>`) are converted automatically: `int`, `long`, `short`, `byte`, `double`, `float`, `boolean`, `char` and their wrappers, enums, `BigDecimal` and `java.util.Date`.
* an empty input sets `null` for reference types and `0`/`false`/`'\0'` for primitives;
* input is trimmed, except for `char`/`Character`, where whitespace is a valid value and the input must be exactly one character;
* enums are parsed and displayed by `name()`, not `toString()`, so the `value` of `<option>` elements in a `<select>` should be the constant names. The constants come from the enum's `values()` in the generated proxy, so this also works in J2CL, which does not support `Enum.valueOf(Class, String)`;
* `BigDecimal` is displayed with `toPlainString()` (`1000`, not `1E+3`);
* `java.util.Date` is a local date in `yyyy-MM-dd`, the value format of `<input type="date">`; the time of day is dropped. J2CL has no `java.time`, so `LocalDate` is not available;
* an unparsable input (e.g. `"abc"` for an `int`, an unknown enum constant) leaves the model unchanged until the input becomes valid;
* `List`, `Set` and `Collection` properties bound to a `<select multiple>` convert each element the same way (a `Set<Role>` from option values `ADMIN`, `USER`); the model gets a new `ArrayList`, or `LinkedHashSet` for a `Set`.

For any other conversion, use a `Converter` to transform values between the model and the UI widget. For example, converting between an integer model property and the string value of an input element:

```java
public class IntegerConverter implements Converter<Integer, String> {
    @Override
    public Integer toModelValue(String widgetValue) {
        return widgetValue.isEmpty() ? 0 : Integer.parseInt(widgetValue);
    }

    @Override
    public String toWidgetValue(Integer modelValue) {
        return String.valueOf(modelValue);
    }
}
```

Apply via annotation:

```java
@Inject
@DataField
@Bound(property = "age", converter = IntegerConverter.class)
HTMLInputElement ageInput;
```

The converter is instantiated with `new`, so it must be a concrete, non-private, non-inner class with a no-arg constructor accessible from the bean (public, or package-private in the same package); this is checked at compile time. Converters are not supported on `ListComponent` fields.

Or programmatically:

```java
binder.bind(ageInput, "age", new IntegerConverter());
```

### 3.6.8. Limitations

* `@Bindable` classes must not be `final`, `abstract` or generic; methods callable from outside must not be `final`; instance fields must be `private`
* Array-typed properties are not supported — use `List` instead; collection and map properties must be declared as `List`, `Set`, `Collection` or `Map`
* List rows are keyed by item identity only: replacing the list with fresh copies of the same data (for example reloaded from a server) re-creates every row
* A change of a property of a list item does not notify the handlers of the list property itself
* A binder stays subscribed to its model until it is unbound: binders injected into fields are unbound with their bean, others need `unbind()`
* `pause()` affects one binder: changes made through a paused binder's model still reach other binders of the same object
* Circular references in `@Bindable` models are not supported

## 3.7. REST Client

Crysknife provides a type-safe REST client built on top of jakarta4g-rest. You define a JAX-RS service interface, and Crysknife generates a `Caller<T>` implementation at compile time. The `Caller` uses `XMLHttpRequest` under the hood and integrates with JSON Mapper for automatic serialization/deserialization.

### 3.7.1. Dependencies

Add the following dependencies to your `pom.xml`:

```xml
<!-- REST client runtime (transitively includes jakarta4g-rest API and JSON Mapper) -->
<dependency>
    <groupId>io.crysknife.extensions</groupId>
    <artifactId>crysknife-rest-api</artifactId>
    <version>${crysknife.version}</version>
</dependency>

<!-- JAX-RS annotations (J2CL-compatible) -->
<dependency>
    <groupId>org.treblereel.gwt.jakarta</groupId>
    <artifactId>jax-rs</artifactId>
    <version>0.8</version>
</dependency>
```

Add the generator to your annotation processor paths in `maven-compiler-plugin`. It transitively pulls in the `jakarta4g-rest` and `json-mapper` annotation processors:

```xml
<annotationProcessorPaths>
    <!-- ... other crysknife processors ... -->
    <path>
        <groupId>io.crysknife.extensions</groupId>
        <artifactId>crysknife-rest-generator</artifactId>
        <version>${crysknife.version}</version>
    </path>
</annotationProcessorPaths>
```

### 3.7.2. Defining a JAX-RS Service Interface

Define a standard JAX-RS interface. The annotation processor generates a `_RestCaller` implementation and a JSON mapper for each model class used in the interface.

```java
@Path("/posts")
public interface PostService {

    @GET
    @Path("/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    Post getPost(@PathParam("id") long id);

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    List<Post> listPosts();
}
```

Supported JAX-RS annotations: `@Path`, `@GET`, `@POST`, `@PUT`, `@DELETE`, `@PathParam`, `@QueryParam`, `@Produces`, `@Consumes`.

### 3.7.3. Configuring the REST Endpoint

Use a CDI `@Produces` method to provide a `RestConfig` bean that specifies the base URL for your REST service:

```java
@ApplicationScoped
public class MyRestConfig {

    @Produces
    @Named("myapi")
    public RestConfig myApiConfig() {
        return RestConfig.builder()
                .baseUrl("https://api.example.com")
                .build();
    }
}
```

If no `@Named` qualifier is specified and no custom `RestConfig` producer exists, the default `RestConfig` uses the current domain as the base URL (suitable for same-origin APIs).

### 3.7.4. Injecting and Using the Caller

Inject `Caller<T>` where `T` is your JAX-RS service interface. Use the `@Named` qualifier to match the `RestConfig` producer:

```java
@Inject
@Named("myapi")
Caller<PostService> postServiceCaller;

public void loadPost() {
    postServiceCaller
        .onError((response, throwable) -> {
            // handle error
        })
        .call(response -> {
            Post post = (Post) response;
            // use the post
        })
        .getPost(1);
}
```

The `Caller` API is fluent:
* `.onError(callback)` — register an error handler (optional)
* `.call(callback)` — register a success callback and return the service proxy
* Then call any method on the service proxy — this triggers the actual HTTP request

### 3.7.5. Using Qualifiers for Multiple Endpoints

You can define multiple `RestConfig` producers with different qualifiers to talk to different APIs:

```java
@ApplicationScoped
public class RestConfigs {

    @Produces
    @Named("internal")
    public RestConfig internalApi() {
        return RestConfig.builder()
                .baseUrl("/api")
                .build();
    }

    @Produces
    @Named("external")
    public RestConfig externalApi() {
        return RestConfig.builder()
                .baseUrl("https://external-service.com")
                .build();
    }
}
```

Then inject with the matching qualifier:

```java
@Inject
@Named("internal")
Caller<ItemService> itemCaller;

@Inject
@Named("external")
Caller<PostService> postCaller;
```

You can also use custom `@Qualifier` annotations instead of `@Named`:

```java
@Qualifier
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
public @interface ExternalApi {}
```

```java
@Produces
@ExternalApi
public RestConfig externalApiConfig() {
    return RestConfig.builder()
            .baseUrl("https://external-service.com")
            .build();
}

@Inject
@ExternalApi
Caller<PostService> externalPostCaller;
```

### REST callers in a library module

A library module has no `@Application`, so nothing is generated when it is compiled: `PostService_RestCaller`
and the JSON mappers are written by the application's pass, like the factories of the library's beans. The
library therefore does not refer to generated classes. Its beans inject `Caller<T>`, and a producer gives them
the library's own `RestConfig`:

```java
@ApplicationScoped
public class LibraryRest {

    @Produces
    @Named("library")
    public RestConfig config() {
        return RestConfig.builder().header("X-Requested-With", "my-app").build();
    }
}

@ApplicationScoped
public class PostStore {

    @Inject
    @Named("library")
    Caller<PostService> posts;
}
```

* the application wires the library's beans, `@Page` and `@Templated` classes and their `Caller<T>` points
  when its `@Application(packages = ...)` covers their package;
* a caller and a mapper are written once, also when the application injects `Caller<PostService>` itself;
* the processor finds the library's classes with its class path scan, which covers the processor path: put the
  library on the application's `annotationProcessorPaths`, next to `crysknife-processor`.

`tests/j2cl-tests-library` is such a project: a library with a bean, a `@Page` and an injected caller, an
application module with `@Application` only, and browser tests.

## 3.8. WebSocket Client

Crysknife provides a CDI-managed WebSocket client built on top of Jakarta WebSocket annotations. You define a `@ClientEndpoint` bean with `@OnOpen`, `@OnMessage`, `@OnClose`, and `@OnError` lifecycle methods, and Crysknife generates the WebSocket proxy at compile time. Connection is managed via a type-safe `WebSocketConnector<T>` injectable.

### 3.8.1. Dependencies

Add the following dependencies to your `pom.xml`:

```xml
<!-- WebSocket CDI API (WebSocketConnector) -->
<dependency>
    <groupId>io.crysknife.extensions</groupId>
    <artifactId>crysknife-websocket-api</artifactId>
    <version>${crysknife.version}</version>
</dependency>

<!-- Jakarta WebSocket client runtime (J2CL-compatible) -->
<dependency>
    <groupId>org.treblereel.gwt.jakarta.websocket</groupId>
    <artifactId>common</artifactId>
    <version>0.1</version>
</dependency>

<!-- WebSocket code generator (compile-time only) -->
<dependency>
    <groupId>io.crysknife.extensions</groupId>
    <artifactId>crysknife-websocket-generator</artifactId>
    <version>${crysknife.version}</version>
    <scope>provided</scope>
</dependency>
```

### 3.8.2. Defining a Client Endpoint

Annotate a CDI bean with `@ClientEndpoint` and add lifecycle methods:

```java
@ClientEndpoint
@Singleton
public class ChatEndpoint {

    @Inject
    NotificationService notifications;

    @OnOpen
    public void onOpen(Session session) {
        notifications.show("Connected");
    }

    @OnMessage
    public void onMessage(String message) {
        notifications.show(message);
    }

    @OnClose
    public void onClose(CloseReason reason) {
        notifications.show("Disconnected: " + reason.getReasonPhrase());
    }

    @OnError
    public void onError(Throwable error) {
        notifications.show("Error: " + error.getMessage());
    }
}
```

The endpoint is a regular CDI bean — you can use `@Inject`, `@PostConstruct`, and any scope (`@Singleton`, `@Dependent`, `@ApplicationScoped`).

### 3.8.3. Connecting

Inject `WebSocketConnector<T>` where `T` is your `@ClientEndpoint` bean. Call `baseUri()` to set the WebSocket URL and `connect()` to initiate the connection:

```java
@ApplicationScoped
public class ChatPanel {

    @Inject
    WebSocketConnector<ChatEndpoint> connector;

    public void connect() {
        connector.baseUri("ws://localhost:8080/chat").connect();
    }
}
```

`connect()` is fire-and-forget — it initiates the connection asynchronously. The `jakarta.websocket.Session` is delivered to your `@OnOpen` method, not returned from `connect()`. This matches the browser's async WebSocket model.

### 3.8.4. Sending Messages via Session

Use the `Session` received in `@OnOpen` to send messages:

```java
@ClientEndpoint
@Singleton
public class ChatEndpoint {

    private Session session;

    @OnOpen
    public void onOpen(Session session) {
        this.session = session;
        session.getBasicRemote().sendText("hello from client");
    }

    public void send(String message) {
        if (session != null) {
            session.getBasicRemote().sendText(message);
        }
    }
}
```

### 3.8.5. Dual @OnMessage — Text and Binary

An endpoint can have two `@OnMessage` methods — one for text (`String`) and one for binary (`byte[]`):

```java
@ClientEndpoint
@Singleton
public class DataEndpoint {

    @OnMessage
    public void onText(String message, Session session) {
        // handle text message
    }

    @OnMessage
    public void onBinary(byte[] data, Session session) {
        // handle binary message
    }
}
```

The generator classifies each method by parameter type and overrides `handleTextMessage` and `handleBinaryMessage` independently.

### 3.8.6. Lifecycle Callbacks

All callback parameters are optional and order-independent. The generator matches by type:

| Annotation | Recognized parameter types |
|------------|--------------------------|
| `@OnOpen` | `Session` |
| `@OnMessage` | `String` or `byte[]`, `Session` |
| `@OnClose` | `CloseReason`, `Session` |
| `@OnError` | `Throwable` (or subclasses), `Session` |

Examples:

```java
@OnOpen
public void onOpen() { }                      // no parameters — valid

@OnOpen
public void onOpen(Session session) { }        // Session only — valid

@OnMessage
public void onMessage(String msg) { }          // payload only — valid

@OnMessage
public void onMessage(String msg, Session s) { } // payload + session — valid

@OnClose
public void onClose(CloseReason reason) { }    // reason only — valid

@OnError
public void onError(Throwable error) { }       // error only — valid
```

### 3.8.7. Limitations

* `connect()` returns `void` — session is delivered asynchronously via `@OnOpen`
* No automatic reconnection (must be implemented manually)
* No Encoder/Decoder framework support
* No `@PathParam` URI template variables
* No partial message handling
* No Ping/Pong (browser WebSocket API limitation)
* At most one text `@OnMessage` and one binary `@OnMessage` per endpoint
* `@OnOpen`, `@OnMessage`, `@OnClose` and `@OnError` methods must not be private, also when they are declared in a superclass of the endpoint: a private one fails the build
* `@ClientEndpoint` subprotocols attribute is not processed (use `WebSocketConnector.subprotocol()` instead)

## 3.9. Bean Validation

Crysknife validates the parameters and return values of bean methods with [Jakarta Validation](https://jakarta.ee/specifications/bean-validation/) constraints, as CDI method validation does on the server. The constraints are checked by generated code, without reflection, on J2CL, GWT 2 and the JRE: the validators come from [validation-impl](https://github.com/treblereel/validation-impl), and Crysknife calls them around the bean's methods.

### 3.9.1. Dependencies

Put the generator on the `annotationProcessorPaths` next to the processor, and the validation runtime on the classpath:

```xml
<!-- Jakarta Validation runtime (J2CL and GWT 2 compatible); the version comes from io.crysknife:bom -->
<dependency>
    <groupId>org.treblereel.gwt.jakarta.validation</groupId>
    <artifactId>validation-common</artifactId>
</dependency>
```

```xml
<annotationProcessorPaths>
    <path>
        <groupId>io.crysknife</groupId>
        <artifactId>crysknife-processor</artifactId>
        <version>${crysknife.version}</version>
    </path>
    <!-- method validation (compile-time only) -->
    <path>
        <groupId>io.crysknife.extensions</groupId>
        <artifactId>crysknife-validation-generator</artifactId>
        <version>${crysknife.version}</version>
    </path>
</annotationProcessorPaths>
```

The generator brings validation-impl's own processor with it: it writes the validators of the classes that `@Valid` cascades into, in the module that declares them. Classes of the application need nothing else. A class declared in another module, such as a jar of models, is compiled with `validation-processor` on that module's `annotationProcessorPaths` (or its classpath), and the jar of a J2CL or GWT 2 library carries the generated `<Class>Validator` sources with its own:

```xml
<!-- maven-compiler-plugin configuration; the version comes from io.crysknife:bom -->
<annotationProcessorPathsUseDepMgmt>true</annotationProcessorPathsUseDepMgmt>
<annotationProcessorPaths>
    <path>
        <groupId>org.treblereel.gwt.jakarta.validation</groupId>
        <artifactId>validation-processor</artifactId>
    </path>
</annotationProcessorPaths>
```

Without it the build of the application fails with `@Valid type ... has no validator; compile it with validation-processor`.

On GWT 2, the application's module inherits the validation module:

```xml
<inherits name="org.treblereel.gwt.jakarta.validation.Validation"/>
```

### 3.9.2. Constraints on Bean Methods

Annotate the parameters and the return value with constraints, and with `@Valid` to validate the constraints of the object itself:

```java
public class Order {

    @NotBlank
    private final String name;

    // ...
}

@Dependent
public class OrderService {

    @NotNull
    public Receipt save(@Valid @NotNull Order order, @NotNull @Size(min = 1) String comment) {
        return new Receipt();
    }

    public String find(@Min(1) @Max(1000) int id) {
        return "order " + id;
    }
}
```

Every constraint of a parameter is checked, also when there are several on one: `comment` above must be neither `null` nor empty, and an argument that breaks both is reported twice. Custom constraints, with their own `ConstraintValidator`, work as well.

Constraints declared on an interface method apply to its implementations:

```java
public interface OrderApi {

    Receipt place(@Valid Order order);
}

@Dependent
public class OrderService implements OrderApi {

    @Override
    public Receipt place(Order order) {  // order is validated
        return new Receipt();
    }
}
```

### 3.9.3. Handling Violations

An invalid call throws `jakarta.validation.ConstraintViolationException`: the parameters are checked before the method runs, which then does not run, and the return value after it returns. All the violations of the call are in the exception:

```java
try {
    orderService.save(new Order(""), "");
} catch (ConstraintViolationException e) {
    for (ConstraintViolation<?> violation : e.getConstraintViolations()) {
        // "save.order.name: must not be blank", "save.comment: must not be blank"
        DomGlobal.console.log(violation.getPropertyPath() + ": " + violation.getMessage());
    }
}
```

### 3.9.4. Which Methods Are Validated

The bean is created as a generated subclass, the one interceptors use (see [2.9 Interceptors](#29-interceptors)), which overrides each validated method. So the call is validated wherever it comes from: another bean, the bean itself, or a client proxy of a normal-scoped bean.

* A method is validated if it, or the method it overrides or implements, has a constraint or `@Valid` on a parameter or on its result.
* The methods a bean inherits are validated too: those of its superclasses and the default methods of its interfaces.
* Interceptors run first: the parameters are validated as the last interceptor passes them on, and the return value before the interceptors see it.
* Constraints are validated in the `Default` group.

### 3.9.5. Limitations

* Only beans Crysknife creates are validated. A produced bean (from a `@Produces` method) is not subclassed: its methods are not validated, and the build warns about it.
* A validated method must not be `private`, `static` or `final`, and a bean with validated methods must not be `final` and needs a non-private constructor: the build fails otherwise.
* Only the `Default` group is validated: a constraint that names other groups is not checked on method calls.
* Parameter constraints are declared on the method that is overridden, not added by the overriding one, as Jakarta Validation requires: the build fails on a constraint added there.
* Cross-parameter constraints, constraints on constructor parameters and `@ValidateOnExecution` are not supported: the build fails on them.

# 4. Contributing to Crysknife

Crysknife is an open source project and contributions are welcome!

# 5. Crysknife License
Crysknife is distributed under the terms of the Apache License, Version 2.0. See the full Apache license text.
