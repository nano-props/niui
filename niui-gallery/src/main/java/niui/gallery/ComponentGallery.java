package niui.gallery;

import java.time.LocalDate;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import niui.App;
import niui.ButtonVariant;
import niui.ChoiceList;
import niui.ContainerStyle;
import niui.Niui;
import niui.ScrollOptions;
import niui.Spring;
import niui.Theme;
import niui.Tone;
import niui.Ui;
import niui.icons.Icons;

/// An interactive catalog of the widgets that ship with niui.
public final class ComponentGallery implements App {
    private enum Page {
        ACTIONS("Actions", "Buttons, badges and an action counter."),
        CHOICES("Choices", "Select options, switch views and configure preferences."),
        VALUES("Values", "A draggable value and its read-only display."),
        FEEDBACK("Feedback", "Status messages and motion."),
        NAVIGATION("Navigation", "Breadcrumbs and page controls."),
        DATA("Data", "Selectable rows, a tree and a calendar."),
        ICONS("Icons", "Browse the line icon catalog by name, category or keyword."),
        PANELS("Panels", "Disclosure, accordion and modal interaction."),
        APPEARANCE("Appearance", "Theme colors and repaint diagnostics.");

        final String title, description;

        Page(String title, String description) {
            this.title = title;
            this.description = description;
        }
    }

    private static final Page[] PAGES = Page.values();
    private static final Icons[] ICONS = Icons.values();
    private static final String[] DENSITIES = {"Compact", "Comfortable", "Spacious"};

    private static final List<List<String>> FILES = List.of(
            List.of("Artwork", "Folder", "Today"),
            List.of("Brief", "Document", "Yesterday"),
            List.of("Budget", "Spreadsheet", "Monday"),
            List.of("Notes", "Document", "Monday"),
            List.of("Research", "Folder", "Friday"),
            List.of("Schedule", "Document", "Friday"),
            List.of("Typography", "Folder", "Thursday"));
    private static final ChoiceList WORKSPACE_ACTIONS = ChoiceList.of("Duplicate", "Archive");
    private static final ChoiceList FORMATS = ChoiceList.of("Markdown", "Plain text", "PDF", "HTML", "CSV", "JSON");
    private static final ChoiceList WORKSPACES = ChoiceList.of(
            "Design", "Engineering", "Research", "Operations", "Finance", "Support", "Quality", "Marketing");

    private static final Object DIALOG = new Object();
    private int format = -1;
    private int workspace = -1;
    private LocalDate due;
    private static final Object RECORDS = new Object();
    private static final Object ICONS_SCROLL = new Object();
    private String iconSearch = "";
    private int record = -1;
    private LocalTime time = LocalTime.of(9, 30);
    private String workspaceName = "Design workspace";
    private Ui.Range range = new Ui.Range(0.25, 0.75);
    private Page page = Page.ACTIONS;
    private int count, density = 1;
    private double volume = 0.64;
    private int tab, densityMode, seats = 2, pageNumber, row = -1, section = 0, path = 2, file = -1, stars = 4;
    private boolean updates = true, notifications, dark, flashing, starred, busy, expanded, folderOpen;
    private YearMonth month = YearMonth.now();
    private LocalDate day = LocalDate.now();
    private double targetProgress = 0.30;

    public ComponentGallery() {
    }

    @Override
    public void ui(Ui ui) {
        ui.appearance(this.dark ? Niui.Appearance.DARK : Niui.Appearance.LIGHT);
        ui.theme(this.dark ? Theme.DARK : Theme.LIGHT);
        ui.highlightRepaints(this.flashing);
        this.showGallery(ui);
        ui.dialog(DIALOG, "Publish changes?", () -> {
            ui.paragraph("The current version will become available to your team.", 13, ui.theme().muted());
            ui.row().gap(8).children(() -> {
                if (ui.button("Cancel", ButtonVariant.SECONDARY)) ui.closeDialog(DIALOG);
                if (ui.button("Publish", ButtonVariant.PRIMARY)) ui.closeDialog(DIALOG);
            });
        });
    }

