# Crysknife Multi-Module Sample

A multi-module Todo List application built with [Crysknife](https://github.com/crysknife-io/crysknife): a J2CL
client, a [Quarkus](https://quarkus.io) server and the Java code they share.

## What This Demonstrates

- Multi-module Maven project structure for J2CL, with a client, a server and a shared module
- The same `Todo` class and title rule used in the browser and on the server
- A `@Singleton` service resolved by crysknife DI, wrapping a REST client generated from a JAX-RS interface
- `@Templated` with `@DataField` and `@EventHandler`
- `@PostConstruct` lifecycle
- One runnable jar that contains the server and the compiled client
- Development with `j2cl:watch` and `quarkus:dev` side by side

The annotation processor of [jakarta4g-rest](https://central.sonatype.com/artifact/org.treblereel.gwt.jakarta.rest/api)
generates the implementation of `TodoClient`, and [mapper-json](https://github.com/treblereel/mapper-json) generates
the JSON mapper for `Todo`.

## Prerequisites

- Java 21+
- Maven 3.9.11+

## Build and Run

```bash
mvn clean package
java -jar server/target/quarkus-app/quarkus-run.jar
```

Open <http://localhost:8080>. Todos are kept in memory, so they are gone after a restart.

`mvn clean package` also runs the client's tests in Chrome (`j2cl:test`) and the server's tests.

## Develop

Start the client first and wait for `Watching for changes...`:

```bash
mvn clean j2cl:watch
```

Then start the server in a second terminal:

```bash
mvn quarkus:dev -pl server -am
```

Edit a file and reload the page. `j2cl:watch` rebuilds the client and shows its compilation errors, Quarkus
restarts the server when needed, and a change in `shared` reaches both.

Keep `-pl server -am`: without it `quarkus:dev` also builds the client, in the directory `j2cl:watch` is using.

## Project Structure

```
shared/                                           # Plain Java module, used by both sides
└── src/main/java/.../shared/
    ├── model/Todo.java                           # Data model
    └── api/TodoApi.java                          # REST paths and the title rule

client/                                           # J2CL client module
└── src/main/
    ├── java/.../client/
    │   ├── App.java                              # @Application entry point
    │   ├── TodoComponent.java                    # @Singleton @Templated UI
    │   └── service/
    │       ├── TodoClient.java                   # JAX-RS interface of the REST API
    │       └── TodoService.java                  # @Singleton wrapper around the generated client
    └── resources/.../client/
        ├── public/index.html                     # Host page
        └── todocomponent.html                    # HTML template

server/                                           # Quarkus server module
└── src/main/
    ├── java/.../server/
    │   ├── TodoResource.java                     # REST API
    │   └── DevClient.java                        # Serves j2cl:watch output in quarkus:dev
    └── resources/application.properties
```

## Things to Know When You Extend It

- **Fields of classes in `shared` that are sent as JSON must not be `private`.** The J2CL plugin gives the client's
  annotation processors the classes of other modules without private members. The mapper would leave those fields out
  without an error, and the server would receive `{}`. `TodoJsonTest` checks this for `Todo`.
- `TodoClient` is in `client`, not in `shared`: the server would take its generated implementation for a REST resource.
- The client's tests run without the server, so adding and toggling todos is tested in `TodoResourceTest`.
- `multi-module-client.js` has the same name in every build. `application.properties` therefore makes browsers check
  for a new version each time, instead of reusing the file for a day, which is the Quarkus default.
