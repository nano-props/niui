# niui-icons

The 313 stroked icons from CPUI as plain Java geometry. Each icon uses a 24 × 24 grid and two-unit strokes with round caps and joins.

```kotlin
implementation("io.github.cbdyzj:niui-icons:VERSION")
```

Apps using niui already get this module through its API dependency.

```java
import niui.icons.Icons;

ui.icon(Icons.SEARCH, 20, ui.theme().text());
ui.textInput(search, "Find a package", Icons.SEARCH);
```

Renderers can read `icon.strokes()` and scale the grid coordinates and stroke width by `size / Icon.GRID`. Use `Icon.of(List.of(...))` to supply your own geometry. The catalog exposes `Icons.values()`, `label()`, `category()` and `keywords()`.

The geometry and metadata are adapted from [cpui-icons](https://github.com/DEEIX-AI/cpui/tree/c0818e718e5afd9830dfff733fb4935adbedcb6e/crates/cpui-icons). The distribution includes its Apache 2.0 license and notice.
