-- ============================================================
-- 个人收支记账系统 - MySQL 数据库初始化脚本（含用户表 sys_user）
-- 适用版本：MySQL 8.0+ (兼容 5.7+)
-- 字符集：utf8mb4
-- 默认测试账号：admin / 123456  或  demo / 123456
-- ============================================================

CREATE DATABASE IF NOT EXISTS `personal_finance`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE `personal_finance`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `fin_transaction`;
DROP TABLE IF EXISTS `fin_category`;
DROP TABLE IF EXISTS `sys_user`;

-- ----------------------------
-- 1. 系统用户表 sys_user
-- ----------------------------
CREATE TABLE `sys_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
  `username` VARCHAR(50) NOT NULL COMMENT '登录用户名（唯一）',
  `password` VARCHAR(100) NOT NULL COMMENT '登录密码（预留100长度，既支持明文调试也支持MD5/BCrypt加密密文）',
  `nickname` VARCHAR(50) NOT NULL DEFAULT '' COMMENT '用户昵称',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- ----------------------------
-- 2. 收支分类表 fin_category
-- ----------------------------
CREATE TABLE `fin_category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `name` VARCHAR(32) NOT NULL COMMENT '分类名称',
  `type` VARCHAR(10) NOT NULL COMMENT '收支类型：EXPENSE-支出，INCOME-收入',
  `icon` VARCHAR(32) NOT NULL DEFAULT 'Wallet' COMMENT '前端图标标识',
  `color` VARCHAR(16) NOT NULL DEFAULT '#409EFF' COMMENT '分类主题色',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '显示排序(升序)',
  `is_default` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否系统内置分类：1-是，0-否',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_name` (`type`, `name`),
  KEY `idx_category_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收支分类表';

-- ----------------------------
-- 3. 收支账单明细表 fin_transaction
-- ----------------------------
CREATE TABLE `fin_transaction` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '账单ID',
  `category_id` BIGINT NOT NULL COMMENT '收支分类ID',
  `type` VARCHAR(10) NOT NULL COMMENT '收支类型：EXPENSE-支出，INCOME-收入',
  `amount` DECIMAL(12, 2) NOT NULL COMMENT '金额(元，大于0)',
  `transaction_date` DATE NOT NULL COMMENT '记账发生日期',
  `payment_method` VARCHAR(20) NOT NULL DEFAULT 'WECHAT' COMMENT '支付/收款方式：WECHAT, ALIPAY, BANK_CARD, CASH, OTHER',
  `remark` VARCHAR(200) NOT NULL DEFAULT '' COMMENT '账单备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_tx_date` (`transaction_date`),
  KEY `idx_tx_type_cat` (`type`, `category_id`),
  CONSTRAINT `fk_tx_category` FOREIGN KEY (`category_id`) REFERENCES `fin_category` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收支账单记录表';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 初始化默认测试用户、收支分类与演示账单数据
-- ============================================================

-- 默认测试用户（初始密码为明文 123456，方便直接编写和调试登录查询逻辑）
INSERT INTO `sys_user` (`id`, `username`, `password`, `nickname`) VALUES
(1, 'admin', '123456', '管理员'),
(2, 'demo',  '123456', '张同学');

-- 支出分类 (ID: 1 ~ 8)
INSERT INTO `fin_category` (`id`, `name`, `type`, `icon`, `color`, `sort_order`, `is_default`) VALUES
(1, '餐饮美食', 'EXPENSE', 'Food',        '#F97316', 1, 1),
(2, '交通出行', 'EXPENSE', 'Van',         '#3B82F6', 2, 1),
(3, '日常购物', 'EXPENSE', 'ShoppingBag', '#EC4899', 3, 1),
(4, '居住水电', 'EXPENSE', 'House',       '#8B5CF6', 4, 1),
(5, '学习进修', 'EXPENSE', 'Reading',     '#06B6D4', 5, 1),
(6, '休闲娱乐', 'EXPENSE', 'Film',        '#F59E0B', 6, 1),
(7, '医疗健康', 'EXPENSE', 'FirstAidKit', '#EF4444', 7, 1),
(8, '其他支出', 'EXPENSE', 'MoreFilled',  '#64748B', 8, 1);

