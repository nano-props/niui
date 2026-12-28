# Using niui

[简体中文](zh-CN/usage.md)

niui runs on macOS on Apple silicon. With an ARM64 JDK 25 or later, run the
component gallery from the repository root:

```sh
./gradlew :gallery:run
```

The gallery is a separate example app. Try the controls, switch themes, and
highlight repainted regions, then see how they work in the
[gallery source](../gallery/src/main/java/niui/gallery/ComponentGallery.java).

## Add niui to a Gradle project

Publish the library to your local Maven repository from the niui repository root:

```sh
./gradlew :niui:publishToMavenLocal
```

Configure the dependency and JVM options in your app’s `build.gradle.kts`:

```kotlin
plugins {
    application
}

repositories {
    mavenLocal()
}

dependencies {
    implementation("io.github.nano-props:niui:0.0.1")
}

application {
    mainClass = "SettingsApp"
    applicationDefaultJvmArgs = listOf(
        "-XstartOnFirstThread",
        "--enable-native-access=ALL-UNNAMED"
    )
}
```

Call `Niui.run` on the macOS main thread. It returns when the window closes.
If you launch the main class directly from an IDE, add both flags to its JVM options.

## Build a settings window

Save this as `src/main/java/SettingsApp.java` in your app and run
`./gradlew run` from the app’s project root.

```java
import niui.*;

public final class SettingsApp implements App {
    private final TextFieldState name = new TextFieldState("Workspace");
    private boolean notifications = true;

    public static void main(String[] args) {
        var window = new Niui.WindowOptions("Settings", 480, 320, 400, 280);
        Niui.run(window, new SettingsApp());
    }

    @Override
    public void ui(Ui ui) {
        ui.card(380, () -> {
            ui.heading("Workspace settings");
            var edit = ui.textInput(this.name, "Workspace name");
            this.notifications = ui.checkbox("Notifications", this.notifications);

            boolean valid = !this.name.text().isBlank();
            boolean apply = ui.button("Apply", ButtonVariant.PRIMARY, valid);
            if (valid && (apply || edit.submitted())) {
                ui.toast("Applied settings for " + this.name.text(), Tone.SUCCESS);
            }
        });
    }
}
```

The four numbers in `WindowOptions` set the initial width and height, then the
minimum width and height of the content area in logical pixels. Clear the name
to disable Apply. Enter a name and press Return or click Apply to see a toast.
This example keeps settings in memory.

## Keep state between builds

niui may call `App.ui` several times in one frame. Describe the entire interface
on each call. Write files or send requests only when a button fires or a form
is submitted.

| Control | How to handle the result |
|---|---|
| `checkbox`, `slider`, `tabs` | Store the returned value in a field for the next build. |
| `textInput` | Reuse a `TextFieldState` to retain the text and caret. Check `TextEdit.changed()` for edits and `submitted()` for submission. |
| `select`, `comboBox` | Read the selection from `SelectState.index()`. The return value tells you whether the index changed. |

To add a searchable format picker, put these members in `SettingsApp` and call
`showFormat(ui)` inside the card:

```java
private static final ChoiceList FORMATS = ChoiceList.of("Markdown", "Plain text", "PDF");
private final SelectState format = new SelectState(-1);

private void showFormat(Ui ui) {
    if (ui.comboBox(this.format, "Choose a format", FORMATS) && this.format.index() >= 0) {
        ui.toast(FORMATS.label(this.format.index()), Tone.INFO);
    }
}
```

An index of `-1` means no selection. PDF keeps its original index of `2` even
when it is the only search result. Replace the `ChoiceList` when the options
change. After reordering, find the selected item by its stable ID and call
`format.index(newIndex)`.

## Arrange and reuse controls

Group related controls in a `card`. A `row` lays out children horizontally and
a `column` stacks them vertically. This example gives the label 100 logical
pixels, leaves a gap of 12, and gives the input the remaining width.

```java
ui.row(12, () -> {
    ui.column(100, 8, () -> ui.caption("Name"));
    ui.column(ui.availableWidth(), 8, () -> ui.textInput(this.name, "Workspace name"));
});
```

Wrap repeated controls in a `Widget<R>` and read the result with `ui.add`.
This widget reports whether the user activated Apply:

```java
Widget<Boolean> applyButton = view -> view.button("Apply", ButtonVariant.PRIMARY);
if (ui.add(applyButton)) {
    ui.toast("Settings applied", Tone.SUCCESS);
}
```

By default, niui identifies controls by declaration order within a group.
Wrap groups that move in `ui.key(item.id(), () -> …)`. Keep keys unique among
siblings so focus and animation follow the corresponding data.

## Scroll through long lists

Use `ui.scroll(state, height, content)` to limit the visible height of a form.
For large collections with a fixed row height, `virtualList` builds only the
visible rows. This example shows 20,000 records in a viewport 180 logical
pixels tall, with 36 pixels per row.

```java
private final ScrollState records = new ScrollState();
private int selected = -1;

private void showRecords(Ui ui) {
    ui.virtualList(this.records, 180, 36, 20_000, Integer::valueOf, index -> {
        if (ui.navItem("Record " + (index + 1), index == this.selected)) {
            this.selected = index;
        }
    });
}
```

Here each record has a fixed number, so its index works as a key. If rows can
be inserted, removed, or reordered, pass a row key such as `i -> rows.get(i).id()`
to `list`, `table`, or `virtualList`. Keep the selected index in sync in your app.

## Dialogs and motion

Keep a `DialogState` in an app field. Open it from a button and declare the
dialog after the main layout on every build:

```java
private final DialogState reset = new DialogState();

private void showReset(Ui ui) {
    if (ui.button("Reset", ButtonVariant.SECONDARY)) this.reset.open();
    ui.dialog(this.reset, "Reset notifications?", () -> {
        ui.row(8, () -> {
            if (ui.button("Cancel", ButtonVariant.SECONDARY)) this.reset.close();
            if (ui.button("Confirm", ButtonVariant.PRIMARY)) {
                this.notifications = true;
                this.reset.close();
            }
        });
    });
}
```

Only the topmost dialog or popup receives input. Escape closes it and
restores focus to the layer below.

Use `ui.animatedProgress("upload", fraction)` for upload progress from 0 to 1.
Keep the key stable and update the target. Use `ui.animate` for a timed
transition or `ui.spring` to preserve velocity as the target changes.
niui schedules frames and respects Reduce Motion on macOS.

## Build the native gallery

Install GraalVM and set `GRAALVM_HOME` to its installation directory or put
`native-image` on your `PATH`. From the niui repository root, run:

```sh
./gradlew :gallery:nativeCompile
./gradlew :gallery:nativeRun
```

The first command produces `gallery/build/native/niui-gallery`. You can run
the second command on its own to build as needed and launch the gallery.
For Native Image settings for your own app, see the `nativeCompile` task in
the [gallery build script](../gallery/build.gradle.kts).
