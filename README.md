# Spring Boot 社区运营后台 · 举报队列、内容审核与审计日志

一个基于 **Java 17、Spring Boot 3 和 JDBC** 的社区运营后台，附带由 Java 应用直接提供的 Web 界面。实现从用户举报或运营工单录入、待审核排队、人工判定到审计查询的流程，可用于论坛内容管理、UGC 社区、评论治理和品牌社群运营。

[English](README.en.md)

## 功能与审核流程

| 功能 | 实现 |
| --- | --- |
| 举报录入 | 记录内容标题、来源编号和举报原因。来源编号可关联外部社区的帖子或评论 |
| 审核队列 | 按待处理、已处理、已驳回筛选，并用游标浏览更早的记录 |
| 人工处理 | 审核员可处理或驳回举报，填写原因并查询结果 |
| 并发保护 | 提交时同时校验记录版本和待审核状态。并发处理同一条举报，只接受一次决策 |
| 审计日志 | 状态变更与审计记录在同一个数据库事务中提交，记录处理人、时间、旧状态、新状态和原因 |

## 快速开始

需要 JDK 17+ 和 Maven 3.6.3+。

```bash
git clone https://github.com/XJingWei/springboot-community-admin.git
cd springboot-community-admin
mvn spring-boot:run
```

打开本地后台 `http://127.0.0.1:8082`。先录入一条举报，再提交审核结果。切换队列筛选，能查看处理后的状态与审计记录。文件型 H2 数据保存在 `data/community-admin.mv.db`。

## REST API

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| POST | `/api/reports` | 创建举报，接收 `subject`、`sourceRef` 和 `reason` |
| GET | `/api/reports?state=PENDING&limit=20` | 按状态和可选游标 `before` 获取队列 |
| GET | `/api/reports/{id}` | 获取举报详情和当前 `version` |
| POST | `/api/reports/{id}/decisions` | 使用 `version`、`outcome`、`reviewer` 与 `note` 提交决策 |
| GET | `/api/reports/{id}/history` | 查询按发生顺序返回的审核历史 |

`outcome` 可填 `RESOLVED` 或 `DISMISSED`。审核重复提交或版本过期时返回 `409`，前端会重新读取最新状态。示例后台仅监听本机，接入实际社区时可使用已有权限系统取得审核员身份。

## 验证和打包

```bash
mvn verify
```

测试包含完整审核流程、重复决策与并发处理两个请求时只写入一条审计记录。

## 相关项目

- uni-app 社区论坛前端 · [GitHub](https://github.com/XJingWei/uniapp-community-starter) · [Gitee](https://gitee.com/hjw_Blog/uniapp-community-starter)
- Spring Boot 论坛 REST API · [GitHub](https://github.com/XJingWei/springboot-forum-api) · [Gitee](https://gitee.com/hjw_Blog/springboot-forum-api)

## 许可

示例源代码采用 [MIT 许可](LICENSE)。产品图和微信二维码保留相关权利。

## 产品参考与交流

友猫社区是本文产品图的实际产品。前端采用 uni-app，后端采用 Java Spring Boot 微服务架构，覆盖 App、微信小程序和 H5。下面的长图展示友猫的社区首页、动态广场、圈子、个人中心和即时通讯等功能。

[宠友信息官网](https://www.chongyou.info/) · [友猫 Web 端](https://www.youmao.pro/) · [产品功能文档](https://www.yuque.com/ecvnlg/bi6m7t)

技术接入或需求交流可通过仓库 Issues，也可以扫描友猫微信联系码。

<img src="./docs/product/wechat.png" alt="友猫微信联系二维码" width="155">

![友猫社区 V2 产品界面长图一，包括首页、动态广场、话题与圈子](./docs/product/youmao-v2-1.webp)

![友猫社区 V2 产品界面长图二，包括个人中心、消息、即时通讯和运营模块](./docs/product/youmao-v2-2.webp)
