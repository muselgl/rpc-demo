# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

这是一个基于 Netty 实现的简易 RPC 框架，使用自定义协议进行远程方法调用。项目展示了 RPC 的核心机制：序列化、网络传输、服务注册与调用。

## 核心架构

### 1. 自定义协议设计

协议格式（Message）：
```
+--------+--------+-------------+------+
| Length | Logical| MessageType | Body |
+--------+--------+-------------+------+
| 4 bytes| 6 bytes|   1 byte    | N    |
+--------+--------+-------------+------+
```

- **魔数（Logical）**: "生生" 的 UTF-8 字节，用于协议识别
- **消息类型**: REQUEST(0) 或 RESPONSE(1)
- **Body**: JSON 序列化的请求/响应对象

### 2. 编解码器链路

**编码器**:
- `RequestEncoder`: 将 Request 对象编码为字节流
- `ResponseEncoder`: 将 Response 对象编码为字节流

**解码器**:
- `SSDecoder`: 继承 `LengthFieldBasedFrameDecoder`，处理粘包/拆包，根据消息类型反序列化为 Request 或 Response

### 3. 服务注册与调用机制

**ProviderRegistry**:
- 使用 `ConcurrentHashMap` 存储服务实例
- 通过反射机制调用服务方法
- 内部类 `Invocation` 封装接口类型和实例，提供 `invoke` 方法

**服务注册流程**:
```java
ProviderServer server = new ProviderServer(8888);
server.registry(Add.class, new AddImpl());  // 注册接口和实现
server.start();
```

### 4. 客户端调用流程

Consumer 实现了服务接口（如 Add），每次调用：
1. 创建 Netty Bootstrap 连接服务端
2. 构造 Request 对象（包含服务名、方法名、参数类型、参数值）
3. 通过 Channel 发送请求
4. 使用 `CompletableFuture` 异步接收响应

### 5. 服务端处理流程

ProviderServer 启动后：
1. 接收客户端连接
2. 解码 Request 对象
3. 从 ProviderRegistry 查找服务实例
4. 通过反射调用目标方法
5. 将结果封装为 Response 返回

## 技术栈

- **Java 21**: 项目编译目标
- **Netty 4.1.70**: 网络通信框架
- **Fastjson2 2.0.58**: JSON 序列化
- **Lombok 1.18.36**: 简化 POJO 代码

## 代码规范

- 所有注释使用简体中文
- 包结构:
  - `api`: 服务接口定义
  - `message`: 协议消息对象
  - `codec`: 编解码器
  - `provider`: 服务提供者相关
  - `consumer`: 服务消费者相关

## 扩展新服务

1. 在 `api` 包定义接口
2. 在 `provider` 包实现接口
3. 在 `ProviderApp` 中注册服务
4. 在 `consumer` 包创建客户端代理类（实现接口，内部使用 Netty 调用）

