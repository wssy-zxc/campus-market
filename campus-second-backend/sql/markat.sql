/*
SQLyog Professional v13.1.1 (64 bit)
MySQL - 8.0.26 : Database - campus_market
*********************************************************************
*/

/*!40101 SET NAMES utf8 */;

/*!40101 SET SQL_MODE=''*/;

/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
CREATE DATABASE /*!32312 IF NOT EXISTS*/`campus_market` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `campus_market`;

/*Table structure for table `announcement` */

DROP TABLE IF EXISTS `announcement`;

CREATE TABLE `announcement` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '公告标题',
  `content` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '公告内容',
  `is_top` tinyint NOT NULL DEFAULT '0' COMMENT '是否置顶：1-置顶，0-普通',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-已发布，0-草稿',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` datetime DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台公告表';

/*Data for the table `announcement` */

insert  into `announcement`(`id`,`title`,`content`,`is_top`,`status`,`created_at`,`updated_at`,`deleted_at`) values 
(1,'校园集市试运营公告','本平台所有闲置均由同学自行发布，交易走平台资金托管：买家先付款，款项由平台代为保管，卖家当面交付后买家确认收到，平台再把钱结算给卖家。请勿私下转账，交易建议约在校内公共区域当面进行。',1,1,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL);

/*Table structure for table `banner` */

DROP TABLE IF EXISTS `banner`;

CREATE TABLE `banner` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '标题',
  `image` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '图片URL',
  `link` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '点击跳转地址，可空',
  `sort` int NOT NULL DEFAULT '0' COMMENT '排序，越小越靠前',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-上线，0-下线',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` datetime DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_sort` (`status`,`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='首页轮播图表';

/*Data for the table `banner` */

/*Table structure for table `cart` */

DROP TABLE IF EXISTS `cart`;

CREATE TABLE `cart` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '买家用户ID',
  `product_id` bigint NOT NULL COMMENT '闲置ID',
  `quantity` int NOT NULL DEFAULT '1' COMMENT '数量，二手闲置恒为1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_product` (`user_id`,`product_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='购物车表';

/*Data for the table `cart` */

/*Table structure for table `favorite` */

DROP TABLE IF EXISTS `favorite`;

CREATE TABLE `favorite` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `product_id` bigint NOT NULL COMMENT '闲置ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_product` (`user_id`,`product_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='闲置收藏表';

/*Data for the table `favorite` */

/*Table structure for table `message` */

DROP TABLE IF EXISTS `message`;

CREATE TABLE `message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `conversation_id` bigint NOT NULL COMMENT '所属会话ID',
  `sender_id` bigint NOT NULL COMMENT '发送者用户ID',
  `receiver_id` bigint NOT NULL COMMENT '接收者用户ID',
  `content` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '消息内容',
  `is_read` tinyint NOT NULL DEFAULT '0' COMMENT '是否已读：0未读，1已读',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (`id`),
  KEY `idx_conversation_id` (`conversation_id`),
  KEY `idx_receiver_read` (`receiver_id`,`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息表';

/*Data for the table `message` */

/*Table structure for table `message_conversation` */

DROP TABLE IF EXISTS `message_conversation`;

