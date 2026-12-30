# 使用 niui

[English](../usage.md)

## 添加 Gradle 依赖

在 Gradle 仓库配置中启用 `mavenCentral()`，并将 `VERSION` 替换为 [Maven Central](https://central.sonatype.com/artifact/io.github.cbdyzj/niui) 上的版本。

```kotlin
dependencies {
    implementation("io.github.cbdyzj:niui:VERSION")
}
```

## 使用本地 niui 源码

将 `niui` 源码目录和应用项目放在同一父目录下。在应用目录中运行：

```sh
./gradlew --include-build ../niui run
```

Gradle 会用本地源码构建 `niui` 和 `niui-icons`。修改源码后，重新运行命令即可验证改动。

运行 `test` 或 `build` 时也可以加上 `--include-build ../niui`。省略这个参数即可切回发布版。

## 编写设置窗口

在 `App.ui` 中根据当前状态描述界面。下面的设置窗口用文本框编辑工作区名称，用复选框控制通知，并支持按回车或点击按钮提交。

```java
import niui.*;

public final class SettingsApp implements App {
    private final TextFieldState name = new TextFieldState("工作区");
    private boolean notifications = true;

    public static void main(String[] args) {
        var window = new Niui.WindowOptions("设置", 480, 320, 400, 280, Niui.WindowStyle.TITLED);
        Niui.run(window, new SettingsApp());
    }

    @Override
    public void ui(Ui ui) {
        ui.container(380, ui.theme().card(), () -> {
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

使用 `Niui.WindowStyle.MATERIAL` 时，内容延伸到标题栏下方，画布背后显示 macOS 原生材质。布局时为左上角的窗口按钮留出空间。用 `ui.darkAppearance()` 读取系统外观，并将主题背景的 alpha 设为小于 255 的值，即可露出材质。用 `ui.container` 在窗口内布置独立的内容面板。

用 `ContainerStyle.row()` 或 `ContainerStyle.column()` 复用内边距、间距和外观。容器可随内容确定高度，也可使用固定高度。`Theme.Metrics` 管理共享控件尺寸。`niui.icons.Icons` 可用于独立图标，也可放在按钮、输入框和导航项的起始位置。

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

帮助文字和日志可以用 `paragraph(text, size, color)` 按当前列宽换行。

```java
ui.row(12, () -> {
    ui.column(100, 8, () -> ui.caption("名称"));
    ui.column(ui.availableWidth(), 8, () -> ui.textInput(this.name, "工作区名称"));
});
```

用 `Bitmap.fromPng(input)` 加载 PNG 一次，并将位图保存在应用状态中。`ui.image(bitmap, 36, 36)` 会将图片居中放入 36 × 36 的区域，`ui.image(bitmap)` 按原始尺寸绘制并受可用宽度限制。两种写法都保留宽高比和透明度。

将重复的控件组合封装为 `Widget<R>`，用 `ui.add` 取得结果。例如，下面的组件返回「应用」按钮是否被激活：

```java
Widget<Boolean> applyButton = view -> view.button("应用", ButtonVariant.PRIMARY);
if (ui.add(applyButton)) {
    ui.toast("已应用设置", Tone.SUCCESS);
}
```

同一组内的控件默认按声明顺序识别。组的位置会变化时，用 `ui.key(item.id(), () -> …)` 包住该组，并确保同级键唯一，让焦点和动画跟随对应的数据。

## 滚动与长列表

内容溢出时，默认在鼠标悬浮或滚动期间显示半透明滚动条。滚动条覆盖在内容上，靠近边缘时加宽，指针离开后延时淡出。`scroll` 和 `virtualList` 都可通过 `ScrollOptions` 配置显示时机，也可以为靠边的控件预留滚动条空间。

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

## 显示状态与数据

颜色有含义时，给进度条或进度环传入 `Tone`，例如配额快用完时显示为危险色，同时用文字说明。仪表盘上的一行数字可以用 `statistic`，并附上单位和变化量；变化量的色调由应用决定，因为同样是上升，收入上升是好事，错误数上升是坏事。`timeline` 按时间顺序列出事件，`rating` 返回选中的星数。

```java
ui.progress(used, used > 0.9 ? Tone.DANGER : Tone.SUCCESS);
ui.statistic("响应时间", "84", "ms", "-12%", Tone.SUCCESS);
ui.timeline(List.of(
        new Ui.TimelineItem("已下单", "5 月 12 日 09:14"),
        new Ui.TimelineItem("已发货", "5 月 13 日 16:02", Tone.INFO, Icons.TRUCK)));
this.stars = ui.rating(this.stars, 5);
```

给 `table` 传入一段文字，没有数据行时会显示在表头下方，例如「没有符合筛选条件的文件」。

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

更多用法见[组件面板源码](../../niui-gallery/src/main/java/niui/gallery/ComponentGallery.java)。
