# niui

[简体中文](README.zh-CN.md)

niui is an immediate-mode Java UI library.
Describe your interface using app state. niui handles layout, input, and CPU rendering.

## Usage

Add the Gradle dependency and replace `VERSION` with a release from [Maven Central](https://central.sonatype.com/artifact/io.github.cbdyzj/niui).

```kotlin
implementation("io.github.cbdyzj:niui:VERSION")
```

The [niui-icons](niui-icons) module supplies the line icons used by niui widgets.

```java
import niui.*;

public final class Counter implements App {
    private int count;

    @Override
    public void ui(Ui ui) {
        ui.container(ui.theme().card()).width(320).children(() -> {
            ui.heading("Clicked " + this.count + " times");
            ui.row().gap(8).children(() -> {
                if (ui.button("Click", ButtonVariant.PRIMARY)) this.count++;
                if (ui.button("Reset", ButtonVariant.SECONDARY)) this.count = 0;
            });
            ui.progress(Math.min(this.count / 10.0, 1.0));
        });
    }

    public static void main(String[] args) {
        Niui.run(new Niui.WindowOptions("Counter", 420, 300, 360, 260, Niui.WindowStyle.TITLED), new Counter());
    }
}
```

## What you can build

Build single-window tools with text fields, searchable choices, navigation, and
dialogs. Use fixed-height virtual lists to display large collections.

Open the component gallery to explore controls, try keyboard navigation, switch
themes, and see which areas redraw.

## Platform and docs

niui currently supports macOS on Apple silicon. We’ll consider support for other
platforms in the future.

For JVM development, use Java 25 or later. Start the app on the macOS main
thread and enable native access for niui. Build standalone executables with
GraalVM Native Image.

- [Usage](docs/usage.md) — state, layout, and composition
- [Design](docs/design.md) — frame lifecycle and platform scope
- [Measurements](docs/measurements.md) — counter comparison and gallery baseline

niui draws on [CPUI](https://github.com/DEEIX-AI/cpui), a Rust UI framework.
See the [CPUI notices](licenses/cpui/NOTICE).

## License

niui uses the [Apache License 2.0](LICENSE). See [licenses/cpui](licenses/cpui) for CPUI notices.
