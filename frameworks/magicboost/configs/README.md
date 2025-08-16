## README

增加配置文件, 需要同时到 vendor/rockchip/platform/apex/Android.bp 中注册，否则无法编译到 apex 中。

---

## 调试说明

执行 `dumpsys magic_boost_service load /data/media/0/` 即可临时加载该目录下 (`/sdcard/`) 的所有配置文件。

执行 `dumpsys magic_boost_service` 查看当前加载的策略。

调试完成后，可以再添加到 `apex` 中，编译到固件，开机会自动加载。

## 加载条件

- `platform` 和 `model` 需要匹配当前设备。`platform` 对应 `ro.board.platform`，`model` 对应 `ro.product.odm.model`。
- `enable` 需要为 `true`。
- `platform` 和 `model` 不填写时，默认匹配所有平台和产品。

## MagicBoost 策略配置文件说明

MagicBoost 通过 JSON 文件定义其行为策略。本文件将详细说明如何配置这些策略。

### 1. 策略文件顶层结构

每个策略文件都是一个 JSON 对象，包含以下字段：

-   `id`: (必需) 策略的唯一数字标识。
-   `name`: (必需) 策略的名称，如 `"AppPolicy"`。
-   `classname`: (必需) 实现此策略的 Java 类全名。
-   `dexpath`: (必需) 包含该 Java 类的 dex/jar 文件路径。
-   `enable`: (必需) `true` 或 `false`，是否启用此策略。
-   `platform_events`: (必需) 一个字符串数组，声明此策略需要监听的平台事件。
-   `action_mapper`: (必需) 核心部分，定义了当监听到特定事件时，需要执行哪些动作。

**示例:**

```json
{
    "id": 1,
    "name": "AppPolicy",
    "classname": "com.rockchip.policy.AppPolicy",
    "dexpath": "/system/framework/magicboost-policies.jar",
    "enable": true,
    "platform_events": [
        "platform_event_activity_start",
        "platform_event_activity_resumed"
    ],
    "action_mapper": [
        {
            "event": "activity_start",
            "actions": [
                
            ]
        }
    ]
}
```

### 2. `action_mapper` 结构

`action_mapper` 是一个数组，其中每个元素都将一个 `event` 映射到一个 `actions` 列表。

-   `event`: (必需) 事件名称，如 `"activity_start"`。它对应 `platform_events` 中声明的事件，但去除了 `"platform_event_"` 前缀。
-   `actions`: (必需) 一个数组，包含在此事件发生时要执行的一个或多个动作。

### 3. Action 动作详解

每个 Action 对象都定义了一个具体的操作。

-   `name`: (必需) 动作的名称，如 `"POWER_BOOST"` 或 `"PROCESS_SCHED"`。
-   `params`: (可选) 一个对象，包含此动作所需的具体参数。

#### 停止动作 (STOP Actions)

对于大多数可以持续一段时间的动作（如 `POWER_BOOST`），都有一个对应的停止动作，名称以 `STOP_` 为前缀，如 `STOP_POWER_BOOST`。这类动作通常不需要参数，用于在另一个事件发生时（如应用暂停）取消之前的效果。

---

### 4. 具体 Action 类型说明

#### 4.1 通用动作 (如 `POWER_BOOST`, `KSWAPD_LIMIT`)

这类动作用于多种性能提升场景，它们的参数结构是通用的。

-   **参数 (`params`):**
    -   `rules`: 一个规则数组，可以为不同的应用组件定义不同的行为。

-   **规则 (`rules` 数组元素):**
    -   `component`: (可选) 触发此规则的 Android 组件名。如果省略，则为通用规则，对所有组件生效。
    -   `profile`: (可选) 字符串，传递给动作的具体配置名，如 `"LAUNCH"` 或 `"benchmark"`。
    -   `duration`: (可选) 整数，动作持续时间（毫秒）。
    -   `boost_count`: (可选) 整数，动作执行次数。

**示例: `POWER_BOOST`**

```json
{
    "name": "POWER_BOOST",
    "params": {
        "rules": [
            {
                "component": "com.android.camera2",
                "profile": "LAUNCH",
                "duration": 12000
            },
            {
                "component": "com.tencent.mm",
                "profile": "LAUNCH",
                "duration": 12000
            }
        ]
    }
}
```

