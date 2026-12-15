# 基于SpringBoot+Vue的茶文化旅游体验与茶园认养系统

**项目编号** `NEW-047`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-047，基于SpringBoot+Vue的茶文化旅游体验与茶园认养系统」。具体材料以回复为准。

## 项目简介

把采茶季、体验课程、茶园认养结合：认养一块地，全年收到生长照片与采制记录，茶叶按季寄送到家，可预约到园体验。

茶园想卖体验（采茶、制茶、品鉴），但游客不知道什么时候来最好。认养模式听起来好，却缺少可视化的生长记录，客户第二年就流失。

#### 适用角色

- **游客/认养人**　预约体验、认养茶园、查看生长记录。
- **茶农**　上传农事记录、采制进度。
- **茶园运营**　体验课程、认养套餐、寄送与结算。

#### 核心功能

**体验预约**

- **课程日历**　按采茶季开放不同体验。
- **预约**　选日期与人数，支付定金。
- **核销**　到园扫码，领取采茶工具。

**茶园认养**

- **套餐选择**　按地块数与年产选择。
- **地块绑定**　认养后分配具体地块号。

**生长记录**

- **农事上传**　茶农按节点拍照记录。
- **动态推送**　认养人收到更新提醒。
- **寄送管理**　按季寄茶，回填单号。

#### 业务流程与规则

**核心业务流程**

茶园发布体验课程与认养套餐（面积、产量、权益）。用户认养并支付，获得地块编号。茶农按农事节点上传照片与记录（施肥、采摘、制茶）。认养人收到生长动态与采制通知。茶叶制成后按套餐寄送，附认养证书。认养人可预约到园体验采茶，核销权益。

**关键业务规则**

同一地块同一年度只能被一人认养。农事记录按月至少 2 条，缺记录影响续费提醒。认养到期前 30 天推送续费。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **茶园地块**　相关记录包括地块编号、茶树品种、海拔、可认养、已认养。
- **认养套餐**　相关记录包括套餐名、包含地块数、价格、预计年产、权益 JSON、在售、下架。
- **认养记录**　相关记录包括认养号、套餐、认养人、地块编号、开始、结束、生效、已到期。
- **农事记录**　相关记录包括地块、施肥、修剪、采摘、制茶、记录内容、照片、日期、记录人。
- **茶叶寄送**　相关记录包括认养、季节、重量斤、快递单号、寄出时间、待寄、已寄、已签收。

#### 技术栈与数据关联

案例采用 Spring Boot、MyBatis-Plus、Vue 3、Element Plus 和 MySQL。前端按角色提供操作页面、详情和查询入口，后端集中处理数据校验和业务状态，数据库保存流程各阶段产生的记录。阅读项目时可以先用茶园地块、认养套餐、认养记录定位核心数据，再对照页面操作前后的记录变化。查看业务页面时，可以把当前状态、提交人和处理结果放在一起核对。同一条记录从办理页面进入汇总查询之后，可以继续按对应业务条件回查详情，便于解释统计结果来自哪些操作。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-047/10.jpg)

### 功能要点

- 体验预约

- 茶园认养

- 生长记录

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-047」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
