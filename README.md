# niui

[简体中文](README.zh-CN.md)

niui is an immediate-mode Java UI library.
Describe your interface using app state. niui handles layout, input, and CPU rendering.

## Usage

```java
import niui.*;

public final class Counter implements App {
    private int count;

    @Override
    public void ui(Ui ui) {
        ui.card(320, () -> {
            ui.heading("Clicked " + this.count + " times");
            ui.row(8, () -> {
                if (ui.button("Click", ButtonVariant.PRIMARY)) this.count++;
                if (ui.button("Reset", ButtonVariant.SECONDARY)) this.count = 0;
            });
            ui.progress(Math.min(this.count / 10.0, 1.0));
        });
    }

    public static void main(String[] args) {
        Niui.run(new Niui.WindowOptions("Counter", 420, 300, 360, 260), new Counter());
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

## Local installation and publishing

Run `./gradlew :niui:publishToMavenLocal` with JDK 25. In the consuming Gradle project,
add `mavenLocal()` to the repositories and `implementation("io.github.nano-props:niui:0.0.1")`
to the dependencies. The gallery runs with `./gradlew :gallery:run` and stays out of the published JAR.

Before releasing to Maven Central, [verify the namespace](https://central.sonatype.org/register/namespace/)
`io.github.nano-props`, configure a GPG signing key and publish its public key.
Run `./gradlew :niui:clean :niui:check :niui:centralBundle` on an Apple silicon Mac. Once tests pass,
[upload the bundle](https://central.sonatype.org/publish/publish-portal-upload/)
from `niui/build/distributions/niui-0.0.1-central.zip` and publish it after validation.

## License

niui uses the [Apache License 2.0](LICENSE). See [licenses/cpui](licenses/cpui) for CPUI notices.
