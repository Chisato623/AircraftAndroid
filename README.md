# AircraftWar

Android Studio 项目包含 `app`（Android）、`desktop`（原 Java 桌面游戏）、`protocol`（共享 TCP 协议与客户端）和 `server`（Java 对战服务器）四个模块。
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

## 实验五 · 双人积分赛与云排行榜

1. 在项目根目录使用 JDK 21 或更新版本运行 `./gradlew :server:run`（Windows 使用 `.\gradlew.bat :server:run`）。看到端口 9527 的监听提示后，保持终端运行。Android 客户端和协议模块仍使用 Java 11 语法。
2. 在两个客户端点击「联机对战 · 云排行榜」。Android 17 及以上按提示允许本地网络访问。Android Studio 模拟器用默认地址 `10.0.2.2`，同一局域网的真机填写服务器电脑的局域网 IPv4 地址，不带端口。确保两端能访问该主机的 TCP 9527。
3. 输入不同的数字 ID，分别点击「开始匹配」。服务器按加入顺序两两配对，双方使用普通难度。顶部显示自己和对手的实时得分、剩余时间。各自独立生成敌人。
4. 每局 180 秒，阵亡后锁定成绩并等待另一方。双方阵亡时提前结算。服务器按截止前收到的最新分数判定胜负，同分为平局。退出、切入后台或连接中断会取消未完成对局，双方都不入榜。
5. 在联机大厅点击「云排行榜」即可查询，无需输入 ID。服务器在工作目录的 `data/top10.bin` 保存前十名（Gradle 启动时位于 `server/data/`），同 ID 取最高分，同分按 ID 升序。单机「排行榜」仍使用设备 SQLite。

所有网络功能使用同一套 TCP 二进制协议。每条连接处理一场比赛或一次榜单查询。消息由 4 字节大端长度、1 字节类型及定长整数构成，长度不含长度字段。客户端每 100 毫秒检查分数变化，每 2 秒心跳，读取超时为 10 秒。服务器按连接使用 Java 21 虚拟线程，配对与结算由服务器统一处理。

本版本适合可信局域网课程演示。数字 ID 未做身份验证，服务器信任客户端上报的分数，连接未加密，不宜直接暴露到公网。运行 `.\gradlew.bat :server:test` 可在本机临时端口执行双客户端测试，无需手动启动服务。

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
