-- ============================================================
-- 个人收支记账系统 - MySQL 数据库初始化脚本（4表多用户版）
-- 表结构说明：
--   1. sys_user             ：用户表
--   2. fin_category         ：收支分类表（方案 B：user_id=0 为系统公共分类，>0 为用户私有分类）
--   3. fin_transaction      ：收支账单明细表
--   4. fin_user_transaction ：用户与账单关联表（单独维护 user_id 与 transaction_id 的归属关系）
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

-- 删除顺序：先删带外键的关联表，再删业务表与主表
DROP TABLE IF EXISTS `fin_user_transaction`;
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
-- 2. 收支分类表 fin_category（方案 B：公共分类 + 用户私有分类）
--    约定：user_id = 0 表示系统公共默认分类（所有人共用，不外键关联 sys_user）
--          user_id > 0 表示对应用户自己创建的私有分类（仅该用户可见、可改、可删）
-- ----------------------------
CREATE TABLE `fin_category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `user_id` BIGINT NOT NULL DEFAULT 0 COMMENT '所属用户ID：0-系统公共默认分类，大于0-对应用户的自定义分类',
  `name` VARCHAR(32) NOT NULL COMMENT '分类名称',
  `type` VARCHAR(10) NOT NULL COMMENT '收支类型：EXPENSE-支出，INCOME-收入',
  `icon` VARCHAR(32) NOT NULL DEFAULT 'Wallet' COMMENT '前端图标标识',
  `color` VARCHAR(16) NOT NULL DEFAULT '#409EFF' COMMENT '分类主题色',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '显示排序(升序)',
  `is_default` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否系统内置分类：1-是，0-否',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_type_name` (`user_id`, `type`, `name`),
  KEY `idx_category_user_type` (`user_id`, `type`)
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

-- ----------------------------
-- 4. 用户与账单关联表 fin_user_transaction
--    说明：
--      - UNIQUE KEY (transaction_id) 保证一笔账单只能归属于一个用户，不会出现重复认领
--      - KEY (user_id) 加快按用户查询名下所有账单的速度
--      - ON DELETE CASCADE：删除用户或删除 fin_transaction 账单时，自动清理对应关联行
-- ----------------------------
CREATE TABLE `fin_user_transaction` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联记录主键ID',
  `user_id` BIGINT NOT NULL COMMENT '所属用户ID（关联 sys_user.id）',
  `transaction_id` BIGINT NOT NULL COMMENT '账单ID（关联 fin_transaction.id）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ut_transaction_id` (`transaction_id`),
  KEY `idx_ut_user_id` (`user_id`),
  CONSTRAINT `fk_ut_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ut_transaction` FOREIGN KEY (`transaction_id`) REFERENCES `fin_transaction` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户与账单关联表';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 初始化默认测试用户、收支分类、演示账单及用户账单关联数据
-- ============================================================

-- 1) 默认测试用户（初始密码为明文 123456，方便直接编写和调试登录查询逻辑）
INSERT INTO `sys_user` (`id`, `username`, `password`, `nickname`) VALUES
(1, 'admin', '123456', '管理员'),
(2, 'demo',  '123456', '张同学');

-- 2) 公共默认支出分类 (user_id = 0, ID: 1 ~ 8)
INSERT INTO `fin_category` (`id`, `user_id`, `name`, `type`, `icon`, `color`, `sort_order`, `is_default`) VALUES
(1, 0, '餐饮美食', 'EXPENSE', 'Food',        '#F97316', 1, 1),
(2, 0, '交通出行', 'EXPENSE', 'Van',         '#3B82F6', 2, 1),
(3, 0, '日常购物', 'EXPENSE', 'ShoppingBag', '#EC4899', 3, 1),
(4, 0, '居住水电', 'EXPENSE', 'House',       '#8B5CF6', 4, 1),
(5, 0, '学习进修', 'EXPENSE', 'Reading',     '#06B6D4', 5, 1),
(6, 0, '休闲娱乐', 'EXPENSE', 'Film',        '#F59E0B', 6, 1),
(7, 0, '医疗健康', 'EXPENSE', 'FirstAidKit', '#EF4444', 7, 1),
(8, 0, '其他支出', 'EXPENSE', 'MoreFilled',  '#64748B', 8, 1);

