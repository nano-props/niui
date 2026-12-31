package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import niui.icons.Icons;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class UiLayoutTest extends UiTestSupport {
    @Test
    void sizedRowMeasuresTrailingContentBeforeDistributingWidthAndCentersItems() {
        var color = 0xFF112233;
        App app = ui -> ui.row().fillWidth().height(50).gap(10).alignItems(Container.Alignment.CENTER).children(() -> {
            ui.column().width(30).height(10).background(color).children(() -> {});
            ui.column().fillWidth().height(20).background(color).children(() -> {});
            ui.column().growWidth(2).height(30).background(color).children(() -> {});
            ui.column().width(20).height(40).background(color).children(() -> {});
        });
        this.frame(app);
        var boxes = this.boxes(color);
        assertEquals(List.of(0f, 40f, 90f, 180f), boxes.stream().map(Cmd.Box::x).toList());
        assertEquals(List.of(30f, 40f, 80f, 20f), boxes.stream().map(Cmd.Box::w).toList());
        assertEquals(List.of(20f, 15f, 10f, 5f), boxes.stream().map(Cmd.Box::y).toList());

        assertTrue(this.ui.build(app, this.input, 260, 240));
        assertEquals(List.of(30f, 60f, 120f, 20f), this.boxes(color).stream().map(Cmd.Box::w).toList());
    }

    @Test
    void columnDistributesHeightAndAlignsFixedWidthChildrenToTheEnd() {
        var color = 0xFF112233;
        this.frame(ui -> ui.column().height(170).gap(10).alignItems(Container.Alignment.END).children(() -> {
            ui.column().width(60).height(30).background(color).children(() -> {});
            ui.column().width(50).fillHeight().background(color).children(() -> {});
            ui.column().width(40).growHeight(2).background(color).children(() -> {});
        }));
        var boxes = this.boxes(color);
        assertEquals(List.of(140f, 150f, 160f), boxes.stream().map(Cmd.Box::x).toList());
        assertEquals(List.of(0f, 40f, 90f), boxes.stream().map(Cmd.Box::y).toList());
        assertEquals(List.of(30f, 40f, 80f), boxes.stream().map(Cmd.Box::h).toList());
    }

    private List<Cmd.Box> boxes(int color) {
        return this.ui.commands().stream().map(UiLayoutTest::unclip)
                .filter(command -> command instanceof Cmd.Box box && box.fill() == color)
                .map(Cmd.Box.class::cast).toList();
    }

    private static Cmd unclip(Cmd command) {
        while (command instanceof Cmd.Clipped clip) command = clip.content();
        return command;
    }

    @Test
    void imagesFitTheirSlotWithoutChangingTheLayoutOfFollowingWidgets() {
        var pixels = new int[] {0xFFFF0000, 0x8000FF00};
        var bitmap = Bitmap.fromArgb(2, 1, pixels);
        pixels[0] = 0;
        assertEquals(0xFFFF0000, bitmap.premultipliedArgb(0, 0));
        assertEquals(0x80008000, bitmap.premultipliedArgb(1, 0));
        this.frame(ui -> ui.row().children(() -> {
            ui.image(bitmap, 32, 40);
            ui.text("Caption");
        }));
        assertEquals(new Cmd.Image(0, 12, 32, 16, bitmap, 1), this.ui.commands().getFirst());
        assertEquals(32, this.ui.commands().getLast().x());
    }

    @Test
    void navigationGraphicsShareTheLeadingSlot() {
        var bitmap = Bitmap.fromArgb(2, 1, new int[] {0xFFFFFFFF, 0xFFFFFFFF});
        this.frame(ui -> {
            ui.navItem("Bitmap", "", new Ui.LeadingGraphic.Image(bitmap), "", false);
            ui.navItem("Glyph", "", new Ui.LeadingGraphic.Glyph(Icons.CALENDAR, ui.theme().text()), "", false);
        });
        var commands = this.ui.commands().stream().map(UiLayoutTest::unclip).toList();
        var image = commands.stream().filter(Cmd.Image.class::isInstance).map(Cmd.Image.class::cast)
                .findFirst().orElseThrow();
        var glyph = commands.stream().filter(Cmd.Glyph.class::isInstance).map(Cmd.Glyph.class::cast)
                .findFirst().orElseThrow();
        assertEquals(glyph.x(), image.x());
        assertEquals(glyph.w(), image.w());
        assertEquals(image.w() / 2, image.h());
    }

    @ParameterizedTest
    @ValueSource(strings = {"switch", "checkbox", "radio"})
    void narrowingAControlDoesNotTransferKeyboardActivation(String control) {
        var activations = new int[1];
        App app = ui -> {
            ui.column().width(ui.width() < 150 ? 12 : 80).children(() -> {
                switch (control) {
                    case "switch" -> ui.toggleSwitch("Sync", false);
                    case "checkbox" -> ui.checkbox("Sync", false);
                    case "radio" -> ui.radio("Sync", false);
                    default -> throw new AssertionError(control);
                }
            });
            if (ui.button("Other action", ButtonVariant.PRIMARY)) activations[0]++;
        };
        this.frame(app);
        this.tab(app, false);
        assertTrue(this.ui.build(app, this.input, 120, 240));
        this.input.key = Input.Key.ENTER;
        assertTrue(this.ui.build(app, this.input, 120, 240));
        assertEquals(0, activations[0]);

        this.input.key = Input.Key.TAB;
        assertTrue(this.ui.build(app, this.input, 120, 240));
        this.input.key = Input.Key.ENTER;
        assertTrue(this.ui.build(app, this.input, 120, 240));
        assertEquals(1, activations[0]);
    }

    @Test
    void buttonFitsFractionalTextWhenReservedByItsPreferredWidth() {
        var label = "선택 항목 업데이트";
        var ui = new Ui(new MonospaceFonts() {
            @Override
            public Metrics measure(String text, float size, boolean bold) {
                return text.equals(label) ? new Metrics(83.3f, 11, 3) : super.measure(text, size, bold);
            }
        });
        App app = u -> u.row().children(() -> {
            u.space(u.availableWidth() - u.buttonWidth(label, Icons.ARROW_UP));
            u.button(label, ButtonVariant.PRIMARY, Icons.ARROW_UP, true);
        });
        assertTrue(ui.build(app, this.input, 600, 240));
        assertTrue(ui.commands().stream().anyMatch(command -> command instanceof Cmd.Text text && text.text().equals(label)));
    }

    @Test
    void paragraphsWrapPathsAndKeepGraphemesAndExplicitBreaks() {
        var painter = new Painter(new MonospaceFonts());
        assertEquals(List.of("a path", "with", "spaces"), painter.wrap("a path with spaces", 42, 13, false));
        assertEquals(List.of("目录", "á", "🙂", "", "日本語"),
                painter.wrap("目录á🙂\n\n日本語", 21, 13, false));
    }

    @Test
    void labelsWithDifferentFontFallbackMetricsShareABaseline() {
        var painter = new Painter(new MonospaceFonts() {
            @Override
            public Metrics measure(String text, float size, boolean bold) {
                return text.equals("日本語") ? new Metrics(39, 14, 4) : super.measure(text, size, bold);
            }
        });
        var slot = new Layout.Rect(0, 0, 100, 32);
        painter.label(slot, 0, "English", 13, false, 0xFFFFFFFF);
        painter.label(slot, 0, "日本語", 13, false, 0xFFFFFFFF);
        var first = (Cmd.Text) painter.commands().getFirst();
        var last = (Cmd.Text) painter.commands().getLast();
        assertEquals(first.baseline(), last.baseline());
    }

    @Test
    void narrowControlsReserveOnlyTheirAvailableWidth() {
        this.frame(ui -> ui.column().width(48).gap(4).children(() -> {
            ui.button("A long button", ButtonVariant.SECONDARY, Icons.REFRESH, true);
            ui.badge("A long badge", Tone.INFO);
            ui.kbd("Command Shift Return");
            ui.toggleSwitch("A long switch label", true);
            ui.labeledSeparator("A long heading");
        }));
        assertTrue(this.ui.commands().stream()
                .filter(cmd -> !(cmd instanceof Cmd.Box box && box.fill() == 0))
                .allMatch(cmd -> cmd.x() >= 0 && cmd.x() + cmd.w() <= 48));
    }

    @Test
    void styledRowUsesThemeMetricsAndSharedIconGeometry() {
        var t = Theme.LIGHT;
        var theme = new Theme(t.background(), t.surface(), t.border(), t.text(), t.muted(),
                t.accent(), t.accentHover(), t.accentPressed(), t.onAccent(), t.focus(),
                t.hover(), t.pressed(), t.selection(), new Theme.Metrics(40, 44, 5, 20, 16, 8));
        this.frame(ui -> {
            ui.theme(theme);
            ui.container(ContainerStyle.row().padding(4).gap(6)).width(200).children(() -> {
                ui.button("Check", ButtonVariant.PRIMARY, Icons.REFRESH, true);
                ui.column().children(() -> ui.textInput("search", "", "", Icons.SEARCH));
            });
        });
        var icons = this.ui.commands().stream().filter(Cmd.Glyph.class::isInstance)
                .map(Cmd.Glyph.class::cast).toList();
        assertEquals(List.of(Icons.REFRESH, Icons.SEARCH), icons.stream().map(Cmd.Glyph::icon).toList());
        assertEquals(20, icons.getFirst().size());
        assertEquals(icons.getFirst().y(), icons.getLast().y());
        assertTrue(icons.getLast().x() > icons.getFirst().x());
        assertTrue(this.ui.commands().stream().anyMatch(cmd ->
                cmd instanceof Cmd.Box box && box.h() == 40 && box.radius() == 20));
    }

    @Test
    void panelsReserveTheirSizeAndClipOverflowingControls() {
        var clicks = new int[1];
        App app = ui -> {
            ui.row().children(() -> {
                ui.container(ContainerStyle.column().rounded(12).padding(8).gap(4).background(0xFFFFFFFF)).width(100).height(40).children(() -> {
                    ui.space(40);
                    if (ui.button("Outside", ButtonVariant.SECONDARY)) clicks[0]++;
                });
                ui.text("Beside");
            });
            ui.text("Below");
        };
        this.frame(app);

        assertTrue(this.ui.commands().getFirst() instanceof Cmd.Box box && box.h() == 40 && box.radius() == 12);
        assertTrue(this.ui.commands().stream().anyMatch(cmd ->
                cmd instanceof Cmd.Clipped clip && clip.w() == 100 && clip.h() == 40));
        assertTrue(this.ui.commands().stream().anyMatch(cmd ->
                cmd instanceof Cmd.Text text && text.text().equals("Beside") && text.x() == 100));
        assertTrue(this.ui.commands().getLast() instanceof Cmd.Text text && text.y() == 40);

        this.input.mouseX = 20;
        this.input.mouseY = 60;
        this.input.down = this.input.pressed = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(0, clicks[0]);
    }

    @Test
    void scrollClipsContentAndConsumesWheel() {
        var state = new Object();
        var activations = new int[1];
        App app = ui -> ui.scroll(state, 42, () -> {
            ui.button("First", ButtonVariant.SECONDARY);
            ui.button("Second", ButtonVariant.SECONDARY);
            if (ui.button("Third", ButtonVariant.SECONDARY)) activations[0]++;
        });
        this.frame(app);
        assertTrue(this.ui.commands().getFirst() instanceof Cmd.Clipped clip && clip.h() == 42,
                "Scroll children should share the viewport clip");
        this.input.mouseX = 10;
        this.input.mouseY = 84;
        this.input.down = this.input.pressed = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(0, activations[0], "An offscreen button must not respond to clicks");
        this.input.mouseY = 20;
        this.input.scrollY = -56;
        this.frame(app);
        assertEquals(56, this.ui.scrollOffset(state), "Wheel distance should be applied once");
        this.input.mouseY = 24;
        this.input.down = this.input.pressed = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(1, activations[0], "A formerly clipped button should respond when scrolled into view");
    }

    @Test
    void virtualListBuildsVisibleRowsOnly() {
        var state = new Object();
        var visible = new java.util.ArrayList<Integer>();
        App app = ui -> ui.virtualList(state, 84, 30, 20_000, Integer::valueOf, index -> {
            visible.add(index);
            ui.navItem("Row " + index, false);
        });
        this.frame(app);
        assertEquals(List.of(0, 1, 2), visible);
        assertTrue(this.ui.commands().size() < 20);

        visible.clear();
        this.ui.scrollTo(state, 300_025);
        this.frame(app);
        assertEquals(List.of(10_000, 10_001, 10_002, 10_003), visible);
        assertTrue(this.ui.commands().size() < 20);
    }

    @Test
    void virtualListBuildsOnlyRowsInsideAncestorViewport() {
        var outer = new Object();
        var inner = new Object();
        var visible = new ArrayList<Integer>();
        App app = ui -> ui.scroll(outer, 100, () -> {
            ui.space(396);
            ui.virtualList(inner, 360_000, 36, 10_000, Integer::valueOf, visible::add);
        });
        this.frame(app);
        assertTrue(visible.isEmpty());

        this.ui.scrollTo(outer, 480);
        this.frame(app);
        assertEquals(List.of(2, 3, 4), visible);
    }

    @Test
    void contentSizedContainersStackAndAdvanceTheLayout() {
        this.frame(ui -> {
            ui.container(ui.theme().card()).width(140).children(() -> ui.heading("First"));
            ui.container(ui.theme().card()).width(120).children(() -> ui.heading("Second"));
            ui.text("After");
        });
        var cards = this.ui.commands().stream()
                .filter(Cmd.Box.class::isInstance)
                .map(Cmd.Box.class::cast)
                .toList();
        assertEquals(2, cards.size());
        var first = cards.getFirst();
        var second = cards.getLast();
        assertEquals(140, first.w());
        assertEquals(120, second.w());
        assertTrue(second.y() >= first.y() + first.h());
        assertTrue(this.ui.commands().getLast().y() >= second.y() + second.h());
    }

    @Test
    void scrollbarChangesDoNotMoveFocusToAnotherAction() {
        var scroll = new Object();
        var expanded = new boolean[1];
        var activated = new String[1];
        App app = u -> {
            u.scroll(scroll, 40, () -> u.space(expanded[0] ? 100 : 20));
            if (u.button("Archive", ButtonVariant.SECONDARY)) activated[0] = "Archive";
            if (u.button("Publish", ButtonVariant.PRIMARY)) activated[0] = "Publish";
        };

        this.frame(app);
        this.tab(app, true);
        expanded[0] = true;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals("Publish", activated[0]);

        activated[0] = null;
        expanded[0] = false;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals("Publish", activated[0]);
    }

    @Test
    void scrollbarKeepsItsFocusWhenContentAddsAControl() {
        var scroll = new Object();
        var expanded = new boolean[1];
        App app = u -> u.scroll(scroll, 40, () -> {
            if (expanded[0]) u.button("Details", ButtonVariant.SECONDARY);
            u.space(100);
        });
        this.frame(app);
        this.tab(app, true);
        expanded[0] = true;
        this.frame(app);
        this.input.key = Input.Key.END;
        this.frame(app);
        assertTrue(this.ui.scrollOffset(scroll) > 0);
    }
}
