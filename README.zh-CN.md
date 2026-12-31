# niui

[English](README.md)

niui 是一个即时模式 Java UI 库。根据应用状态描述界面，由 niui 处理布局、输入和 CPU 绘制。

## 用法

添加 Gradle 依赖，并将 `VERSION` 替换为 [Maven Central](https://central.sonatype.com/artifact/io.github.cbdyzj/niui) 上的版本。

```kotlin
implementation("io.github.cbdyzj:niui:VERSION")
```

[niui-icons](niui-icons) 模块提供 niui 控件共用的线条图标。

```java
import niui.*;

public final class Counter implements App {
    private int count;

    @Override
    public void ui(Ui ui) {
        ui.container(ui.theme().card()).width(320).children(() -> {
            ui.heading("已点击 " + this.count + " 次");
            ui.row().gap(8).children(() -> {
                if (ui.button("点击", ButtonVariant.PRIMARY)) this.count++;
                if (ui.button("重置", ButtonVariant.SECONDARY)) this.count = 0;
            });
            ui.progress(Math.min(this.count / 10.0, 1.0));
        });
    }

    public static void main(String[] args) {
        Niui.run(new Niui.WindowOptions("计数器", 420, 300, 360, 260, Niui.WindowStyle.TITLED), new Counter());
    }
}
```

## 适用场景

用文本框、可搜索的选择框、导航和对话框构建单窗口工具。用固定行高的虚拟列表显示大量数据。

打开组件面板，浏览控件、试用键盘导航、切换主题，并查看重绘区域。

## 平台与文档

niui 目前支持 macOS（搭载 Apple 芯片的 Mac）。未来会考虑扩展到其他平台。

在 JVM 上开发时，使用 Java 25 或更高版本。请在 macOS 主线程启动应用，并为 niui 启用原生访问。使用 GraalVM Native Image 可构建独立可执行文件。

- [使用指南](docs/zh-CN/usage.md) · 状态、布局与组件组合
- [设计](docs/zh-CN/design.md) · 帧的生命周期与平台支持
- [性能实测](docs/zh-CN/measurements.md) · 计数器对比与组件面板基线

niui 参考了 Rust 界面框架 [CPUI](https://github.com/DEEIX-AI/cpui)。详见 [CPUI 声明](licenses/cpui/NOTICE)。

## 许可证

niui 使用 [Apache License 2.0](LICENSE)。CPUI 的许可和声明见 [licenses/cpui](licenses/cpui)。
