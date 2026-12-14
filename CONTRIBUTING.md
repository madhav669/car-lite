# Contributing to Car Lite

Thanks for contributing! Please keep these guidelines in mind when opening a Pull Request:

1. **Zero external dependencies:** Keep `Car Lite` pure Java + standard Android SDK XML so it stays under ~50 KB and compiles with `aapt2` + `javac` + `d8` (no Gradle/Kotlin/Jetpack bloat).
2. **Minimum SDK & Memory:** Support **Android 7.0+ (minSdk 24)** and keep memory usage minimal for 1 GB RAM head units (`ac8227l` / `MT8227L`).
3. **Never commit binaries or secrets:** Do not commit `.apk`, `.keystore`, or personal device dumps.
4. **CI Check:** Every PR must pass the **Build CarLite APK** GitHub Actions workflow.
