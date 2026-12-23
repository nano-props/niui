package niui.demo;

import niui.App;
import niui.Niui;
import niui.Ui;

/// The smallest niui program: a counter, a progress bar and frame statistics.
public final class CounterDemo implements App {
    private int count;
    private boolean flashing;

    @Override
    public void ui(Ui ui) {
        ui.card(420, () -> {
            ui.heading("Clicked " + this.count + " times");
            ui.text("Pure Java, rendered on the CPU, built as a native image");
            ui.row(8, () -> {
                if (ui.button("Click", true)) this.count++;
                if (ui.button("Reset", false)) this.count = 0;
            });
            ui.progress(this.count / 10.0);
            this.flashing = ui.checkbox("Highlight repainted areas", this.flashing);
            ui.paintFlashing = this.flashing;
            var s = ui.stats();
            ui.liveText("%d frames · last %.2f ms · repainted %,d px".formatted(s.frames(), s.millis(), s.repainted()));
        });
    }

    void main() {
        Niui.run("niui", 560, 340, this);
    }
}
