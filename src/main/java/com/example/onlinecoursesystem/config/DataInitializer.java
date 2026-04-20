package com.example.onlinecoursesystem.config;

import com.example.onlinecoursesystem.domain.*;
import com.example.onlinecoursesystem.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Set;

@Configuration
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final CourseCategoryRepository categoryRepository;
    private final CourseTagRepository tagRepository;
    private final CourseMaterialRepository materialRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, RoleRepository roleRepository,
                           PermissionRepository permissionRepository, CourseCategoryRepository categoryRepository,
                           CourseTagRepository tagRepository, CourseMaterialRepository materialRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.materialRepository = materialRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        // 强制确保管理员账号存在且密码正确
        userRepository.findByUsername("admin").ifPresentOrElse(
            admin -> {
                admin.setPassword(passwordEncoder.encode("admin123"));
                userRepository.save(admin);
            },
            () -> {
                // 如果管理员不存在，则执行完整初始化
                initializeFullData();
            }
        );
        
        // 强制确保学生账号存在且密码正确
        userRepository.findByUsername("student").ifPresent(user -> {
            user.setPassword(passwordEncoder.encode("student123"));
            userRepository.save(user);
        });
    }

    private void initializeFullData() {
        // 1. 初始化权限
        Permission readPermission = new Permission();
        readPermission.setName("READ_MATERIAL");
        readPermission.setDescription("可以查看课程资料");
        permissionRepository.save(readPermission);

        Permission writePermission = new Permission();
        writePermission.setName("WRITE_MATERIAL");
        writePermission.setDescription("可以上传和管理课程资料");
        permissionRepository.save(writePermission);

        // 2. 初始化角色
        Role adminRole = new Role();
        adminRole.setName("ROLE_ADMIN");
        Set<Permission> adminPermissions = new HashSet<>();
        adminPermissions.add(readPermission);
        adminPermissions.add(writePermission);
        adminRole.setPermissions(adminPermissions);
        roleRepository.save(adminRole);

        Role userRole = new Role();
        userRole.setName("ROLE_USER");
        Set<Permission> userPermissions = new HashSet<>();
        userPermissions.add(readPermission);
        userRole.setPermissions(userPermissions);
        roleRepository.save(userRole);

        // 3. 初始化用户
        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("admin123"));
        Set<Role> adminRoles = new HashSet<>();
        adminRoles.add(adminRole);
        admin.setRoles(adminRoles);
        userRepository.save(admin);

        User user = new User();
        user.setUsername("student");
        user.setPassword(passwordEncoder.encode("student123"));
        Set<Role> userRoles = new HashSet<>();
        userRoles.add(userRole);
        user.setRoles(userRoles);
        userRepository.save(user);

        // 4. 初始化课程分类
        CourseCategory programming = new CourseCategory();
        programming.setName("计算机编程");
        programming.setDescription("涵盖 Java, Python, C++ 等主流编程语言课程。");
        programming = categoryRepository.save(programming);

        CourseCategory ai = new CourseCategory();
        ai.setName("人工智能");
        ai.setDescription("机器学习、深度学习、自然语言处理等前沿 AI 技术。");
        ai = categoryRepository.save(ai);

        CourseCategory frontend = new CourseCategory();
        frontend.setName("前端开发");
        frontend.setDescription("React, Vue, TypeScript 等现代前端技术栈。");
        frontend = categoryRepository.save(frontend);

        CourseCategory backend = new CourseCategory();
        backend.setName("后端开发");
        backend.setDescription("微服务、高性能并发、分布式系统架构。");
        backend = categoryRepository.save(backend);

        CourseCategory database = new CourseCategory();
        database.setName("数据库管理");
        database.setDescription("MySQL, Redis, MongoDB 等存储技术及调优。");
        database = categoryRepository.save(database);

        // 5. 初始化标签
        CourseTag javaTag = new CourseTag();
        javaTag.setName("Java");
        javaTag = tagRepository.save(javaTag);

        CourseTag pythonTag = new CourseTag();
        pythonTag.setName("Python");
        pythonTag = tagRepository.save(pythonTag);

        CourseTag mlTag = new CourseTag();
        mlTag.setName("机器学习");
        mlTag = tagRepository.save(mlTag);

        CourseTag reactTag = new CourseTag();
        reactTag.setName("React");
        reactTag = tagRepository.save(reactTag);

        CourseTag vueTag = new CourseTag();
        vueTag.setName("Vue");
        vueTag = tagRepository.save(vueTag);

        CourseTag mysqlTag = new CourseTag();
        mysqlTag.setName("MySQL");
        mysqlTag = tagRepository.save(mysqlTag);

        CourseTag redisTag = new CourseTag();
        redisTag.setName("Redis");
        redisTag = tagRepository.save(redisTag);

        CourseTag dockerTag = new CourseTag();
        dockerTag.setName("Docker");
        dockerTag = tagRepository.save(dockerTag);

        // 6. 初始化课程资料
        // 资料 1: Spring Boot
        CourseMaterial m1 = new CourseMaterial();
        m1.setTitle("Spring Boot 3.0 企业级实战");
        m1.setContent("# Spring Boot 3.0 实战\n\nSpring Boot 是 Java 开发者的首选框架。\n\n### 核心特性\n- **自动配置**：减少繁琐的 XML 配置。\n- **起步依赖**：简化 Maven 依赖管理。\n- **内嵌服务器**：直接运行 JAR 包。\n\n```java\n@RestController\npublic class Hello {\n    @GetMapping(\"/\")\n    public String say() { return \"Hi!\"; }\n}\n```");
        m1.setSummary("【AI 智能摘要】本资料详细介绍了 Spring Boot 3.0 的核心特性，包括自动配置、起步依赖和内嵌服务器。通过实战代码演示了如何快速构建企业级微服务应用。");
        m1.setCategory(programming);
        m1.setUser(admin);
        Set<CourseTag> m1Tags = new HashSet<>();
        m1Tags.add(javaTag);
        m1.setTags(m1Tags);
        materialRepository.save(m1);

        // 资料 2: Python
        CourseMaterial m2 = new CourseMaterial();
        m2.setTitle("Python 数据分析：从入门到精通");
        m2.setContent("# Python 数据分析指南\n\n数据分析是现代商业决策的基础。\n\n## 常用库介绍\n1. **Pandas**: 数据处理利器。\n2. **NumPy**: 数值计算基础。\n3. **Matplotlib**: 数据可视化。\n\n> 提示：掌握 Pandas 的 DataFrame 操作是关键。");
        m2.setSummary("【AI 智能摘要】本课程深入讲解了 Python 数据分析的三大核心库：Pandas、NumPy 和 Matplotlib。旨在帮助学员掌握数据清洗、分析及可视化流程。");
        m2.setCategory(programming);
        m2.setUser(admin);
        Set<CourseTag> m2Tags = new HashSet<>();
        m2Tags.add(pythonTag);
        m2.setTags(m2Tags);
        materialRepository.save(m2);

        // 资料 3: 大模型
        CourseMaterial m3 = new CourseMaterial();
        m3.setTitle("大模型应用开发：RAG 架构解析");
        m3.setContent("# RAG 架构深度解析\n\n检索增强生成（RAG）是目前解决大模型幻觉问题的核心方案。\n\n### RAG 流程\n- **数据索引**：向量化存储文档。\n- **检索**：根据查询找到相关片段。\n- **生成**：结合背景知识生成回答。\n\n![RAG 流程图](https://images.unsplash.com/photo-1677442136019-21780ecad995?auto=format&fit=crop&q=80&w=800)");
        m3.setSummary("【AI 智能摘要】探讨了检索增强生成（RAG）架构的核心原理。详细分析了数据索引、向量检索和提示词增强等关键技术点。");
        m3.setCategory(ai);
        m3.setUser(admin);
        Set<CourseTag> m3Tags = new HashSet<>();
        m3Tags.add(mlTag);
        m3Tags.add(pythonTag);
        m3.setTags(m3Tags);
        materialRepository.save(m3);

        // 资料 4: React
        CourseMaterial m4 = new CourseMaterial();
        m4.setTitle("React 18 现代开发模式");
        m4.setContent("# React 18 新特性\n\nReact 18 带来了许多提升性能的新功能。\n\n- **Concurrent Mode**：并发渲染。\n- **Suspense**：更好的异步处理。\n- **Automatic Batching**：自动批处理更新。\n\n```javascript\nimport { createRoot } from 'react-dom/client';\nconst root = createRoot(document.getElementById('root'));\nroot.render(<App />);\n```");
        m4.setSummary("【AI 智能摘要】本资料聚焦 React 18 的并发渲染、Suspense 及自动批处理等现代开发模式，是前端开发者进阶的必读指南。");
        m4.setCategory(frontend);
        m4.setUser(admin);
        Set<CourseTag> m4Tags = new HashSet<>();
        m4Tags.add(reactTag);
        m4.setTags(m4Tags);
        materialRepository.save(m4);

        // 资料 5: MySQL
        CourseMaterial m5 = new CourseMaterial();
        m5.setTitle("高性能 MySQL 调优实践");
        m5.setContent("# MySQL 性能优化技巧\n\n数据库性能直接影响应用响应速度。\n\n### 优化方向\n1. **索引优化**：避免全表扫描。\n2. **SQL 语句优化**：减少复杂 Join。\n3. **架构优化**：读写分离与分库分表。\n\n> 永远记得使用 `EXPLAIN` 分析你的查询。");
        m5.setSummary("【AI 智能摘要】系统性地介绍了 MySQL 数据库的优化策略，涵盖索引设计、查询语句精简以及分布式架构演进等实战内容。");
        m5.setCategory(database);
        m5.setUser(admin);
        Set<CourseTag> m5Tags = new HashSet<>();
        m5Tags.add(mysqlTag);
        m5.setTags(m5Tags);
        materialRepository.save(m5);

        // 资料 6: Docker
        CourseMaterial m6 = new CourseMaterial();
        m6.setTitle("Docker 容器化部署实战");
        m6.setContent("# Docker 快速入门\n\n容器技术改变了软件交付的方式。\n\n### 核心概念\n- **镜像 (Image)**：环境模板。\n- **容器 (Container)**：运行实例。\n- **仓库 (Registry)**：代码库。\n\n```bash\ndocker run -d -p 8080:80 nginx\n```");
        m6.setSummary("【AI 智能摘要】本资料带你快速上手 Docker 容器化技术。通过实例演示了镜像构建、容器管理及微服务化部署的基本流程。");
        m6.setCategory(backend);
        m6.setUser(admin);
        Set<CourseTag> m6Tags = new HashSet<>();
        m6Tags.add(dockerTag);
        m6.setTags(m6Tags);
        materialRepository.save(m6);

        // 资料 7: Redis
        CourseMaterial m7 = new CourseMaterial();
        m7.setTitle("Redis 缓存架构设计");
        m7.setContent("# Redis 高级应用\n\nRedis 不仅仅是缓存，更是分布式系统的利器。\n\n### 应用场景\n- **分布式锁**：Redlock 算法。\n- **排行榜**：Sorted Set 实现。\n- **消息队列**：Stream 模块。\n\n*注意：生产环境务必开启持久化（AOF/RDB）。*");
        m7.setSummary("【AI 智能摘要】深入浅出地讲解了 Redis 在分布式系统中的核心应用场景，包括高性能缓存、分布式锁以及数据持久化方案。");
        m7.setCategory(database);
        m7.setUser(admin);
        Set<CourseTag> m7Tags = new HashSet<>();
        m7Tags.add(redisTag);
        m7.setTags(m7Tags);
        materialRepository.save(m7);

        System.out.println(">>> 演示数据初始化完成！已创建初始用户、分类、标签和丰富的 Markdown 资料。");
    }
}