    private void showGallery(Ui ui) {
        ui.space(26);
        ui.row().children(() -> {
            ui.space(32);
            ui.column().width(172).gap(8).children(() -> {
                ui.heading("niui");
                ui.text("Component gallery");
                ui.space(9);
                for (var item : PAGES) {
                    if (ui.navItem(item.title, this.page == item)) this.page = item;
                }
            });
            ui.space(28);
            var bodyWidth = Math.min(760, ui.availableWidth() - 32);
            ui.column().width(bodyWidth).gap(12).children(() -> {
                ui.title(this.page.title);
                ui.text(this.page.description);
                ui.space(2);
                var selected = this.page;
                if (selected == Page.ICONS) {
                    this.icons(ui);
                    return;
                }
                ui.key(selected, () -> ui.scroll(selected, Math.max(0, ui.height() - 185),
                        new ScrollOptions(ScrollOptions.Scrollbar.HOVER, true), () -> {
                    var width = ui.availableWidth();
                    switch (selected) {
                        case ACTIONS -> this.actions(ui, width);
                        case CHOICES -> this.choices(ui, width);
                        case VALUES -> this.values(ui, width);
                        case FEEDBACK -> this.feedback(ui, width);
                        case NAVIGATION -> this.navigation(ui, width);
                        case DATA -> this.data(ui, width);
                        case ICONS -> throw new AssertionError(selected);
                        case PANELS -> this.panels(ui, width);
                        case APPEARANCE -> this.appearance(ui, width);
                    }
                }));
                ui.space(5);
                ui.separator();
                ui.text("Tab / Shift-Tab moves focus. Space or Return activates a control.");
            });
        });
    }

    private void actions(Ui ui, float width) {
        ui.container(ui.theme().card()).width(width).children(() -> {
            ui.caption("Button");
            ui.row().gap(10).children(() -> {
                if (ui.button("Add one", ButtonVariant.PRIMARY, Icons.ARROW_UP, true)) this.count++;
                if (ui.button("Reset", ButtonVariant.SECONDARY, this.count != 0)) this.count = 0;
                ui.button("Disabled", ButtonVariant.SECONDARY, false);
            });
            ui.separator();
            ui.caption("Badge");
            ui.badge(this.count + (this.count == 1 ? " click" : " clicks"), Tone.INFO);
            ui.row().gap(8).children(() -> {
                ui.icon(Icons.PACKAGE, 20, ui.theme().accent());
                ui.icon(Icons.SEARCH, 20, ui.theme().muted());
                ui.icon(Icons.REFRESH, 20, ui.theme().text());
            });
            ui.separator();
            ui.caption("Button variants");
            ui.row().gap(6).children(() -> {
                ui.button("Outline", ButtonVariant.OUTLINE);
                ui.button("Ghost", ButtonVariant.GHOST);
                ui.button("Danger", ButtonVariant.DANGER);
                ui.button("Link", ButtonVariant.LINK);
            });
            ui.caption("Toggle button");
            this.starred = ui.toggleButton(this.starred ? "Starred" : "Star", this.starred);
            ui.separator();
            ui.caption("Menu and clipboard");
            var choice = ui.menu("workspace-actions", "Workspace actions", WORKSPACE_ACTIONS);
            if (choice >= 0) ui.toast(choice == 0 ? "Workspace duplicated" : "Workspace archived", Tone.SUCCESS);
            if (ui.copyButton("Copy workspace name", this.workspaceName)) {
                ui.toast("Workspace name copied", Tone.SUCCESS);
            }
        });
    }

    private void choices(Ui ui, float width) {
        ui.container(ui.theme().card()).width(width).children(() -> {
            ui.caption("Select");
            this.format = ui.select("format", this.format, "Choose a format", FORMATS);
            ui.caption("Searchable selection");
            this.workspace = ui.comboBox("workspace", this.workspace, "Choose a workspace", WORKSPACES);
            ui.caption("Tabs");
            this.tab = ui.tabs(this.tab, "Overview", "Activity", "Settings");
            ui.text(switch (this.tab) {
                case 0 -> "Overview of the current workspace.";
                case 1 -> "Recent changes in the workspace.";
                default -> "Workspace settings.";
            });
            ui.separator();
            ui.caption("Checkbox and switch");
            this.updates = ui.checkbox("Check for updates", this.updates);
            this.notifications = ui.toggleSwitch("Show notifications", this.notifications);
            ui.separator();
            ui.caption("Radio buttons");
            ui.row().gap(18).children(() -> {
                for (var i = 0; i < DENSITIES.length; i++) {
                    if (ui.radio(DENSITIES[i], this.density == i)) this.density = i;
                }
            });
            ui.badge(DENSITIES[this.density], Tone.INFO);
            ui.separator();
            ui.caption("Segmented");
            this.densityMode = ui.segmented(this.densityMode, "Grid", "List", "Details");
        });
    }

