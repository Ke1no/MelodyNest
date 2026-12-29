# 在 Windows 上运行 MelodyNest

用 Android Studio 打开包含 `settings.gradle.kts` 的项目根目录。选择 Gradle JDK 21、Android SDK 35 和已建好的 Pixel 7 模拟器。应用模块是 `app`。

## 播放本地曲库

1. 双击项目根目录的 [Start-Server.cmd](Start-Server.cmd)。保留这个窗口。脚本会查找已安装的 JDK 21，再用 Gradle 启动 Ktor。
2. 看到 `Local audio: 15/15 files available` 后，打开 [本地歌单](http://127.0.0.1:18080/playlist/2) 可检查服务器。模拟器通过 `10.0.2.2` 访问同一个服务。
3. 在 Android Studio 运行 **app**。若应用已经打开，点 **Feed** 右上角的刷新按钮。打开 **Top mixes → Still Fantasy**，选一首歌。底部播放器可以暂停、继续、拖动进度和关闭。
4. 点详情页右上角的心形收藏专辑。曲目右侧的心形单独收藏歌曲。返回并切换到 **Favorites**，可以从收藏的专辑再次进入歌单。按手机 Home 键会暂停，切换应用内页面和旋转屏幕会保留播放状态。
5. 结束练习时在服务器窗口按 **Ctrl+C**。不启动服务器也可以在 **Made for your break** 里试听内置的四秒示例。

## 本机配置

- 项目共用 `gradle.properties` 里的 `melodyNestPort=18080`。此端口避开本机已有的 8080 服务。更改后需重启 Ktor 并重新编译应用。
- 本机 `local.properties` 的 `melodynest.songsDir` 指向原课程工程的 `server/src/main/resources/static/songs`。请保留音频目录。换电脑时可在本地配置这个属性，使用正斜线，也可以设置环境变量 `MELODYNEST_SONGS_DIR`。没有配置时使用 `server/songs`。音频不会打包进 APK 或服务器 JAR。
- 模拟器的应用包名为 `com.keino.minispotify`。旧课程应用的收藏保存在另一个包中。当前工程能升级 GitHub 版本已有的单曲收藏。
- 课程服务暂时不可用时，已收藏的专辑仍会显示，恢复后在详情页点 **Try again**。有列表但无法播放时，检查服务器窗口里的可用文件数和文件名。远程封面不可用时应用会显示本地封面。

[架构说明](docs/ARCHITECTURE.md) 和 [测试命令](docs/VALIDATION.md) 可用于复查实现。