-- 3) 公共默认收入分类 (user_id = 0, ID: 9 ~ 13)
INSERT INTO `fin_category` (`id`, `user_id`, `name`, `type`, `icon`, `color`, `sort_order`, `is_default`) VALUES
(9,  0, '工资薪金', 'INCOME', 'Money',       '#10B981', 1, 1),
(10, 0, '奖助学金', 'INCOME', 'Trophy',      '#14B8A6', 2, 1),
(11, 0, '兼职副业', 'INCOME', 'Briefcase',   '#22C55E', 3, 1),
(12, 0, '理财收益', 'INCOME', 'TrendCharts', '#0EA5E9', 4, 1),
(13, 0, '其他收入', 'INCOME', 'Coin',        '#84CC16', 5, 1);

-- 4) 示例私有自定义分类（方便测试方案 B 的分类隔离效果）
INSERT INTO `fin_category` (`id`, `user_id`, `name`, `type`, `icon`, `color`, `sort_order`, `is_default`) VALUES
(14, 1, '游戏充值', 'EXPENSE', 'Iphone',  '#6366F1', 9, 0),
(15, 2, '宠物口粮', 'EXPENSE', 'Present', '#FB7185', 9, 0);

-- 5) 插入覆盖当月与近几个月的演示收支明细（显式指定 ID: 1 ~ 35，便于下面精确绑定归属用户）
SET @cur_month_first = DATE_FORMAT(CURDATE(), '%Y-%m-01');
SET @prev_month_first = DATE_SUB(@cur_month_first, INTERVAL 1 MONTH);
SET @two_month_ago_first = DATE_SUB(@cur_month_first, INTERVAL 2 MONTH);
SET @three_month_ago_first = DATE_SUB(@cur_month_first, INTERVAL 3 MONTH);

INSERT INTO `fin_transaction` (`id`, `category_id`, `type`, `amount`, `transaction_date`, `payment_method`, `remark`) VALUES
-- 当月收入 (ID: 1 ~ 4)
(1,  9,  'INCOME',  5200.00, DATE_ADD(@cur_month_first, INTERVAL 0 DAY),  'BANK_CARD', '本月实习补贴与基本薪资'),
(2,  10, 'INCOME',  1500.00, DATE_ADD(@cur_month_first, INTERVAL 4 DAY),  'BANK_CARD', '校级学业优秀奖学金'),
(3,  11, 'INCOME',   680.00, DATE_ADD(@cur_month_first, INTERVAL 11 DAY), 'WECHAT',    '周末家教兼职课时费'),
(4,  12, 'INCOME',   126.50, DATE_ADD(@cur_month_first, INTERVAL 14 DAY), 'ALIPAY',    '货币基金月度收益'),
-- 当月支出 (ID: 5 ~ 17)
(5,  4,  'EXPENSE', 1200.00, DATE_ADD(@cur_month_first, INTERVAL 1 DAY),  'ALIPAY',    '合租房租与宽带水电分摊'),
(6,  1,  'EXPENSE',   36.50, DATE_ADD(@cur_month_first, INTERVAL 1 DAY),  'WECHAT',    '食堂午餐与水果'),
(7,  2,  'EXPENSE',   50.00, DATE_ADD(@cur_month_first, INTERVAL 2 DAY),  'ALIPAY',    '公交地铁乘车卡充值'),
(8,  5,  'EXPENSE',  128.00, DATE_ADD(@cur_month_first, INTERVAL 3 DAY),  'ALIPAY',    'Java核心技术与数据库参考书'),
(9,  3,  'EXPENSE',  259.00, DATE_ADD(@cur_month_first, INTERVAL 5 DAY),  'ALIPAY',    '冬季保暖外套与日用品'),
(10, 1,  'EXPENSE',  168.00, DATE_ADD(@cur_month_first, INTERVAL 6 DAY),  'WECHAT',    '室友聚餐火锅'),
(11, 6,  'EXPENSE',   79.80, DATE_ADD(@cur_month_first, INTERVAL 8 DAY),  'WECHAT',    '周末电影票两张'),
(12, 1,  'EXPENSE',   42.00, DATE_ADD(@cur_month_first, INTERVAL 9 DAY),  'WECHAT',    '工作日晚餐简餐'),
(13, 7,  'EXPENSE',   65.00, DATE_ADD(@cur_month_first, INTERVAL 10 DAY), 'WECHAT',    '校医院感冒药与维生素'),
(14, 3,  'EXPENSE',  139.00, DATE_ADD(@cur_month_first, INTERVAL 12 DAY), 'ALIPAY',    '无线鼠标与桌面收纳'),
(15, 2,  'EXPENSE',   28.50, DATE_ADD(@cur_month_first, INTERVAL 13 DAY), 'WECHAT',    '晚归网约车车费'),
(16, 5,  'EXPENSE',   99.00, DATE_ADD(@cur_month_first, INTERVAL 15 DAY), 'WECHAT',    '在线编程实战课程订阅'),
(17, 1,  'EXPENSE',   58.00, DATE_ADD(@cur_month_first, INTERVAL 16 DAY), 'ALIPAY',    '超市采购牛奶与早餐面包'),