    private void values(Ui ui, float width) {
        ui.container(ui.theme().card()).width(width).children(() -> {
            ui.caption("Volume");
            ui.badge(Math.round(this.volume * 100) + "%", Tone.INFO);
            this.volume = ui.slider(this.volume);
            ui.text("Drag the thumb or use the arrow keys. Home and End set the limits.");
            ui.separator();
            ui.caption("Progress");
            ui.progress(this.volume);
            ui.row().gap(8).children(() -> {
                ui.progressRing(this.volume);
                ui.badge(Math.round(this.volume * 100) + "%", Tone.INFO);
            });
            ui.caption("Storage quota");
            var quota = this.volume > 0.9 ? Tone.DANGER : this.volume > 0.75 ? Tone.WARNING : Tone.SUCCESS;
            ui.progress(this.volume, quota);
            ui.row().gap(8).children(() -> {
                ui.progressRing(this.volume, quota);
                ui.text(this.volume > 0.9 ? "Almost full" : this.volume > 0.75 ? "Filling up" : "Plenty of room");
            });
            ui.separator();
            ui.caption("Rating");
            this.stars = ui.rating(this.stars, 5);
            ui.text(this.stars == 0 ? "Not rated" : this.stars + " of 5 stars");
            ui.separator();
            ui.caption("Number stepper");
            this.seats = ui.numberInput(this.seats, 1, 8, 1);
            ui.caption("Range slider");
            this.range = ui.rangeSlider(this.range);
            ui.text("%d%% to %d%%".formatted(Math.round(this.range.low() * 100), Math.round(this.range.high() * 100)));
            ui.caption("Date and time");
            this.due = ui.datePicker("due date", this.due);
            this.time = ui.timeInput(this.time, 15);
            ui.field("Workspace name", "Enter a display name for the workspace.", this.workspaceName.isBlank(),
                    () -> this.workspaceName = ui.textInput("workspace name", this.workspaceName, "Workspace name").text());
        });
    }

    private void feedback(Ui ui, float width) {
        ui.container(ui.theme().card()).width(width).children(() -> {
            ui.alert("The workspace is ready.", Tone.SUCCESS);
            if (ui.button("Show notification", ButtonVariant.SECONDARY)) ui.toast("Changes saved", Tone.SUCCESS);
            ui.row().gap(8).children(() -> {
                ui.badge("Draft", Tone.NEUTRAL);
                ui.badge("In review", Tone.WARNING);
                ui.badge("Action required", Tone.DANGER);
            });
            ui.separator();
            ui.caption("Keyboard labels");
            ui.row().gap(8).children(() -> {
                ui.kbd("⌘");
                ui.kbd("Q");
            });
            ui.separator();
            ui.caption("Motion");
            ui.row().gap(8).children(() -> {
                this.busy = ui.toggleSwitch("Show loading", this.busy);
                if (this.busy) ui.spinner();
            });
            if (this.busy) ui.indeterminateProgress();
            if (ui.button("Change progress", ButtonVariant.OUTLINE)) {
                this.targetProgress = this.targetProgress < 0.5 ? 0.86 : 0.30;
            }
            ui.caption("Eased transition");
            ui.animatedProgress("workspace-progress", this.targetProgress);
            ui.caption("Spring");
            ui.progress(ui.spring("spring-progress", this.targetProgress, new Spring(18, 0.52)));
        });
    }

    private void navigation(Ui ui, float width) {
        ui.container(ui.theme().card()).width(width).children(() -> {
            ui.caption("Breadcrumb");
            var destination = ui.breadcrumb(switch (this.path) {
                case 0 -> new String[] {"Workspace"};
                case 1 -> new String[] {"Workspace", "Projects"};
                default -> new String[] {"Workspace", "Projects", "Release"};
            });
            if (destination >= 0) this.path = destination;
            if (ui.button("Open Release", ButtonVariant.GHOST, this.path != 2)) this.path = 2;
            ui.separator();
            ui.caption("Pagination");
            this.pageNumber = ui.pagination(this.pageNumber, 24);
            ui.text("Page " + (this.pageNumber + 1) + " of 24");
        });
    }

