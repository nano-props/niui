# Using niui

[简体中文](zh-CN/usage.md)

Describe the interface from app state. Group controls into layouts and use
their results to update that state.

## Your first interface

Store the text field and checkbox values in the app. Declare the card and its
controls each time niui builds the interface.

```java
import niui.App;
import niui.ButtonVariant;
import niui.Niui;
import niui.TextFieldState;
import niui.Tone;
import niui.Ui;

public final class SettingsApp implements App {
    private final TextFieldState name = new TextFieldState("Workspace");
    private boolean notifications = true;

    public static void main(String[] args) {
        Niui.run(new Niui.WindowOptions("Settings", 480, 320, 360, 280), new SettingsApp());
    }

    @Override
    public void ui(Ui ui) {
        ui.card(380, () -> {
            ui.heading("Workspace settings");
            ui.textInput(this.name, "Workspace name");
            this.notifications = ui.checkbox("Notifications", this.notifications);
            if (ui.button("Apply", ButtonVariant.PRIMARY)) {
                ui.toast("Applied settings for " + this.name.text(), Tone.SUCCESS);
            }
        });
    }
}
```

## State and actions

Keep editable values, selections, and dialog state in the app. Controls return
values, update state objects, or report actions. Save data or show a notification
in response to an action. niui can build the interface several times per frame.

Keep the `ChoiceList` and `SelectState` between builds. Replace the choice list
when the options change. Filtering preserves the original indices. If you reorder
the options, use a stable item ID to find the new index of the selected item.

```java
// App fields
private static final ChoiceList FORMATS = ChoiceList.of("Markdown", "Plain text", "PDF");
private final SelectState format = new SelectState(-1);

// Inside App.ui
if (ui.comboBox(this.format, "Choose a format", FORMATS) && this.format.index() >= 0) {
    ui.toast(FORMATS.label(this.format.index()), Tone.SUCCESS);
}
```

## Layout and identity

Use rows to place controls side by side, columns to stack them, and cards to
group related content. Scroll views clip their content. Fixed-height virtual
lists build visible rows. Keep row data and selection in the app.

```java
ui.row(12, () -> {
    ui.column(140, 8, () -> ui.heading("Workspace"));
    ui.column(ui.availableWidth(), 8, () -> ui.textInput(this.name, "Workspace name"));
});
```

niui identifies controls by declaration order within a group. Give groups
that move or appear conditionally a stable key. Keep keys unique among siblings
so focus and animation follow the right group.

```java
for (var item : items) {
    ui.key(item.id(), () -> {
        if (ui.navItem(item.name(), item.id().equals(this.selectedId))) {
            this.selectedId = item.id();
        }
    });
}
```

## Composition and motion

Group repeated controls in reusable widgets. A widget can return a value or
report an action.

```java
Widget<Boolean> applyButton = view -> view.button("Apply", ButtonVariant.PRIMARY);
if (ui.add(applyButton)) {
    ui.toast("Settings applied", Tone.SUCCESS);
}
```

Declare a dialog alongside the rest of the interface. Only the frontmost
dialog or popup receives input. Escape closes it and restores focus below.

Lists, tables, and virtual lists take a row key. Use a stable data ID when
rows can be inserted or reordered. The selected index still belongs to the app.

Give an animation a target and a stable key. Use easing for a timed transition
or a spring to preserve velocity when the target changes. niui schedules frames
and respects Reduce Motion in macOS.

```java
this.level = ui.slider(this.level);
ui.progress(ui.animate("level", this.level, Motion.QUICK));
```

Find more examples in the [component gallery](../gallery/src/main/java/niui/gallery/ComponentGallery.java).
