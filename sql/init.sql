
-- =====================================================================
-- 茶山纪 · 茶文化旅游体验与茶园认养系统
-- 库：new_047　字符集：utf8mb4　引擎：InnoDB
-- 表：公共表 7 张 + 业务表 7 张 = 14 张
-- 说明：主键 bigint 自增，业务编号另设 xxx_no；金额 decimal(10,2)；状态 tinyint；
--       业务表统一带 create_time / update_time / deleted（逻辑删除）
-- =====================================================================
DROP DATABASE IF EXISTS `new_047`;
CREATE DATABASE `new_047` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `new_047`;

-- ---------------------------------------------------------------------
-- 1. 用户表：统一账号表，role_code 区分角色（需求文档 4.3）
-- ---------------------------------------------------------------------
CREATE TABLE `sys_user` (
  `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`      varchar(50)  NOT NULL COMMENT '登录账号',
  `password`      varchar(100) NOT NULL COMMENT 'BCrypt 密文',
  `real_name`     varchar(50)  DEFAULT NULL COMMENT '真实姓名',
  `phone`         varchar(20)  DEFAULT NULL COMMENT '手机号',
  `avatar`        varchar(255) DEFAULT NULL COMMENT '头像地址',
  `role_code`     varchar(30)  NOT NULL COMMENT '角色标识：operator/farmer/adopter',
  `status`        tinyint      NOT NULL DEFAULT 1 COMMENT '1 正常 0 禁用',
  `last_login_at` datetime     DEFAULT NULL COMMENT '最后登录时间',
  `create_time`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`       tinyint      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  KEY `idx_role` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ---------------------------------------------------------------------
-- 2. 角色表：权限点 JSON，前端按权限点控制按钮显隐
-- ---------------------------------------------------------------------
CREATE TABLE `sys_role` (
  `id`          bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code`        varchar(30) NOT NULL COMMENT '角色编码',
  `name`        varchar(50) NOT NULL COMMENT '角色名称',
  `permissions` text        COMMENT '权限点 JSON 数组',
  `remark`      varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- ---------------------------------------------------------------------
-- 3. 菜单表：侧边栏按角色动态获取；visible=0 的菜单不出现也不能分配
-- ---------------------------------------------------------------------
CREATE TABLE `sys_menu` (
  `id`          bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `parent_id`   bigint      NOT NULL DEFAULT 0 COMMENT '上级菜单，0 为根',
  `name`        varchar(50) NOT NULL COMMENT '菜单名称',
  `path`        varchar(120) DEFAULT NULL COMMENT '前端路由',
  `icon`        varchar(40) DEFAULT NULL COMMENT '图标标识',
  `sort`        int         NOT NULL DEFAULT 99 COMMENT '排序',
  `visible`     tinyint     NOT NULL DEFAULT 1 COMMENT '1 显示 0 隐藏',
  `create_time` datetime    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单表';

-- ---------------------------------------------------------------------
-- 4. 角色菜单关联表
-- ---------------------------------------------------------------------
CREATE TABLE `sys_role_menu` (
  `id`      bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_id` bigint NOT NULL COMMENT '角色',
  `menu_id` bigint NOT NULL COMMENT '菜单',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`,`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联表';

-- ---------------------------------------------------------------------
-- 5. 文件表：统一上传记录，业务表只存 URL
-- ---------------------------------------------------------------------
CREATE TABLE `sys_file` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `biz_type`    varchar(30)  NOT NULL COMMENT '业务类型',
  `origin_name` varchar(255) NOT NULL COMMENT '原始文件名',
  `storage_path` varchar(500) NOT NULL COMMENT '存储路径',
  `file_size`   bigint       NOT NULL COMMENT '字节数',
  `mime_type`   varchar(100) DEFAULT NULL COMMENT 'MIME 类型',
  `uploader_id` bigint       DEFAULT NULL COMMENT '上传人',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (`id`),
  KEY `idx_biz` (`biz_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件表';

-- ---------------------------------------------------------------------
-- 6. 公告表
-- ---------------------------------------------------------------------
CREATE TABLE `sys_notice` (
  `id`             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`          varchar(200) NOT NULL COMMENT '标题',
  `content`        text         NOT NULL COMMENT '正文',
  `target_role`    varchar(30)  DEFAULT NULL COMMENT '目标角色，空表示全体',
  `publish_status` tinyint      NOT NULL DEFAULT 0 COMMENT '0 草稿 1 已发布 2 已下线',
  `publish_at`     datetime     DEFAULT NULL COMMENT '发布时间',
  `create_by`      bigint       DEFAULT NULL COMMENT '创建人',
  `create_time`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`publish_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告表';

-- ---------------------------------------------------------------------
-- 7. 操作日志表：AOP 统一记录后台写操作
-- ---------------------------------------------------------------------
CREATE TABLE `sys_operation_log` (
  `id`             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_id`    bigint       DEFAULT NULL COMMENT '操作人',
  `operator_name`  varchar(50)  DEFAULT NULL COMMENT '操作人姓名（冗余）',
  `module`         varchar(50)  NOT NULL COMMENT '模块名',
  `action`         varchar(100) NOT NULL COMMENT '操作描述',
  `request_uri`    varchar(255) NOT NULL COMMENT '请求地址',
  `request_method` varchar(10)  NOT NULL COMMENT '请求方法',
  `params`         text         COMMENT '入参快照',
  `ip`             varchar(64)  DEFAULT NULL COMMENT '客户端 IP',
  `cost_ms`        int          DEFAULT NULL COMMENT '耗时毫秒',
  `create_time`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- ---------------------------------------------------------------------
-- 8. 茶园地块：可认养的最小单位（需求文档 4.4）
-- ---------------------------------------------------------------------
CREATE TABLE `tea_plot` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `plot_no`     varchar(20)  NOT NULL COMMENT '地块编号',
  `area`        decimal(8,2) NOT NULL COMMENT '面积（㎡）',
  `variety`     varchar(50)  NOT NULL COMMENT '茶树品种',
  `altitude`    int          DEFAULT NULL COMMENT '海拔（米）',
  `location`    varchar(50)  DEFAULT NULL COMMENT '所属片区',
  `farmer_id`   bigint       DEFAULT NULL COMMENT '负责茶农',
  `image`       varchar(255) DEFAULT NULL COMMENT '地块照片',
  `status`      tinyint      NOT NULL DEFAULT 0 COMMENT '0 可认养 1 已认养 2 停用',
  `remark`      varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`     tinyint      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_plot_no` (`plot_no`),
  KEY `idx_status` (`status`),
  KEY `idx_farmer` (`farmer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='茶园地块';

-- ---------------------------------------------------------------------
-- 9. 认养套餐：权益与价格
-- ---------------------------------------------------------------------
CREATE TABLE `adopt_package` (
  `id`          bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        varchar(100)  NOT NULL COMMENT '套餐名',
  `plot_count`  int           NOT NULL COMMENT '包含地块数',
  `price`       decimal(10,2) NOT NULL COMMENT '价格',
  `year_output` varchar(50)   DEFAULT NULL COMMENT '预计年产',
  `rights`      text          COMMENT '权益 JSON 数组',
  `cover`       varchar(255)  DEFAULT NULL COMMENT '套餐封面',
  `intro`       varchar(500)  DEFAULT NULL COMMENT '套餐说明',
  `status`      tinyint       NOT NULL DEFAULT 1 COMMENT '1 在售 0 下架',
  `create_time` datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`     tinyint       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='认养套餐';

-- ---------------------------------------------------------------------
-- 10. 认养记录：年度认养关系（同一地块同一年度只能一人）
-- ---------------------------------------------------------------------
CREATE TABLE `adoption` (
  `id`             bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `adopt_no`       varchar(32)   NOT NULL COMMENT '认养号',
  `package_id`     bigint        NOT NULL COMMENT '套餐',
  `user_id`        bigint        NOT NULL COMMENT '认养人',
  `plot_ids`       varchar(100)  NOT NULL COMMENT '地块编号（逗号分隔）',
  `start_date`     date          NOT NULL COMMENT '开始日期',
  `end_date`       date          NOT NULL COMMENT '结束日期',
  `status`         tinyint       NOT NULL DEFAULT 1 COMMENT '1 生效 2 已到期',
  `amount`         decimal(10,2) NOT NULL DEFAULT 0 COMMENT '成交金额',
  `pay_time`       datetime      DEFAULT NULL COMMENT '支付时间',
  `certificate_no` varchar(50)   DEFAULT NULL COMMENT '证书编号',
  `create_time`    datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`        tinyint       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_adopt_no` (`adopt_no`),
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_end` (`end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='认养记录';

-- ---------------------------------------------------------------------
-- 11. 农事记录：生长动态（需求文档 3.4 第 2 条：每块每月 ≥ 2 条）
-- ---------------------------------------------------------------------
CREATE TABLE `farm_log` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `plot_id`     bigint       NOT NULL COMMENT '地块',
  `stage`       tinyint      NOT NULL COMMENT '1 施肥 2 修剪 3 采摘 4 制茶',
  `content`     varchar(500) NOT NULL COMMENT '记录内容',
  `images`      text         COMMENT '照片（逗号分隔的相对路径）',
  `log_date`    date         NOT NULL COMMENT '作业日期',
  `operator_id` bigint       NOT NULL COMMENT '记录人（茶农）',
  `create_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`     tinyint      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_plot` (`plot_id`),
  KEY `idx_date` (`log_date`),
  KEY `idx_operator` (`operator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='农事记录';

-- ---------------------------------------------------------------------
-- 12. 茶叶寄送：按季寄送到家
-- ---------------------------------------------------------------------
CREATE TABLE `delivery` (
  `id`             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `adoption_id`    bigint       NOT NULL COMMENT '认养记录',
  `season`         varchar(20)  NOT NULL COMMENT '季节：明前/雨前/谷雨',
  `weight`         decimal(6,2) NOT NULL COMMENT '重量（斤）',
  `tracking_no`    varchar(64)  DEFAULT NULL COMMENT '快递单号',
  `express_company` varchar(30) DEFAULT NULL COMMENT '快递公司',
  `address`        varchar(200) DEFAULT NULL COMMENT '收件地址',
  `send_time`      datetime     DEFAULT NULL COMMENT '寄出时间',
  `status`         tinyint      NOT NULL DEFAULT 0 COMMENT '0 待寄 1 已寄 2 已签收',
  `create_time`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`        tinyint      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_adoption` (`adoption_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='茶叶寄送';

-- ---------------------------------------------------------------------
-- 13. 体验课程：按采茶季开放（需求文档 3.1 课程日历）
-- ---------------------------------------------------------------------
CREATE TABLE `tea_course` (
  `id`          bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `course_no`   varchar(32)   NOT NULL COMMENT '课程编号',
  `name`        varchar(100)  NOT NULL COMMENT '课程名称',
  `season`      varchar(20)   NOT NULL COMMENT '采茶季：明前/雨前/谷雨/秋茶',
  `duration`    int           NOT NULL COMMENT '时长（分钟）',
  `price`       decimal(10,2) NOT NULL COMMENT '价格（元/人）',
  `capacity`    int           NOT NULL COMMENT '每日可接待人数',
  `cover`       varchar(255)  DEFAULT NULL COMMENT '课程封面',
  `intro`       varchar(500)  DEFAULT NULL COMMENT '课程介绍',
  `highlights`  varchar(500)  DEFAULT NULL COMMENT '包含内容',
  `status`      tinyint       NOT NULL DEFAULT 1 COMMENT '1 开放 0 停售',
  `create_time` datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`     tinyint       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_course_no` (`course_no`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体验课程';

-- ---------------------------------------------------------------------
-- 14. 体验预约：选日期与人数，支付定金，到园核销
-- ---------------------------------------------------------------------
CREATE TABLE `tea_booking` (
  `id`            bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `booking_no`    varchar(32)   NOT NULL COMMENT '预约号',
  `course_id`     bigint        NOT NULL COMMENT '课程',
  `user_id`       bigint        NOT NULL COMMENT '预约人',
  `visit_date`    date          NOT NULL COMMENT '到园日期',
  `people_count`  int           NOT NULL COMMENT '人数',
  `deposit`       decimal(10,2) NOT NULL COMMENT '定金',
  `contact_name`  varchar(50)   NOT NULL COMMENT '联系人',
  `contact_phone` varchar(20)   NOT NULL COMMENT '联系电话',
  `status`        tinyint       NOT NULL DEFAULT 0 COMMENT '0 待核销 1 已核销 2 已取消',
  `verify_time`   datetime      DEFAULT NULL COMMENT '核销时间',
  `remark`        varchar(255)  DEFAULT NULL COMMENT '备注',
  `create_time`   datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`       tinyint       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_booking_no` (`booking_no`),
  KEY `idx_course_date` (`course_id`,`visit_date`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体验预约';


-- ---------------------------------------------------------------------
-- 初始数据：角色（口径见需求文档 1.3）
-- ---------------------------------------------------------------------
INSERT INTO `sys_role` (`id`,`code`,`name`,`permissions`,`remark`,`create_time`) VALUES
(1,'operator','茶园运营','["*"]','套餐、课程、寄送与结算的运营方',DATE_SUB(NOW(), INTERVAL 240 DAY)),
(2,'farmer','茶农','["plot:view","farm:log","harvest:view"]','负责地块农事记录与采制进度',DATE_SUB(NOW(), INTERVAL 240 DAY)),
(3,'adopter','认养人','["adoption:create","booking:create","profile"]','游客/认养人，可预约体验、认养茶园',DATE_SUB(NOW(), INTERVAL 240 DAY));


-- ---------------------------------------------------------------------
-- 初始数据：账号（admin/admin123，其余 123456）
-- ---------------------------------------------------------------------
INSERT INTO `sys_user` (`id`,`username`,`password`,`real_name`,`phone`,`avatar`,`role_code`,`status`,`last_login_at`,`create_time`,`update_time`,`deleted`) VALUES
(1,'admin','$2b$10$e4g1iA.YieOU3/T9vzGV1eGGmUMh44cMFiDqYp3sbGeGzARbqidFa','陈茶生','13800000001','/uploads/seed/avatar/02.jpg','operator',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 0 DAY), INTERVAL 8 HOUR),DATE_SUB(CURDATE(), INTERVAL 240 DAY),DATE_SUB(CURDATE(), INTERVAL 240 DAY),0),
(2,'farmer01','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','周阿福','13800000010','/uploads/seed/avatar/01.jpg','farmer',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 1 DAY), INTERVAL 7 HOUR),DATE_SUB(CURDATE(), INTERVAL 220 DAY),DATE_SUB(CURDATE(), INTERVAL 220 DAY),0),
(3,'farmer02','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','吴小满','13800000011','/uploads/seed/avatar/02.jpg','farmer',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 1 DAY), INTERVAL 7 HOUR),DATE_SUB(CURDATE(), INTERVAL 217 DAY),DATE_SUB(CURDATE(), INTERVAL 217 DAY),0),
(4,'farmer03','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','林有德','13800000012','/uploads/seed/avatar/03.jpg','farmer',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 1 DAY), INTERVAL 7 HOUR),DATE_SUB(CURDATE(), INTERVAL 214 DAY),DATE_SUB(CURDATE(), INTERVAL 214 DAY),0),
(5,'user01','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','许知野','13900000001','/uploads/seed/avatar/01.jpg','adopter',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 2 DAY), INTERVAL 20 HOUR),DATE_SUB(CURDATE(), INTERVAL 200 DAY),DATE_SUB(CURDATE(), INTERVAL 200 DAY),0),
(6,'user02','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','沈曼','13900000002','/uploads/seed/avatar/02.jpg','adopter',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 3 DAY), INTERVAL 20 HOUR),DATE_SUB(CURDATE(), INTERVAL 188 DAY),DATE_SUB(CURDATE(), INTERVAL 188 DAY),0),
(7,'user03','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','陆青禾','13900000003','/uploads/seed/avatar/03.jpg','adopter',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 4 DAY), INTERVAL 20 HOUR),DATE_SUB(CURDATE(), INTERVAL 176 DAY),DATE_SUB(CURDATE(), INTERVAL 176 DAY),0),
(8,'user04','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','顾行舟','13900000004','/uploads/seed/avatar/04.jpg','adopter',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 5 DAY), INTERVAL 20 HOUR),DATE_SUB(CURDATE(), INTERVAL 164 DAY),DATE_SUB(CURDATE(), INTERVAL 164 DAY),0),
(9,'user05','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','苏晚','13900000005','/uploads/seed/avatar/01.jpg','adopter',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 6 DAY), INTERVAL 20 HOUR),DATE_SUB(CURDATE(), INTERVAL 152 DAY),DATE_SUB(CURDATE(), INTERVAL 152 DAY),0),
(10,'user06','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','程屿','13900000006','/uploads/seed/avatar/02.jpg','adopter',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 7 DAY), INTERVAL 20 HOUR),DATE_SUB(CURDATE(), INTERVAL 140 DAY),DATE_SUB(CURDATE(), INTERVAL 140 DAY),0),
(11,'user07','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','白露','13900000007','/uploads/seed/avatar/03.jpg','adopter',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 8 DAY), INTERVAL 20 HOUR),DATE_SUB(CURDATE(), INTERVAL 128 DAY),DATE_SUB(CURDATE(), INTERVAL 128 DAY),0),
(12,'user08','$2b$10$0pzF5s7TSS8v/5pIujetOeaUi8aJs9/H1zIzb3k/glqLSRlGvmdSi','云栖书院','13900000008','/uploads/seed/avatar/04.jpg','adopter',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 9 DAY), INTERVAL 20 HOUR),DATE_SUB(CURDATE(), INTERVAL 116 DAY),DATE_SUB(CURDATE(), INTERVAL 116 DAY),0);


