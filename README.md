<div align="center">

# 时隙 · DayEdge

**在屏幕边缘看一眼，就知道这段自习时间还剩多少。**

[![Windows](https://img.shields.io/badge/Windows-x64-436487?style=flat-square)](windows/dayedge.cpp)
[![Android](https://img.shields.io/badge/Android-8.0%2B-524576?style=flat-square)](AndroidManifest.xml)
[![Java](https://img.shields.io/badge/Java-JDK%2017-16705E?style=flat-square)](build.ps1)
[![License](https://img.shields.io/badge/License-MIT-F5C36A?style=flat-square)](LICENSE)

[Windows x64 下载](https://github.com/pythonwalden/dayedge/releases/latest/download/DayEdge.exe)　·　[Android APK 下载](https://github.com/pythonwalden/dayedge/releases/latest/download/DayEdge.apk)　·　[版本说明](https://github.com/pythonwalden/dayedge/releases/latest)　·　[作者主页](https://huangzhenyang.cn/#dayedge)

<img src="preview.png" width="720" alt="时隙晚间模式，右侧月牙指示当前时段已过去 79%，主界面显示剩余 1 小时 03 分">

</div>

## 一天，三段时间

时隙按设备本地时间计算当前时段已过去的比例，向下取整。进度条从下往上走，每四分之一处有刻度。到点后自动隐藏，下一段从零开始。

| 时段 | 屏幕边缘的标记 | 时长 |
| --- | --- | ---: |
| 08:00–11:30 | 薄荷青叶片 | 210 分钟 |
| 13:00–17:20 | 暖杏橙与白色重瓣茉莉 | 260 分钟 |
| 19:00–24:00 | 柔紫月牙与星星 | 300 分钟 |

例如晚上 22:57，晚间时段已过 237 分钟，右边显示 **79%**，距离午夜还剩 **1 小时 03 分**。它只反映时间流逝，不记录你在做什么。三个时段分别固定在 [Android](src/Day.java) 和 [Windows](windows/dayedge.cpp) 源码 中，修改后需重新构建。

## Windows 10（1703 及以上）与 Windows 11 · x64

把 DayEdge.exe 保存到固定目录，双击运行。每段开始时，时间条在主屏幕工作区左侧用 1.8 秒淡入至约 78% 不透明度，保持置顶，鼠标点击可穿透到下方窗口。时段结束时保持亮度，约 0.52 秒向左滑出。点击系统托盘里的星月图标，可预览任一时段 15 秒。

首次从新路径运行会为当前用户开启登录启动。托盘菜单可取消「登录时启动」或退出。卸载前先取消登录启动，再退出并删除程序。无需管理员权限，程序未做代码签名。

原生 Win32 与 GDI+ 绘制。淡入和滑出跟随 Windows 桌面合成节奏，按实际经过时间计算位置与亮度，跳过没有变化的帧。动画期间复用位图，结束后释放位图并停止动画计时器。活动时对齐下一分钟刷新，休息时直接等到下一时段。无联网、持续动画或鼠标钩子。系统安全桌面、独占全屏或其他置顶窗口可能覆盖时间条。

构建需要 PowerShell 7 和 x64 MinGW-w64，确保 g++、windres 和 gcc 在 PATH 中。运行 ./windows/build.ps1 生成 build/DayEdge.exe 并测试全天 1,440 分钟和下一次刷新时间。

## Android 使用方法

1. 安装 APK，打开「时隙」，点击开启，允许显示在其他应用上层。
2. 回到桌面或其他应用，时间条会在上述时段出现。休息时或熄屏后自动隐藏。
3. 需要关闭时，重新点击桌面图标，在主界面关闭时间条。小米设备若后台显示中断，可检查自启动管理和电池限制。

## Android 运行与隐私

- 无联网权限，不需要通知使用权或无障碍服务。时间条不接收触摸。
- [前台服务](src/Edge.java)响应系统分钟、亮屏、解锁、时钟与时区广播，无定时轮询或唤醒锁。休息期间只移除视图，服务仍保留。
- [开机与更新](src/Boot.java)仅在之前开启且仍有授权时尝试恢复。系统强制停止、厂商后台限制或撤销权限都可能影响显示。

## Android 从源码构建

在 Windows 上使用 PowerShell 7、JDK 17、curl.exe 和 tar.exe。工具默认下载至项目内的 .tools 目录。

~~~powershell
git clone https://github.com/pythonwalden/dayedge.git
cd dayedge
./setup.ps1
./test.ps1
./build.ps1
~~~

[自动测试](tests/Check.java)逐分钟检查全天 1,440 分钟，其中 770 分钟显示、670 分钟隐藏，并检查午夜边界。构建产物为 DayEdge.apk，包名为 cn.huangzhenyang.dayedge。

发布页提供调试签名测试包。自行构建会生成本地 debug.keystore，请保留密钥以便覆盖升级，不要提交或分享。不同签名的 APK 无法直接覆盖安装。

## 相关项目

[学进度 BiliProgress](https://github.com/pythonwalden/biliprogress) 在屏幕顶部显示 B 站整门课的播放进度。两款应用可独立安装。

[MIT License](LICENSE) · 黄震阳（pythonwalden）
