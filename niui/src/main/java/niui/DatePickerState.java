package niui;

import java.time.LocalDate;
import java.time.YearMonth;

/// The selected date and displayed month of an inline date picker.
public final class DatePickerState {
    private LocalDate date;
    YearMonth month;
    boolean open;

    public DatePickerState(LocalDate date) {
        this.date(date);
    }

    public LocalDate date() { return this.date; }

    public void date(LocalDate date) {
        this.date = date;
        this.month = date == null ? YearMonth.now() : YearMonth.from(date);
    }
}
