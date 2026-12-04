# Smooth World Change

Minecraft Java 纯客户端 Fabric 模组。在进入存档、加入服务器或跨维度时，从上一帧平滑过渡到原版加载界面，再淡入目标世界。服务器在切换后立即打开原版 Dialog 时，背景会在窗口打开期间完成渐变，文字、按钮和输入框始终可以使用。

## 安装

在启动器里为对应实例安装 **Fabric Loader 0.20.1**，使用 **Java 25**。从构建记录的 **Artifacts** 下载下表对应的压缩包，将里面的 JAR 放入实例的 `mods/`，重启客户端。服务端可以保持原版。发行包已内置所需的 Fabric 资源加载模块。[Fabric 安装器](https://fabricmc.net/use/installer/) · [GitHub Actions 下载](https://github.com/exhaust-pipe/SmoothWorldChange/actions/workflows/build.yml)

| Minecraft Java 正式版 | 安装文件 |
| --- | --- |
| 26.1、26.1.1、26.1.2 | `smooth-world-change-1.1.0+mc26.1.jar` |
| 26.2 | `smooth-world-change-1.1.0+mc26.2.jar` |
| 26.3 | `smooth-world-change-1.1.0+mc26.3.jar` |

这五个版本是 26.1 至 26.3 范围内的正式版。26.2 移动了屏幕和主渲染目标接口，26.3 将底层 GPU 接口迁至 RenderPearl。26.1 的两个补丁使用同一份 26.1 安装包。[Mojang 官方版本清单](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)

## 玩家设置

打开 **选项 → 辅助功能设置**，滚动到 **平滑世界切换**。英文界面的入口是 **Options → Accessibility Settings → Smooth World Change**。游戏将修改保存到实例的 `config/smoothworldchange.properties`。也可在关闭游戏后编辑这个文件。

| 选项 | 默认值 | 范围 | 配置项 |
| --- | --- | --- | --- |
| 加载界面渐变时长，每次进入或离开各用一次 | 440 毫秒 | 0–2000 毫秒 | `loadingFadeMs` |
| 短加载防闪等待，仅在进入加载界面时生效 | 80 毫秒 | 0–1000 毫秒 | `loadingHoldMs` |
| 直接切换世界时经过黑屏 | 开 | 开 / 关 | `blackEnabled` |
| 旧世界淡至黑屏 | 180 毫秒 | 0–2000 毫秒 | `blackOutMs` |
| 从黑屏淡出至新世界 | 220 毫秒 | 0–2000 毫秒 | `blackInMs` |

每段时长都可以单独设为 0。加载渐变为 0 时仍按防闪等待保留旧画面，将两者都设为 0 即为原版加载屏切换。关闭黑屏开关或将两段黑屏时长都设为 0，可直接显示无加载屏的目标世界。时长在下一次相应过渡生效。

## 哪些切换能识别

- 实际绘制了连接、读取世界、服务器重新配置或地形加载界面时，模组使用原版加载画面及其资源包纹理。防闪等待期间保留上一帧，即使原版只显示一帧地形加载屏也能平滑接续。连续切换从上一张已经合成的画面开始。
- 相邻两张世界画面使用不同的 `ClientLevel`、两侧玩家属于各自的世界、来源玩家存活，并且中间没有绘制加载界面时，模组将旧帧快照渐隐到整帧纯黑，再揭示正在渲染的新世界。掉帧跨过中点时也会呈现一帧纯黑。整个过程只控制画面。
- 普通同维度传送及同维度死亡重生会复用客户端世界对象。前者沿用原版画面，后者跟随游戏实际显示的地形加载屏。服务器插件若仅靠同维度坐标、区块或资源变化来模拟换世界，客户端无法据此区分普通传送，因此保持原版表现。
- 原版 Dialog 覆盖地形加载屏或直接叠在世界上时，模组在背景与控件之间绘制渐变。关闭窗口时，如果原版临时恢复了已经就绪的同一张地形加载屏，会跳过这张过期画面的绘制。窗口的关闭动作、输入、错误提示和菜单仍由游戏处理。

模组在原版清空主渲染目标前按需复制上一帧 GPU 纹理。它不会持有或重排数据包，也不会暂停游戏刻、区块加载或输入。连接取消、断开、错误界面、资源重载或渲染目标尺寸改变会清除现有过渡。实际可见的中间帧数取决于帧率。

## 构建与复验

安装 JDK 25，在根目录执行以下命令。Windows 可使用 `gradlew.bat`。每个安装包位于 `build/<游戏版本>/libs/`。

```sh
./gradlew -Pminecraft_version=26.1 build
./gradlew -Pminecraft_version=26.2 build
./gradlew -Pminecraft_version=26.3 build
```

`build` 运行状态机与配置测试。图形回归需要可用的桌面或 Xvfb 和 OpenGL / Vulkan 驱动。测试在独立实例中安装成品 JAR 和测试驱动，启动真实客户端和集成服务器。补丁版可指定 26.1 的同一份发行包。

```sh
./gradlew -Pminecraft_version=26.2 smokeClient
./gradlew -Pminecraft_version=26.1 jar
./gradlew -Pminecraft_version=26.1.2 \
  -PsmokeModJar=build/26.1/libs/smooth-world-change-1.1.0+mc26.1.jar smokeClient
```

CI 分别启动五个正式版。每个任务会上传单元测试报告、客户端日志和 `swc-results/` 下的截图与完成标记。测试覆盖一帧加载、跨维度、快速往返、同维度传送、死亡重生、取消和断线，还通过游戏的辅助功能菜单操作开关和滑块，并检查磁盘配置。

Dialog 回归由原版服务端在同一任务中依次发送跨维度传送和 `/dialog show`。测试从 GPU 读回首帧、窗口持续打开时的背景以及关闭后的画面，并向窗口输入字符。直接切换回归同样使用真实服务端传送和重生包，由独立测试驱动省去这一次地形屏的展示，以稳定重现无加载屏条件。它检查旧帧、整帧纯黑、新世界、关闭开关后的首帧和同维度反例。原版服务端的常规跨维度传送会走地形加载屏路径。测试驱动独立于发行 JAR。

26.2 另用仅安装发行模组的客户端加入未装 Fabric 的原版局域网主机。在主机同一函数中传送玩家并打开带输入框的 Dialog，客机保留窗口、输入文字后关闭。F3 显示原版服务端和 Mesa llvmpipe 的 OpenGL 4.5 后端。[局域网 Dialog 录像](docs/verification/26.2-lan-dialog.mp4) · [窗口输入截图](docs/verification/26.2-lan-dialog-input.png) · [客机 F3](docs/verification/26.2-lan-dialog-f3.png)

在允许命令的存档中，可把以下两行放入同一原版数据包函数来复验。进入目标世界后保留窗口一秒以上，在输入框打字，再关闭观察背景。

```mcfunction
execute as @a in minecraft:the_nether run tp @s 0 135 0
dialog show @a {type:"minecraft:notice",title:"Welcome",pause:false,inputs:[{type:"minecraft:text",key:"message",label:"Message"}]}
```

## 许可

项目沿用仓库中的 GNU Affero General Public License v3。内置 Fabric 模块保留各自的许可证。[项目许可证](LICENSE)
