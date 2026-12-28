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

The geometry and metadata are adapted from [cpui-icons](https://github.com/DEEIX-AI/cpui/tree/main/crates/cpui-icons). The distribution includes its Apache 2.0 license and notice.


## Updating the catalog

The catalog comes from CPUI revision `c0818e718e5afd9830dfff733fb4935adbedcb6e`. From this directory, compile the dependency-free Rust source and export the enum declarations:

```sh
cpui_icons_src=/path/to/cpui/crates/cpui-icons/src/lib.rs
out=$(mktemp -d)
rustc --edition=2024 --crate-name=cpui_icons --crate-type=rlib "$cpui_icons_src" -o "$out/libcpui_icons.rlib"
rustc --edition=2024 tools/export.rs --extern "cpui_icons=$out/libcpui_icons.rlib" -o "$out/export"
"$out/export" "$cpui_icons_src"
```

Replace the generated enum constants and category declarations with the output. Builds and runtime only require Java.
