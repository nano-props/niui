# Measurements

[简体中文](zh-CN/measurements.md)

Reference measurements on macOS with Apple silicon and a 2× display.

## Counter comparison

Each app displayed a counter and two buttons in a 560 × 340 logical-unit window
using its own controls. JVM distributions included trimmed OpenJDK runtimes.
niui used GraalVM Native Image for its native build. CPUI used an optimized
Rust release build.

| Measurement | Swing (JVM) | niui (JVM) | niui (Native Image) | CPUI (Rust) |
|---|---:|---:|---:|---:|
| Distribution, MiB | 44.63 | 29.72 | 12.38 | 2.91 |
| ZIP, MiB | 28.73 | 16.34 | 4.94 | 1.48 |
| Launch to on-screen window, ms | 662 (660–687) | 411 (394–413) | 229 (218–236) | 219 (189–221) |
| Idle physical footprint, MiB | 87.6 (87.3–87.6) | 71.8 (70.9–74.2) | 21.16 (21.08–21.17) | 21.19 (21.14–21.27) |
| App CPU over 5 idle seconds, ms | 0.71 (0.64–0.76) | 0.33 (0.29–0.35) | 0.15 (0.13–0.16) | 0.12 (0.11–0.14) |

Timings and memory show the median and range of three runs after one warm-up
launch. Startup ends when the window server lists the window on screen, which
can precede the first visible frame.

Idle sampling starts three seconds after the window is listed and lasts five
seconds without scripted input. CPU time includes user and system time. The
footprint is measured at the end of the interval.

## Native component gallery

| Measurement | Result |
|---|---|
| Executable size | 13.15 MiB |
| Launch to first diagnostic image write | 790 ms on the first launch, then 171 and 181 ms |
| Resident memory after about 7 seconds | 88–90 MiB RSS |
| App CPU over 5 idle seconds | 0, 10, and 90 ms at the sampling tool's precision |

The gallery ran at its default size on the Actions page. Startup ends at the
first diagnostic image write. Memory is measured as resident set size (RSS).
