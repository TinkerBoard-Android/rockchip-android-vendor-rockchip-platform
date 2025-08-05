# ServiceInjector

ServiceInjector 是一个用于 Android 框架的供应商扩展模块，允许在不直接修改 AOSP（Android Open Source Project）代码库的情况下自定义和扩展核心 Android 系统服务。

## 概述

该模块提供了一种机制，可将供应商特定的功能注入到 Android 系统服务中，特别是 ActivityManagerService。它使供应商能够访问内部系统服务数据和方法，同时保持与标准 Android 框架的兼容性。

## 主要组件

### 1. VendorSystemServiceFactory
一个工厂类，用于创建扩展的系统服务实例。它作为创建供应商扩展服务的入口点。

### 2. VendorActivityManagerService
标准 Android ActivityManagerService 的扩展，允许进行供应商特定的自定义。

### 3. VendorActivityManagerServiceExt
为扩展的 ActivityManagerService 实现附加功能，包括：
- 提供对运行进程信息的访问
- 注册/注销指针事件监听器

### 4. 内部接口
- `VendorActivityManagerServiceInternal`：提供对进程状态信息的访问
- `VendorWindowManagerServiceInternal`：提供对窗口管理器指针事件的访问

### 5. ProcessStateInfo
一个数据类，封装了有关运行进程的详细信息，包括：
- 包名和进程名
- 进程 ID、用户 ID
- 当前调整值和类型
- 内存使用情况（PSS - Proportional Set Size）
- 进程状态和调度组信息

## 架构

该模块采用分层方法：

1. **工厂层** (`VendorSystemServiceFactory`)
   - 创建和管理扩展的服务实例
   - 提供对工厂的单例访问

2. **服务扩展层** (`VendorActivityManagerService`)
   - 扩展基础的 Android 服务类
   - 将附加功能委托给扩展类

3. **功能层** (`VendorActivityManagerServiceExt`)
   - 实现供应商特定的功能
   - 向 LocalServices 注册内部服务

4. **接口层** (`*Internal` 类)
   - 定义用于访问扩展功能的抽象接口
   - 允许其他系统组件使用扩展功能

5. **数据层** (`ProcessStateInfo`)
   - 封装进程状态数据以供外部使用

## 使用方法

该模块旨在供需要访问内部 Android 框架功能的供应商特定系统服务使用。可以通过 LocalServices 机制访问内部接口：

```java
VendorActivityManagerServiceInternal amsInternal = 
    LocalServices.getService(VendorActivityManagerServiceInternal.class);
    
List<ProcessStateInfo> processes = amsInternal.getRunningProcesses();
```

## 构建配置

该模块通过 Android.bp 进行配置，该文件定义了一个文件组，其中包含所有 Java 源文件和 AIDL 接口。此文件组附加到 services.core-aidl-sources，使注入器源代码可用于系统服务构建。

## 重要注意事项

### @Keep 注解
在 `ProcessStateInfo.java`、`VendorActivityManagerServiceInternal.java` 和 `VendorWindowManagerServiceInternal.java` 中使用了 `@Keep` 注解。这是必要的，因为：
- 这些类可能被直接编译到 services.jar 之外的组件使用
- 如果不添加 @Keep 注解，编译时可能会被优化或混淆
- 运行时可能无法找到此类而导致崩溃

### @hide 注解
所有类都使用了 `@hide` 注解，这意味着：
- 这些类不会出现在 Android SDK 的公共 API 文档中
- 它们仅供系统内部使用，不对外公开
- 这有助于维护 Android 框架的 API 稳定性

### LocalServices 机制
- 通过 `LocalServices.addService()` 注册内部服务
- 其他系统组件可以通过 `LocalServices.getService()` 获取服务实例
- 这是一种在系统服务之间安全共享功能的机制

### 线程安全
- 在访问 ActivityManagerService 的内部数据结构时使用了同步块
- 例如在 `getRunningProcessesInfo()` 方法中使用了 `synchronized (mAms)` 确保线程安全

## 优势

1. **最小化 AOSP 修改**：扩展功能而无需直接更改 AOSP 代码
2. **清晰分离**：清楚地将供应商特定代码与 AOSP 代码分离
3. **访问内部数据**：提供对内部系统服务数据的受控访问
4. **兼容性**：保持与标准 Android 框架行为的兼容性
5. **可维护性**：在 Android 版本更新时更易于维护

## 实现细节

扩展的工作原理是：
1. 通过工厂创建供应商扩展的服务实例
2. 向 LocalServices 注册内部服务接口
3. 通过这些接口提供对系统内部的访问
4. 在 ProcessStateInfo 类中封装进程信息以供外部使用

这种方法允许供应商特定的服务（如 MagicBoostCoreService）访问详细的进程信息和窗口管理器事件，而无需修改核心 Android 框架。