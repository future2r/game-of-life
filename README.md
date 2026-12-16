# Game of Life

A desktop application to explore Conway's Game of Life and related rules in a world without edges,
with Java 27 and JavaFX 27.

![Game of Life: the Gosper glider gun with its gliders, the library of patterns, a pulsar about to be placed, and the population history](docs/screenshot.png)

The Game of Life is a world of square cells, each alive or dead. From one generation to the next, a dead cell with
exactly three living neighbors is born, and a living cell with two or three living neighbors survives; all others are
dead. These two sentences are enough for patterns that blink, travel or produce others forever.

**Current state:** all planned features are there, but no version has been released yet.

- The world has no edge: patterns can grow and travel in every direction, and everything is computed, whether visible
  or not.
- A library of 27 patterns: still lifes, oscillators, spaceships, guns and methuselahs.
- Any rule in B/S notation except B0, with the best known ones by name.
- Patterns are opened, saved, copied and pasted in the RLE format that most programs and collections use.
- A chart of the population, a light and a dark color scheme, and texts in English and German.

## Usage

| Input | Effect |
| --- | --- |
| Left button | Draws; erases if the first cell is alive |
| Right button | Drags the view |
| Mouse wheel, zoom slider | Changes the zoom |
| Click on a pattern, or Enter | The pattern follows the pointer; the next click places it, Esc cancels |
| Space | Starts and stops the simulation |
| Period | Single step |
| Home | Back to the start: the world as it was after the last change by hand |
| F | Fits the world into the view |
| G | Shows and hides the grid |
| Ctrl+N, Ctrl+O, Ctrl+S, Ctrl+Shift+S | New world, open, save, save as |
| Ctrl+C, Ctrl+V | Copies the whole world, takes a pattern from the clipboard to place it |

Random fill in the Edit menu replaces the world by random cells in the visible area. Opening a file sets the rule of
the file. A pattern that is placed keeps the rule of the world; the status bar shows if it was made for another one.

A rule such as `B3/S23` lists the numbers of living neighbors with which a cell is born (B) and survives (S). `B0` is
not possible: in a world without edges, it would bring infinitely many cells to life at once.

Window, color scheme, grid, speed, rule and the last folder are stored for the next start with `java.util.prefs`. The
language follows the system.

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

The picture at the top of this file is rendered without opening a window:
`./mvnw test -Dtest=MainViewTest -Dscreenshot=docs/screenshot.png`.

## How it works

- **World:** a generation is the set of its living cells. The next one is computed by counting the neighbors of the
  living cells only, so empty space costs nothing, however large it is. 10,000 living cells take a few milliseconds;
  `./mvnw test -Dtest=GenerationBenchmark -Dbenchmark=true` measures it.
- **Structure:** packages with one direction of dependency. `model` holds cells, rules and the simulation, `pattern`
  the RLE format, the library and the random worlds, `settings` the stored settings. None of them knows JavaFX.
  `view` is the user interface with FXML and the MVVM pattern.
- **Drawing:** the world is drawn on a single canvas, visible cells only.
- **Tests:** run without a display, as JavaFX offers a headless platform. Every library pattern is simulated to check
  that it behaves as its category promises.

## Releases

A release is a commit whose POM carries the version without `-SNAPSHOT`, with a tag `vX.Y.Z` on it
(numbers only, as jpackage requires). The next commit moves on to the next `-SNAPSHOT` version. The
example releases `1.0.0` from an up-to-date `main` without local changes; the quotes are needed in
PowerShell.

1. Set the release version. The property `app.version` in `pom.xml` never has the suffix `-SNAPSHOT`
   and must already be the same version; if not, set it as in step 4.

   ```
   ./mvnw versions:set "-DnewVersion=1.0.0" "-DgenerateBackupPoms=false"
   ```

2. Check the build.

   ```
   ./mvnw verify
   ```

3. Commit and tag.

   ```
   git commit -am "Release 1.0.0"
   git tag v1.0.0
   ```

4. Set the next development version, check the build again and commit it.

   ```
   ./mvnw versions:set "-DnewVersion=1.0.1-SNAPSHOT" "-DgenerateBackupPoms=false"
   ./mvnw versions:set-property "-Dproperty=app.version" "-DnewVersion=1.0.1" "-DgenerateBackupPoms=false"
   ./mvnw verify
   git commit -am "Start development of 1.0.1"
   ```

5. Push the branch and the tag.

   ```
   git push origin main v1.0.0
   ```

The tag starts the workflow `.github/workflows/release.yml`. It stops if the tag, the version of the
project and `app.version` differ. Otherwise it builds and tests the application with `-Ppackage` on
Windows (x64) and Linux (x64), and publishes a GitHub release with the two ZIPs
`game-of-life-X.Y.Z-win.zip` and `game-of-life-X.Y.Z-linux.zip`. The ZIPs contain the application folder
with its own Java runtime; nothing needs to be installed. They are not signed.

Afterwards, complete the release notes on GitHub: the generated ones list only pull requests. If the
workflow fails because of the code or the configuration, fix it and release the next version instead of
moving the tag.

## Icons

The application icon shows a glider. It is drawn with Java2D by `tools/IconGenerator.java`, a single-file program
outside the Maven sources. Run it from the project root with JDK 27 to regenerate all icon files:

```
java tools/IconGenerator.java
```

It overwrites the window icons in `src/main/resources/name/ulbricht/gameoflife/icons` and the icons `jpackage` gives
the packaged application in `src/packaging`. The generated files are committed; never edit them by hand.

## License

[MIT License](LICENSE)
