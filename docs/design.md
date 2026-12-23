# Design

This document describes what niui is, how a frame works, the rules for native calls, what we
measured, and what comes next.

## Goals

1. **Low memory and fast startup.** Ship as a GraalVM native image. Use about 20 MB when idle.
2. **No wasted work.** An idle window draws nothing. A frame redraws only what changed.
3. **Easy to write.** An immediate-mode API: the app describes the UI each frame, and widgets
   return results in place.
4. **Pure Java.** We ship no native library of our own. We call the OS (AppKit, CoreText,
   Win32, Wayland) through FFM.

Non-goals: a GPU backend, state management, and a large widget set.

## Reference project

niui is modeled on [CPUI](https://github.com/DEEIX-AI/cpui), a Rust UI framework (Apache-2.0)
that renders on the CPU. It uses 28 MB of memory for an idle 800×600 window. We took these ideas
from it:

- **Immediate mode.** The app describes the whole UI every frame. Widgets return their results
  in place.
- **Build until stable.** A frame rebuilds the UI, up to a fixed number of passes, until no
  widget changes state.
- **Damage tracking.** Compare each frame with the previous one and redraw only what changed.
- **Idle means idle.** No input, no animation, no request: no frame.
- **Performance budgets.** Measured limits for memory, startup and frame time, treated as bugs
  when exceeded.

Where we differ: CPUI uses winit, its own text stack (HarfRust, Skrifa, zeno), and its own
presenters for each platform. niui calls the OS directly through FFM and uses the system text
engines. niui does not contain CPUI code.

## Why not Swing

- **Swing cannot run in a native image on macOS.** We built a Swing "hello" with GraalVM CE 25.
  It compiled, but failed at startup: `libawt.dylib` needs `libjvm.dylib`, and the native image
  does not provide it on macOS. For the same reason, `java.awt.font` is not available for text.
- **Swing is heavy on the JVM.** The same counter UI uses 100–280 MB and takes about 880 ms to
  show its first frame. See [Measurements](#measurements).
- **Painting speed is not the reason.** Swing already paints on the CPU and repaints only dirty
  regions. niui is faster on full frames and slower on small updates (see
  [What the numbers say](#what-the-numbers-say)). Its advantages are memory, startup, a single
  binary, and the programming model.

## Architecture

| Layer | Where | What it does |
|---|---|---|
| API | `niui.Ui`, `App`, `Cmd` | Widgets, layout, widget IDs, and the list of draw commands for each frame |
| Frame loop | `niui.mac.MacWindow` | Waits for events, builds the UI until it is stable, finds damage, and draws it |
| Damage | `niui.mac.Region` | Up to three rectangles that cover what changed |
| Presentation | `niui.mac.Presenter` | `IOSurface`s shown by a `CALayer`; picks a free one and works out what to repaint on it |
| Pixels | `niui.mac.Surface` | Draws shapes into a surface's memory in Java; CoreGraphics draws text into the same memory |
| Text | `niui.mac.MacText` | Uses CoreText to shape and measure each line once, and caches it |
| Native calls | `niui.mac.Fn`, `Sym`, `Mac` | FFM downcall handles, symbol addresses, and typed wrappers |

Only `niui.mac` knows about macOS. Each other platform will get its own package with the same roles.

## How a frame works

1. **Wait.** The loop blocks in `nextEventMatchingMask:untilDate:inMode:dequeue:`. While it
   waits, the process uses no CPU.
2. **Record input.** The loop reads pointer events (position, button down, button up) and
   passes them on to AppKit. Key events are not passed on: no view takes them yet, so AppKit
   would beep.
3. **Check the window.** If the window is not on screen, skip the frame. If it is also not
   minimized and the app is not hidden, the window was closed: the loop ends.
4. **Build until stable.** The loop calls `App.ui`. If a widget changed state (for example, a
   click), it builds again with the click already consumed, up to 4 passes. This way, a label
   that comes before the button still shows the new value in the same frame.
5. **Lay out while building.** Each widget is placed when it is declared: a column or row
   advances its cursor. Widget IDs are assigned in declaration order.
6. **Find damage.** Compare the new command list with the previous one, entry by entry. Each
   changed command adds where it was and where it is now to the damage, a region of up to three
   rectangles. If nothing changed, stop here: no frame.
   A *live* text (for example, the frame counter) never causes a frame by itself, but it is
   redrawn along with any frame that happens. Text areas are padded by 1 logical pixel, because
   accents, emoji and antialiasing can draw slightly outside the measured box.
7. **Pick a surface.** The compositor may still read the shown surface and the one before, so
   the frame takes a free `IOSurface` (up to three). That surface may be a few frames old, so
   the area to repaint is this frame's damage plus the damage of every frame since the surface
   was last drawn. A new surface, or one whose content the system reclaimed, is repainted whole.
8. **Draw.** For each rectangle of that area: clear it, then draw only the commands that
   intersect it, clipped to it. Everything is drawn straight into the surface's memory.
9. **Present.** Set the surface as the layer's contents. There is no copy: the compositor reads
   the same memory.
10. **Release.** Surfaces that are not shown become purgeable once the compositor lets go of
    them, so they stop counting as process memory. If the compositor still holds one, the loop
    wakes once 0.1 s later to try again; otherwise it waits for the next event.

## Native calls (FFM in a native image)

These rules come from measurements. If you break one, calls can become hundreds of times slower.

- **Create downcall handles at build time.** `Fn` holds one handle per C signature. The native
  image initializes it at build time (`--initialize-at-build-time=niui.mac.Fn`). With this, a
  call costs about 6 ns. If the handle is created at run time, a call costs about 2.8 µs.
- **Do not store addresses in build-time classes.** Symbol addresses change in every process.
  `Fn` handles take no address. The address is the first argument of each call, and it comes
  from `Sym`, which is initialized at run time.
- **Copy struct results at once.** Struct results land in one reused native buffer. `Mac`
  copies each one into a record (`Point`, `Rect`) before returning, so a later call cannot
  overwrite a result that is still in use.
- **Ship the metadata.** `reachability-metadata.json` lists every signature in `Fn`. When you
  add a handle to `Fn`, add its signature to this file too.
- **Upcalls (for later).** Use static methods only. Register them as `directUpcalls`. Declare
  pointer parameters as plain `ADDRESS`, not `ADDRESS.withTargetLayout(...)`, or the direct
  upcall does not match. A matching upcall costs about 70 to 130 ns. One that does not match
  costs about 4 µs. Use upcalls only for low-rate callbacks, such as OS events, and never on
  every draw.
- **Platforms.** In GraalVM 25, FFM in a native image supports Linux x64, Linux AArch64,
  Windows x64 and macOS AArch64. Intel Macs and Windows on ARM are not supported. (JDK 28 also
  deprecates the macOS x64 port.)
- **Threads.** AppKit needs the main thread. A native image runs `main` on it. On the JVM, pass
  `-XstartOnFirstThread`; the Gradle `run` task already does this.

## Code style

The code targets Java 25 and uses its modern features where they make the code shorter or
clearer:

- Instance fields and methods are always reached through `this.`, so they never look like
  locals or statics.
- `var` for local variables whose type is obvious from the right-hand side.
- Records for values: `Cmd.Box`, `Cmd.Text`, `Fonts.Metrics`, `Stats`, `Surface.Clip`, and
  private records such as `Ui.Hit`.
- A sealed interface (`Cmd`) with an exhaustive `switch` over record patterns, using unnamed
  patterns (`_`) for unused components.
- `switch` expressions and arrow labels instead of `if` chains.
- An instance `main` method in the demo (`void main()`).
- Markdown doc comments (`///`).
- Sequenced collections (`getFirst()`), `List.copyOf`, `String.formatted`.

Hot loops are the exception: there we write whatever compiles best in the native image (see
[Rendering](#rendering)).

## Rendering

- **Shapes.** Each row of a rounded rectangle has a middle span whose coverage is the same for
  every pixel: it is copied from a prepared row if opaque, or blended. Only the pixels at the
  corners and side edges compute a signed distance each.
- **Text.** CoreText shapes each line and handles font fallback (CJK, emoji); the shaped line is
  cached. CoreGraphics draws it straight into the surface's memory, through a bitmap context
  made for the frame. We also tried rasterizing each line once into an alpha mask and blending
  it in Java: CoreGraphics was about 4 times faster at drawing, since it caches glyphs and uses
  SIMD, and it costs nothing extra when a string changes. On Windows we plan to use DirectWrite,
  and on Linux HarfBuzz with fontconfig. These are all system libraries.
- **Blending.** `x / 255` is computed as `x * 32897 >>> 23`, which is exact for every value a
  blend produces, and avoids a division per channel.
- **Hot loops in the native image.** Measure before using convenience methods there. For
  example, `Math.clamp` made a full frame about 30% slower in the native image because it
  checks its bounds, so `Surface` uses a plain clamp helper in per-pixel code.
- **SIMD.** The native image (GraalVM CE) does not auto-vectorize loops. A scalar blend loop
  runs about 3 times slower than on the JIT. The Vector API brings it back to C speed, but the
  Vector API is still incubating (13th round in JDK 28). Plan: keep the hot loops behind one
  `Kernels` interface with a scalar and a vector implementation. Test that both give the same
  pixels, and check the speed of each kernel in CI.

## Measurements

Machine: Apple M3 Max, 64 GB, macOS 26.7.3. All four programs show the same counter UI in a
560×340 window at 2× scale: same strings, same card without a shadow.

| | Swing (JVM) | niui (JVM) | niui (native image) | CPUI (Rust) |
|---|---|---|---|---|
| Distribution, on disk | 45 MB | 30 MB | 12 MB | 3.0 MB |
| Distribution, zipped | 29 MB | 16 MB | 4.9 MB | 1.6 MB |
| Memory when idle (`phys_footprint`) | 100–280 MB | 77–82 MB | **22 MB** | 17–21 MB |
| Time from launch to first frame | ~880 ms | ~320 ms | **~140 ms** | ~117 ms |
| CPU over 10 idle seconds | 60 ms | ~10 ms | 0 | 0 |
| Full frame | 0.47 ms (paint only) | 0.18 ms | 0.18 ms | 0.12 ms |
| Hover between two buttons | 0.017 ms (paint only) | 0.031 ms | 0.034 ms | 0.015 ms |
| Full frame, statistics line changing | — | 0.21 ms | 0.21 ms | 0.13 ms |
| Hover, statistics line changing | — | 0.078 ms | 0.077 ms | 0.035 ms |
| Frame with no change | — | 0.002 ms | 0.001 ms | 0.003 ms |

How each number was taken:

- **JVM builds** are `jpackage` app images on OpenJDK 27.0.1. Each has a runtime made by `jlink`
  with only the modules it needs (`java.base` for niui, plus `java.desktop` for Swing),
  `--strip-debug` and `--compress zip-6`. Memory, startup and idle CPU were measured by running
  these app images; frame times with the same JDK.
- **niui (native image)** is built with GraalVM CE 25.0.5.1. **CPUI** is CPUI 0.4.3 with its own
  release profile, Rust 1.100.1.
- **Zipped** sizes come from `ditto -c -k`, as a stand-in for the download size.
- **niui** frames are the real `MacWindow.frame()`: build, damage, draw and present.
- **CPUI** frames are `Context::frame` into an `Offscreen` target: build, layout and paint, but
  no presentation to a window.
- **Swing** can only be timed for painting: `paint` on a `BufferedImage` with double buffering
  off. On screen, Swing also copies from a back buffer and blits through Metal.
- Times are medians of 1,000 frames after 300 warm-up frames. Memory was read 12 to 15 seconds
  after launch; Swing's varies the most between runs.
- The demo's statistics line changes on every frame, so niui and CPUI were measured with that
  line static and with it changing.
- Launch times leave out the first launch of a new binary, which took 300–1,700 ms for every
  program; this is likely the macOS check of a new binary.

Correctness: after 43 partial frames over recycled surfaces, the window as the window server
shows it is pixel-identical to a full redraw.

## What the numbers say

- **Against Swing**, niui as a native image uses 4 to 13 times less memory, shows its first frame
  about 6 times sooner, and is about 6 times smaller to download. It paints a full frame in less
  time than Swing paints alone. On a hover, Swing's paint is cheaper than niui's whole frame, but
  Swing's number leaves out presenting.
- **JVM against native image**: frame times are the same, since most of a frame is copying rows
  and CoreGraphics drawing text. The native image uses about a quarter of the memory, starts
  about twice as fast, and is a third the size zipped.
- **Against CPUI**, niui is in the same class for memory and startup, and 1.5 to 2.3 times slower
  per frame. What makes up the difference:
  1. **Shaping strings that change.** CoreText shapes a new string in about 0.037 ms. That is most
     of the gap on hover frames when the statistics line changes.
  2. **Fixed costs per frame.** A CoreGraphics context for text, a Core Animation transaction, and
     a few dozen FFM calls.
  3. **Scalar pixel loops.** Blending costs about 2 ns per pixel, the same with `int[]` and
     `MemorySegment`. The Vector API is the way to go faster.
  4. **Executable size.** 12 MB against 3 MB: the native image runtime.

The benchmark programs are not in this repository yet.

## Current limitations

- Layout places widgets while they are declared. There is no flex layout and no measuring pass.
- Frames allocate memory: draw commands are records, and labels are built by string concatenation.
- While you drag to resize the window, the content does not update. AppKit runs its own nested
  loop during the drag; to fix this we need window callbacks, which means upcalls.
- The loop notices that the window closed only when it handles an event. Closing with the close
  button works, because the click is that event. A close that comes without an event (for
  example, from a script) leaves the process running until the next event. Window callbacks
  will fix this too.
- There is no keyboard input except ⌘Q. There is no input method, no text field, no scrolling
  and no accessibility.
- Only macOS on Apple silicon is supported.

## Roadmap

Each milestone ends with the native image meeting its exit criteria.

| Milestone | Scope | Exit criteria |
|---|---|---|
| **M0 Prototype** (done) | Window, event loop, multi-pass build, damage with up to three rectangles, `IOSurface` presentation, Java raster, CoreText text, button, checkbox, progress | Native image works; 20 MB when idle; no frames when idle |
| **M1 Frame model** | Two-phase layout (build, then lay out; hit-testing uses the last frame's layout), keyed IDs (`ui.key`), no allocation in stable frames, `Kernels` with scalar and Vector API implementations, a glyph cache | JFR shows ~0 bytes allocated per stable frame; every kernel within its time budget |
| **M2 Text input** | Keyboard events, a text field, and an `NSTextInputClient` view subclass registered at run time through upcalls (needed for CJK input methods), clipboard | Chinese input works in the native image; upcalls are direct (~100 ns) |
| **M3 Lists and scrolling** | Scroll areas, a virtual list that builds only visible rows, scrolling by moving pixels, window callbacks (live resize, close) | Scrolling a 100,000-row list takes under 1 ms per frame |
| **M4 Widgets and theme** | Select, slider, tabs, dialog, menu, tooltip; theme tokens; light and dark appearance | The widget gallery runs; memory when idle is at most 40 MB |
| **M5 More platforms** | Windows x64 (Win32, DXGI or DIB, DirectWrite, TSF), then Linux (Wayland `wl_shm`, X11, HarfBuzz, fontconfig) | The same demo and gallery work on each platform; CI builds a native image for each one |
| **M6 Accessibility and release** | NSAccessibility, UIA, AT-SPI; API review; publish to Maven | Screen readers can read and use the gallery; first public release |

## Risks

- **Input methods.** Every platform has its own input method protocol, and it is the hardest
  part to get right. This is why we start it early (M2).
- **Text quality.** For complex scripts we depend on system shaping engines, so text can look
  slightly different on each platform.
- **Vector API changes.** It is still incubating. We keep a scalar fallback for every kernel,
  and we only need to handle changes when we upgrade GraalVM.
- **Platform coverage.** FFM in a native image does not support Intel Macs or Windows on ARM.
- **Builds.** The native image cannot be cross-compiled, so CI needs a build machine for each
  OS and architecture. We develop on the JVM and build native images in CI.