-- ---------------------------------------------------------------------
-- 初始数据：菜单（菜单管理自身 visible=0，既不出现在侧边栏也不可分配）
-- ---------------------------------------------------------------------
INSERT INTO `sys_menu` (`id`,`parent_id`,`name`,`path`,`icon`,`sort`,`visible`,`create_time`) VALUES
(1,0,'运营看板','/dashboard','dashboard',1,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(2,0,'地块管理','/plots','plot',2,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(3,0,'认养套餐','/packages','package',3,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(4,0,'认养订单','/adoptions','adopt',4,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(10,0,'茶园作业','#','farm',5,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(11,10,'农事记录','/farm-logs','farm',1,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(12,10,'寄送管理','/deliveries','delivery',2,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(13,10,'体验课程','/courses','course',3,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(14,10,'预约核销','/bookings','booking',4,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(20,0,'系统管理','#','role',6,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(21,20,'账号管理','/users','user',1,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(22,20,'角色管理','/roles','role',2,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(23,20,'菜单管理','/menus','menu',3,0,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(24,20,'公告管理','/notices','notice',4,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(25,20,'操作日志','/logs','log',5,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(30,0,'个人中心','/profile','profile',9,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(40,0,'今日工作台','/workbench','dashboard',1,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(41,0,'我的地块','/my-plots','plot',2,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(42,0,'农事记录','/my-logs','farm',3,1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(43,0,'采制进度','/harvest','tea',4,1,DATE_SUB(NOW(), INTERVAL 240 DAY));


-- ---------------------------------------------------------------------
-- 初始数据：角色菜单（运营全量、茶农作业四页；认养人走门户固定导航）
-- ---------------------------------------------------------------------
INSERT INTO `sys_role_menu` (`id`,`role_id`,`menu_id`) VALUES
(1,1,1),
(2,1,2),
(3,1,3),
(4,1,4),
(5,1,10),
(6,1,11),
(7,1,12),
(8,1,13),
(9,1,14),
(10,1,20),
(11,1,21),
(12,1,22),
(13,1,24),
(14,1,25),
(15,1,30),
(16,2,40),
(17,2,41),
(18,2,42),
(19,2,43),
(20,2,30);


-- ---------------------------------------------------------------------
-- 初始数据：茶园地块 40 块（A 区 12 / B 区 16 / C 区 12）
-- 已认养 34 块，可认养 6 块；地块图 6 张循环，相邻行不同图
-- ---------------------------------------------------------------------
INSERT INTO `tea_plot` (`id`,`plot_no`,`area`,`variety`,`altitude`,`location`,`farmer_id`,`image`,`status`,`remark`,`create_time`,`update_time`,`deleted`) VALUES
(1,'TC-A-001',120.00,'龙井 43',413,'东坡一垄',2,'/uploads/seed/plot/02.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 259 DAY),DATE_SUB(CURDATE(), INTERVAL 259 DAY),0),
(2,'TC-A-002',120.00,'龙井 43',414,'东坡一垄',2,'/uploads/seed/plot/03.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 258 DAY),DATE_SUB(CURDATE(), INTERVAL 258 DAY),0),
(3,'TC-A-003',120.00,'龙井 43',415,'东坡一垄',2,'/uploads/seed/plot/04.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 257 DAY),DATE_SUB(CURDATE(), INTERVAL 257 DAY),0),
(4,'TC-A-004',120.00,'龙井 43',416,'东坡一垄',2,'/uploads/seed/plot/05.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 256 DAY),DATE_SUB(CURDATE(), INTERVAL 256 DAY),0),
(5,'TC-A-005',120.00,'龙井 43',417,'东坡一垄',2,'/uploads/seed/plot/06.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 255 DAY),DATE_SUB(CURDATE(), INTERVAL 255 DAY),0),
(6,'TC-A-006',120.00,'龙井 43',418,'东坡一垄',2,'/uploads/seed/plot/01.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 254 DAY),DATE_SUB(CURDATE(), INTERVAL 254 DAY),0),
(7,'TC-A-007',120.00,'龙井 43',419,'东坡一垄',2,'/uploads/seed/plot/02.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 253 DAY),DATE_SUB(CURDATE(), INTERVAL 253 DAY),0),
(8,'TC-A-008',120.00,'龙井 43',420,'东坡一垄',2,'/uploads/seed/plot/03.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 252 DAY),DATE_SUB(CURDATE(), INTERVAL 252 DAY),0),
(9,'TC-A-009',120.00,'龙井 43',421,'东坡一垄',2,'/uploads/seed/plot/04.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 251 DAY),DATE_SUB(CURDATE(), INTERVAL 251 DAY),0),
(10,'TC-A-010',120.00,'龙井 43',422,'东坡一垄',2,'/uploads/seed/plot/05.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 250 DAY),DATE_SUB(CURDATE(), INTERVAL 250 DAY),0),
(11,'TC-A-011',120.00,'龙井 43',423,'东坡一垄',2,'/uploads/seed/plot/06.jpg',0,NULL,DATE_SUB(CURDATE(), INTERVAL 249 DAY),DATE_SUB(CURDATE(), INTERVAL 249 DAY),0),
(12,'TC-A-012',120.00,'龙井 43',424,'东坡一垄',2,'/uploads/seed/plot/01.jpg',0,NULL,DATE_SUB(CURDATE(), INTERVAL 248 DAY),DATE_SUB(CURDATE(), INTERVAL 248 DAY),0),
(13,'TC-B-001',180.00,'白叶一号',456,'南坡梯田',3,'/uploads/seed/plot/06.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 247 DAY),DATE_SUB(CURDATE(), INTERVAL 247 DAY),0),
(14,'TC-B-002',180.00,'白叶一号',457,'南坡梯田',3,'/uploads/seed/plot/05.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 246 DAY),DATE_SUB(CURDATE(), INTERVAL 246 DAY),0),
(15,'TC-B-003',180.00,'白叶一号',458,'南坡梯田',3,'/uploads/seed/plot/04.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 245 DAY),DATE_SUB(CURDATE(), INTERVAL 245 DAY),0),
(16,'TC-B-004',180.00,'白叶一号',459,'南坡梯田',3,'/uploads/seed/plot/03.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 244 DAY),DATE_SUB(CURDATE(), INTERVAL 244 DAY),0),
(17,'TC-B-005',180.00,'白叶一号',460,'南坡梯田',3,'/uploads/seed/plot/02.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 243 DAY),DATE_SUB(CURDATE(), INTERVAL 243 DAY),0),
(18,'TC-B-006',180.00,'白叶一号',461,'南坡梯田',3,'/uploads/seed/plot/01.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 242 DAY),DATE_SUB(CURDATE(), INTERVAL 242 DAY),0),
(19,'TC-B-007',180.00,'白叶一号',462,'南坡梯田',3,'/uploads/seed/plot/06.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 241 DAY),DATE_SUB(CURDATE(), INTERVAL 241 DAY),0),
(20,'TC-B-008',180.00,'白叶一号',463,'南坡梯田',3,'/uploads/seed/plot/05.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 240 DAY),DATE_SUB(CURDATE(), INTERVAL 240 DAY),0),
(21,'TC-B-009',180.00,'白叶一号',464,'南坡梯田',3,'/uploads/seed/plot/04.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 239 DAY),DATE_SUB(CURDATE(), INTERVAL 239 DAY),0),
(22,'TC-B-010',180.00,'白叶一号',465,'南坡梯田',3,'/uploads/seed/plot/03.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 238 DAY),DATE_SUB(CURDATE(), INTERVAL 238 DAY),0),
(23,'TC-B-011',180.00,'白叶一号',466,'南坡梯田',3,'/uploads/seed/plot/02.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 237 DAY),DATE_SUB(CURDATE(), INTERVAL 237 DAY),0),
(24,'TC-B-012',180.00,'白叶一号',467,'南坡梯田',3,'/uploads/seed/plot/01.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 236 DAY),DATE_SUB(CURDATE(), INTERVAL 236 DAY),0),
(25,'TC-B-013',180.00,'白叶一号',468,'南坡梯田',3,'/uploads/seed/plot/06.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 235 DAY),DATE_SUB(CURDATE(), INTERVAL 235 DAY),0),
(26,'TC-B-014',180.00,'白叶一号',469,'南坡梯田',3,'/uploads/seed/plot/05.jpg',1,NULL,DATE_SUB(CURDATE(), INTERVAL 234 DAY),DATE_SUB(CURDATE(), INTERVAL 234 DAY),0),
(27,'TC-B-015',180.00,'白叶一号',470,'南坡梯田',3,'/uploads/seed/plot/04.jpg',0,NULL,DATE_SUB(CURDATE(), INTERVAL 233 DAY),DATE_SUB(CURDATE(), INTERVAL 233 DAY),0),
(28,'TC-B-016',180.00,'白叶一号',471,'南坡梯田',3,'/uploads/seed/plot/03.jpg',0,NULL,DATE_SUB(CURDATE(), INTERVAL 232 DAY),DATE_SUB(CURDATE(), INTERVAL 232 DAY),0),
(29,'TC-C-001',240.00,'水仙',499,'西岭老丛',4,'/uploads/seed/plot/04.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 231 DAY),DATE_SUB(CURDATE(), INTERVAL 231 DAY),0),
(30,'TC-C-002',240.00,'水仙',500,'西岭老丛',4,'/uploads/seed/plot/01.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 230 DAY),DATE_SUB(CURDATE(), INTERVAL 230 DAY),0),
(31,'TC-C-003',240.00,'水仙',501,'西岭老丛',4,'/uploads/seed/plot/04.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 229 DAY),DATE_SUB(CURDATE(), INTERVAL 229 DAY),0),
(32,'TC-C-004',240.00,'水仙',502,'西岭老丛',4,'/uploads/seed/plot/01.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 228 DAY),DATE_SUB(CURDATE(), INTERVAL 228 DAY),0),
(33,'TC-C-005',240.00,'水仙',503,'西岭老丛',4,'/uploads/seed/plot/04.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 227 DAY),DATE_SUB(CURDATE(), INTERVAL 227 DAY),0),
(34,'TC-C-006',240.00,'水仙',504,'西岭老丛',4,'/uploads/seed/plot/01.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 226 DAY),DATE_SUB(CURDATE(), INTERVAL 226 DAY),0),
(35,'TC-C-007',240.00,'水仙',505,'西岭老丛',4,'/uploads/seed/plot/04.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 225 DAY),DATE_SUB(CURDATE(), INTERVAL 225 DAY),0),
(36,'TC-C-008',240.00,'水仙',506,'西岭老丛',4,'/uploads/seed/plot/01.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 224 DAY),DATE_SUB(CURDATE(), INTERVAL 224 DAY),0),
(37,'TC-C-009',240.00,'水仙',507,'西岭老丛',4,'/uploads/seed/plot/04.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 223 DAY),DATE_SUB(CURDATE(), INTERVAL 223 DAY),0),
(38,'TC-C-010',240.00,'水仙',508,'西岭老丛',4,'/uploads/seed/plot/01.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 222 DAY),DATE_SUB(CURDATE(), INTERVAL 222 DAY),0),
(39,'TC-C-011',240.00,'水仙',509,'西岭老丛',4,'/uploads/seed/plot/04.jpg',1,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 221 DAY),DATE_SUB(CURDATE(), INTERVAL 221 DAY),0),
(40,'TC-C-012',240.00,'水仙',510,'西岭老丛',4,'/uploads/seed/plot/01.jpg',0,'一级保护区，树龄 8 年',DATE_SUB(CURDATE(), INTERVAL 220 DAY),DATE_SUB(CURDATE(), INTERVAL 220 DAY),0);


-- ---------------------------------------------------------------------
-- 初始数据：认养套餐 5 个（4 个在售，1 个下架）
-- ---------------------------------------------------------------------
INSERT INTO `adopt_package` (`id`,`name`,`plot_count`,`price`,`year_output`,`rights`,`cover`,`intro`,`status`,`create_time`,`update_time`,`deleted`) VALUES
(1,'一垄知春',1,1280.00,'2 斤','["明前 1 斤 + 雨前 1 斤分季寄送","每月至少 2 条农事记录与现场照片","电子认养证书","到园采茶 1 次（2 人）"]','/uploads/seed/package/01.jpg','适合第一次认养：一块 120 ㎡ 的龙井 43 地块，全年两季茶。',1,DATE_SUB(NOW(), INTERVAL 232 DAY),DATE_SUB(NOW(), INTERVAL 232 DAY),0),
(2,'半亩茶山',3,3880.00,'6 斤','["明前 3 斤 + 雨前 3 斤，可指定寄送时间","三块地独立生长档案","电子认养证书","到园采茶 2 次（4 人）"]','/uploads/seed/package/02.jpg','最受欢迎：三块地组成半亩，够一家人喝一年，也够送人。',1,DATE_SUB(NOW(), INTERVAL 230 DAY),DATE_SUB(NOW(), INTERVAL 230 DAY),0),
(3,'一亩私享',5,6600.00,'12 斤','["明前 6 斤 + 雨前 6 斤","五块地独立档案 + 专属茶农","可定制采制批次","到园采茶 3 次（6 人）"]','/uploads/seed/package/03.jpg','五块地一亩，指定专属茶农跟到底，采制批次可指定。',1,DATE_SUB(NOW(), INTERVAL 228 DAY),DATE_SUB(NOW(), INTERVAL 228 DAY),0),
(4,'企业定制',6,28800.00,'30 斤','["六块地起，可扩展到整片山头","专属包装与定制卡片","季度团建采茶 4 次（20 人）","年度茶山报告"]','/uploads/seed/package/04.jpg','面向企业与书院：六块地起，含定制包装与季度团建。',1,DATE_SUB(NOW(), INTERVAL 210 DAY),DATE_SUB(NOW(), INTERVAL 210 DAY),0),
(5,'半垄尝鲜',1,680.00,'1 斤','["雨前 1 斤寄送","季度农事简报"]','/uploads/seed/package/05.jpg','半垄体验装，2025 年秋茶季结束后已下架。',0,DATE_SUB(NOW(), INTERVAL 300 DAY),DATE_SUB(NOW(), INTERVAL 120 DAY),0);


-- ---------------------------------------------------------------------
-- 初始数据：认养记录 20 条（14 条生效 + 6 条已到期）
-- 生效记录覆盖 34 块地，与 tea_plot.status=1 一一对应；
-- 已到期记录使用现已释放的地块，保证"同一地块同一年度只有一人"仍成立
-- ---------------------------------------------------------------------
INSERT INTO `adoption` (`id`,`adopt_no`,`package_id`,`user_id`,`plot_ids`,`start_date`,`end_date`,`status`,`amount`,`pay_time`,`certificate_no`,`create_time`,`update_time`,`deleted`) VALUES
(1,'AD202511290001',2,5,'TC-A-007,TC-A-008,TC-A-009',DATE_SUB(CURDATE(), INTERVAL 338 DAY),DATE_ADD(CURDATE(), INTERVAL 27 DAY),1,3880.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 338 DAY), INTERVAL 11 HOUR),'TSC-2025-001',DATE_SUB(CURDATE(), INTERVAL 338 DAY),DATE_SUB(CURDATE(), INTERVAL 338 DAY),0),
(2,'AD202511220002',1,6,'TC-A-001',DATE_SUB(CURDATE(), INTERVAL 345 DAY),DATE_ADD(CURDATE(), INTERVAL 20 DAY),1,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 345 DAY), INTERVAL 11 HOUR),'TSC-2025-002',DATE_SUB(CURDATE(), INTERVAL 345 DAY),DATE_SUB(CURDATE(), INTERVAL 345 DAY),0),
(3,'AD202604080003',3,7,'TC-B-010,TC-B-011,TC-B-012,TC-B-013,TC-B-014',DATE_SUB(CURDATE(), INTERVAL 208 DAY),DATE_ADD(CURDATE(), INTERVAL 157 DAY),1,6600.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 208 DAY), INTERVAL 11 HOUR),'TSC-2026-003',DATE_SUB(CURDATE(), INTERVAL 208 DAY),DATE_SUB(CURDATE(), INTERVAL 208 DAY),0),
(4,'AD202604260004',1,8,'TC-A-002',DATE_SUB(CURDATE(), INTERVAL 190 DAY),DATE_ADD(CURDATE(), INTERVAL 175 DAY),1,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 190 DAY), INTERVAL 11 HOUR),'TSC-2026-004',DATE_SUB(CURDATE(), INTERVAL 190 DAY),DATE_SUB(CURDATE(), INTERVAL 190 DAY),0),
(5,'AD202605100005',2,9,'TC-B-001,TC-B-002,TC-B-003',DATE_SUB(CURDATE(), INTERVAL 176 DAY),DATE_ADD(CURDATE(), INTERVAL 189 DAY),1,3880.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 176 DAY), INTERVAL 11 HOUR),'TSC-2026-005',DATE_SUB(CURDATE(), INTERVAL 176 DAY),DATE_SUB(CURDATE(), INTERVAL 176 DAY),0),
(6,'AD202605260006',1,10,'TC-A-003',DATE_SUB(CURDATE(), INTERVAL 160 DAY),DATE_ADD(CURDATE(), INTERVAL 205 DAY),1,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 160 DAY), INTERVAL 11 HOUR),'TSC-2026-006',DATE_SUB(CURDATE(), INTERVAL 160 DAY),DATE_SUB(CURDATE(), INTERVAL 160 DAY),0),
(7,'AD202606070007',2,11,'TC-B-004,TC-B-005,TC-B-006',DATE_SUB(CURDATE(), INTERVAL 148 DAY),DATE_ADD(CURDATE(), INTERVAL 217 DAY),1,3880.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 148 DAY), INTERVAL 11 HOUR),'TSC-2026-007',DATE_SUB(CURDATE(), INTERVAL 148 DAY),DATE_SUB(CURDATE(), INTERVAL 148 DAY),0),
(8,'AD202606150008',4,12,'TC-C-006,TC-C-007,TC-C-008,TC-C-009,TC-C-010,TC-C-011',DATE_SUB(CURDATE(), INTERVAL 140 DAY),DATE_ADD(CURDATE(), INTERVAL 225 DAY),1,28800.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 140 DAY), INTERVAL 11 HOUR),'TSC-2026-008',DATE_SUB(CURDATE(), INTERVAL 140 DAY),DATE_SUB(CURDATE(), INTERVAL 140 DAY),0),
(9,'AD202607050009',1,5,'TC-A-004',DATE_SUB(CURDATE(), INTERVAL 120 DAY),DATE_ADD(CURDATE(), INTERVAL 245 DAY),1,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 120 DAY), INTERVAL 11 HOUR),'TSC-2026-009',DATE_SUB(CURDATE(), INTERVAL 120 DAY),DATE_SUB(CURDATE(), INTERVAL 120 DAY),0),
(10,'AD202607300010',2,6,'TC-B-007,TC-B-008,TC-B-009',DATE_SUB(CURDATE(), INTERVAL 95 DAY),DATE_ADD(CURDATE(), INTERVAL 270 DAY),1,3880.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 95 DAY), INTERVAL 11 HOUR),'TSC-2026-010',DATE_SUB(CURDATE(), INTERVAL 95 DAY),DATE_SUB(CURDATE(), INTERVAL 95 DAY),0),
(11,'AD202608240011',3,7,'TC-C-001,TC-C-002,TC-C-003,TC-C-004,TC-C-005',DATE_SUB(CURDATE(), INTERVAL 70 DAY),DATE_ADD(CURDATE(), INTERVAL 295 DAY),1,6600.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 70 DAY), INTERVAL 11 HOUR),'TSC-2026-011',DATE_SUB(CURDATE(), INTERVAL 70 DAY),DATE_SUB(CURDATE(), INTERVAL 70 DAY),0),
(12,'AD202609170012',1,9,'TC-A-005',DATE_SUB(CURDATE(), INTERVAL 46 DAY),DATE_ADD(CURDATE(), INTERVAL 319 DAY),1,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 46 DAY), INTERVAL 11 HOUR),'TSC-2026-012',DATE_SUB(CURDATE(), INTERVAL 46 DAY),DATE_SUB(CURDATE(), INTERVAL 46 DAY),0),
(13,'AD202610080013',1,10,'TC-A-006',DATE_SUB(CURDATE(), INTERVAL 25 DAY),DATE_ADD(CURDATE(), INTERVAL 340 DAY),1,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 25 DAY), INTERVAL 11 HOUR),'TSC-2026-013',DATE_SUB(CURDATE(), INTERVAL 25 DAY),DATE_SUB(CURDATE(), INTERVAL 25 DAY),0),
(14,'AD202610210014',1,11,'TC-A-010',DATE_SUB(CURDATE(), INTERVAL 12 DAY),DATE_ADD(CURDATE(), INTERVAL 353 DAY),1,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 12 DAY), INTERVAL 11 HOUR),'TSC-2026-014',DATE_SUB(CURDATE(), INTERVAL 12 DAY),DATE_SUB(CURDATE(), INTERVAL 12 DAY),0),
(15,'AD202509280015',1,8,'TC-A-010',DATE_SUB(CURDATE(), INTERVAL 400 DAY),DATE_SUB(CURDATE(), INTERVAL 35 DAY),2,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 400 DAY), INTERVAL 11 HOUR),'TSC-2025-015',DATE_SUB(CURDATE(), INTERVAL 400 DAY),DATE_SUB(CURDATE(), INTERVAL 400 DAY),0),
(16,'AD202509080016',2,9,'TC-A-011,TC-B-015,TC-B-016',DATE_SUB(CURDATE(), INTERVAL 420 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),2,3880.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 420 DAY), INTERVAL 11 HOUR),'TSC-2025-016',DATE_SUB(CURDATE(), INTERVAL 420 DAY),DATE_SUB(CURDATE(), INTERVAL 420 DAY),0),
(17,'AD202510180017',1,10,'TC-C-012',DATE_SUB(CURDATE(), INTERVAL 380 DAY),DATE_SUB(CURDATE(), INTERVAL 15 DAY),2,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 380 DAY), INTERVAL 11 HOUR),'TSC-2025-017',DATE_SUB(CURDATE(), INTERVAL 380 DAY),DATE_SUB(CURDATE(), INTERVAL 380 DAY),0),
(18,'AD202506200018',3,12,'TC-A-010,TC-A-011,TC-B-015,TC-B-016,TC-C-012',DATE_SUB(CURDATE(), INTERVAL 500 DAY),DATE_SUB(CURDATE(), INTERVAL 140 DAY),2,6600.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 500 DAY), INTERVAL 11 HOUR),'TSC-2025-018',DATE_SUB(CURDATE(), INTERVAL 500 DAY),DATE_SUB(CURDATE(), INTERVAL 500 DAY),0),
(19,'AD202511070019',1,6,'TC-B-016',DATE_SUB(CURDATE(), INTERVAL 360 DAY),DATE_SUB(CURDATE(), INTERVAL 10 DAY),2,1280.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 360 DAY), INTERVAL 11 HOUR),'TSC-2025-019',DATE_SUB(CURDATE(), INTERVAL 360 DAY),DATE_SUB(CURDATE(), INTERVAL 360 DAY),0),
(20,'AD202508090020',2,7,'TC-C-012,TC-A-010,TC-A-011',DATE_SUB(CURDATE(), INTERVAL 450 DAY),DATE_SUB(CURDATE(), INTERVAL 90 DAY),2,3880.00,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 450 DAY), INTERVAL 11 HOUR),'TSC-2025-020',DATE_SUB(CURDATE(), INTERVAL 450 DAY),DATE_SUB(CURDATE(), INTERVAL 450 DAY),0);


-- ---------------------------------------------------------------------
-- 初始数据：农事记录（每块已认养地块 1-4 条，覆盖施肥/修剪/采摘/制茶四类节点）
-- 图片 6 张循环，log_date 用相对日期，导库当天即呈现"本月有记录"的状态
-- ---------------------------------------------------------------------
INSERT INTO `farm_log` (`id`,`plot_id`,`stage`,`content`,`images`,`log_date`,`operator_id`,`create_time`,`update_time`,`deleted`) VALUES
(1,1,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 30 DAY),2,DATE_SUB(CURDATE(), INTERVAL 30 DAY),DATE_SUB(CURDATE(), INTERVAL 30 DAY),0),
(2,2,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',CURDATE(),2,CURDATE(),CURDATE(),0),
(3,2,4,'揉捻 25 分钟，条索成条后解块','/uploads/seed/farm/04.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(4,2,1,'秋季基肥，配合秸秆覆盖保墒','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),2,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(5,3,4,'摊青 6 小时，手工杀青，锅温 180 度','/uploads/seed/farm/06.jpg',CURDATE(),2,CURDATE(),CURDATE(),0),
(6,3,1,'追施有机肥，沿滴水线开沟 12cm','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(7,3,2,'清理下枝与病虫枝，通风透光','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),2,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(8,3,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),2,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(9,4,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',CURDATE(),2,CURDATE(),CURDATE(),0),
(10,4,2,'轻修剪 3cm，保持采摘面平整','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(11,4,3,'雨前最后一采，采后即送制茶间','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),2,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(12,5,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',CURDATE(),2,CURDATE(),CURDATE(),0),
(13,5,3,'手工采摘，只取一芽一叶，篓内不压实','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(14,5,4,'炭火烘焙两道，足干后摊凉装箱','/uploads/seed/farm/06.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),2,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(15,5,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),2,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(16,6,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',CURDATE(),2,CURDATE(),CURDATE(),0),
(17,6,4,'揉捻 25 分钟，条索成条后解块','/uploads/seed/farm/06.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(18,6,1,'秋季基肥，配合秸秆覆盖保墒','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),2,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(19,7,4,'摊青 6 小时，手工杀青，锅温 180 度','/uploads/seed/farm/05.jpg',CURDATE(),2,CURDATE(),CURDATE(),0),
(20,7,1,'追施有机肥，沿滴水线开沟 12cm','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(21,7,2,'清理下枝与病虫枝，通风透光','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),2,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(22,7,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),2,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(23,8,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',CURDATE(),2,CURDATE(),CURDATE(),0),
(24,8,2,'轻修剪 3cm，保持采摘面平整','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(25,8,3,'雨前最后一采，采后即送制茶间','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),2,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(26,9,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',CURDATE(),2,CURDATE(),CURDATE(),0),
(27,9,3,'手工采摘，只取一芽一叶，篓内不压实','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(28,9,4,'炭火烘焙两道，足干后摊凉装箱','/uploads/seed/farm/05.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),2,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(29,9,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),2,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(30,10,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',CURDATE(),2,CURDATE(),CURDATE(),0),
(31,10,4,'揉捻 25 分钟，条索成条后解块','/uploads/seed/farm/05.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(32,10,1,'秋季基肥，配合秸秆覆盖保墒','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),2,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(33,13,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(34,13,3,'手工采摘，只取一芽一叶，篓内不压实','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(35,13,4,'炭火烘焙两道，足干后摊凉装箱','/uploads/seed/farm/06.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(36,13,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),3,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(37,14,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(38,14,4,'揉捻 25 分钟，条索成条后解块','/uploads/seed/farm/06.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(39,14,1,'秋季基肥，配合秸秆覆盖保墒','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(40,15,4,'摊青 6 小时，手工杀青，锅温 180 度','/uploads/seed/farm/05.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(41,15,1,'追施有机肥，沿滴水线开沟 12cm','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(42,15,2,'清理下枝与病虫枝，通风透光','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(43,15,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),3,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(44,16,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(45,16,2,'轻修剪 3cm，保持采摘面平整','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(46,16,3,'雨前最后一采，采后即送制茶间','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(47,17,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 30 DAY),3,DATE_SUB(CURDATE(), INTERVAL 30 DAY),DATE_SUB(CURDATE(), INTERVAL 30 DAY),0),
(48,18,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(49,18,4,'揉捻 25 分钟，条索成条后解块','/uploads/seed/farm/05.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(50,18,1,'秋季基肥，配合秸秆覆盖保墒','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(51,19,4,'摊青 6 小时，手工杀青，锅温 180 度','/uploads/seed/farm/04.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(52,19,1,'追施有机肥，沿滴水线开沟 12cm','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(53,19,2,'清理下枝与病虫枝，通风透光','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(54,19,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),3,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(55,20,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(56,20,2,'轻修剪 3cm，保持采摘面平整','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(57,20,3,'雨前最后一采，采后即送制茶间','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(58,21,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(59,21,3,'手工采摘，只取一芽一叶，篓内不压实','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(60,21,4,'炭火烘焙两道，足干后摊凉装箱','/uploads/seed/farm/04.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(61,21,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),3,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(62,22,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(63,22,4,'揉捻 25 分钟，条索成条后解块','/uploads/seed/farm/04.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(64,22,1,'秋季基肥，配合秸秆覆盖保墒','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(65,23,4,'摊青 6 小时，手工杀青，锅温 180 度','/uploads/seed/farm/06.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(66,23,1,'追施有机肥，沿滴水线开沟 12cm','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(67,23,2,'清理下枝与病虫枝，通风透光','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(68,23,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),3,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(69,24,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(70,24,2,'轻修剪 3cm，保持采摘面平整','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(71,24,3,'雨前最后一采，采后即送制茶间','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(72,25,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(73,25,3,'手工采摘，只取一芽一叶，篓内不压实','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(74,25,4,'炭火烘焙两道，足干后摊凉装箱','/uploads/seed/farm/06.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(75,25,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),3,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(76,26,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',CURDATE(),3,CURDATE(),CURDATE(),0),
(77,26,4,'揉捻 25 分钟，条索成条后解块','/uploads/seed/farm/06.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),3,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(78,26,1,'秋季基肥，配合秸秆覆盖保墒','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),3,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(79,29,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(80,29,3,'手工采摘，只取一芽一叶，篓内不压实','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(81,29,4,'炭火烘焙两道，足干后摊凉装箱','/uploads/seed/farm/04.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(82,29,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),4,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(83,30,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 30 DAY),4,DATE_SUB(CURDATE(), INTERVAL 30 DAY),DATE_SUB(CURDATE(), INTERVAL 30 DAY),0),
(84,31,4,'摊青 6 小时，手工杀青，锅温 180 度','/uploads/seed/farm/04.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(85,31,1,'追施有机肥，沿滴水线开沟 12cm','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(86,31,2,'清理下枝与病虫枝，通风透光','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(87,31,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),4,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(88,32,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(89,32,2,'轻修剪 3cm，保持采摘面平整','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(90,32,3,'雨前最后一采，采后即送制茶间','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(91,33,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(92,33,3,'手工采摘，只取一芽一叶，篓内不压实','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(93,33,4,'炭火烘焙两道，足干后摊凉装箱','/uploads/seed/farm/04.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(94,33,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),4,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(95,34,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(96,34,4,'揉捻 25 分钟，条索成条后解块','/uploads/seed/farm/04.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(97,34,1,'秋季基肥，配合秸秆覆盖保墒','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(98,35,4,'摊青 6 小时，手工杀青，锅温 180 度','/uploads/seed/farm/06.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(99,35,1,'追施有机肥，沿滴水线开沟 12cm','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(100,35,2,'清理下枝与病虫枝，通风透光','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(101,35,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),4,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(102,36,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(103,36,2,'轻修剪 3cm，保持采摘面平整','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(104,36,3,'雨前最后一采，采后即送制茶间','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(105,37,2,'秋剪完成，剪去蓬面徒长枝，留养秋梢','/uploads/seed/farm/03.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(106,37,3,'手工采摘，只取一芽一叶，篓内不压实','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(107,37,4,'炭火烘焙两道，足干后摊凉装箱','/uploads/seed/farm/06.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(108,37,1,'沟施菜籽饼肥，每株 200g，覆土后浇透','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),4,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0),
(109,38,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(110,38,4,'揉捻 25 分钟，条索成条后解块','/uploads/seed/farm/06.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(111,38,1,'秋季基肥，配合秸秆覆盖保墒','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(112,39,4,'摊青 6 小时，手工杀青，锅温 180 度','/uploads/seed/farm/05.jpg',CURDATE(),4,CURDATE(),CURDATE(),0),
(113,39,1,'追施有机肥，沿滴水线开沟 12cm','/uploads/seed/farm/02.jpg',DATE_SUB(CURDATE(), INTERVAL 1 DAY),4,DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(114,39,2,'清理下枝与病虫枝，通风透光','/uploads/seed/farm/03.jpg',DATE_SUB(CURDATE(), INTERVAL 26 DAY),4,DATE_SUB(CURDATE(), INTERVAL 26 DAY),DATE_SUB(CURDATE(), INTERVAL 26 DAY),0),
(115,39,3,'一芽一叶开采，露水干后上山，今日采 12 斤','/uploads/seed/farm/01.jpg',DATE_SUB(CURDATE(), INTERVAL 55 DAY),4,DATE_SUB(CURDATE(), INTERVAL 55 DAY),DATE_SUB(CURDATE(), INTERVAL 55 DAY),0);


-- ---------------------------------------------------------------------
-- 初始数据：茶叶寄送（每条生效认养 2 季：明前已签收、雨前已寄或待寄）
-- ---------------------------------------------------------------------
INSERT INTO `delivery` (`id`,`adoption_id`,`season`,`weight`,`tracking_no`,`express_company`,`address`,`send_time`,`status`,`create_time`,`update_time`,`deleted`) VALUES
(1,1,'明前',3.00,'SF1000000000037','顺丰速运','浙江省杭州市西湖区龙井路 19 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 308 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 338 DAY),DATE_SUB(CURDATE(), INTERVAL 338 DAY),0),
(2,1,'雨前',3.00,'YT2000000000053','圆通速递','浙江省杭州市西湖区龙井路 19 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 278 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 338 DAY),DATE_SUB(CURDATE(), INTERVAL 338 DAY),0),
(3,2,'明前',1.00,'SF1000000000074','顺丰速运','浙江省杭州市西湖区龙井路 20 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 315 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 345 DAY),DATE_SUB(CURDATE(), INTERVAL 345 DAY),0),
(4,2,'雨前',1.00,'YT2000000000106','圆通速递','浙江省杭州市西湖区龙井路 20 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 285 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 345 DAY),DATE_SUB(CURDATE(), INTERVAL 345 DAY),0),
(5,3,'明前',6.00,'SF1000000000111','顺丰速运','浙江省杭州市西湖区龙井路 21 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 178 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 208 DAY),DATE_SUB(CURDATE(), INTERVAL 208 DAY),0),
(6,3,'雨前',6.00,NULL,NULL,NULL,NULL,0,DATE_SUB(CURDATE(), INTERVAL 208 DAY),DATE_SUB(CURDATE(), INTERVAL 208 DAY),0),
(7,4,'明前',1.00,'SF1000000000148','顺丰速运','浙江省杭州市西湖区龙井路 22 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 160 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 190 DAY),DATE_SUB(CURDATE(), INTERVAL 190 DAY),0),
(8,4,'雨前',1.00,'YT2000000000212','圆通速递','浙江省杭州市西湖区龙井路 22 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 130 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 190 DAY),DATE_SUB(CURDATE(), INTERVAL 190 DAY),0),
(9,5,'明前',3.00,'SF1000000000185','顺丰速运','浙江省杭州市西湖区龙井路 23 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 146 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 176 DAY),DATE_SUB(CURDATE(), INTERVAL 176 DAY),0),
(10,5,'雨前',3.00,'YT2000000000265','圆通速递','浙江省杭州市西湖区龙井路 23 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 116 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 176 DAY),DATE_SUB(CURDATE(), INTERVAL 176 DAY),0),
(11,6,'明前',1.00,'SF1000000000222','顺丰速运','浙江省杭州市西湖区龙井路 24 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 130 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 160 DAY),DATE_SUB(CURDATE(), INTERVAL 160 DAY),0),
(12,6,'雨前',1.00,NULL,NULL,NULL,NULL,0,DATE_SUB(CURDATE(), INTERVAL 160 DAY),DATE_SUB(CURDATE(), INTERVAL 160 DAY),0),
(13,7,'明前',3.00,'SF1000000000259','顺丰速运','浙江省杭州市西湖区龙井路 25 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 118 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 148 DAY),DATE_SUB(CURDATE(), INTERVAL 148 DAY),0),
(14,7,'雨前',3.00,'YT2000000000371','圆通速递','浙江省杭州市西湖区龙井路 25 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 88 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 148 DAY),DATE_SUB(CURDATE(), INTERVAL 148 DAY),0),
(15,8,'明前',15.00,'SF1000000000296','顺丰速运','浙江省杭州市西湖区龙井路 26 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 110 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 140 DAY),DATE_SUB(CURDATE(), INTERVAL 140 DAY),0),
(16,8,'雨前',15.00,'YT2000000000424','圆通速递','浙江省杭州市西湖区龙井路 26 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 80 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 140 DAY),DATE_SUB(CURDATE(), INTERVAL 140 DAY),0),
(17,9,'明前',1.00,'SF1000000000333','顺丰速运','浙江省杭州市西湖区龙井路 27 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 90 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 120 DAY),DATE_SUB(CURDATE(), INTERVAL 120 DAY),0),
(18,9,'雨前',1.00,NULL,NULL,NULL,NULL,0,DATE_SUB(CURDATE(), INTERVAL 120 DAY),DATE_SUB(CURDATE(), INTERVAL 120 DAY),0),
(19,10,'明前',3.00,'SF1000000000370','顺丰速运','浙江省杭州市西湖区龙井路 28 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 65 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 95 DAY),DATE_SUB(CURDATE(), INTERVAL 95 DAY),0),
(20,10,'雨前',3.00,'YT2000000000530','圆通速递','浙江省杭州市西湖区龙井路 28 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 35 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 95 DAY),DATE_SUB(CURDATE(), INTERVAL 95 DAY),0),
(21,11,'明前',6.00,'SF1000000000407','顺丰速运','浙江省杭州市西湖区龙井路 29 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 40 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 70 DAY),DATE_SUB(CURDATE(), INTERVAL 70 DAY),0),
(22,11,'雨前',6.00,'YT2000000000583','圆通速递','浙江省杭州市西湖区龙井路 29 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 10 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 70 DAY),DATE_SUB(CURDATE(), INTERVAL 70 DAY),0),
(23,12,'明前',1.00,'SF1000000000444','顺丰速运','浙江省杭州市西湖区龙井路 30 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 16 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 46 DAY),DATE_SUB(CURDATE(), INTERVAL 46 DAY),0),
(24,12,'雨前',1.00,NULL,NULL,NULL,NULL,0,DATE_SUB(CURDATE(), INTERVAL 46 DAY),DATE_SUB(CURDATE(), INTERVAL 46 DAY),0),
(25,13,'明前',1.00,'SF1000000000481','顺丰速运','浙江省杭州市西湖区龙井路 31 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL -5 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 25 DAY),DATE_SUB(CURDATE(), INTERVAL 25 DAY),0),
(26,13,'雨前',1.00,'YT2000000000689','圆通速递','浙江省杭州市西湖区龙井路 31 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 1 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 25 DAY),DATE_SUB(CURDATE(), INTERVAL 25 DAY),0),
(27,14,'明前',1.00,'SF1000000000518','顺丰速运','浙江省杭州市西湖区龙井路 32 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL -18 DAY), INTERVAL 14 HOUR),2,DATE_SUB(CURDATE(), INTERVAL 12 DAY),DATE_SUB(CURDATE(), INTERVAL 12 DAY),0),
(28,14,'雨前',1.00,'YT2000000000742','圆通速递','浙江省杭州市西湖区龙井路 32 号',DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 1 DAY), INTERVAL 15 HOUR),1,DATE_SUB(CURDATE(), INTERVAL 12 DAY),DATE_SUB(CURDATE(), INTERVAL 12 DAY),0);


-- ---------------------------------------------------------------------
-- 初始数据：体验课程 6 门（5 门开放，1 门秋茶未到季停售）
-- ---------------------------------------------------------------------
INSERT INTO `tea_course` (`id`,`course_no`,`name`,`season`,`duration`,`price`,`capacity`,`cover`,`intro`,`highlights`,`status`,`create_time`,`update_time`,`deleted`) VALUES
(1,'TCR-2026-001','明前采茶半日','明前',180,168.00,20,'/uploads/seed/course/01.jpg','天亮上山，跟着茶农学一芽一叶的采法，中午前把鲜叶送到制茶间。','含采茶工具与竹篓、鲜叶可带走 0.5 斤、茶农现场讲解',1,DATE_SUB(NOW(), INTERVAL 200 DAY),DATE_SUB(NOW(), INTERVAL 200 DAY),0),
(2,'TCR-2026-002','手工炒青体验','明前',240,228.00,12,'/uploads/seed/course/02.jpg','在柴火灶前守着铁锅，亲手把鲜叶炒成能喝的茶，成品装罐带走。','含 2 小时炒制指导、成品 100g 装罐、制茶间参观',1,DATE_SUB(NOW(), INTERVAL 198 DAY),DATE_SUB(NOW(), INTERVAL 198 DAY),0),
(3,'TCR-2026-003','茶园夜话 · 品鉴','雨前',120,128.00,20,'/uploads/seed/course/03.jpg','天黑后在茶室点灯，对比明前与雨前的香气差别，配四款茶点。','含 6 款茶样品鉴、茶点、茶席讲解',1,DATE_SUB(NOW(), INTERVAL 190 DAY),DATE_SUB(NOW(), INTERVAL 190 DAY),0),
(4,'TCR-2026-004','亲子采茶小课','雨前',150,198.00,16,'/uploads/seed/course/04.jpg','给 6-12 岁孩子准备的采茶课，采完用鲜叶做一枚茶香书签。','含儿童采茶工具、茶香书签材料、家长陪同 1 人免费',1,DATE_SUB(NOW(), INTERVAL 180 DAY),DATE_SUB(NOW(), INTERVAL 180 DAY),0),
(5,'TCR-2026-005','制茶全流程一日','谷雨',360,328.00,8,'/uploads/seed/course/05.jpg','从采摘、摊青、杀青、揉捻到烘干跟满一整天，中午在茶农家吃饭。','含全天工序实操、农家午饭、成品 250g',1,DATE_SUB(NOW(), INTERVAL 170 DAY),DATE_SUB(NOW(), INTERVAL 170 DAY),0),
(6,'TCR-2026-006','秋茶采摘半日','秋茶',180,148.00,20,'/uploads/seed/course/01.jpg','秋茶季开放，采一芽二叶，适合想来山里走走的人。','含采茶工具、鲜叶 0.5 斤',0,DATE_SUB(NOW(), INTERVAL 150 DAY),DATE_SUB(NOW(), INTERVAL 40 DAY),0);


-- ---------------------------------------------------------------------
-- 初始数据：体验预约 23 条（12 条待核销 / 9 条已核销 / 2 条已取消）
-- 到园日期用相对日期，导库当天"待核销"队列就有数据
-- ---------------------------------------------------------------------
INSERT INTO `tea_booking` (`id`,`booking_no`,`course_id`,`user_id`,`visit_date`,`people_count`,`deposit`,`contact_name`,`contact_phone`,`status`,`verify_time`,`remark`,`create_time`,`update_time`,`deleted`) VALUES
(1,'BK20261102001',1,5,DATE_ADD(CURDATE(), INTERVAL 1 DAY),1,50.40,'许知野','13900000001',0,NULL,'第一次来，希望安排靠路边的位置',DATE_SUB(CURDATE(), INTERVAL 3 DAY),DATE_SUB(CURDATE(), INTERVAL 3 DAY),0),
(2,'BK20261102002',2,6,DATE_ADD(CURDATE(), INTERVAL 2 DAY),2,136.80,'沈曼','13900000002',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 4 DAY),DATE_SUB(CURDATE(), INTERVAL 4 DAY),0),
(3,'BK20261102003',3,7,DATE_ADD(CURDATE(), INTERVAL 3 DAY),3,115.20,'陆青禾','13900000003',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 5 DAY),DATE_SUB(CURDATE(), INTERVAL 5 DAY),0),
(4,'BK20261102004',4,8,DATE_ADD(CURDATE(), INTERVAL 4 DAY),4,237.60,'顾行舟','13900000004',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 6 DAY),DATE_SUB(CURDATE(), INTERVAL 6 DAY),0),
(5,'BK20261102005',5,9,DATE_ADD(CURDATE(), INTERVAL 5 DAY),1,98.40,'苏晚','13900000005',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 7 DAY),DATE_SUB(CURDATE(), INTERVAL 7 DAY),0),
(6,'BK20261102006',1,10,DATE_ADD(CURDATE(), INTERVAL 6 DAY),2,100.80,'程屿','13900000006',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 8 DAY),DATE_SUB(CURDATE(), INTERVAL 8 DAY),0),
(7,'BK20261102007',2,11,DATE_ADD(CURDATE(), INTERVAL 7 DAY),3,205.20,'白露','13900000007',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 9 DAY),DATE_SUB(CURDATE(), INTERVAL 9 DAY),0),
(8,'BK20261102008',3,12,DATE_ADD(CURDATE(), INTERVAL 8 DAY),4,153.60,'云栖书院','13900000008',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 10 DAY),DATE_SUB(CURDATE(), INTERVAL 10 DAY),0),
(9,'BK20261102009',4,5,DATE_ADD(CURDATE(), INTERVAL 9 DAY),1,59.40,'许知野','13900000001',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 11 DAY),DATE_SUB(CURDATE(), INTERVAL 11 DAY),0),
(10,'BK20261102010',5,6,DATE_ADD(CURDATE(), INTERVAL 1 DAY),2,196.80,'沈曼','13900000002',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 12 DAY),DATE_SUB(CURDATE(), INTERVAL 12 DAY),0),
(11,'BK20261102011',1,7,DATE_ADD(CURDATE(), INTERVAL 2 DAY),3,151.20,'陆青禾','13900000003',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 13 DAY),DATE_SUB(CURDATE(), INTERVAL 13 DAY),0),
(12,'BK20261102012',2,8,DATE_ADD(CURDATE(), INTERVAL 3 DAY),4,273.60,'顾行舟','13900000004',0,NULL,NULL,DATE_SUB(CURDATE(), INTERVAL 14 DAY),DATE_SUB(CURDATE(), INTERVAL 14 DAY),0),
(13,'BK20261031021',1,5,DATE_SUB(CURDATE(), INTERVAL 2 DAY),1,50.40,'许知野','13900000001',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 2 DAY), INTERVAL 9 HOUR),NULL,DATE_SUB(CURDATE(), INTERVAL 5 DAY),DATE_SUB(CURDATE(), INTERVAL 5 DAY),0),
(14,'BK20261027022',2,6,DATE_SUB(CURDATE(), INTERVAL 6 DAY),2,136.80,'沈曼','13900000002',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 6 DAY), INTERVAL 9 HOUR),NULL,DATE_SUB(CURDATE(), INTERVAL 9 DAY),DATE_SUB(CURDATE(), INTERVAL 9 DAY),0),
(15,'BK20261023023',3,7,DATE_SUB(CURDATE(), INTERVAL 10 DAY),3,115.20,'陆青禾','13900000003',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 10 DAY), INTERVAL 9 HOUR),NULL,DATE_SUB(CURDATE(), INTERVAL 13 DAY),DATE_SUB(CURDATE(), INTERVAL 13 DAY),0),
(16,'BK20261019024',4,8,DATE_SUB(CURDATE(), INTERVAL 14 DAY),1,59.40,'顾行舟','13900000004',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 14 DAY), INTERVAL 9 HOUR),NULL,DATE_SUB(CURDATE(), INTERVAL 17 DAY),DATE_SUB(CURDATE(), INTERVAL 17 DAY),0),
(17,'BK20261015025',5,9,DATE_SUB(CURDATE(), INTERVAL 18 DAY),2,196.80,'苏晚','13900000005',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 18 DAY), INTERVAL 9 HOUR),NULL,DATE_SUB(CURDATE(), INTERVAL 21 DAY),DATE_SUB(CURDATE(), INTERVAL 21 DAY),0),
(18,'BK20261011026',1,10,DATE_SUB(CURDATE(), INTERVAL 22 DAY),3,151.20,'程屿','13900000006',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 22 DAY), INTERVAL 9 HOUR),NULL,DATE_SUB(CURDATE(), INTERVAL 25 DAY),DATE_SUB(CURDATE(), INTERVAL 25 DAY),0),
(19,'BK20261007027',2,11,DATE_SUB(CURDATE(), INTERVAL 26 DAY),1,68.40,'白露','13900000007',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 26 DAY), INTERVAL 9 HOUR),NULL,DATE_SUB(CURDATE(), INTERVAL 29 DAY),DATE_SUB(CURDATE(), INTERVAL 29 DAY),0),
(20,'BK20261003028',3,12,DATE_SUB(CURDATE(), INTERVAL 30 DAY),2,76.80,'云栖书院','13900000008',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 30 DAY), INTERVAL 9 HOUR),NULL,DATE_SUB(CURDATE(), INTERVAL 33 DAY),DATE_SUB(CURDATE(), INTERVAL 33 DAY),0),
(21,'BK20260929029',4,5,DATE_SUB(CURDATE(), INTERVAL 34 DAY),3,178.20,'许知野','13900000001',1,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 34 DAY), INTERVAL 9 HOUR),NULL,DATE_SUB(CURDATE(), INTERVAL 37 DAY),DATE_SUB(CURDATE(), INTERVAL 37 DAY),0),
(22,'BK20261102041',2,5,DATE_ADD(CURDATE(), INTERVAL 5 DAY),2,136.80,'许知野','13900000001',2,NULL,'行程有变，改约下周',DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),0),
(23,'BK20261102042',2,6,DATE_ADD(CURDATE(), INTERVAL 8 DAY),2,136.80,'沈曼','13900000002',2,NULL,'行程有变，改约下周',DATE_SUB(CURDATE(), INTERVAL 2 DAY),DATE_SUB(CURDATE(), INTERVAL 2 DAY),0);


-- ---------------------------------------------------------------------
-- 初始数据：公告 6 条（5 条已发布，1 条草稿）
-- ---------------------------------------------------------------------
INSERT INTO `sys_notice` (`id`,`title`,`content`,`target_role`,`publish_status`,`publish_at`,`create_by`,`create_time`) VALUES
(1,'2026 明前批次已开始寄送','明前批次于 3 月 28 日起分批寄出，顺丰冷链。可在「我的认养 - 寄送记录」查看单号。若地址有变更，请提前 3 天在个人中心修改。',NULL,1,DATE_SUB(NOW(), INTERVAL 26 DAY),1,DATE_SUB(NOW(), INTERVAL 27 DAY)),
(2,'茶园进入秋剪期，到园体验请提前预约','10 月下旬起茶园进行秋剪与施基肥，部分地块暂停开放。到园采茶请至少提前 1 天预约，我们会按地块轮换安排。','adopter',1,DATE_SUB(NOW(), INTERVAL 18 DAY),1,DATE_SUB(NOW(), INTERVAL 19 DAY)),
(3,'农事记录上传规范（茶农必读）','每块地每月至少 2 条记录，覆盖施肥、修剪、采摘、制茶四类节点；照片需现场拍摄，能看清地块与作业内容；缺记录的在地块会在工作台标红。','farmer',1,DATE_SUB(NOW(), INTERVAL 40 DAY),1,DATE_SUB(NOW(), INTERVAL 41 DAY)),
(4,'认养到期续费规则说明','认养到期前 30 天系统推送续费提醒，原地块优先保留 15 天；逾期未续费的地块将释放给其他客户。',NULL,1,DATE_SUB(NOW(), INTERVAL 62 DAY),1,DATE_SUB(NOW(), INTERVAL 63 DAY)),
(5,'雨季山路提醒','连续降雨导致西岭老丛片区山路湿滑，前往 C 区请穿防滑鞋，儿童需家长全程陪同。','adopter',1,DATE_SUB(NOW(), INTERVAL 95 DAY),1,DATE_SUB(NOW(), INTERVAL 96 DAY)),
(6,'2027 年春茶认养预售方案（草稿）','拟于 12 月开放 2027 年春茶认养预售，价格体系与地块分配方案待定，暂不对外发布。',NULL,0,NULL,1,DATE_SUB(NOW(), INTERVAL 4 DAY));


-- ---------------------------------------------------------------------
-- 初始数据：操作日志（AOP 记录的示例，覆盖各模块写操作）
-- ---------------------------------------------------------------------
INSERT INTO `sys_operation_log` (`id`,`operator_id`,`operator_name`,`module`,`action`,`request_uri`,`request_method`,`params`,`ip`,`cost_ms`,`create_time`) VALUES
(1,1,'陈茶生','运营看板','查看运营数据','/api/stat/dashboard','GET','[{}]','127.0.0.1',42,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 0 DAY), INTERVAL 11 HOUR)),
(2,1,'陈茶生','地块管理','新增地块','/api/plot','POST','[{}]','127.0.0.1',118,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 3 DAY), INTERVAL 12 HOUR)),
(3,1,'陈茶生','认养套餐','修改套餐','/api/package/2','PUT','[{}]','127.0.0.1',96,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 5 DAY), INTERVAL 13 HOUR)),
(4,1,'陈茶生','寄送管理','回填快递单号','/api/delivery/3/ship','PUT','[{}]','127.0.0.1',87,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 7 DAY), INTERVAL 14 HOUR)),
(5,1,'陈茶生','角色管理','分配菜单','/api/role/2/menus','PUT','[{}]','127.0.0.1',134,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 9 DAY), INTERVAL 15 HOUR)),
(6,1,'陈茶生','体验课程','课程上下架','/api/course/6/status','PUT','[{}]','127.0.0.1',51,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 11 DAY), INTERVAL 16 HOUR)),
(7,2,'周阿福','农事记录','上传农事记录','/api/farm-log','POST','[{}]','127.0.0.1',210,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 1 DAY), INTERVAL 17 HOUR)),
(8,1,'陈茶生','账号管理','重置密码','/api/user/9/reset-password','PUT','[{}]','127.0.0.1',64,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 13 DAY), INTERVAL 10 HOUR)),
(9,1,'陈茶生','预约核销','到园核销','/api/booking/BK202611010001/verify','POST','[{}]','127.0.0.1',73,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 2 DAY), INTERVAL 11 HOUR)),
(10,3,'吴小满','农事记录','上传农事记录','/api/farm-log','POST','[{}]','127.0.0.1',188,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 4 DAY), INTERVAL 12 HOUR)),
(11,1,'陈茶生','公告管理','发布公告','/api/notice/1','PUT','[{}]','127.0.0.1',59,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 16 DAY), INTERVAL 13 HOUR)),
(12,1,'陈茶生','菜单管理','修改菜单','/api/menu/12','PUT','[{}]','127.0.0.1',45,DATE_ADD(DATE_SUB(CURDATE(), INTERVAL 20 DAY), INTERVAL 14 HOUR));


-- ---------------------------------------------------------------------
-- 初始数据：文件表（种子图片登记，便于上传管理页展示）
-- ---------------------------------------------------------------------
INSERT INTO `sys_file` (`id`,`biz_type`,`origin_name`,`storage_path`,`file_size`,`mime_type`,`uploader_id`,`create_time`) VALUES
(1,'plot','plot-01.jpg','/uploads/seed/plot/01.jpg',199680,'image/jpeg',1,DATE_SUB(NOW(), INTERVAL 240 DAY)),
(2,'package','package-01.jpg','/uploads/seed/package/01.jpg',133120,'image/jpeg',1,DATE_SUB(NOW(), INTERVAL 232 DAY)),
(3,'course','course-01.jpg','/uploads/seed/course/01.jpg',152576,'image/jpeg',1,DATE_SUB(NOW(), INTERVAL 200 DAY)),
(4,'farm','farm-01.jpg','/uploads/seed/farm/01.jpg',149504,'image/jpeg',2,DATE_SUB(NOW(), INTERVAL 3 DAY));
