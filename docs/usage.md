# Using niui

[简体中文](zh-CN/usage.md)

## Add the Gradle dependency

Use `mavenCentral()` in your Gradle repositories and replace `VERSION` with a release from [Maven Central](https://central.sonatype.com/artifact/io.github.cbdyzj/niui).

```kotlin
dependencies {
    implementation("io.github.cbdyzj:niui:VERSION")
}
```

## Use a local copy of niui

Place the `niui` folder next to your app’s project folder. From your app’s folder, run:

```sh
./gradlew --include-build ../niui run
```

Gradle builds `niui` and `niui-icons` from local source. Run the command again to try your changes.

You can also use `--include-build ../niui` with `test` or `build`. Omit the flag to use the published version.

## Create a settings window

In `App.ui`, describe the interface from the current app state. This settings
window lets you edit a workspace name, toggle notifications, and submit by
pressing Return or clicking Apply.

```java
import niui.*;

public final class SettingsApp implements App {
    private final TextFieldState name = new TextFieldState("Workspace");
    private boolean notifications = true;

    public static void main(String[] args) {
        var window = new Niui.WindowOptions("Settings", 480, 320, 400, 280, Niui.WindowStyle.TITLED);
        Niui.run(window, new SettingsApp());
    }

    @Override
    public void ui(Ui ui) {
        ui.container(380, ui.theme().card(), () -> {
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

Use `Niui.WindowStyle.MATERIAL` for full-size content and a native macOS
material behind the canvas. Reserve space at the leading edge for the traffic
lights. Choose a theme using `ui.darkAppearance()` and set its background
alpha below 255 to reveal the material. Use `ui.container` to place independent
content surfaces within the window.

Use `ContainerStyle.row()` or `ContainerStyle.column()` to share padding, gaps
and surface styles. A container can follow its content or take a fixed height.
`Theme.Metrics` sets the shared control dimensions. Use `niui.icons.Icons` for
standalone icons and for the leading icon in a button, field or navigation item.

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

Use `paragraph(text, size, color)` for text that should wrap to the current
column width, such as help text or logs.

Load a PNG once with `Bitmap.fromPng(input)` and keep the bitmap in app state.
Draw it with `ui.image(bitmap, 36, 36)` to center it in a 36 × 36 slot.
`ui.image(bitmap)` uses the natural size, limited by the available width.
Both forms preserve the aspect ratio and transparency.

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

By default, an overflowing viewport shows a translucent thumb over its
content on hover or scroll. Near the edge the thumb widens. It fades after
the pointer leaves. Use `ScrollOptions` with either `scroll` or `virtualList`
to choose edge-and-scroll, always-on-overflow, or hidden visibility, and to
reserve a gutter for controls that reach the edge.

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

## Show status and data

Give a progress bar or ring a `Tone` when its color means something, such as a
quota almost used up, and say it in words as well. A dashboard row can use
`statistic` with a unit and a change; the app picks the tone of the change,
since a rise is good for revenue and bad for errors. `timeline` lists events in
time order, and `rating` returns the number of chosen stars.

```java
ui.progress(used, used > 0.9 ? Tone.DANGER : Tone.SUCCESS);
ui.statistic("Response time", "84", "ms", "-12%", Tone.SUCCESS);
ui.timeline(List.of(
        new Ui.TimelineItem("Order placed", "12 May, 09:14"),
        new Ui.TimelineItem("Shipped", "13 May, 16:02", Tone.INFO, Icons.TRUCK)));
this.stars = ui.rating(this.stars, 5);
```

Pass a text to `table` to show under the header while it has no rows, such as
"No files match the filter".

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

See the [component gallery](../niui-gallery/src/main/java/niui/gallery/ComponentGallery.java) for more examples.