CREATE TABLE `message_conversation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '会话ID',
  `buyer_id` bigint NOT NULL COMMENT '买家用户ID',
  `seller_id` bigint NOT NULL COMMENT '卖家用户ID',
  `product_id` bigint NOT NULL COMMENT '关联闲置ID',
  `product_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '闲置名称(快照)',
  `last_message` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最后一条消息(列表预览)',
  `last_time` datetime DEFAULT NULL COMMENT '最后消息时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_buyer_seller_product` (`buyer_id`,`seller_id`,`product_id`),
  KEY `idx_buyer_id` (`buyer_id`),
  KEY `idx_seller_id` (`seller_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='消息会话表';

/*Data for the table `message_conversation` */

/*Table structure for table `order` */

DROP TABLE IF EXISTS `order`;

CREATE TABLE `order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '订单编号',
  `user_id` bigint NOT NULL COMMENT '买家用户ID',
  `total_amount` decimal(10,2) NOT NULL COMMENT '订单金额',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0-待付款，1-待交付，2-已交付，3-已完成，4-已取消',
  `pay_method` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '支付方式：alipay-支付宝，wechat-微信，card-银行卡',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间（付款后钱进入平台托管）',
  `contact` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '联系方式（买家下单时填，卖家靠它联系买家约见面）',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '买家留言',
  `ship_time` datetime DEFAULT NULL COMMENT '卖家交付时间',
  `settle_status` tinyint NOT NULL DEFAULT '0' COMMENT '资金结算状态：0-待结算（钱在平台托管），1-已放款给卖家',
  `settle_time` datetime DEFAULT NULL COMMENT '管理员放款时间',
  `settle_note` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '放款备注',
  `dispute_status` tinyint DEFAULT '0' COMMENT '纠纷状态：0-无，1-平台介入中，2-已处理',
  `dispute_note` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '平台处理说明',
  `dispute_at` datetime DEFAULT NULL COMMENT '处理时间',
  `refund_status` tinyint NOT NULL DEFAULT '0' COMMENT '退款状态：0-无，1-申请中，2-已同意，3-已拒绝，4-已完成退款',
  `refund_type` tinyint DEFAULT NULL COMMENT '退款类型：1-仅退款，2-退货退款',
  `refund_reason` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '买家申请原因',
  `refund_note` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '卖家处理说明',
  `refund_at` datetime DEFAULT NULL COMMENT '申请或处理时间',
  `close_note` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '平台强制关闭违规订单的原因',
  `auto_confirm_at` datetime DEFAULT NULL COMMENT '自动确认收货时间（卖家确认交付后 7 天，超时系统代为确认）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_refund_status` (`refund_status`),
  KEY `idx_settle_status` (`settle_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';

/*Data for the table `order` */

/*Table structure for table `order_item` */

DROP TABLE IF EXISTS `order_item`;

CREATE TABLE `order_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `product_id` bigint NOT NULL COMMENT '闲置ID',
  `product_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '闲置名称(下单快照)',
  `product_image` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '闲置图片(下单快照)',
  `price` decimal(10,2) NOT NULL COMMENT '下单时价格',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单项表';

/*Data for the table `order_item` */

/*Table structure for table `platform_setting` */

DROP TABLE IF EXISTS `platform_setting`;

CREATE TABLE `platform_setting` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `setting_key` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '参数名',
  `setting_value` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '参数值',
  `remark` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '参数说明',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_setting_key` (`setting_key`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台基础参数表';

/*Data for the table `platform_setting` */

insert  into `platform_setting`(`id`,`setting_key`,`setting_value`,`remark`,`updated_at`) values 
(1,'site_name','校园集市','站点名称，显示在前台顶栏与页脚','2026-09-21 22:56:19'),
(2,'site_slogan','校园闲置好物，便宜又靠谱','首页横幅下方的一行小字','2026-09-21 22:56:19'),
(3,'service_phone','400-000-0000','客服电话，显示在前台页脚','2026-09-21 22:56:19'),
(4,'service_email','service@campus.market','客服邮箱，显示在前台页脚','2026-09-21 22:56:19'),
(5,'default_password','123456','管理员重置用户密码后的默认密码','2026-09-21 22:56:19');

/*Table structure for table `product` */

DROP TABLE IF EXISTS `product`;

CREATE TABLE `product` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '闲置名称',
  `description` text COLLATE utf8mb4_unicode_ci COMMENT '描述（新旧程度、使用感受、附件等）',
  `price` decimal(10,2) NOT NULL COMMENT '出手价(元)',
  `stock` tinyint NOT NULL DEFAULT '1' COMMENT '是否还在卖：1-在售，0-已售出。二手闲置只有一件',
  `image` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '主图URL',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-下架，1-上架',
  `audit_status` tinyint NOT NULL DEFAULT '1' COMMENT '审核状态：0-待审核，1-已通过，2-已驳回。发布即通过，违规的事后驳回',
  `audit_remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '审核意见（驳回原因）',
  `audit_at` datetime DEFAULT NULL COMMENT '审核时间',
  `category` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分类：教材书籍/数码电子/自行车/宿舍用品/服饰鞋包/考研资料/其他',
  `product_condition` tinyint DEFAULT NULL COMMENT '成色：0-全新,1-95新,2-9成新,3-8成新,4-7成新及以下',
  `original_price` decimal(10,2) DEFAULT NULL COMMENT '入手价/原价(元)，方便买家对比',
  `trade_place` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '交易地点（校内自提点，如「一食堂门口」）',
  `can_bargain` tinyint DEFAULT '0' COMMENT '能否小刀(可议价)：0-不可,1-可',
  `owner_id` bigint NOT NULL COMMENT '发布这件闲置的学生ID（必填，平台不自营）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` datetime DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_audit_status` (`audit_status`),
  KEY `idx_owner_id` (`owner_id`),
  KEY `idx_category` (`category`),
  CONSTRAINT `chk_product_stock` CHECK ((`stock` in (0,1)))
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='闲置商品表';

/*Data for the table `product` */

insert  into `product`(`id`,`name`,`description`,`price`,`stock`,`image`,`status`,`audit_status`,`audit_remark`,`audit_at`,`category`,`product_condition`,`original_price`,`trade_place`,`can_bargain`,`owner_id`,`created_at`,`updated_at`,`deleted_at`) values 
(1,'高等数学 同济第七版（上下册）','上学期用完的教材，书页完整，个别地方有铅笔笔记，可擦。',28.00,1,'/uploads/gs.png',1,1,NULL,NULL,'教材书籍',2,78.00,'图书馆门口',1,2,'2026-09-21 22:56:19','2026-09-21 23:00:53',NULL),
(2,'思政四本套（马原/毛概/近代史/思修）','2023 版教材四本，只上过一学期，没有笔记划线，考完就闲置了。',45.00,1,'/uploads/zzs.png',1,1,NULL,NULL,'教材书籍',1,180.00,'三教自习室',1,2,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(3,'雅思阅读 538 考点词真经','备考雅思买的，刷过一遍前面几章，后面基本全新。',25.00,1,'/uploads/book .png',1,1,NULL,NULL,'教材书籍',2,68.00,'图书馆门口',0,2,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(4,'考研词汇闪过','考研英语单词书，划重点版，背了一半，书角有点卷。',18.00,1,'/uploads/yy.png',1,1,NULL,NULL,'考研资料',3,59.00,'考研自习室',0,2,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(5,'联想小新 Air14 笔记本','i5/16G/512G，大学四年主力机，电池健康度 82%，带原装充电器。',2100.00,1,'/uploads/笔记本.png',1,1,NULL,NULL,'数码电子',3,4999.00,'一食堂门口',1,2,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(6,'iPad 2021 第九代 64G + 平替笔','只用来记笔记和看网课，屏幕无划痕，附一支平替触控笔。',1050.00,1,'/uploads/b.png',1,1,NULL,NULL,'数码电子',2,2499.00,'学生活动中心',1,3,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(7,'小米 65W 氮化镓充电器 + 双 C 口数据线','去年换手机留下的，充电快，线材完好无破损。',55.00,1,'/uploads/cdq.png',1,1,NULL,NULL,'数码电子',2,129.00,'3号宿舍楼下',0,3,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(8,'20000mAh 充电宝','大容量双向快充，能充手机四五次，外出实习带着很够用。',75.00,1,'/uploads/cdb.png',1,1,NULL,NULL,'数码电子',3,139.00,'图书馆门口',0,3,'2026-09-21 22:56:19','2026-09-21 23:02:55',NULL),
(9,'捷安特 ATX 山地车 27.5寸','毕业带不走，骑了两年，刚保养过换了刹车皮，车锁一起送。',680.00,1,'/uploads/danche.png',1,1,NULL,NULL,'自行车',3,1780.00,'东门车棚',1,2,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(10,'小米护眼台灯','三档色温可调，USB 供电，宿舍桌上用了半年，功能正常。',35.00,1,'/uploads/taid.png',1,1,NULL,NULL,'宿舍用品',2,89.00,'3号宿舍楼下',0,2,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(11,'宿舍折叠小书桌','可放床上用的折叠桌，实木色，用过一学期，稳固不晃。',50.00,1,'/uploads/zz.png',1,1,NULL,NULL,'宿舍用品',2,120.00,'5号宿舍楼下',1,2,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(12,'瑜伽垫（加厚防滑）','去年健身买的，加厚款，只在宿舍用过几次，已擦干净收纳。',38.00,1,'/uploads/yjd.png',1,1,NULL,NULL,'宿舍用品',1,89.00,'5号宿舍楼下',1,3,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(13,'桌面化妆镜（粉色）','可立可挂的小圆镜，粉色，底座稳，宿舍桌面用的。',15.00,1,'/uploads/jz.png',1,1,NULL,NULL,'其他',2,49.00,'3号宿舍楼下',0,3,'2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(14,'桌面暖风机（小功率）','冬天宿舍必备，宿舍限电也能用，只吹过一季。',45.00,1,'/uploads/nfj.png',1,1,NULL,NULL,'宿舍用品',2,129.00,'3号宿舍楼下',1,3,'2026-09-21 22:56:19','2026-09-21 23:03:47',NULL);

/*Table structure for table `review` */

DROP TABLE IF EXISTS `review`;

CREATE TABLE `review` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评价ID',
  `product_id` bigint NOT NULL COMMENT '闲置ID',
  `order_id` bigint DEFAULT NULL COMMENT '关联订单ID',
  `user_id` bigint NOT NULL COMMENT '评价人(买家)ID',
  `seller_id` bigint DEFAULT NULL COMMENT '被评价卖家ID',
  `product_title` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '成交时闲置标题快照',
  `product_image` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '成交时闲置图片快照',
  `rating` tinyint NOT NULL DEFAULT '5' COMMENT '评分1-5',
  `content` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '评价内容',
  `reply` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '卖家/管理员回复',
  `reply_at` datetime DEFAULT NULL COMMENT '回复时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
  PRIMARY KEY (`id`),
  KEY `idx_product_id` (`product_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_seller_id` (`seller_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='闲置评价表';

/*Data for the table `review` */

/*Table structure for table `user` */

DROP TABLE IF EXISTS `user`;

CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名（登录账号）',
  `password` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码(BCrypt)',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '手机号（注册必填，交易时卖家靠它联系买家）',
  `role` tinyint NOT NULL DEFAULT '0' COMMENT '角色：0-学生（买卖一体），1-管理员',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '账号状态：1-正常，0-已禁用',
  `avatar` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT '/default-avatar.svg' COMMENT '头像URL',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` datetime DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_phone` (`phone`),
  KEY `idx_role` (`role`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

/*Data for the table `user` */

insert  into `user`(`id`,`username`,`password`,`phone`,`role`,`status`,`avatar`,`created_at`,`updated_at`,`deleted_at`) values 
(1,'admin','$2b$10$nWhZi3KMIsBPoYG.S398DepxFO5/Rjw.6bpdPw5MCI1ylXVQY3sK.','13800000001',1,1,'/default-avatar.svg','2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(2,'student1','$2b$10$hXWml3FG9kKD7egx74Qdbe6bHxQ4DCV2BvFiMNhF85gJyub4XsJ4i','13800000002',0,1,'/default-avatar.svg','2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(3,'student2','$2b$10$2mZfSgSXnI0TGfAOa.dVoegFRdxCvT2fgdtilA/XzUrE3AcKUi.4u','13800000003',0,1,'/default-avatar.svg','2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(4,'student3','$2b$10$nWhZi3KMIsBPoYG.S398DepxFO5/Rjw.6bpdPw5MCI1ylXVQY3sK.','13800000004',0,1,'/default-avatar.svg','2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(5,'student4','$2b$10$nWhZi3KMIsBPoYG.S398DepxFO5/Rjw.6bpdPw5MCI1ylXVQY3sK.','13800000005',0,1,'/default-avatar.svg','2026-09-21 22:56:19','2026-09-21 22:56:19',NULL),
(6,'student5','$2b$10$nWhZi3KMIsBPoYG.S398DepxFO5/Rjw.6bpdPw5MCI1ylXVQY3sK.','13800000006',0,1,'/default-avatar.svg','2026-09-21 22:56:19','2026-09-21 22:56:19',NULL);

/*Table structure for table `user_notification` */

DROP TABLE IF EXISTS `user_notification`;

CREATE TABLE `user_notification` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '接收人用户ID',
  `type` tinyint NOT NULL DEFAULT '1' COMMENT '类型：1-订单通知，2-系统消息',
  `title` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '标题',
  `content` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '正文',
  `link` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '站内跳转路径，可空',
  `is_read` tinyint NOT NULL DEFAULT '0' COMMENT '是否已读：1-已读，0-未读',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_read` (`user_id`,`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内通知表';

/*Data for the table `user_notification` */

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