-- 上月数据 (ID: 18 ~ 24)
(18, 9,  'INCOME',  5200.00, DATE_ADD(@prev_month_first, INTERVAL 0 DAY),  'BANK_CARD', '上月实习薪资'),
(19, 11, 'INCOME',   800.00, DATE_ADD(@prev_month_first, INTERVAL 12 DAY), 'WECHAT',    '技术文档翻译稿酬'),
(20, 4,  'EXPENSE', 1180.00, DATE_ADD(@prev_month_first, INTERVAL 1 DAY),  'ALIPAY',    '上月房租与水电费'),
(21, 1,  'EXPENSE',  860.00, DATE_ADD(@prev_month_first, INTERVAL 7 DAY),  'WECHAT',    '上月日常餐饮汇总'),
(22, 3,  'EXPENSE',  499.00, DATE_ADD(@prev_month_first, INTERVAL 10 DAY), 'ALIPAY',    '运动鞋与换季衣物'),
(23, 2,  'EXPENSE',  120.00, DATE_ADD(@prev_month_first, INTERVAL 15 DAY), 'ALIPAY',    '高铁往返车票'),
(24, 6,  'EXPENSE',  150.00, DATE_ADD(@prev_month_first, INTERVAL 20 DAY), 'WECHAT',    '羽毛球馆场地分摊'),

-- 两个月前数据 (ID: 25 ~ 30)
(25, 9,  'INCOME',  5000.00, DATE_ADD(@two_month_ago_first, INTERVAL 0 DAY),  'BANK_CARD', '实习薪资发放'),
(26, 12, 'INCOME',   115.20, DATE_ADD(@two_month_ago_first, INTERVAL 14 DAY), 'ALIPAY',    '理财定投分红'),
(27, 4,  'EXPENSE', 1150.00, DATE_ADD(@two_month_ago_first, INTERVAL 1 DAY),  'ALIPAY',    '房租水电'),
(28, 1,  'EXPENSE',  790.00, DATE_ADD(@two_month_ago_first, INTERVAL 9 DAY),  'WECHAT',    '日常三餐饮食'),
(29, 5,  'EXPENSE',  260.00, DATE_ADD(@two_month_ago_first, INTERVAL 16 DAY), 'BANK_CARD', '专业资格考试报名费'),
(30, 3,  'EXPENSE',  320.00, DATE_ADD(@two_month_ago_first, INTERVAL 22 DAY), 'WECHAT',    '生活日用百货采购'),

-- 三个月前数据 (ID: 31 ~ 35)
(31, 9,  'INCOME',  4800.00, DATE_ADD(@three_month_ago_first, INTERVAL 0 DAY),  'BANK_CARD', '实习薪资发放'),
(32, 11, 'INCOME',   450.00, DATE_ADD(@three_month_ago_first, INTERVAL 18 DAY), 'WECHAT',    '校园活动摄影兼职'),
(33, 4,  'EXPENSE', 1150.00, DATE_ADD(@three_month_ago_first, INTERVAL 1 DAY),  'ALIPAY',    '房租水电'),
(34, 1,  'EXPENSE',  820.00, DATE_ADD(@three_month_ago_first, INTERVAL 8 DAY),  'WECHAT',    '日常餐饮消费'),
(35, 6,  'EXPENSE',  240.00, DATE_ADD(@three_month_ago_first, INTERVAL 19 DAY), 'ALIPAY',    '展览门票与周边');

-- 6) 将上面 35 笔账单分别分配给 admin (user_id=1) 和 demo (user_id=2)
--    方便后续验证多用户数据隔离与各自月度统计
INSERT INTO `fin_user_transaction` (`user_id`, `transaction_id`) VALUES
-- admin (user_id = 1)：共 19 笔（当月 2 笔收入 + 7 笔支出）
(1, 1),  (1, 4),
(1, 5),  (1, 6),  (1, 7),  (1, 8),  (1, 10), (1, 11), (1, 14),
(1, 18), (1, 20), (1, 21), (1, 23),
(1, 25), (1, 27), (1, 28),
(1, 31), (1, 33), (1, 34),

-- demo (user_id = 2)：共 16 笔（当月 2 笔收入 + 6 笔支出）
(2, 2),  (2, 3),
(2, 9),  (2, 12), (2, 13), (2, 15), (2, 16), (2, 17),
(2, 19), (2, 22), (2, 24),
(2, 26), (2, 29), (2, 30),
(2, 32), (2, 35);
