# 🚀 LanTransfer

> 安全、快速的局域网文件传输和聊天应用

[![Android](https://img.shields.io/badge/Android-7.0%2B-green.svg)](https://android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9-blue.svg)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

LanTransfer是一款功能丰富的Android应用，专为局域网内的文件传输和实时通信而设计。支持设备间直连、Web浏览器接口、二维码快速连接等多种方式，让文件分享变得简单高效。

## ✨ 核心特性

### 📱 多平台支持
- **Android App** - 原生Android应用体验
- **Web界面** - 在任何浏览器中使用，无需安装
- **跨平台兼容** - Android与Web浏览器间无缝通信

### 🔍 智能设备发现
- **自动发现** - 扫描并显示局域网内所有可用设备
- **手动连接** - 支持直接输入IP地址连接
- **二维码连接** - 扫描二维码快速建立连接
- **连接历史** - 自动记录和管理连接历史

### 💬 安全聊天系统
- **实时消息** - 文本消息即时发送接收
- **消息隔离** - 基于接收者的严格消息隔离机制
- **聊天记录** - 完整的消息历史记录
- **多设备支持** - 同时与多个设备聊天

### 📁 高效文件传输
- **大文件支持** - 支持最大100MB文件传输
- **多格式兼容** - 支持所有文件类型
- **断点续传** - 网络中断后可恢复传输
- **智能重命名** - 自动处理文件名冲突
- **下载管理** - 文件自动保存到Download/LanTransfer目录

### 🌐 Web聊天界面
- **即开即用** - 无需安装，浏览器直接访问
- **响应式设计** - 完美适配手机、平板、电脑
- **实时同步** - 与Android App消息实时同步
- **文件上传** - 支持拖拽上传或选择文件
- **进度显示** - 实时显示上传下载进度

### 🔒 安全特性
- **消息隔离** - 每个对话独立，确保隐私安全
- **自动清理** - 定期清理过期消息，防止数据泄露
- **本地网络** - 数据仅在局域网内传输，不经过互联网
- **权限控制** - 严格的文件访问权限管理

## 📥 安装使用

### 系统要求
- **Android 7.0** (API 24) 或更高版本
- **WiFi连接** - 设备需连接到同一WiFi网络
- **存储空间** - 至少50MB可用空间

### 快速开始

#### 1️⃣ Android设备间通信
```
1. 安装并启动LanTransfer
2. 点击"搜索设备"按钮
3. 选择要连接的设备
4. 开始聊天或传输文件
```

#### 2️⃣ Web界面访问
```
1. 启动Android应用
2. 查看主页显示的Web地址（如：http://192.168.1.100:8083）
3. 在电脑/手机浏览器中访问该地址
4. 即可在浏览器中与Android设备聊天
```

#### 3️⃣ 二维码连接
```
1. 在一台设备上点击"生成二维码"
2. 在另一台设备上点击"扫描二维码"
3. 扫描后自动建立连接
4. 开始通信
```

## 🛠️ 技术架构

### 核心技术栈
- **UI框架**: Jetpack Compose
- **编程语言**: Kotlin
- **网络通信**: TCP Socket + HTTP Server
- **数据库**: Room Persistence Library
- **架构模式**: MVVM + Repository Pattern
- **依赖注入**: Manual DI
- **异步处理**: Kotlin Coroutines

### 网络架构
```
┌─────────────────┐    ┌─────────────────┐
│   Android App   │    │   Web Browser   │
│                 │    │                 │
│  TCP Socket     │◄──►│  HTTP Requests  │
│  Port: 8081     │    │  Port: 8083     │
└─────────────────┘    └─────────────────┘
         │                       │
         └───────────────────────┘
              同一局域网 WiFi
```

### 项目结构
```
com.xiaota.lantransfer/
├── MainActivity.kt              # 主界面Activity
├── ChatViewModel.kt             # 聊天视图模型
├── ChatService.kt               # 聊天服务核心
├── WebServerService.kt          # Web服务器
├── NetworkDeviceService.kt      # 网络设备发现
├── ui/theme/                    # UI主题配置
├── ChatScreen.kt                # 聊天界面
├── DeviceListScreen.kt          # 设备列表界面
├── ConnectionHistoryScreen.kt   # 连接历史界面
└── [其他组件...]
```

## 🔧 开发说明

### 环境配置
```bash
# 确保安装以下工具
- Android Studio Hedgehog | 2023.1.1+
- JDK 11+
- Android SDK 34+
- Kotlin 1.9+
```

### 编译运行
```bash
# 克隆项目
git clone https://github.com/xiaota529/LanTransfer.git

# 进入项目目录
cd lantransfer

# 编译Debug版本
./gradlew assembleDebug

# 安装到设备
adb install app/build/outputs/apk/debug/app-debug.apk
```

### 发布构建
```bash
# 编译Release版本
./gradlew assembleRelease

# 生成签名APK (需要配置签名)
./gradlew bundleRelease
```

## 📊 网络配置

### 端口使用
| 服务 | 端口 | 协议 | 说明 |
|------|------|------|------|
| Chat Service | 8081 | TCP | 设备间聊天通信 |
| Web Server | 8083 | HTTP | Web界面服务 |
| Device Discovery | UDP | UDP | 设备发现广播 |

### 防火墙配置
确保以下端口在防火墙中开放：
- TCP: 8081, 8083
- UDP: 广播端口

## 🔒 隐私安全

### 数据安全
- ✅ **本地传输** - 所有数据仅在局域网内传输
- ✅ **消息隔离** - 严格的消息接收者验证
- ✅ **自动清理** - 24小时后自动清理过期消息
- ✅ **无云存储** - 不上传任何数据到云端

### 权限说明
| 权限 | 用途 | 必需性 |
|------|------|--------|
| INTERNET | 网络通信 | 必需 |
| ACCESS_WIFI_STATE | 获取WiFi状态 | 必需 |
| ACCESS_NETWORK_STATE | 检查网络连接 | 必需 |
| READ_EXTERNAL_STORAGE | 读取文件 | 必需 |
| WRITE_EXTERNAL_STORAGE | 保存文件 | 必需 |
| CAMERA | 二维码扫描 | 可选 |

## 🐛 故障排除

### 常见问题

<details>
<summary><strong>Web界面无法访问</strong></summary>

**解决方案：**
1. 检查设备IP地址是否正确
2. 确认设备在同一WiFi网络
3. 检查防火墙是否阻止端口8083
4. 尝试重启应用
5. 使用`http://`而不是`https://`
</details>

<details>
<summary><strong>设备发现失败</strong></summary>

**解决方案：**
1. 确认WiFi已连接且信号良好
2. 检查网络权限是否已授予
3. 尝试手动输入IP地址连接
4. 使用应用内网络诊断工具
5. 重启路由器或设备
</details>

<details>
<summary><strong>文件传输中断</strong></summary>

**解决方案：**
1. 检查WiFi连接稳定性
2. 确保目标设备有足够存储空间
3. 避免同时传输多个大文件
4. 尝试重新发送文件
</details>

<details>
<summary><strong>消息发送失败</strong></summary>

**解决方案：**
1. 检查目标设备是否在线
2. 验证网络连接状态
3. 重新建立连接
4. 检查应用权限设置
</details>

## 📈 更新日志

### v1.0.0 (2025-01-20)
🎉 **首次发布**
- ✅ 设备自动发现和手动连接
- ✅ 实时文本聊天功能
- ✅ 文件传输支持（最大100MB）
- ✅ Web浏览器聊天界面
- ✅ 二维码快速连接
- ✅ 消息隔离和安全机制
- ✅ 连接历史管理
- ✅ 网络诊断工具
- ✅ 响应式Web界面设计
- ✅ 多语言支持（中文/英文）

### 即将推出 v1.1.0
🚧 **计划功能**
- 📱 语音消息支持
- 🎨 深色模式
- 🔄 批量文件传输
- 📊 传输统计信息
- 🔔 消息通知优化

## 🤝 贡献指南

我们欢迎所有形式的贡献！

### 如何参与
1. **Fork** 本项目
2. 创建功能分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 打开 **Pull Request**

### 开发规范
- 遵循Kotlin代码规范
- 添加适当的注释和文档
- 编写单元测试
- 确保代码通过Lint检查

## 📄 许可证

本项目采用 MIT 许可证 - 查看 [LICENSE](LICENSE) 文件了解详情

## 👥 联系我们

- **项目主页**: [GitHub Repository](https://github.com/xiaota529/LanTransfer)
- **问题反馈**: [Issues](https://github.com/xiaota529/LanTransfer/issues)
- **功能建议**: [Discussions](https://github.com/xiaota529/LanTransfer/discussions)

## 🌟 支持项目

如果这个项目对您有帮助，请考虑：

- ⭐ 给项目点个Star
- 🐛 报告Bug或建议功能
- 🔄 分享给朋友
- 💡 参与开发

---

<div align="center">

**让文件传输变得简单高效** 🚀

Made with ❤️ by [xiaota](https://github.com/xiaota529)

</div>
