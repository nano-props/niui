# Design

[简体中文](zh-CN/design.md)

niui is an immediate-mode Java UI library for single-window tools. It aims for
responsive input, low idle overhead, and a small API. It currently supports
macOS on Apple silicon, on the JVM and as a native executable.

## App, UI, and host

The app owns its state and describes the interface on each build. Built-in and
composed widgets share layout, input, drawing, and theme rules. Stable keys
keep focus and widget state with the right item when content moves.
Fixed-height virtual lists build only the rows in the visible viewport.

Containers use one layout vocabulary: configure a row, column, or reusable
style, then call `children`. Sized containers measure fixed children before
distributing space to weighted children. The normal settling passes update
placement and hit testing together. The app owns values such as text, selected
indices and dates. The framework stores viewport positions, dialog visibility,
caret, and picker interaction under stable keys within each window.

The macOS host runs the window and translates AppKit events into niui input.
It provides text shaping through CoreText, access to the system clipboard, and
presentation through Core Animation. As in CPUI, the menu bar shows the standard
application menu: About, Services, Hide, Hide Others, Show All, and Quit. Quitting
from that menu, with Command-Q, or from the Dock ends the event loop as closing
the window does. A logout, restart, or shutdown still quits at once. The frame
model and redraw strategy draw on CPUI.

## Frames and input

An input event or scheduled update starts a frame. Pointer moves without a
button wait for the next frame on the display's refresh, so a fast mouse does
not build the interface for each of its events; presses, drags, scrolling and
keys start a frame at once. Frames follow the refresh rate of the window's
screen, such as 120 Hz on a ProMotion display. A control that changes
state can trigger another build in the same frame. The action runs once, and
a build that reaches its limit continues on the next frame.

Focus and hit testing follow the window and ancestor clips. Dialogs and
anchored popups sit above the base layout. Only the frontmost layer receives
input. Closing it restores the focus below. Before dispatch, niui builds the
current interface to confirm the input layer and target. Eligible input waits in
arrival order when the build needs another frame. A changed layer or bound
target cancels the event. A new pointer press must establish capture in its
arrival frame. If the input buffer fills, niui cancels the backlog.

## Rendering and motion

Layout and input use logical coordinates. The CPU draws at the display scale
into reusable surfaces. Drawing and damage calculation share pixel clips, so
repainting can cover both the old and new bounds of moved content. The renderer
compares drawing commands with the last presented frame and skips presentation
when there is nothing to repaint. Damage is split into at most 16 disjoint
rectangles, so no pixel is drawn twice. Nearby changes share a few paint passes,
and distant ones stay separate instead of repainting the gap. A reused surface receives the updates it
missed.

Transitions and springs share the frame clock and respect Reduce Motion in
macOS. The host waits for events when there are no pending builds, animations,
or scheduled updates. A spinner asks for a frame only when its head moves to the
next dot. While the window cannot be seen, such as when other windows cover it,
animations pause and resume once it shows again.

## Scope and validation

Text editing is single-line and supports bidirectional text. The
[component gallery](../niui-gallery/src/main/java/niui/gallery/ComponentGallery.java) exercises
the public UI API and keyboard navigation. Live resize, native input methods,
and VoiceOver are areas for future work. We’ll consider supporting other
platforms.

Tests exercise layout and widget behavior without opening a window. macOS
integration tests cover native input and text rendering, including pixel
comparisons between partial and full redraws. See the
[measurements](measurements.md) for the performance baseline.
