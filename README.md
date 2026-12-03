# AircraftWar

Android Studio 项目包含 `app`（Android）和 `desktop`（原 Java 桌面游戏）两个模块。
执行 Gradle Sync 后，可在 Project 视图中浏览 `desktop` 引用的 `src/edu/hitsz` 源码。
桌面模块直接使用现有源码目录，避免维护两份 Java 代码；可通过 `:desktop:run` 启动。
Android 游戏图片存放在 `app/src/main/res/drawable`，由 `BitmapFactory.decodeResource()` 加载。音频存放在 `app/src/main/assets/videos`。
`app/src/main/java` 为 Android 版本：SurfaceView 绘制、触摸相对移动、自动射击、三档难度、Boss、五种道具、音效、暂停与本地排行榜。主菜单的音量滑块同时调节背景音乐和音效，并保存当前音量。
`src/` 继续保留原桌面版本，两个平台的界面与资源加载各自独立。

## Android 构建与运行

在 Android Studio 同步 Gradle 后选择 `app`，连接 Android 7.0（API 24）及以上设备运行。
命令行构建：`gradlew.bat :app:assembleDebug`，APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。
本机 SDK 使用 `local.properties` 中的既有路径；首次构建需要联网获取构建依赖。

Gradle Wrapper 已将依赖缓存、Gradle 分发包及自动下载的 JDK 固定存放在项目的 `.gradle-user-home/` 下。
本机 Android Studio 的 Gradle user home 也已设置为该目录；若在另一台机器打开，需在 Gradle 设置中选择同一路径。
该缓存目录已加入 `.gitignore`，不会上传 GitHub。

操作：拖动手指控制飞机（相对移动，按下不会瞬移），右上角或返回键暂停。
切入后台会暂停游戏及音频，回到前台点击“继续”恢复；Android 回收进程或重建 Activity 时回到菜单，已保存成绩保留。
成绩保存在应用私有 SQLite 数据库中，按数字玩家 ID 保留最高分。打开「排行榜」可查看前十名，点按成绩并确认后可删除。首次打开数据库时会导入旧版的本地成绩。

验证命令：`gradlew.bat :app:testDebugUnitTest :app:lintDebug :desktop:classes`。
连接设备后可运行 `gradlew.bat :app:connectedDebugAndroidTest`，验证碰撞、道具、重开、排行榜与后台恢复行为。
也可先构建 `:app:assembleDebugAndroidTest`，安装生成的测试 APK，然后用
`adb shell am instrument -w com.example.aircraftandroid.test/androidx.test.runner.AndroidJUnitRunner` 直接运行设备测试。

## 这是一个用Java开发的简单的飞机大战游戏，在课程要求基础上，我额外实现了：
- 冻结，炸弹道具的效果
- 为被冻结的敌机和获得火力增益的英雄机绘制了状态图片
- 由于弹幕太密集，我在英雄机中心设置了一个小黄点，敌机子弹碰到小黄点才会判定扣血（类似东方）
- 加强了一些火力道具和敌人弹幕，为了让游戏更有意思
- 火力道具暂时实现了持续时间，用计数器实现
## 后期开发目标
- 完成难度和背景的切换
- 添加一些酷炫的开场和GAME OVER画面
- 给血量、得分替换UI
- 给炸弹道具添加作用特效
