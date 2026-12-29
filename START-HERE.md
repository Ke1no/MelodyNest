# 在 Windows 上运行 MelodyNest

用 Android Studio 打开包含 `settings.gradle.kts` 的项目根目录。选择 Gradle JDK 21、Android SDK 35 和已建好的 Pixel 7 模拟器。应用模块是 `app`。

直接运行 **app** 就能在 **Feed** 和 **Albums** 看到《Hexagonal》《依然范特西》《Dangerous》和《风筝》。封面和 11 首曲目的信息随应用安装，离线也能查看详情、收藏专辑和单曲。播放原曲需要连接下面的本地曲库。

## 播放本地曲库

1. 双击项目根目录的 [Start-Server.cmd](Start-Server.cmd)。保留这个窗口。脚本会查找已安装的 JDK 21，再用 Gradle 启动 Ktor。
2. 看到 `Local audio: 15/15 files available` 后，打开 [本地歌单](http://127.0.0.1:18080/playlist/2) 可检查服务器。模拟器通过 `10.0.2.2` 访问同一个服务。
3. 在 Android Studio 运行 **app**。若应用已经打开，点 **Feed** 右上角的刷新按钮。打开 **Top mixes → Still Fantasy**，选一首歌。底部播放器可以暂停、继续、拖动进度和关闭。
4. 点详情页右上角的心形收藏专辑。曲目右侧的心形单独收藏歌曲。返回并切换到 **Favorites**，可以从收藏的专辑再次进入歌单。按手机 Home 键会暂停，切换应用内页面和旋转屏幕会保留播放状态。
5. 结束练习时在服务器窗口按 **Ctrl+C**。只想测试播放器时，点 **Feed** 右上角的三点菜单，选择 **Play test sound (4s)**，无需启动服务器。

## 本机配置

- 项目共用 `gradle.properties` 里的 `melodyNestPort=18080`。此端口避开本机已有的 8080 服务。更改后需重启 Ktor 并重新编译应用。
- 本机 `local.properties` 的 `melodynest.songsDir` 指向原课程工程的 `server/src/main/resources/static/songs`。请保留音频目录。换电脑时可在本地配置这个属性，使用正斜线，也可以设置环境变量 `MELODYNEST_SONGS_DIR`。没有配置时使用 `server/songs`。音频不会打包进 APK 或服务器 JAR。
- 模拟器的应用包名为 `com.keino.minispotify`。旧课程应用的收藏保存在另一个包中。当前工程能升级 GitHub 版本已有的单曲收藏。
- 本地曲库连接成功后，**Albums** 会显示七张专辑，原先四张的收藏状态保持不变。服务中断后这四张仍可查看曲目。其他专辑可在服务恢复后点 **Try again**。有列表但无法播放时，检查服务器窗口里的可用文件数和文件名。

[架构说明](docs/ARCHITECTURE.md) 和 [测试命令](docs/VALIDATION.md) 可用于复查实现。
