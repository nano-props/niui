# Development guidelines

[简体中文](zh-CN/development.md)

Always use `this.` when accessing fields or calling methods on the current instance,
as in `this.name` and `this.update()`.

## Develop niui and an app together

Place the niui checkout next to the application project. From the application directory, run:

```sh
./gradlew --include-build ../niui run
```

The same flag builds `niui` and `niui-icons` from local source for `test` and `build`.