-- 收入分类 (ID: 9 ~ 13)
INSERT INTO `fin_category` (`id`, `name`, `type`, `icon`, `color`, `sort_order`, `is_default`) VALUES
(9,  '工资薪金', 'INCOME', 'Money',       '#10B981', 1, 1),
(10, '奖助学金', 'INCOME', 'Trophy',      '#14B8A6', 2, 1),
(11, '兼职副业', 'INCOME', 'Briefcase',   '#22C55E', 3, 1),
(12, '理财收益', 'INCOME', 'TrendCharts', '#0EA5E9', 4, 1),
(13, '其他收入', 'INCOME', 'Coin',        '#84CC16', 5, 1);

-- 插入覆盖当月与近几个月的演示收支明细
SET @cur_month_first = DATE_FORMAT(CURDATE(), '%Y-%m-01');
SET @prev_month_first = DATE_SUB(@cur_month_first, INTERVAL 1 MONTH);
SET @two_month_ago_first = DATE_SUB(@cur_month_first, INTERVAL 2 MONTH);
SET @three_month_ago_first = DATE_SUB(@cur_month_first, INTERVAL 3 MONTH);

INSERT INTO `fin_transaction` (`category_id`, `type`, `amount`, `transaction_date`, `payment_method`, `remark`) VALUES
-- 当月收入
(9,  'INCOME',  5200.00, DATE_ADD(@cur_month_first, INTERVAL 0 DAY),  'BANK_CARD', '本月实习补贴与基本薪资'),
(10, 'INCOME',  1500.00, DATE_ADD(@cur_month_first, INTERVAL 4 DAY),  'BANK_CARD', '校级学业优秀奖学金'),
(11, 'INCOME',   680.00, DATE_ADD(@cur_month_first, INTERVAL 11 DAY), 'WECHAT',    '周末家教兼职课时费'),
(12, 'INCOME',   126.50, DATE_ADD(@cur_month_first, INTERVAL 14 DAY), 'ALIPAY',    '货币基金月度收益'),
-- 当月支出
(4,  'EXPENSE', 1200.00, DATE_ADD(@cur_month_first, INTERVAL 1 DAY),  'ALIPAY',    '合租房租与宽带水电分摊'),
(1,  'EXPENSE',   36.50, DATE_ADD(@cur_month_first, INTERVAL 1 DAY),  'WECHAT',    '食堂午餐与水果'),
(2,  'EXPENSE',   50.00, DATE_ADD(@cur_month_first, INTERVAL 2 DAY),  'ALIPAY',    '公交地铁乘车卡充值'),
(5,  'EXPENSE',  128.00, DATE_ADD(@cur_month_first, INTERVAL 3 DAY),  'ALIPAY',    'Java核心技术与数据库参考书'),
(3,  'EXPENSE',  259.00, DATE_ADD(@cur_month_first, INTERVAL 5 DAY),  'ALIPAY',    '冬季保暖外套与日用品'),
(1,  'EXPENSE',  168.00, DATE_ADD(@cur_month_first, INTERVAL 6 DAY),  'WECHAT',    '室友聚餐火锅'),
(6,  'EXPENSE',   79.80, DATE_ADD(@cur_month_first, INTERVAL 8 DAY),  'WECHAT',    '周末电影票两张'),
(1,  'EXPENSE',   42.00, DATE_ADD(@cur_month_first, INTERVAL 9 DAY),  'WECHAT',    '工作日晚餐简餐'),
(7,  'EXPENSE',   65.00, DATE_ADD(@cur_month_first, INTERVAL 10 DAY), 'WECHAT',    '校医院感冒药与维生素'),
(3,  'EXPENSE',  139.00, DATE_ADD(@cur_month_first, INTERVAL 12 DAY), 'ALIPAY',    '无线鼠标与桌面收纳'),
(2,  'EXPENSE',   28.50, DATE_ADD(@cur_month_first, INTERVAL 13 DAY), 'WECHAT',    '晚归网约车车费'),
(5,  'EXPENSE',   99.00, DATE_ADD(@cur_month_first, INTERVAL 15 DAY), 'WECHAT',    '在线编程实战课程订阅'),
(1,  'EXPENSE',   58.00, DATE_ADD(@cur_month_first, INTERVAL 16 DAY), 'ALIPAY',    '超市采购牛奶与早餐面包'),

