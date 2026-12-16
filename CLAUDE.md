# Game of Life

Explores Conway's Game of Life and related rules in an unbounded world, with Java 27 and JavaFX 27.
Features and current state: `README.md`.

## Build

- Maven Wrapper (Maven 3.10.2). Maven runs on JDK 27 (`JAVA_HOME`); compiling, tests, `exec:exec`,
  jlink and jpackage use the JDK 27 toolchain from `~/.m2/toolchains.xml`.
- `mvnw verify`: compiles with `-Xlint:all -Werror`, runs Checkstyle (`config/checkstyle/checkstyle.xml`,
  also on test code), all tests, and javadoc with doclint on the main code (every public and
  protected element needs a complete doc comment; warnings fail the build).
- `mvnw compile exec:exec`: starts the application.
- `mvnw -Ppackage package`: runtime image `target/image` (jlink), application folder `target/dist`
  (jpackage) and a ZIP of it.
- Project-specific values go into the POM's "Project" properties and the dependencies. All plugin
  and library versions are pinned as properties ("Libraries", "Plugins"); check for updates with `mvnw versions:display-plugin-updates versions:display-property-updates`.

## Rules

- Never start the application without asking first: it opens a window on the user's PC.
- Run `mvnw verify` before every commit and commit only if it passes. Then review the diff for
  leftovers (debug output, commented-out code, missing tests).
- Code, identifiers, Javadoc and all documentation are in English.
- Doc comments are Markdown only (`///`, JEP 467); never write `/** */`.
- Local variables use `var` wherever the type stays exactly the same (not with `null`, lambdas,
  array initializers, numeric widening or boxing).
- `final` wherever possible: local variables, parameters and catch parameters that are not reassigned. Every instance field is accessed with `this.` (Checkstyle enforces both).
- Entry point: `Main` in the root package only launches the application; the JavaFX application class is `<Name>App`.
- Settings are stored with `java.util.prefs` under the node `name/ulbricht/<artifactId>`; tests use the in-memory preferences factory.
- Text files follow `.editorconfig`.

## Project specifics

- Package `model` (cells, rules, generations, simulation) does not know JavaFX; keep it that way.
- `Generation` and `Rule` are immutable; `Simulation` holds the changing state and has no timer.
- Measure the speed of the simulation with 10,000 living cells:
  `mvnw test -Dtest=GenerationBenchmark -Dbenchmark=true`. The target is under 10 ms per generation.
- Package `pattern` (RLE format, library, random worlds) does not know JavaFX either.
- A new library pattern needs an RLE file in `src/main/resources/.../pattern/library`, its id in
  `PatternLibrary.Category`, a name in both `messages*.properties` and a line in `PatternLibraryTest`, which checks
  that it behaves as its category promises.
- Every text exists in English (`messages.properties`) and German (`messages_de.properties`); `MessagesTest` compares
  them.
- Package `settings` (stored settings) does not know JavaFX. Patterns bring their own rule, but only a rule the user
  chooses is stored.
- Colors are defined once in `MainView.css`, for light and, in the media query, for dark.
- Dialogs go through the interface `Dialogs`, so that tests can answer them.
- Package `view`: `MainViewModel` holds state and commands and needs no running JavaFX; `WorldView` draws on one
  canvas and takes its colors from `MainView.css`. The world is only redrawn during a layout, so request one
  after a change.
- Tests need no display: JavaFX runs on its headless platform (`test.jvm.options`). Keep it that way.
- Look at the UI without opening a window (writes a light English and a dark German picture):
  `mvnw test -Dtest=MainViewTest -Dscreenshot=target/screenshot.png`.
