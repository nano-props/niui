# niui

[English](README.md)

niui 是一个即时模式 Java UI 库。根据应用状态描述界面，由 niui 处理布局、输入和 CPU 绘制。

## 用法

```java
import niui.*;

public final class Counter implements App {
    private int count;

    @Override
    public void ui(Ui ui) {
        ui.card(320, () -> {
            ui.heading("已点击 " + this.count + " 次");
            ui.row(8, () -> {
                if (ui.button("点击", ButtonVariant.PRIMARY)) this.count++;
                if (ui.button("重置", ButtonVariant.SECONDARY)) this.count = 0;
            });
            ui.progress(Math.min(this.count / 10.0, 1.0));
        });
    }

    public static void main(String[] args) {
        Niui.run(new Niui.WindowOptions("计数器", 420, 300, 360, 260), new Counter());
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

## 本地安装与发布

使用 JDK 25 运行 `./gradlew :niui:publishToMavenLocal`。在使用方的 Gradle 项目中添加
`mavenLocal()` 仓库和 `implementation("io.github.nano-props:niui:0.0.1")` 依赖。
组件面板可用 `./gradlew :gallery:run` 运行，发布的 JAR 不包含面板代码。

发布到 Maven Central 前，先在 [Central Portal](https://central.sonatype.org/register/namespace/)
验证 `io.github.nano-props` 命名空间，配置 GPG 签名密钥并公开公钥。
在 Apple silicon Mac 上运行 `./gradlew :niui:clean :niui:check :niui:centralBundle`。
确认测试通过后，将 `niui/build/distributions/niui-0.0.1-central.zip`
[上传到 Central Portal](https://central.sonatype.org/publish/publish-portal-upload/)，通过校验后手动发布。

## 许可证

niui 使用 [Apache License 2.0](LICENSE)。CPUI 的许可和声明见 [licenses/cpui](licenses/cpui)。
