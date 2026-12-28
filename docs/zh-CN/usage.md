# 使用 niui

[English](../usage.md)

niui 目前支持搭载 Apple 芯片的 Mac。使用 ARM64 版 JDK 25 或更高版本，在仓库根目录运行组件面板：

```sh
./gradlew :gallery:run
```

面板是独立的示例应用。你可以在里面试用控件、切换主题、查看重绘区域，再对照[面板源码](../../gallery/src/main/java/niui/gallery/ComponentGallery.java)了解实现。

## 在自己的 Gradle 项目中接入

先在 niui 仓库根目录将库发布到本机 Maven 仓库：

```sh
./gradlew :niui:publishToMavenLocal
```

在应用项目的 `build.gradle.kts` 中配置依赖和启动参数：

```kotlin
plugins {
    application
}

repositories {
    mavenLocal()
}

dependencies {
    implementation("io.github.nano-props:niui:0.0.1")
}

application {
    mainClass = "SettingsApp"
    applicationDefaultJvmArgs = listOf(
        "-XstartOnFirstThread",
        "--enable-native-access=ALL-UNNAMED"
    )
}
```

`Niui.run` 必须在 macOS 主线程上调用，窗口关闭后才返回。如果直接从 IDE 启动主类，也要把这两个参数填入 JVM 选项。

## 编写设置窗口

将以下代码保存为应用项目中的 `src/main/java/SettingsApp.java`，然后在该项目根目录运行 `./gradlew run`。

```java
import niui.*;

public final class SettingsApp implements App {
    private final TextFieldState name = new TextFieldState("工作区");
    private boolean notifications = true;

    public static void main(String[] args) {
        var window = new Niui.WindowOptions("设置", 480, 320, 400, 280);
        Niui.run(window, new SettingsApp());
    }

    @Override
    public void ui(Ui ui) {
        ui.card(380, () -> {
            ui.heading("工作区设置");
            var edit = ui.textInput(this.name, "工作区名称");
            this.notifications = ui.checkbox("启用通知", this.notifications);

            boolean valid = !this.name.text().isBlank();
            boolean apply = ui.button("应用", ButtonVariant.PRIMARY, valid);
            if (valid && (apply || edit.submitted())) {
                ui.toast("已应用设置：" + this.name.text(), Tone.SUCCESS);
            }
        });
    }
}
```

`WindowOptions` 的四个数字依次是内容区的初始宽、高和最小宽、高，单位为逻辑像素。清空名称后，按钮会禁用。输入名称后，按回车或点击「应用」都会显示提示。示例只在内存中保存设置。

## 在多次构建之间保留状态

niui 可能在一帧内多次调用 `App.ui`。每次都要描述完整界面。写入文件、发送请求等操作应放在按钮激活或表单提交的分支中。

| 控件 | 应用如何处理结果 |
|---|---|
| `checkbox`、`slider`、`tabs` | 将返回的新值写回字段，供下次构建使用。 |
| `textInput` | 复用同一个 `TextFieldState` 来保留文字和光标。通过 `TextEdit.changed()` 和 `submitted()` 区分编辑与提交。 |
| `select`、`comboBox` | 从 `SelectState.index()` 读取选中项。返回值表示选中索引是否改变。 |

例如，给设置窗口添加可搜索的格式选择框。在类中声明字段，在卡片内调用 `showFormat(ui)`：

```java
private static final ChoiceList FORMATS = ChoiceList.of("Markdown", "纯文本", "PDF");
private final SelectState format = new SelectState(-1);

private void showFormat(Ui ui) {
    if (ui.comboBox(this.format, "选择格式", FORMATS) && this.format.index() >= 0) {
        ui.toast(FORMATS.label(this.format.index()), Tone.INFO);
    }
}
```

`-1` 表示未选择。搜索 PDF 时，即使只剩一个匹配项，它的索引仍为 `2`。选项变化时再替换 `ChoiceList`。如果重新排序，用选中项的稳定 ID 找到新索引，再调用 `format.index(newIndex)`。

## 组织布局与复用控件

用 `card` 将相关控件放在一起，用 `row` 横排、`column` 竖排。例如，下面的两列布局展示了如何为输入框添加标签。左列宽 100，列间距 12，右列使用剩余宽度。

```java
ui.row(12, () -> {
    ui.column(100, 8, () -> ui.caption("名称"));
    ui.column(ui.availableWidth(), 8, () -> ui.textInput(this.name, "工作区名称"));
});
```

将重复的控件组合封装为 `Widget<R>`，用 `ui.add` 取得结果。例如，下面的组件返回「应用」按钮是否被激活：

```java
Widget<Boolean> applyButton = view -> view.button("应用", ButtonVariant.PRIMARY);
if (ui.add(applyButton)) {
    ui.toast("已应用设置", Tone.SUCCESS);
}
```

同一组内的控件默认按声明顺序识别。组的位置会变化时，用 `ui.key(item.id(), () -> …)` 包住该组，并确保同级键唯一，让焦点和动画跟随对应的数据。

## 滚动与长列表

普通表单可用 `ui.scroll(state, height, content)` 限制可见高度。对于固定行高的大量数据，用 `virtualList` 只构建可见行。下面的列表有 20,000 行，可见区域高 180，每行高 36。

```java
private final ScrollState records = new ScrollState();
private int selected = -1;

private void showRecords(Ui ui) {
    ui.virtualList(this.records, 180, 36, 20_000, Integer::valueOf, index -> {
        if (ui.navItem("记录 " + (index + 1), index == this.selected)) {
            this.selected = index;
        }
    });
}
```

这里的记录按固定编号生成，可以用索引作键。对于会插入、删除或重排的数据，给 `list`、`table` 或 `virtualList` 传入 `i -> rows.get(i).id()` 这样的行键函数。应用仍需同步更新选中索引。

## 对话框与动画

将 `DialogState` 保存在应用字段中。按钮负责打开对话框，每次构建时都在主布局之后声明对话框：

```java
private final DialogState reset = new DialogState();

private void showReset(Ui ui) {
    if (ui.button("重置", ButtonVariant.SECONDARY)) this.reset.open();
    ui.dialog(this.reset, "重置通知设置？", () -> {
        ui.row(8, () -> {
            if (ui.button("取消", ButtonVariant.SECONDARY)) this.reset.close();
            if (ui.button("确认", ButtonVariant.PRIMARY)) {
                this.notifications = true;
                this.reset.close();
            }
        });
    });
}
```

只有最上层的对话框或弹层接收输入。按 Esc 关闭后，焦点回到下一层。

用 `ui.animatedProgress("upload", fraction)` 显示从 0 到 1 的上传进度。保持键不变，只更新目标值。自定义过渡可用 `ui.animate`，需要在目标变化时保留速度可用 `ui.spring`。niui 会安排后续帧，并遵循 macOS 的「减少动态效果」设置。

## 构建原生组件面板

安装 GraalVM 后，将 `GRAALVM_HOME` 指向安装目录，或确保 `PATH` 中有 `native-image`。在 niui 仓库根目录运行：

```sh
./gradlew :gallery:nativeCompile
./gradlew :gallery:nativeRun
```

第一条命令生成 `gallery/build/native/niui-gallery`。第二条会按需构建并运行面板，可以单独执行。为自己的应用配置 Native Image 时，可参考[面板构建脚本](../../gallery/build.gradle.kts)中的 `nativeCompile` 任务。
