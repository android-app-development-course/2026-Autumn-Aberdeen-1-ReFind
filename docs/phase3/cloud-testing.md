# 第三阶段云平台测试报告（Firebase Test Lab）

## 测试环境

- **平台**：Firebase Test Lab（Google 真机云），项目 `refind-test-193b0`
- **被测包**：`app-release.apk`（R8 已开启，与用户实际安装的包一致）
- **测试类型**：Robo 自动爬测——不编写 UI 脚本，由 Robo 在真实 Android 系统上自动探索全部可达界面
- **矩阵**（3 台设备 × 双语言 × 双形态）：

| 设备 | Android | 语言 | 方向 | 结果 |
| --- | --- | --- | --- | --- |
| Medium Phone（虚拟） | 11 (API 30) | 英文 | 竖屏 | **Passed** |
| Medium Phone（虚拟） | 12L (API 32) | 简体中文 | 竖屏 | **Passed** |
| Medium Tablet（虚拟） | 12 (API 31) | 英文 | 横屏 | **Passed** |

- **执行时间**：2026-12-20 14:52–14:57 UTC+8，单台 3 分钟
- **矩阵链接**：https://console.firebase.google.com/project/refind-test-193b0/testlab/histories/bh.7e84a99bfd332d21/matrices/6114531245209076811

## 结果

**3 / 3 通过。** 无崩溃、无 ANR，Robo 在三台设备上完整走通了登录、发布向导、信息流、详情、消息等全部可达界面；双语言矩阵同时回归了中英文文案与布局，横屏矩阵回归了平板断点。

## 留存的证据

- `testlab/MediumPhone.arm-30-en-portrait-robo.mp4` 等 3 段：Robo 爬测全程屏幕录像
- `testlab/zh/`（31 张）、`testlab/en/`（25 张）：Robo 探索过程截图
- GCS 原始结果桶：`gs://test-lab-8rfa4ku8vd7sq-w00pxybt5pm44/2026-12-20_14:51:49.158203_soaK/`（含 logcat、crawlscript.json、robo_results.pb）

## 与其他测试层的关系

| 层 | 覆盖 | 数量 |
| --- | --- | --- |
| 单元测试 | 匹配引擎打分行为、验证问题生成规则 | 18 个，全绿 |
| 模拟器端到端冒烟 | 发布 → 匹配 → 验证 → 重启持久化 → 拒绝匹配 | 7 步，截图确认 |
| 云真机 Robo | 真实 Android 系统上的界面探索、双语言、平板横屏 | 3 设备，Passed |

## 过程记录

前两次运行失败，原因与结论：

1. `Pixel2` 不在本项目可用设备列表（免费档为虚拟设备池）→ 改用虚拟设备矩阵
2. 指定 `--results-bucket` 创建存储桶被拒（项目未绑定 billing 账号）→ 不指定桶，由 Test Lab 服务代理自动创建结果桶，成功
