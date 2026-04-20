# 基于 AI 的在线课程资料系统 (Online Course System)

本项目是一款集成化、智能化的 Web 应用平台，旨在通过人工智能技术优化课程资料的管理与推荐机制，提升学习者的效率。

## 🌟 核心功能

### 1. 前台学习中心 (Front-end)
- **全文搜索**：支持根据关键词快速检索课程标题及内容。
- **智能推荐**：基于用户最近的学习行为（点击记录），通过 AI 算法实时推送相关课程。
- **资料阅读**：沉浸式的阅读体验，支持代码高亮及多媒体内容。
- **资料收藏**：用户可一键收藏感兴趣的资料，并在个人中心集中管理。
- **个人中心**：展示用户画像、学习足迹及收藏清单。

### 2. 管理后台 (Back-end)
- **数据仪表盘**：采用可视化图表（Chart.js）展示系统资源分布。
- **AI 标签录入**：管理员录入资料时，系统自动通过 AI 提取关键词并生成标签。
- **分类/标签管理**：完整的 CRUD 维护功能，构建清晰的知识体系。
- **用户监控**：实时查看系统注册用户及其权限状态。

### 3. 安全与权限
- **RBAC 模型**：基于角色的权限控制（ADMIN/STUDENT）。
- **安全加固**：BCrypt 加密存储、防止 CSRF 攻击、统一异常处理（404/403）。

## 🛠️ 技术栈
- **后端**：Java 17, Spring Boot 3.2.5, Spring Security, Spring Data JPA
- **数据库**：MySQL 8.0
- **前端**：Thymeleaf, Bootstrap 5, Chart.js, Bootstrap Icons
- **智能化**：关键词提取算法 (Mock AI Service)

## 🚀 快速启动

1. **环境准备**：
   - 安装 JDK 17+。
   - 安装 MySQL 8.0，并创建数据库 `course_system`。
   - 修改 `src/main/resources/application.properties` 中的数据库账号密码。

2. **编译运行**：
   ```bash
   ./mvnw clean
   ./mvnw spring-boot:run
   ```

3. **默认账号**：
   - **管理员**：`admin` / `admin123`
   - **普通学生**：`student` / `student123`

## 📂 项目结构
- `domain/`：实体模型定义。
- `repository/`：数据库访问层。
- `service/`：业务逻辑及 AI 模拟算法层。
- `controller/`：路由分发（前后台分离逻辑）。
- `resources/templates/`：Thymeleaf 视图模板。
