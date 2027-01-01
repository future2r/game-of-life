# Game of Life

Explores Conway's Game of Life and related rules in an unbounded world, with Java 27 and JavaFX 27.

## Build

- Maven Wrapper on JDK 27 (`JAVA_HOME`); compiling, tests, `exec:exec`, jlink and jpackage use the
  JDK 27 toolchain from `~/.m2/toolchains.xml`.
- `mvnw verify`: compiles with `-Xlint:all -Werror`, runs Checkstyle (also on test code), all tests, and javadoc with
  doclint on the main code (every public and protected element needs a complete doc comment).
- `mvnw compile exec:exec`: starts the application.
- `mvnw -Ppackage package`: runtime image `target/image`, application folder `target/dist` and a ZIP of it.
- Project-specific values go into the POM's "Project" properties. All plugin and library versions are pinned as
  properties; check for updates with `mvnw versions:display-plugin-updates versions:display-property-updates`.

## Rules

- Never start the application without asking first: it opens a window on the user's PC.
- Run `mvnw verify` before every commit and commit only if it passes. Then review the diff for leftovers (debug
  output, commented-out code, missing tests).
- Code, identifiers, Javadoc and all documentation are in English.
- Documentation describes the current state briefly: no history, no user manual, nothing the code already says.
- Doc comments are Markdown only (`///`, JEP 467); never write `/** */`.
- Local variables use `var` wherever the type stays exactly the same (not with `null`, lambdas, array initializers,
  numeric widening or boxing).
- `final` wherever possible: local and pattern variables, parameters and catch parameters that are not reassigned. Every instance
  field is accessed with `this.` (Checkstyle enforces both).
- `Main` in the root package only launches the application; the JavaFX application class is `<Name>App`.
- Settings are stored with `java.util.prefs` under the node `name/ulbricht/<artifactId>`; tests use the in-memory
  preferences factory.
- Text files follow `.editorconfig`.

## Project specifics

- Packages `model`, `pattern` and `settings` do not know JavaFX; keep it that way.
- `Generation` and `Rule` are immutable; `Simulation` holds the changing state and has no timer.
- MVVM: `MainViewModel` holds all state and commands, including files and the clipboard, and needs no running JavaFX.
  It uses the interfaces `Dialogs` and `TextClipboard`, which tests replace. `MainViewController` only binds and
  forwards.
- Build the UI in FXML where possible. A control with its own FXML file loads it with `Fxml.loadInto`; only what is
  drawn or computed (`WorldView`, `HistoryView`, `PatternThumbnail`) and plain alerts are built in Java.
- `WorldView` redraws only during a layout, so request one after a change.
- Patterns bring their own rule, but only a rule the user chooses is stored.
- Colors are defined only in `MainView.css`, for light and, in the media query, for dark.
- Every text exists in English (`messages.properties`) and German (`messages_de.properties`).
- A new library pattern needs an RLE file in `src/main/resources/.../pattern/library`, its id in
  `PatternLibrary.Category`, a name in both languages and a line in `PatternLibraryTest`, which checks its behavior.
- A generation with 10,000 living cells takes less than 10 ms:
  `mvnw test -Dtest=GenerationBenchmark -Dbenchmark=true`.
- Tests need no display: JavaFX runs on its headless platform (`test.jvm.options`); keep it that way.
- Look at the UI without opening a window: `mvnw test -Dtest=MainViewTest` with `-Dscreenshot=target/screenshot.png`
  (light, English), `-Dscreenshot.dark=target/screenshot-dark.png` (dark, German) or
  `-Dscreenshot.about=target/about.png` (the About dialog, light, English). After a visible change, render
  `docs/screenshot.png` again.
- Never edit the PNG/ICO/ICNS icons by hand: change `tools/IconGenerator.java`, run `java tools/IconGenerator.java`
  and commit its output.