**示例: `KSWAPD_LIMIT`** (此动作可能不需要 `profile` 或 `duration`，仅通过 `component` 区分)

```json
{
    "name": "KSWAPD_LIMIT",
    "params": {
        "rules": [
            { "component": "com.android.camera2" },
            { "component": "com.tencent.mm" }
        ]
    }
}
```

#### 4.2 线程调度 (`PROCESS_SCHED`)

`PROCESS_SCHED` 用于在特定事件发生时，精细化调整目标进程中一个或多个线程的调度策略、优先级和CPU亲和性。

##### a. 顶层结构

`PROCESS_SCHED` 规则定义在 `action_mapper` -> `actions` 数组中。

```json
{
    "name": "PROCESS_SCHED",
    "params": {
        "process_sched_rules": [
            // 在此定义具体的进程调度规则
        ]
    }
}
```

##### b. `process_sched_rules`

此数组包含针对不同应用组件 (`component`) 或进程名 (`processName`) 的调度规则。

-   `component`: (可选) 触发此规则的 Android 组件名，如 `"com.android.settings"`。如果未指定，则对所有组件生效。
-   `processName`: (必需) 要修改的目标进程名。
-   `duration`: 调度策略持续时间（毫秒）。
    -   `> 0`: 持续指定时间后自动恢复。
    -   `0` 或未指定: 作为前台应用提升，当应用切到后台时由外部调用恢复。
    -   `-1`: 效果同 `0`。
-   `thread_rules`: 一个数组，包含针对此进程内具体线程的规则。

**示例:**

```json
"process_sched_rules": [
    {
        "component": "com.android.settings",
        "processName": "com.android.settings",
        "duration": -1,
        "thread_rules": [
            // ... 见下方 thread_rules 定义
        ]
    }
]
```

##### c. `thread_rules`

这是最核心的配置部分，定义了要对哪个线程做什么样的修改。

-   `threadName`: (必需) 目标线程的名称。
    -   可以是完整名称，如 `"RenderThread"`。
    -   可以使用通配符 `*` 匹配开头，如 `"RenderThread*"`。
    -   有一个特殊值 `"UI Thread"`，它会自动映射为应用的进程名（因为UI线程名通常就是进程名）。
-   `sched`: (必需) Linux 调度策略。可选值:
    -   `"SCHED_OTHER"`: 普通分时调度策略。
    -   `"SCHED_FIFO"`: 先入先出实时策略。
    -   `"SCHED_RR"`: 轮转实时策略。
-   `priority`: (必需) 线程优先级。值的范围取决于 `sched` 策略。
    -   对于 `SCHED_OTHER`，范围是 `-20` (最低) 到 `19` (最高)。
    -   对于 `SCHED_FIFO` 和 `SCHED_RR`，范围是 `1` (最低) 到 `99` (最高)。
-   `cpuMask`: (可选) 设置线程的CPU亲和性，决定线程可以在哪些CPU核心上运行。
    -   **关键字**:
        -   `"all"`: 所有核心 (等同于掩码 0)。
        -   `"little"`: 仅在小核上运行 (掩码 -1)。
        -   `"big"`: 仅在大核上运行 (掩码 -2)。
        -   `"super_big"`: 仅在超大核上运行 (掩码 -3)。
    -   **数值**:
        -   可以直接提供十进制、十六进制 (以 `0x` 开头) 或二进制 (以 `0b` 开头) 的掩码值。例如, `7` (十进制)、`"0x07"` (十六进制) 或 `"0b111"` (二进制) 都表示允许在 CPU 0, 1, 2 上运行。

**示例:**

```json
"thread_rules": [
    {
        "threadName": "UI Thread",
        "sched": "SCHED_OTHER",
        "priority": -19,
        "cpuMask": "big"  // 将UI线程绑定到大核心
    },
    {
        "threadName": "RenderThread",
        "sched": "SCHED_FIFO",
        "priority": 1,
        "cpuMask": "0x0C" // 绑定到 CPU 2 和 3 (二进制 1100)
    }
]
```

##### d. 停止规则

要恢复由 `PROCESS_SCHED` 做出的所有修改，可以在另一个事件（如 `activity_paused`）中定义一个 `STOP_PROCESS_SCHED` 动作。

```json
{
    "event": "activity_paused",
    "actions": [
        {
            "name": "STOP_PROCESS_SCHED"
        }
    ]
}
```