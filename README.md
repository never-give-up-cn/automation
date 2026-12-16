# Automation

基于 Spring Boot 的物联网自动化与网络协议模拟系统。

## 项目简介

本项目是一个集**家庭自动化**与**网络协议模拟**于一体的实验性项目，包含三块内容：

1. **HomeAssistant 集成** —— 通过 WebSocket 连接 HomeAssistant，做设备状态同步、事件订阅与自动化场景；
2. **网络协议数据包工厂体系** —— 用工厂 + 适配器模式构建 / 处理多种协议报文；
3. **协议栈产线动画** —— 把「逐层封装 / 解封装」画成一条俯视车间产线：传送带、机械臂、组装机、供给带。

## 技术栈

- **框架**: Spring Boot 3.5.6
- **语言**: Java 17
- **构建工具**: Maven (Maven Wrapper)
- **界面**: Swing（产线动画是自绘的 `JPanel`）
- **依赖**: Spring Boot Web / Lombok / Java-WebSocket / Hutool / 阿里云短信 / Spring Boot Test

## 目录结构

```
src/main/java/com/never_give_up/automation/
├── AutomationApplication.java      # 应用入口
├── Component/                      # 短信组件
├── Config/                         # HomeAssistant WebSocket 配置（地址从 application.yml 读）
├── Entity/                         # HA 事件 / 实体状态等数据模型
├── Scene/                          # 自动化场景（温湿度调节、工作日设备定时）
├── Scheduler/                      # 定时任务（状态同步）
├── Service/                        # HomeAssistant 业务服务
├── WebSocket/                      # HA WebSocket 客户端
├── scanner/                        # 端口扫描 + HA 设备面板
├── game/                           # 传送带物流小游戏（独立 demo）
└── demo/
    ├── adapter/                    # 工厂管理器
    ├── config/                     # 地图 / 网络参数
    ├── core/                       # 工厂统一接口与协议常量
    ├── engine/                     # 产线模型（无界面依赖，可直接单测）
    │   ├── ProductionLine.java     #   传送带图 + BFS 寻路
    │   ├── SupplyBelt.java         #   供给传送带 C1（一条带只运一种物料）
    │   ├── Material.java           #   物料模型（PAYLOAD / TCP / UDP / IP / ETH）
    │   ├── ArmCycle.java           #   机械臂取料方式与周期关键点
    │   ├── ArmFilter.java          #   机械臂筛选器（白名单 / 黑名单）
    │   ├── StationRules.java       #   工位判定规则
    │   ├── HeaderStations.java     #   协议头工位定义
    │   ├── LineLayout.java         #   车间布局尺寸常量
    │   ├── MapManager.java         #   厂区地图与工位坐标
    │   └── GameEngine.java         #   报文调度引擎
    ├── factory/                    # 网络协议数据包工厂（60+ 子包）
    │   ├── address/                #   IP / MAC / 端口 / 五元组
    │   ├── application/            #   应用层协议（HTTP/FTP/DNS/DHCP/LDAP/Mail/RTP/SIP/SSH/Telnet/认证…）
    │   ├── network/                #   ARP / IPv6
    │   ├── security/               #   crypto / IPsec / TLS
    │   └── ...                     #   传输层、链路层、路由、NAT、QoS、隧道、队列…
    ├── model/                      # 报文数据模型
    ├── network/                    # 拓扑推演（Host / Router / Gateway / DNS / DHCP 服务端）
    ├── ui/                         # Swing 界面
    │   ├── MainFrame.java          #   协议栈可视化主窗口
    │   ├── GameCanvas.java         #   产线动画画布
    │   ├── ArmFilterDialog.java    #   机械臂筛选器设置框
    │   └── ...                     #   配置 / 监视 / 分析面板
    ├── winModel/                   # 工件模型（DataPacket 等）
    └── test/                       # 可独立运行的小 demo
```

## 产线动画

- **主干传送带 C2**：工件（数据包）沿着单向传送带逐站行进，途经每个节点都会被机械臂抓进组装机加工一遍。
- **供给传送带 C1**：每种物料一条专属供给带，顶端是生成机源源不断出料；机械臂取不走就积压在带上排队。
- **协议头工位**：`T_CORE` / `TX_IPH` / `ETH_TYPE` 负责封装，`RX_ETH` / `RX_IP` / `RX_TCP` 负责解封装。
- **回程传送带 C3**：每条链都有一条错开一条车道的回程带，响应报文（DHCP Offer/ACK、DNS 应答、ICMP/HTTP 回程）顺着它单向返回上游，工件永不逆行。
- **TCP / UDP 切换**：传输层的协议头随运行模式变，封装工位、拆包工位和它们的供给带一起换。

右键任意工位可以给这台机械臂设置**设备需求**、**白名单**和**黑名单**。

## 配置

`src/main/resources/application.yml`：

```yaml
server:
  port: 14598

homeassistant:
  ws-url: ws://homeassistant.local:8123/api/websocket
  origin: http://homeassistant.local:8123/
```

## 快速开始

### 前置条件

- JDK 17+
- Maven 3.6+ (或使用项目自带的 `mvnw`)

### 编译运行

```bash
# 编译
./mvnw clean compile

# 运行测试
./mvnw test

# 启动应用
./mvnw spring-boot:run
```

### 单独跑界面

产线动画和自动化面板是独立的 Swing 入口，也可以单独启动：

```bash
./mvnw compile
java -cp target/classes com.never_give_up.automation.demo.ui.MainFrame
```

## 测试

单元测试集中在 `demo/engine`，覆盖产线模型这一层（不依赖界面）：

| 测试 | 覆盖内容 |
| --- | --- |
| `OneWayBeltTest` | 单向传送带：方向、路由不逆行、回程报文不离带 |
| `NetworkFlowAnimationTest` | 报文沿传送带走线行进 |
| `ArmFilterAndDemandTest` | 设备需求、供给带、机械臂筛选器 |
| `MaterialTest` | 物料模型：协议层判定、叠放槽位、TCP/UDP 区分 |
| `SupplyBeltTest` | 供给带：出料节奏、排队上限、取料与筛选 |
| `ProductionLineSupplyBeltTest` | 供给带注册在产线上、一条带只运一种物料 |
| `ArmCycleTest` | 机械臂取料方式、周期时长、关键点 |
| `ArmFilterTest` | 白名单 / 黑名单规则 |
| `StationRulesTest` | 工位判定：该不该加工、该不该钉头、等不及的判定 |
| `TransportLayerModeTest` | TCP / UDP 模式切换时传输层工位与供给带同步 |

## 许可证

MIT
