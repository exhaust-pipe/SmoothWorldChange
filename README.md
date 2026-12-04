# Smooth World Change

Minecraft Java 纯客户端 Fabric 模组。在进入存档、加入服务器或跨维度时，从上一帧平滑过渡到原版加载界面，再淡入目标世界。服务器在切换后立即打开原版 Dialog 时，背景会在窗口打开期间完成渐变，文字、按钮和输入框始终可以使用。

## 安装

在启动器里为对应实例安装 **Fabric Loader 0.20.1**，使用 **Java 25**。从构建记录的 **Artifacts** 下载下表对应的压缩包，将里面的 JAR 放入实例的 `mods/`，重启客户端。服务端可以保持原版。发行包已内置所需的 Fabric 资源加载模块。[Fabric 安装器](https://fabricmc.net/use/installer/) · [GitHub Actions 下载](https://github.com/exhaust-pipe/SmoothWorldChange/actions/workflows/build.yml)

| Minecraft Java 正式版 | 安装文件 |
| --- | --- |
| 26.1、26.1.1、26.1.2 | `smooth-world-change-1.2.0+mc26.1.jar` |
| 26.2 | `smooth-world-change-1.2.0+mc26.2.jar` |
| 26.3 | `smooth-world-change-1.2.0+mc26.3.jar` |

这五个版本是 26.1 至 26.3 范围内的正式版。26.2 移动了屏幕和主渲染目标接口，26.3 将底层 GPU 接口迁至 RenderPearl。26.1 的两个补丁使用同一份 26.1 安装包。[Mojang 官方版本清单](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)

## 玩家设置

安装 Mod Menu 后，从 **Mods → Smooth World Change → 配置** 打开设置。安装 Sodium 后，从 **选项 → 视频设置 → Smooth World Change** 打开同一组选项，在 Sodium 中点击 **Apply** 保存。两边都装时，更改会在另一边下次打开时显示。两者都是可选模组。只有 Fabric Loader 时也可正常游戏，或在关闭游戏后编辑实例的 `config/smoothworldchange.properties`。

| 选项 | 默认值 | 范围 | 配置项 |
| --- | --- | --- | --- |
| 启用过渡动画 | 开 | 开 / 关 | `enabled` |
| 短加载防闪等待 | 200 毫秒 | 0–1000 毫秒 | `waitMs` |
| 每次进入或离开加载屏的渐变时长 | 300 毫秒 | 0–2000 毫秒 | `transitionMs` |

关闭总开关后，原版直接绘制加载屏和世界，两个时长继续保留。时长可以分别设为 0。等待只在进入加载界面时生效。

升级时，旧配置中的 `loadingHoldMs` 和 `loadingFadeMs` 会迁移到新键。已写入文件的有效值全部保留，包括 80 和 440，空文件或缺少的键使用新默认值。原来的 `blackEnabled`、`blackOutMs` 和 `blackInMs` 会清除。旧黑屏开关不改变新总开关。两个版本的键并存时使用新键。

## 过渡如何工作

模组在 GUI 提取阶段复制上一张已绘制的 GPU 画面。原版绘制连接、读取世界、服务器重新配置或地形加载屏时，模组先保留旧帧，随后渐变到原版界面。离开加载屏时从实际显示的混合画面淡入世界。极短加载和连续切换也从上一帧接续。游戏直接切换且没有绘制加载屏时，保留原版画面。模组仅修改画面呈现，收包、世界加载、输入和游戏刻仍由 Minecraft 调度。

世界已经绘制时，原版 Dialog 和等待响应窗口的控件叠在渐变之上。窗口保持打开时背景也会完成过渡。如果关闭 Dialog 临时恢复了已经就绪的同一张地形加载屏，模组会跳过该过期画面的绘制。取消、错误、断线、资源重载和调整渲染目标尺寸会清除残影。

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
  -PsmokeModJar=build/26.1/libs/smooth-world-change-1.2.0+mc26.1.jar smokeClient
```

CI 使用五个正式版分别启动成品 JAR，补丁版直接安装 26.1 的发行包。测试从 GPU 读回一帧加载、跨维度、Dialog 持续打开和关闭后的画面，并检查普通传送、死亡重生、取消、连接失败和连续切换。另以真实重生数据包配合测试驱动省略一次地形屏展示，验证目标世界第一帧直接出现。测试驱动独立于发行 JAR。各构建的日志、截图和完成标记位于 Actions 的测试产物中。

历史 26.2 原版局域网 Dialog 验证录像与截图保留在仓库中。[局域网 Dialog 录像](docs/verification/26.2-lan-dialog.mp4) · [窗口输入截图](docs/verification/26.2-lan-dialog-input.png) · [当时的客机 F3](docs/verification/26.2-lan-dialog-f3.png)

在允许命令的存档中，可把以下两行放入同一原版数据包函数来复验。进入目标世界后保留窗口一秒以上，在输入框打字，再关闭观察背景。

```mcfunction
execute as @a in minecraft:the_nether run tp @s 0 135 0
dialog show @a {type:"minecraft:notice",title:"Welcome",pause:false,inputs:[{type:"minecraft:text",key:"message",label:"Message"}]}
```

## 许可

项目沿用仓库中的 GNU Affero General Public License v3。内置 Fabric 模块保留各自的许可证。[项目许可证](LICENSE)
