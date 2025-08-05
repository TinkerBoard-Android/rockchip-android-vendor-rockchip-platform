# MagicBoost 平台性能优化框架

## 概述

MagicBoost是一个Android平台性能优化框架，旨在通过事件驱动的策略引擎和系统级操作接口，为应用程序提供智能化的性能调优能力。该框架包含事件管理、策略引擎、动作执行等核心模块，可以动态响应系统事件并执行相应的优化策略。

## 设计架构

### 核心设计理念

MagicBoost框架的核心设计哲学是**"策略驱动" (Policy-Driven)** 和 **"关注点分离" (Separation of Concerns)**。

- **策略驱动**: 所有的优化逻辑都被封装在独立的**策略 (Policy)** 模块中。每个策略负责响应特定的系统**事件 (Event)**，并执行相应的**动作 (Action)**。
- **关注点分离**: 框架严格区分了事件的"上报端"、事件的"处理端"和动作的"执行端"，使得各部分可以独立演进。

### 架构框图

```
+--------------------------------------------------------------------+
| App & Frameworks Layer                                             |
|                                                                    |
|  +-----------------+     +----------------+     +----------------+  |
|  | Frameworks埋点  | --> | PlfEvent       | --> | MagicBoostClient|  |
|  | (Activity.java) |     | (Static Class) |     | (Client Proxy)  |  |
|  +-----------------+     +----------------+     +----------------+  |
|                                                                    |
+---------------------------------|------------------------------------+
                                  | (Binder IPC)
                                  v
+---------------------------------|------------------------------------+
| System Server (Process: system_server)                             |
|                                                                    |
|  +----------------------------------------------------------------+  |
|  | MagicBoostCoreService                                          |  |
|  |                                                                |  |
|  |   +----------------+   (1)   +--------------+   (2)   +-----------+  |  |
|  |   |  Binder Thread | ----> | EventManager | ----> | PolicyMgr |  |  |
|  |   +----------------+         | (Queue)      |       |           |  |  |
|  |                              +--------------+       +-----+-----+  |  |
|  |                                                           | (3)    |  |
|  |   +-------------------------------------------------------+        |  |
|  |   |                                                                |  |
|  |   v (4)                                                            |  |
|  |  doAction()                                                        |  |
|  |   +----------------+   (5)   +-----------------+   (6)            |  |
|  |   | switch-case    | ----> | PowerHALBoost   | ----->           |  |
|  |   +----------------+         +-----------------+   |              |  |
|  |                                 |                  |              |  |
|  |                                 v (7)              |              |  |
|  |                        +-----------------+         |              |  |
|  |                        | PowerHALManager | <-------+              |  |
|  +----------------------------------------------------------------+  |
|                                                                    |
+---------------------------------|------------------------------------+
                                  | (AIDL IPC)
                                  v
+---------------------------------|------------------------------------+
| Hardware Abstraction Layer (HAL)                                   |
|                                                                    |
|  +----------------------------------------------------------------+  |
|  | Power HAL (android.hardware.power-service)                     |  |
|  |  - IMagicBoost interface                                       |  |
|  |  - IBoostSession interface                                     |  |
|  +----------------------------------------------------------------+  |
|                                                                    |
+--------------------------------------------------------------------+
```

### 核心组件

1. **MagicBoostCoreService**：核心服务，负责初始化策略管理器、事件管理器和动作执行器
2. **PolicyManager**：策略管理器，负责加载、管理、执行各种性能优化策略
3. **EventManager**：事件管理器，接收和分发平台事件到相应的策略
4. **Action执行器**：具体执行性能优化动作的组件（如PowerHALBoost、ProcessSched）

### 策略引擎

MagicBoost采用基于JSON配置的策略引擎，策略定义包含：
- 策略ID和名称
- 关注的事件列表
- 事件到动作的映射关系
- 动作的具体参数

### 通信机制

1. **Binder接口**：通过IMagicBoostNotifier AIDL接口接收来自客户端的事件上报
2. **LocalServices**：通过MagicBoostInternal接口向系统内部其他服务暴露功能
3. **系统事件监听**：通过SystemListener监听系统状态变化

## 类结构说明

### 核心服务类

#### MagicBoostCoreService
- 继承自SystemService，是整个框架的核心服务
- 初始化并协调各个组件的工作
- 通过Binder接口接收外部事件上报
- 通过LocalServices向其他系统服务暴露接口

