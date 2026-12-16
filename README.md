# Game of Life

A desktop application to explore Conway's Game of Life and related rules in a world without edges,
with Java 27 and JavaFX 27.

**Current state:** cells can be drawn and erased with the mouse, and the simulation runs, stops and goes step by
step at 1 to 60 generations per second under any rule in B/S notation except B0. Patterns come from a built-in
library, from RLE files, from the clipboard or at random. A chart shows the population of the latest generations. The
window is light, dark or follows the system, speaks English or German, and remembers its settings. The icon and the
releases are still missing.

## Requirements

- JDK 27, with `JAVA_HOME` pointing to it: Maven runs on it.
- An entry for this JDK in `~/.m2/toolchains.xml`: compiling, testing, running and packaging use it.

  ```xml
  <toolchains>
      <toolchain>
          <type>jdk</type>
          <provides>
              <version>27</version>
          </provides>
          <configuration>
              <jdkHome>/path/to/jdk-27</jdkHome>
          </configuration>
      </toolchain>
  </toolchains>
  ```

Maven itself is provided by the Maven Wrapper.

## Build and run

| Command | Result |
|---|---|
| `./mvnw verify` | Compiles (warnings are errors), checks the code style with Checkstyle, runs the tests, checks the Javadoc for completeness |
| `./mvnw compile exec:exec` | Starts the application |
| `./mvnw -Ppackage package` | Runtime image (`target/image`), application folder (`target/dist/Game of Life`) and its ZIP |

On Windows use `mvnw.cmd` instead of `./mvnw`.

## License

[MIT License](LICENSE)
