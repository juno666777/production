-- 基于 AI 的在线课程资料系统 - 数据库初始化脚本
-- 目标数据库: online_course_system

USE online_course_system;

-- 1. 清理旧数据（可选，注意顺序）
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE material_tags;
TRUNCATE TABLE favorites;
TRUNCATE TABLE user_actions;
TRUNCATE TABLE course_materials;
TRUNCATE TABLE course_tags;
TRUNCATE TABLE course_categories;
TRUNCATE TABLE user_roles;
TRUNCATE TABLE role_permissions;
TRUNCATE TABLE users;
TRUNCATE TABLE roles;
TRUNCATE TABLE permissions;
SET FOREIGN_KEY_CHECKS = 1;

-- 2. 插入基础权限
INSERT INTO permissions (id, name, description) VALUES 
(1, 'READ_MATERIAL', '可以查看课程资料'),
(2, 'WRITE_MATERIAL', '可以管理课程资料');

-- 3. 插入角色
INSERT INTO roles (id, name) VALUES 
(1, 'ROLE_ADMIN'),
(2, 'ROLE_USER');

-- 4. 角色权限关联
INSERT INTO role_permissions (role_id, permission_id) VALUES 
(1, 1), (1, 2), -- 管理员拥有读写权限
(2, 1);         -- 普通用户只有读权限

-- 5. 插入用户
-- 管理员账号: admin / 密码: admin123
-- 学生账号: student / 密码: student123

INSERT INTO users (id, username, password) VALUES 
(1, 'admin', '$2a$10$X9m.sh.v.vGqGze.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7'),
(2, 'student', '$2a$10$X9m.sh.v.vGqGze.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7.7');


-- 确保关联关系
DELETE FROM user_roles WHERE user_id IN (1, 2);
INSERT INTO user_roles (user_id, role_id) VALUES 
(1, 1), -- admin -> ROLE_ADMIN
(2, 2); -- student -> ROLE_USER

-- 6. 插入课程分类
INSERT INTO course_categories (id, name, description) VALUES 
(1, '人工智能', '涵盖机器学习、深度学习、大语言模型等前沿技术。'),
(2, '后端开发', 'Java, Spring Boot, 微服务及分布式系统架构。'),
(3, '前端开发', 'React, Vue, TypeScript 及现代工程化实践。'),
(4, '数据库管理', 'MySQL 调优、Redis 缓存及 NoSQL 技术。'),
(5, '云原生与运维', 'Docker, Kubernetes 及自动化部署流程。');

-- 7. 插入标签
INSERT INTO course_tags (id, name) VALUES 
(1, 'Java'), (2, 'Spring Boot'), (3, 'Python'), (4, '机器学习'), 
(5, 'React'), (6, 'MySQL'), (7, 'Docker'), (8, 'Redis');

-- 8. 插入课程资料 (Markdown 格式内容)
INSERT INTO course_materials (id, title, content, summary, category_id, user_id, created_at) VALUES 
(1, 'Spring Boot 3.0 企业级开发', '# Spring Boot 3.0 实战\n\n核心内容包括：\n- **自动配置**原理\n- **虚拟线程**支持\n- **Native Image** 部署\n\n```java\n@RestController\npublic class Hello {\n    @GetMapping("/")\n    public String say() { return "Hi!"; }\n}\n```', '【AI 智能摘要】本资料详细介绍了 Spring Boot 3.0 的新特性，重点讲解了虚拟线程及云原生部署方案。', 2, 1, NOW()),

(2, 'Python 数据科学入门', '# Python 与数据分析\n\n必备工具：\n1. **Pandas**：数据处理。\n2. **NumPy**：科学计算。\n3. **Seaborn**：美观绘图。', '【AI 智能摘要】深入探讨了 Python 在数据科学领域的应用，涵盖了从数据清洗到可视化呈现的全流程工具使用。', 1, 1, NOW()),

(3, 'RAG 架构与大模型应用', '# 检索增强生成 (RAG)\n\n解决 LLM 幻觉的关键技术：\n- 向量数据库选择\n- 语义检索优化\n- 提示词工程。', '【AI 智能摘要】探讨了目前最流行的 RAG 架构，旨在通过外部知识库增强大模型的回答准确性与实时性。', 1, 1, NOW()),

(4, 'React 18 性能优化指南', '# React 进阶\n\n主要知识点：\n- `useTransition` 的妙用\n- `Suspense` 异步渲染\n- 减少不必要的 Re-render。', '【AI 智能摘要】本资料聚焦于 React 18 的并发特性，提供了多项提升前端应用响应速度的实战优化技巧。', 3, 1, NOW()),

(5, 'MySQL 高性能索引设计', '# 数据库优化\n\n- B+树索引原理\n- 覆盖索引与最左匹配原则\n- 慢 SQL 诊断。', '【AI 智能摘要】从底层原理出发，系统讲解了 MySQL 索引的优化策略，是后端开发者提升系统并发能力的必读指南。', 4, 1, NOW());

-- 9. 关联资料与标签
INSERT INTO material_tags (material_id, tag_id) VALUES 
(1, 1), (1, 2), -- Spring Boot 资料关联 Java, Spring Boot 标签
(2, 3),         -- Python 资料关联 Python 标签
(3, 3), (3, 4), -- RAG 资料关联 Python, 机器学习 标签
(4, 5),         -- React 资料关联 React 标签
(5, 6);         -- MySQL 资料关联 MySQL 标签