#### PolicyManager
- 策略管理器，负责策略的加载、存储和执行
- 支持动态添加、删除、启用、禁用策略
- 提供策略函数执行接口

#### EventManager
- 事件管理器，负责接收和分发事件
- 在独立的HandlerThread中处理事件，避免阻塞主线程
- 将事件分发给关注该事件的所有策略

### 策略相关类

#### PolicyBase
- 策略基类，定义了策略的基本接口
- 包含策略信息、事件处理、函数执行等抽象方法
- 提供动作执行的通用方法

#### 具体策略实现
- TestPolicy：测试策略示例
- AppPolicy：应用相关策略
- RotatePolicy：旋转相关策略
- ScrollableViewPolicy：可滚动视图相关策略
- TouchPolicy：触摸相关策略

### 动作执行类

#### Action
- 定义了支持的动作类型枚举：POWER_BOOST、STOP_POWER_BOOST、PROCESS_SCHED、STOP_PROCESS_SCHED

#### PowerHALBoost
- 电源性能优化动作执行器
- 通过PowerHALManager管理电源性能配置文件

#### ProcessSched
- 进程调度优化动作执行器
- 可以设置进程的调度组以优化其CPU资源分配

### 客户端接口类

#### MagicBoostClient
- 客户端接口，用于向MagicBoost服务上报事件
- 通过Singleton模式获取服务实例
- 提供reportEvent和reportNativeEvent方法

#### IMagicBoostNotifier
- AIDL接口定义，用于客户端与服务端通信

### 数据结构类

#### PlfEventData
- 平台事件数据结构，包含事件名称、数据和Bundle参数

#### PolicyInfo
- 策略信息数据结构，包含策略ID、名称、事件列表等

#### ActionMapper
- 动作映射器，用于解析事件到动作的映射关系

## 使用方法

### 客户端事件上报

```java
// 获取客户端实例
MagicBoostClient client = MagicBoostClient.get();

// 创建事件数据
PlfEventData eventData = new PlfEventData();
eventData.setEventName("example_event");
eventData.setData("example_data");

// 上报事件
client.reportEvent(eventData);
```

### 简化事件上报（推荐）

```java
// 在任何代码中 (例如 Activity.java)

// 上报一个简单事件
PlfEvent.reportEvent(PlfEvent.PLATFORM_EVENT_ACTIVITY_START);

// 上报一个带参数的事件
PlfEvent.reportEvent(PlfEvent.PLATFORM_EVENT_ACTIVITY_RESUMED, "com.example.app");
```

### 策略配置示例

```json
[
  {
    "id": 1,
    "name": "TestPolicy",
    "class": "com.rockchip.policy.TestPolicy",
    "events": ["platform_event_instrumentation_changed"],
    "action_map": {
      "start": [
        {
          "name": "POWER_BOOST",
          "profile_name": "performance",
          "timeout": 5000
        }
      ],
      "end": [
        {
          "name": "STOP_POWER_BOOST",
          "profile_name": "performance"
        }
      ]
    }
  }
]
```

### 内部服务调用

```java
// 在其他系统服务中获取MagicBoostInternal接口
MagicBoostInternal magicBoostInternal = LocalServices.getService(MagicBoostInternal.class);

// 执行动作
magicBoostInternal.doAction(policyId, "POWER_BOOST", actionInfo);

// 获取运行中的进程信息
List<ProcessStateInfo> processes = magicBoostInternal.getRunningProcesses();
```

## 扩展机制

### 添加新策略

1. 继承PolicyBase类实现自定义策略
2. 在策略配置文件中添加策略定义
3. 实现onReceiveEvent、execFunction等核心方法

### 添加新动作

1. 在Action枚举中添加新的动作类型
2. 创建对应的动作执行器类
3. 在LocalServiceInternal中添加动作处理逻辑

## 系统集成

MagicBoost框架通过Android系统服务机制集成到系统中：
1. 在系统启动时自动启动MagicBoostCoreService
2. 通过Binder机制提供跨进程通信接口
3. 通过LocalServices机制向系统内部服务暴露功能接口
4. 通过监听系统事件实现与系统状态的联动

## 性能优化特性

1. **事件驱动**：基于事件触发策略执行，避免不必要的资源消耗
2. **异步处理**：事件处理在独立线程中进行，不影响主线程性能
3. **策略化配置**：通过JSON配置文件灵活定义优化策略
4. **模块化设计**：各组件职责清晰，便于维护和扩展
5. **系统级接口**：直接调用系统底层接口实现性能优化