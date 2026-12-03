# Smooth World Change

Minecraft Java 客户端模组。进入存档、加入服务器或跨维度时，旧画面逐渐让出原版加载界面。地形就绪后，加载界面再淡入目标世界。资源包提供的下界、末地和进度界面仍由游戏自己绘制。

## 安装

用 Fabric Installer 为对应的游戏实例安装 **Fabric Loader 0.20.1**，启动器使用 **Java 25**。从构建产物中选下表的一份 JAR，放入该实例的 `mods/` 目录并重启客户端。服务端可以保持原版。JAR 已内置所用的 Fabric 资源加载模块，可直接装在只有 Loader 的实例上。[Fabric 安装器](https://fabricmc.net/use/installer/)

| Minecraft Java 正式版 | 安装文件 | 本次实测渲染后端 |
| --- | --- | --- |
| 26.1、26.1.1、26.1.2 | `smooth-world-change-1.0.0+mc26.1.jar` | OpenGL |
| 26.2 | `smooth-world-change-1.0.0+mc26.2.jar` | OpenGL、Vulkan |
| 26.3 | `smooth-world-change-1.0.0+mc26.3.jar` | Vulkan |

在成功的构建记录底部展开 **Artifacts**，下载对应的 `smooth-world-change-mc…` 压缩包并解压出 JAR。[GitHub Actions 构建](https://github.com/exhaust-pipe/SmoothWorldChange/actions/workflows/build.yml)

以上是截至 2026-12-03，26.1 至 26.3 范围内的全部正式版本。26.2 移动了屏幕与主渲染目标接口，26.3 将 GPU 接口迁至 RenderPearl。安装包据此分成三个系列，元数据逐个列出接受的游戏版本。[Mojang 官方版本清单](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)

## 过渡如何工作

模组在 GUI 提取阶段、主渲染目标被清空前，将上一张已绘制画面在 GPU 内复制一次。它把快照叠在实时画面上，在约 220 毫秒内平滑减小透明度。进入加载屏的前 80 毫秒保持旧画面，因此只显示一帧的加载屏不会闪出来。短时间内再次切换时，从当时屏幕上实际显示的混合画面接续。

连接、读取世界、服务器重新配置和原版地形加载屏都会触发相应过渡。同维度死亡重生跟随游戏实际打开的地形加载屏，普通同维度传送保持原版表现。取消、连接失败、错误提示或资源重载界面接管时会立即清除残影。替换渲染目标或调整分辨率时会丢弃尺寸失效的快照。

生产模组只挂接客户端渲染。网络收包、切屏、输入、游戏刻和区块加载继续由 Minecraft 调度。空闲帧不复制纹理，截图读回仅用于自动化测试。实际可见的中间帧数取决于客户端帧率。

## 构建与复验

安装 JDK 25，在项目根目录执行以下命令。Windows 可使用 `gradlew.bat`。

```sh
./gradlew -Pminecraft_version=26.1 build
./gradlew -Pminecraft_version=26.2 build
./gradlew -Pminecraft_version=26.3 build
```

每个发行包位于 `build/<游戏版本>/libs/`。构建使用固定版本的 Gradle Wrapper 和 Fabric Loom。`build` 会运行六项单元测试，检查渐变曲线、首帧、极短加载、连续切换、取消以及渲染目标替换。

```sh
# 运行成品 JAR 与独立的测试模组，启动真实图形客户端和集成服务器
./gradlew -Pminecraft_version=26.3 smokeClient

# 用同一份 26.1 成品实际启动 26.1.2
./gradlew -Pminecraft_version=26.1 jar
./gradlew -Pminecraft_version=26.1.2 \
  -PsmokeModJar=build/26.1/libs/smooth-world-change-1.0.0+mc26.1.jar smokeClient
```

图形测试需要桌面显示或 Xvfb，以及可用的 OpenGL 或 Vulkan 驱动。CI 覆盖五个正式版。每次运行在 `build/<游戏版本>/smoke-client/` 中创建独立测试存档，测试结束后自动退出。成功标记、取样图像在 `swc-results/`，客户端日志在 `logs/latest.log`。测试驱动不会被打入发行 JAR。

测试从标题画面创建世界，通过原版命令传送到下界，再连续传送到末地和主世界，并核对两个重生数据包的目的地。随后执行同维度死亡重生、切维度过程中断线、取消连接和连接失败。针对只显示一帧的情况，测试另行打开一次真实的原版地形加载屏并立即关闭。测试在上下两个角绘制不同颜色，从 GPU 读回首帧及中间帧，以检查画面方向、过渡和取消后的恢复。

五个正式版均在 Linux、Java 25 和 Mesa 软件渲染器上实际运行。26.1.1、26.1.2 安装了与 26.1 完全相同的 JAR。26.2 另用仅安装发行 JAR 的客户端，从多人游戏列表加入一份未加载 Fabric 的原版局域网世界，完成主世界、下界往返。客户端 F3 同时显示 `vanilla` 服务端、`llvmpipe` 和 `OpenGL 4.5 (Core Profile)`。独立的 26.2 Vulkan 运行也完成了上面的完整测试。录像截取自原版局域网实测。[F3 截图](docs/verification/26.2-lan-f3.png) · [下界返回主世界的 4 秒录像](docs/verification/26.2-lan-return.mp4)

手动验证时，可在允许指令的单人存档中执行 `/execute in minecraft:the_nether run tp @s 0 135 0`，观察旧世界、原版下界加载纹理和新世界的衔接。返回主世界可使用 `/execute in minecraft:overworld run tp @s 0 85 0`。也可从多人游戏列表连接服务器，在连接过程中点击取消，检查是否立即回到列表。

## 许可

项目沿用仓库中的 GNU Affero General Public License v3。内置 Fabric 模块保留各自的许可证。[项目许可证](LICENSE)