    private void data(Ui ui, float width) {
        ui.container(ui.theme().card()).width(width).children(() -> {
            ui.caption("Table");
            this.row = ui.table(new String[] {"Name", "Kind", "Modified"}, FILES, this.row, index -> FILES.get(index).getFirst());
            if (this.row >= 0) ui.badge(FILES.get(this.row).getFirst() + " selected", Tone.INFO);
            ui.caption("Virtual list");
            ui.virtualList(RECORDS, 138, 36, 20_000, Integer::valueOf, index -> {
                if (ui.navItem("Record " + (index + 1), index == this.record)) this.record = index;
            });
            ui.separator();
            ui.caption("Tree");
            this.folderOpen = ui.treeItem("Workspace", this.folderOpen, () -> {
                var folders = List.of("Artwork", "Brief", "Research");
                this.file = ui.list(this.file, folders, folders::get);
            });
            ui.labeledSeparator("Calendar");
            ui.row().gap(8).children(() -> {
                if (ui.button("", ButtonVariant.OUTLINE, Icons.CHEVRON_LEFT, true)) this.month = this.month.minusMonths(1);
                ui.badge(this.month.toString(), Tone.INFO);
                if (ui.button("", ButtonVariant.OUTLINE, Icons.CHEVRON_RIGHT, true)) this.month = this.month.plusMonths(1);
            });
            this.day = ui.calendar(this.month, this.day);
            ui.text("Selected date: " + this.day);
            ui.separator();
            ui.descriptionList(List.of(new Ui.Detail("Workspace", "Design"), new Ui.Detail("Access", "Team")));
            ui.separator();
            ui.caption("Statistics");
            ui.row().gap(24).children(() -> {
                ui.column().width(140).children(() -> ui.statistic("Active users", "112,893"));
                ui.column().width(140).children(() -> ui.statistic("Response time", "84", "ms", "-12%", Tone.SUCCESS));
                ui.column().width(140).children(() -> ui.statistic("Errors", "42", "", "+8", Tone.DANGER));
            });
            ui.separator();
            ui.caption("Timeline");
            ui.timeline(List.of(
                    new Ui.TimelineItem("Order placed", "12 May, 09:14"),
                    new Ui.TimelineItem("Payment confirmed", "12 May, 09:15", Tone.SUCCESS, null),
                    new Ui.TimelineItem("Shipped", "13 May, 16:02", Tone.INFO, Icons.TRUCK),
                    new Ui.TimelineItem("Out for delivery", "")));
        });
    }

    private void panels(Ui ui, float width) {
        ui.container(ui.theme().card()).width(width).children(() -> {
            ui.caption("Collapsible");
            this.expanded = ui.collapsible("Release notes", this.expanded,
                    () -> ui.text("The latest release includes keyboard and layout improvements."));
            ui.caption("Accordion");
            this.section = ui.accordion(this.section, new String[] {"General", "Members", "Security"}, section -> {
                ui.text(switch (section) {
                    case 0 -> "Set a workspace name and description.";
                    case 1 -> "Manage access to the workspace.";
                    default -> "Review sign-in and recovery settings.";
                });
            });
            ui.separator();
            ui.caption("Dialog");
            if (ui.button("Open dialog", ButtonVariant.PRIMARY)) ui.openDialog(DIALOG);
            ui.caption("Empty state");
            ui.empty("No pending uploads", "New uploads will appear here.");
        });
    }

    private void icons(Ui ui) {
        var edit = ui.textInput("icon search", this.iconSearch, "Find an icon", Icons.SEARCH);
        this.iconSearch = edit.text();
        if (edit.changed()) ui.scrollTo(ICONS_SCROLL, 0);
        var query = this.iconSearch.strip().toLowerCase(Locale.ROOT);
        var matches = Arrays.stream(ICONS).filter(icon -> query.isEmpty()
                || icon.label().toLowerCase(Locale.ROOT).contains(query)
                || icon.category().label().toLowerCase(Locale.ROOT).contains(query)
                || icon.keywords().stream().anyMatch(keyword -> keyword.contains(query))).toList();
        if (matches.isEmpty()) {
            ui.text("No matching icons");
            return;
        }
        int columns = Math.max(1, (int) (ui.availableWidth() / 138));
        int rows = Math.ceilDiv(matches.size(), columns);
        var options = new ScrollOptions(ScrollOptions.Scrollbar.HOVER, true);
        ui.virtualList(ICONS_SCROLL, Math.max(60, ui.height() - 182), 44, rows, options,
                index -> matches.get(index * columns), index -> ui.row().children(() -> {
                    var width = ui.availableWidth() / columns;
                    for (var i = index * columns; i < Math.min(matches.size(), (index + 1) * columns); i++) {
                        var icon = matches.get(i);
                        ui.container(ContainerStyle.row().padding(8).gap(7)).width(width).height(44).children(() -> {
                            ui.icon(icon, 20, ui.theme().text());
                            ui.column().children(() -> {
                                ui.label(icon.label(), 12, true, ui.theme().text());
                                ui.label(icon.category().label(), 10, false, ui.theme().muted());
                            });
                        });
                    }
                }));
    }

    private void appearance(Ui ui, float width) {
        ui.container(ui.theme().card()).width(width).children(() -> {
            ui.caption("Theme");
            ui.row().gap(18).children(() -> {
                if (ui.radio("Light", !this.dark)) this.dark = false;
                if (ui.radio("Dark", this.dark)) this.dark = true;
            });
            ui.separator();
            ui.caption("Repaint diagnostics");
            this.flashing = ui.checkbox("Highlight repainted areas", this.flashing);
            var stats = ui.stats();
            ui.liveText("Frame %d   |   %.2f ms   |   %,d pixels damaged".formatted(
                    stats.frames(), stats.millis(), stats.repainted()));
        });
    }

    void main() {
        Niui.run(new Niui.WindowOptions("niui Components", 940, 545, 740, 480, Niui.WindowStyle.TITLED), this);
    }
}
