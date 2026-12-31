package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import niui.icons.Icons;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class UiControlsTest extends UiTestSupport {
    @Test
    void segmentedOptionsHaveNoninteractiveSpacing() {
        var selected = new int[] {1};
        App app = ui -> selected[0] = ui.segmented(selected[0], "Updates", "Installed");
        this.ui.reducedMotion(true);
        this.input.mouseX = 40;
        this.input.mouseY = 16;
        this.frame(app);
        var hover = this.ui.commands().stream().filter(command ->
                command instanceof Cmd.Box box && box.y() == 3 && box.fill() == this.ui.theme().hover()).findFirst().orElseThrow();
        var active = this.ui.commands().stream().filter(command ->
                command instanceof Cmd.Box box && box.y() == 3 && box.fill() == this.ui.theme().surface()).findFirst().orElseThrow();
        assertEquals(4, active.x() - hover.x() - hover.w());

        this.input.mouseX = 99;
        this.input.pressed = this.input.down = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(1, selected[0]);
    }

    @Test
    void rowLabelsAndCheckboxTextShareABaseline() {
        this.frame(ui -> ui.row().children(() -> {
            ui.column().width(90).children(() -> ui.checkbox("Package", true, 39));
            ui.column().width(70).children(() -> ui.label("1.2.3", 13, false, ui.theme().text(), 39));
        }));
        var texts = this.ui.commands().stream().filter(Cmd.Text.class::isInstance)
                .map(Cmd.Text.class::cast).toList();
        assertEquals("Package", texts.getFirst().text());
        assertEquals("1.2.3", texts.getLast().text());
        assertEquals(texts.getFirst().baseline(), texts.getLast().baseline());
    }

    @Test
    void sliderUsesStoredValue() {
        var slider = new App() {
            double value;

            @Override
            public void ui(Ui ui) {
                ui.caption("Value " + this.value);
                this.value = Math.round(ui.slider(this.value) * 4) / 4.0;
            }
        };

        this.frame(slider);
        this.input.mouseX = 75;
        this.input.mouseY = 24;
        this.input.down = this.input.pressed = true;
        this.checkSlider(slider, 0.25);

        this.input.mouseX = 150;
        this.input.dragged = true;
        this.checkSlider(slider, 0.75);

        this.input.mouseX = 145;
        this.checkSlider(slider, 0.75);

        this.input.mouseX = 220;
        this.input.down = false;
        this.input.released = true;
        this.checkSlider(slider, 1.0);
    }

    private void checkSlider(App slider, double expected) {
        this.frame(slider);
        var caption = (Cmd.Text) this.ui.commands().getFirst();
        var thumb = (Cmd.Box) this.ui.commands().getLast();
        assertEquals("Value " + expected, caption.text(), "Caption should show the stored value");
        assertEquals(184 * expected, thumb.x(), "Thumb should match the stored value");
    }

    @Test
    void rangeThumbsStayOrdered() {
        var range = new Ui.Range[] {new Ui.Range(0.25, 0.75)};
        App app = ui -> range[0] = ui.rangeSlider(range[0]);
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.END;
        this.frame(app);
        assertEquals(new Ui.Range(0.75, 0.75), range[0], "Lower thumb must stop at the upper thumb");
        this.tab(app, false);
        this.input.key = Input.Key.END;
        this.frame(app);
        assertEquals(new Ui.Range(0.75, 1), range[0], "Upper thumb should reach the endpoint");
    }

    @Test
    void hidingRangeThumbsDoesNotGiveTheirFocusToTheNextButton() {
        var width = new int[] {100};
        var activated = new int[1];
        App app = ui -> {
            ui.column().width(width[0]).children(() -> ui.rangeSlider(new Ui.Range(0.25, 0.75)));
            if (ui.button("Delete", ButtonVariant.DANGER)) activated[0]++;
        };
        this.frame(app);
        this.tab(app, false);
        width[0] = 12;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(0, activated[0]);

        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(1, activated[0]);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void choiceGroupUsesOneTabStopAndArrowNavigation(boolean segmented) {
        var selected = new int[] {1};
        var clicked = new int[1];
        App app = ui -> {
            var choices = new String[]{"One", "Two", "Three"};
            selected[0] = segmented ? ui.segmented(selected[0], choices) : ui.tabs(selected[0], choices);
            if (ui.button("Continue", ButtonVariant.PRIMARY)) clicked[0]++;
        };
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.RIGHT;
        this.frame(app);
        assertEquals(2, selected[0]);
        this.input.key = Input.Key.RIGHT;
        this.frame(app);
        assertEquals(0, selected[0]);
        this.input.key = Input.Key.END;
        this.frame(app);
        assertEquals(2, selected[0]);
        this.input.key = Input.Key.HOME;
        this.frame(app);
        assertEquals(0, selected[0]);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(1, clicked[0]);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void changedChoicesCancelAChoicePress(boolean segmented) {
        var labels = new String[] {"Save", "Delete"};
        var selected = new int[] {1};
        App app = ui -> selected[0] = segmented ? ui.segmented(selected[0], labels) : ui.tabs(selected[0], labels);
        this.frame(app);
        this.input.mouseX = 30;
        this.input.mouseY = 12;
        this.input.down = this.input.pressed = true;
        this.frame(app);

        labels[0] = "Delete";
        labels[1] = "Save";
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(1, selected[0]);

        this.input.down = this.input.pressed = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(0, selected[0]);
    }

    @ParameterizedTest
    @ValueSource(strings = {"list", "table", "tabs", "segmented", "pagination", "accordion"})
    void shrinkingChoicesUpdatesAnEarlierLabelInTheSameFrame(String control) {
        var rows = new ArrayList<>(List.of("One", "Two"));
        var selected = new int[] {1};
        App app = ui -> {
            ui.text("Selection " + selected[0]);
            selected[0] = switch (control) {
                case "list" -> ui.list(selected[0], rows, rows::get);
                case "table" -> ui.table(new String[] {"Name"}, rows.stream().map(List::of).toList(),
                        selected[0], rows::get);
                case "tabs" -> ui.tabs(selected[0], rows.toArray(String[]::new));
                case "segmented" -> ui.segmented(selected[0], rows.toArray(String[]::new));
                case "pagination" -> ui.pagination(selected[0], rows.size());
                case "accordion" -> ui.accordion(selected[0], rows.toArray(String[]::new), index -> {});
                default -> throw new AssertionError(control);
            };
        };
        this.frame(app);
        rows.removeLast();
        this.frame(app);
        var expected = switch (control) {
            case "list", "table", "accordion" -> -1;
            default -> 0;
        };
        assertEquals(expected, selected[0]);
        var label = (Cmd.Text) this.ui.commands().getFirst();
        assertEquals("Selection " + expected, label.text());
    }

    @Test
    void ignoringACorrectedValueDoesNotKeepRebuilding() {
        var passes = new int[1];
        this.frame(ui -> {
            passes[0]++;
            assertEquals(0, ui.tabs(9, "Only tab"));
        });
        assertEquals(2, passes[0]);
        assertFalse(this.ui.needsFrame());
    }

    @Test
    void calendarIncludesLeapDay() {
        var selected = new LocalDate[] {null};
        App calendar = ui -> selected[0] = ui.calendar(YearMonth.of(2024, 2), selected[0]);
        this.frame(calendar);
        assertTrue(this.ui.commands().stream().anyMatch(c -> c instanceof Cmd.Text t && t.text().equals("29")),
                "A leap-year February should contain day 29");
        this.tab(calendar, true);
        this.input.key = Input.Key.ENTER;
        this.frame(calendar);
        assertEquals(LocalDate.of(2024, 2, 29), selected[0], "The last keyboard target should select leap day");
    }

    @Test
    void timeStepperWrapsAtMidnight() {
        var time = new LocalTime[] {LocalTime.of(23, 55)};
        App app = ui -> time[0] = ui.timeInput(time[0], 15);
        this.frame(app);
        this.tab(app, true);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(LocalTime.of(0, 10), time[0], "Stepping forward should wrap at midnight");
    }

    @Test
    void paginationPreservesNextPositionAndFocusAtAnEllipsis() {
        var page = new int[] {3};
        App app = ui -> page[0] = ui.pagination(page[0], 24);
        assertTrue(this.ui.build(app, this.input, 500, 240));
        var next = this.ui.commands().stream()
                .filter(command -> command instanceof Cmd.Glyph glyph && glyph.icon() == Icons.CHEVRON_RIGHT)
                .findFirst().orElseThrow();
        this.input.mouseX = next.x() + next.w() / 2;
        this.input.mouseY = 16;

        for (var expected = 4; expected <= 5; expected++) {
            this.input.down = this.input.pressed = true;
            assertTrue(this.ui.build(app, this.input, 500, 240));
            this.input.down = false;
            this.input.released = true;
            assertTrue(this.ui.build(app, this.input, 500, 240));
            assertEquals(expected, page[0]);
        }
        this.input.key = Input.Key.ENTER;
        assertTrue(this.ui.build(app, this.input, 500, 240));
        assertEquals(6, page[0], "The next button should keep keyboard focus");
    }

    @Test
    void ratingChoosesAClickedStarAndMovesWithTheKeys() {
        var stars = new int[] {0};
        App app = ui -> stars[0] = ui.rating(stars[0], 5);
        this.frame(app);
        assertEquals(5, this.starColors().size());
        assertTrue(this.starColors().stream().allMatch(color -> color == this.ui.theme().border()));

        // The third star spans x 48 to 68.
        this.input.mouseX = 58;
        this.input.mouseY = 10;
        this.frame(app);
        assertEquals(3, this.starColors().stream().filter(color -> color != this.ui.theme().border()).count());
        assertEquals(0, stars[0], "Hovering only previews");
        this.input.pressed = this.input.down = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(3, stars[0]);

        this.input.mouseX = -10;
        this.input.key = Input.Key.RIGHT;
        this.frame(app);
        assertEquals(4, stars[0]);
        this.input.key = Input.Key.END;
        this.frame(app);
        assertEquals(5, stars[0]);
        this.input.key = Input.Key.HOME;
        this.frame(app);
        assertEquals(1, stars[0]);
        this.input.key = Input.Key.LEFT;
        this.frame(app);
        assertEquals(1, stars[0], "The keys do not clear a rating");
    }

    private List<Integer> starColors() {
        return this.ui.commands().stream().filter(command -> command instanceof Cmd.Glyph glyph && glyph.icon() == Icons.STAR)
                .map(command -> ((Cmd.Glyph) command).color()).toList();
    }

    @Test
    void progressTakesTheColorOfItsTone() {
        this.frame(ui -> {
            ui.progress(0.5);
            ui.progress(0.5, Tone.DANGER);
        });
        var fills = this.ui.commands().stream().filter(command -> command instanceof Cmd.Box box && box.w() == 100)
                .map(command -> ((Cmd.Box) command).fill()).toList();
        assertEquals(List.of(this.ui.theme().accent(), Tone.DANGER.solid(this.ui.theme())), fills);
    }

    @Test
    void statisticPutsItsUnitAndChangeOnTheFigureBaseline() {
        this.frame(ui -> ui.statistic("Response time", "84", "ms", "-12%", Tone.SUCCESS));
        var texts = this.ui.commands().stream().filter(Cmd.Text.class::isInstance).map(Cmd.Text.class::cast).toList();
        assertEquals(List.of("Response time", "84", "ms", "-12%"), texts.stream().map(Cmd.Text::text).toList());
        assertTrue(texts.get(0).baseline() < texts.get(1).baseline());
        assertEquals(texts.get(1).baseline(), texts.get(2).baseline());
        assertEquals(texts.get(1).baseline(), texts.get(3).baseline());
        assertEquals(Tone.SUCCESS.foreground(this.ui.theme()), texts.get(3).color());
        assertTrue(texts.get(2).x() > texts.get(1).x() + texts.get(1).w());
    }

    @Test
    void timelineJoinsEventsWithALineThatEndsAtTheLast() {
        this.frame(ui -> ui.timeline(List.of(
                new Ui.TimelineItem("Order placed", "09:14"),
                new Ui.TimelineItem("Shipped", "", Tone.SUCCESS, null),
                new Ui.TimelineItem("Delivered", "16:02", Tone.INFO, Icons.CHECK))));
        var theme = this.ui.theme();
        var lines = this.ui.commands().stream().filter(command -> command instanceof Cmd.Box box && box.w() == 1)
                .map(Cmd.Box.class::cast).toList();
        assertEquals(2, lines.size(), "No line follows the last event");
        var dots = this.ui.commands().stream().filter(command -> command instanceof Cmd.Box box && box.w() == 9)
                .map(Cmd.Box.class::cast).toList();
        assertEquals(List.of(theme.border(), Tone.SUCCESS.solid(theme)), dots.stream().map(Cmd.Box::fill).toList());
        // Each line runs from under one marker to above the next.
        assertTrue(lines.get(0).y() > dots.get(0).y() + dots.get(0).h());
        assertTrue(lines.get(0).y() + lines.get(0).h() < dots.get(1).y());
        var icon = this.ui.commands().stream().filter(command -> command instanceof Cmd.Glyph glyph && glyph.icon() == Icons.CHECK)
                .map(Cmd.Glyph.class::cast).findFirst().orElseThrow();
        assertEquals(Tone.INFO.solid(theme), icon.color());
        assertTrue(lines.get(1).y() + lines.get(1).h() < icon.y());
    }

    @Test
    void emptyTableShowsItsTextUnderTheHeader() {
        this.frame(ui -> ui.table(new String[] {"Name", "Size"}, List.of(), -1, Integer::valueOf, "No files match"));
        var texts = this.ui.commands().stream().filter(Cmd.Text.class::isInstance).map(Cmd.Text.class::cast).toList();
        assertEquals(List.of("Name", "Size", "No files match"), texts.stream().map(Cmd.Text::text).toList());
        assertTrue(texts.get(2).y() > texts.get(0).y() + texts.get(0).h());
    }
}