-- 上月数据
(9,  'INCOME',  5200.00, DATE_ADD(@prev_month_first, INTERVAL 0 DAY),  'BANK_CARD', '上月实习薪资'),
(11, 'INCOME',   800.00, DATE_ADD(@prev_month_first, INTERVAL 12 DAY), 'WECHAT',    '技术文档翻译稿酬'),
(4,  'EXPENSE', 1180.00, DATE_ADD(@prev_month_first, INTERVAL 1 DAY),  'ALIPAY',    '上月房租与水电费'),
(1,  'EXPENSE',  860.00, DATE_ADD(@prev_month_first, INTERVAL 7 DAY),  'WECHAT',    '上月日常餐饮汇总'),
(3,  'EXPENSE',  499.00, DATE_ADD(@prev_month_first, INTERVAL 10 DAY), 'ALIPAY',    '运动鞋与换季衣物'),
(2,  'EXPENSE',  120.00, DATE_ADD(@prev_month_first, INTERVAL 15 DAY), 'ALIPAY',    '高铁往返车票'),
(6,  'EXPENSE',  150.00, DATE_ADD(@prev_month_first, INTERVAL 20 DAY), 'WECHAT',    '羽毛球馆场地分摊'),

-- 两个月前数据
(9,  'INCOME',  5000.00, DATE_ADD(@two_month_ago_first, INTERVAL 0 DAY),  'BANK_CARD', '实习薪资发放'),
(12, 'INCOME',   115.20, DATE_ADD(@two_month_ago_first, INTERVAL 14 DAY), 'ALIPAY',    '理财定投分红'),
(4,  'EXPENSE', 1150.00, DATE_ADD(@two_month_ago_first, INTERVAL 1 DAY),  'ALIPAY',    '房租水电'),
(1,  'EXPENSE',  790.00, DATE_ADD(@two_month_ago_first, INTERVAL 9 DAY),  'WECHAT',    '日常三餐饮食'),
(5,  'EXPENSE',  260.00, DATE_ADD(@two_month_ago_first, INTERVAL 16 DAY), 'BANK_CARD', '专业资格考试报名费'),
(3,  'EXPENSE',  320.00, DATE_ADD(@two_month_ago_first, INTERVAL 22 DAY), 'WECHAT',    '生活日用百货采购'),

-- 三个月前数据
(9,  'INCOME',  4800.00, DATE_ADD(@three_month_ago_first, INTERVAL 0 DAY),  'BANK_CARD', '实习薪资发放'),
(11, 'INCOME',   450.00, DATE_ADD(@three_month_ago_first, INTERVAL 18 DAY), 'WECHAT',    '校园活动摄影兼职'),
(4,  'EXPENSE', 1150.00, DATE_ADD(@three_month_ago_first, INTERVAL 1 DAY),  'ALIPAY',    '房租水电'),
(1,  'EXPENSE',  820.00, DATE_ADD(@three_month_ago_first, INTERVAL 8 DAY),  'WECHAT',    '日常餐饮消费'),
(6,  'EXPENSE',  240.00, DATE_ADD(@three_month_ago_first, INTERVAL 19 DAY), 'ALIPAY',    '展览门票与周边');
