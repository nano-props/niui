package niui;

import java.time.LocalDate;
import java.time.YearMonth;
import org.jspecify.annotations.Nullable;

/// The selected date and displayed month of an inline date picker.
final class DatePickerState {
    private @Nullable LocalDate date;
    YearMonth month;
    boolean open;

    /// Sets the displayed month to the month of the initial selection.
    /// @param date selected date, or `null` to show the current month without a selection
    public DatePickerState(@Nullable LocalDate date) {
        this.date(date);
    }

    /// {@return the selected date, or `null` if none}
    public @Nullable LocalDate date() { return this.date; }

    /// Updates the selection and displayed month.
    /// @param date selected date, or `null` to show the current month without a selection
    public void date(@Nullable LocalDate date) {
        this.date = date;
        this.month = date == null ? YearMonth.now() : YearMonth.from(date);
    }
}
