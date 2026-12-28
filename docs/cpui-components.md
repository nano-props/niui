# CPUI component review

This review uses CPUI revision `c0818e718e5afd9830dfff733fb4935adbedcb6e` as the reference.

| Area | niui behavior | Remaining differences |
|---|---|---|
| Scroll areas and virtual lists | A translucent overlay thumb appears on hover or scroll, widens near the edge, and fades after 600 ms. Visibility modes and the optional gutter apply to both APIs. Keyboard scrolling and nested wheel handoff remain available. Dragging the thumb preserves keyboard focus. | Scrolling is vertical. Horizontal axes, touch panning, snapping, and the upstream wheel glide require additional input and layout work. |
| Buttons, fields and navigation | Buttons, fields and navigation use shared control metrics and the same vector icon type. A select shows a chevron and marks the selected result with a check. The searchable list uses the shared search icon. | CPUI offers configurable icon positions, more sizing and appearance options, and system text scaling. |
| Tabs and segmented controls | Each group takes one Tab stop. Left and Right select and wrap. Home and End select the first and last items. | CPUI also supports additional item styles, disabled items and closable tabs. |
| Disclosure, calendar, stepper and pagination | Disclosure, accordions and trees use the same chevrons. Date navigation, numeric stepping and pagination use catalog icons. | The niui date picker expands inline, and number and time inputs use steppers. CPUI supports more editing and presentation modes. |
| Lists and tables | Rows are keyed. Table row size, padding and rounding use theme metrics. The virtual list builds visible rows only. | The plain list and table APIs take text, and the table has equal-width columns. CPUI adds richer row content, configurable columns, and table-specific scrolling and virtualization. |
| Feedback and surfaces | Both provide semantic feedback, dialogs and styled containers. niui uses its macOS material window and theme metrics. | CPUI exposes additional alert, toast, typography and container styling. Its focus, accessibility, drag-and-drop and additional widget families need separate review. |
| Icons | All 313 names, categories, keywords and stroke definitions from the reference revision ship in the independent `niui-icons` module. niui uses them for both standalone drawings and built-in controls. | The renderer uses antialiased strokes on the same grid. CPUI also provides SVG export, bitmap icon sources and per-icon physical-pixel placement. |
| Images | Reuse an immutable `Bitmap` loaded from PNG or ARGB pixels and draw it with `ui.image`. Images keep their aspect ratio and alpha. The renderer averages smaller copies in premultiplied color and caches common sizes. | CPUI also offers optional JPEG and WebP decoders and accessible image labels. |

The component gallery includes a searchable icon page and a long virtual list for inspecting overlay scrollbars.
