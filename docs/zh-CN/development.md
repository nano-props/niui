# 开发规范

[English](../development.md)

访问当前实例的字段或调用其方法时，必须显式使用 `this.` 前缀，例如 `this.name` 和 `this.update()`。

## 同时开发 niui 和应用

将 niui 源码放在应用项目的同级目录，然后在应用目录运行：

```sh
./gradlew --include-build ../niui run
```

在 `test` 和 `build` 任务中使用同一参数，也会从本地源码构建 `niui` 和 `niui-icons`。
