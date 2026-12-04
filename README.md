# Spring Boot 社区运营后台 · 举报队列、内容审核与审计日志

一个用 **Java 17 和 Spring Boot 3** 实现的社区内容审核后台，附带可在浏览器打开的管理界面。适合论坛、UGC 社区和品牌社群管理用户举报与运营工单。

**这个仓库可以直接跑通**　录入举报 → 查看待处理队列 → 处理或驳回 → 查询审计记录。两人同时提交时，系统只接受一份有效决策。

[本地运行](#快速开始) · [English](README.en.md)

## 友猫产品演示与体验

[直接打开 H5](https://m.youmao.pro/) · [下载友猫 App](https://app.youmao.pro/) · [友猫 Web 入口](https://www.youmao.pro/) · [产品官网](https://www.chongyou.info/) · [功能文档](https://www.yuque.com/ecvnlg/bi6m7t)

<table>
  <thead>
    <tr>
      <th>App 体验（Android / iOS）</th>
      <th>手机 H5 体验</th>
      <th>微信小程序体验</th>
      <th>微信联系</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td align="center"><a href="https://app.youmao.pro/"><img src="./docs/product/app-qr.png" alt="友猫 App 下载与体验二维码" width="126"></a></td>
      <td align="center"><a href="https://m.youmao.pro/"><img src="./docs/product/h5-qr.png" alt="友猫 H5 体验二维码" width="126"></a></td>
      <td align="center"><img src="./docs/product/mini-qr.jpg" alt="友猫微信小程序体验码" width="126"></td>
      <td align="center"><img src="./docs/product/wechat.png" alt="友猫微信联系二维码" width="144"></td>
    </tr>
  </tbody>
</table>

**体验建议**　进入友猫 App 或 H5，登录后从帖子详情或个人中心查看举报和反馈入口。审核员操作可按下方「快速开始」启动本仓库管理界面，走完处理、驳回及审计查询。友猫产品管理端的体验可通过微信咨询。

友猫产品前端采用 uni-app，后端采用 Java Spring Boot 微服务架构。产品包含图文和短视频动态、话题与圈子、问答、互动消息和 IM 即时通讯。

![友猫真实产品个人中心，展示用户资料、服务入口和举报反馈入口](./docs/product/youmao-preview.webp)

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

## 友猫 V2 完整产品界面

两张长图直接展示首页、动态广场、圈子、个人中心、即时通讯与运营模块。

![友猫社区 V2 产品界面长图一，包括首页、动态广场、话题与圈子](./docs/product/youmao-v2-1.webp)

![友猫社区 V2 产品界面长图二，包括个人中心、消息、即时通讯和运营模块](./docs/product/youmao-v2-2.webp)
