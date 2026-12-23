# niui

An immediate-mode UI library for Java. It renders on the CPU, is written in pure Java, and
compiles to a single GraalVM native image.

**Status:** prototype. Runs only on macOS on Apple silicon.

```java
public final class CounterDemo implements App {
    private int count;

    @Override
    public void ui(Ui ui) {
        ui.card(420, () -> {
            ui.heading("Clicked " + count + " times");
            ui.row(8, () -> {
                if (ui.button("Click", true)) count++;
                if (ui.button("Reset", false)) count = 0;
            });
            ui.progress(count / 10.0);
        });
    }

    void main() {
        Niui.run("niui", 560, 340, this);
    }
}
```

## Why

- **Small.** The demo uses 22 MB of memory. The same UI in Swing uses 100–280 MB.
- **Fast to start.** The first frame appears in about 140 ms. Swing takes about 880 ms.
- **One file.** The app ships as a single 12 MB executable (4.9 MB zipped). A Swing app
  packaged with `jpackage` is 45 MB (29 MB zipped).
- **Simple model.** You describe the whole UI on every frame. A widget returns its result where
  you write it, so there are no listeners and no UI state to keep in sync.
- **Idle means idle.** When nothing changes, niui draws nothing and uses no CPU.

These numbers come from one machine. See [docs/design.md](docs/design.md#measurements).

## Requirements

- macOS on Apple silicon
- GraalVM for JDK 25 or later

## Run

```bash
./gradlew run              # run on the JVM
./gradlew nativeCompile    # build the native image
./build/native/niui-demo   # run the native image
```

## Docs

[docs/design.md](docs/design.md) covers the design, measurements and roadmap.

## Credits

niui is based on the design of [CPUI](https://github.com/DEEIX-AI/cpui), a Rust UI framework
that renders on the CPU.
