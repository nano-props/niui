# 使用 niui

[English](../usage.md)

根据应用状态描述界面。用布局组织控件，用控件的返回结果更新状态。

## 第一个界面

将文本框和复选框的值保存在应用中。每次构建界面时，声明卡片及其中的控件。

```java
import niui.App;
import niui.ButtonVariant;
import niui.Niui;
import niui.TextFieldState;
import niui.Tone;
import niui.Ui;

public final class SettingsApp implements App {
    private final TextFieldState name = new TextFieldState("工作区");
    private boolean notifications = true;

    public static void main(String[] args) {
        Niui.run(new Niui.WindowOptions("设置", 480, 320, 360, 280), new SettingsApp());
    }

    @Override
    public void ui(Ui ui) {
        ui.card(380, () -> {
            ui.heading("工作区设置");
            ui.textInput(this.name, "工作区名称");
            this.notifications = ui.checkbox("启用通知", this.notifications);
            if (ui.button("应用", ButtonVariant.PRIMARY)) {
                ui.toast("已应用设置：" + this.name.text(), Tone.SUCCESS);
            }
        });
    }
}
```

## 状态与操作

将输入值、选中项和对话框状态保存在应用中。控件会返回值、更新状态对象或报告操作。收到操作后再保存数据或显示通知。niui 可能在一帧内多次构建界面。

在各次构建之间保留 `ChoiceList` 和 `SelectState`。选项变化时再替换列表。筛选保留原始索引。如果调整了选项顺序，用稳定的标识找出选中项的新索引。

```java
// 应用字段
private static final ChoiceList FORMATS = ChoiceList.of("Markdown", "纯文本", "PDF");
private final SelectState format = new SelectState(-1);

// App.ui 方法内
if (ui.comboBox(this.format, "选择格式", FORMATS) && this.format.index() >= 0) {
    ui.toast(FORMATS.label(this.format.index()), Tone.SUCCESS);
}
```

## 布局与组件身份

用横排并列控件，用竖排纵向排列，用卡片组织相关内容。滚动区会裁剪内容，固定行高的虚拟列表只构建可见行。将行数据和选中状态保存在应用中。

```java
ui.row(12, () -> {
    ui.column(140, 8, () -> ui.heading("工作区"));
    ui.column(ui.availableWidth(), 8, () -> ui.textInput(this.name, "工作区名称"));
});
```

niui 按声明顺序识别组内的控件。为会移动或按条件出现的组设置稳定的键。同级键保持唯一，焦点和动画就能跟随对应的组。

```java
for (var item : items) {
    ui.key(item.id(), () -> {
        if (ui.navItem(item.name(), item.id().equals(this.selectedId))) {
            this.selectedId = item.id();
        }
    });
}
```

## 组件组合与动画

把反复使用的控件组合成组件。组件可以返回值或报告操作。

```java
Widget<Boolean> applyButton = view -> view.button("应用", ButtonVariant.PRIMARY);
if (ui.add(applyButton)) {
    ui.toast("已应用设置", Tone.SUCCESS);
}
```

在界面中直接声明对话框。最上层的对话框或弹层接收输入。按 Esc 关闭后，焦点回到下一层。

列表、表格和虚拟列表通过行键识别数据。行可能插入或重排时，使用稳定的数据标识。应用仍持有选中索引。

为动画指定目标值和稳定的键。用缓动设置过渡时长，或用弹簧在目标变化时保留速度。niui 调度动画帧，并遵循 macOS 的「减少动态效果」设置。

```java
this.level = ui.slider(this.level);
ui.progress(ui.animate("level", this.level, Motion.QUICK));
```

更多示例见[组件面板源码](../../gallery/src/main/java/niui/gallery/ComponentGallery.java)。
