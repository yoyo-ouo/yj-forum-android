# 架构说明（待完善）

本文件记录新安卓客户端的架构决策。当前仅列待定事项。

## 待定

- 技术选型：原生 Kotlin / Compose，还是 Web 层 + 原生壳（沿用 Capacitor 或其它）。
- 业务接口：对接主站 `/ov2/api`，鉴权与设备标识方案。
- 更新链路：走站点服务端 `/ov2/api/downloads/check`，数据源为本仓库 Releases。
- 包名与签名：沿用 `top.crazying.forum` 与现有 keystore。
- 深链：`yjlt://` 保留；应用链接校验文件由站点侧部署。

## 构建与发布

待技术选型确定后补充。
