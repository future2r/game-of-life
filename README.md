# Game of Life

A desktop application to explore Conway's Game of Life and related rules in a world without edges, with Java 27 and
JavaFX 27.

![Game of Life: the Gosper glider gun with its gliders, the library of patterns, a pulsar about to be placed, and the population history](docs/screenshot.png)

- The world is unbounded: patterns grow and travel in every direction, and everything is computed, visible or not.
- A library of 27 patterns: still lifes, oscillators, spaceships, guns and methuselahs.
- Any rule in B/S notation except B0. `B3/S23` means: a cell is born with 3 living neighbors and survives with 2 or 3.
- Opens, saves, copies and pastes patterns in the common RLE format.
- Fills the visible area with random cells, at a density from 5 % to 95 % and with about 10,000 living cells at most.
- A chart of the population, light and dark colors, texts in English and German (by the language of the system).
- An About dialog (Help menu) with the version of the application, Java, JavaFX and the operating system.

## Usage

| Input | Effect |
| --- | --- |
| Left button | Draws; erases if the first cell is alive |
| Right button | Drags the view |
| Mouse wheel | Zooms |
| Click on a pattern | The pattern follows the pointer; the next click places it, Esc cancels |
| Space | Starts and stops the simulation |
| Period | Single step |
| Home | Back to the start: the world as it was after the last change by hand or of the rule |
| F | Fits the world into the view |
| G | Shows and hides the grid |
| Ctrl+N, Ctrl+O, Ctrl+S, Ctrl+Shift+S | New world, open, save, save as |
| Ctrl+C, Ctrl+V | Copies the world, takes a pattern from the clipboard to place it |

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

## Releases

A release is a commit whose POM carries the version without `-SNAPSHOT`, with a tag `vX.Y.Z` on it. The example
releases `1.0.0` from an up-to-date `main` without local changes; `app.version` in `pom.xml` must already be `1.0.0`.
The quotes are needed in PowerShell.

```
./mvnw versions:set "-DnewVersion=1.0.0" "-DgenerateBackupPoms=false"
./mvnw verify
git commit -am "Release 1.0.0"
git tag v1.0.0
./mvnw versions:set "-DnewVersion=1.0.1-SNAPSHOT" "-DgenerateBackupPoms=false"
./mvnw versions:set-property "-Dproperty=app.version" "-DnewVersion=1.0.1" "-DgenerateBackupPoms=false"
./mvnw verify
git commit -am "Start development of 1.0.1"
git push origin main v1.0.0
```

The tag starts the workflow `release.yml`. It builds and tests the application and publishes a GitHub release with a ZIP
each for Windows and Linux (x64). The ZIPs contain their own Java runtime and are not signed. If the workflow fails
because of the code, fix it and release the next version instead of moving the tag.

## License

[MIT License](LICENSE)
