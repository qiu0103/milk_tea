-- 为业务表及字段补充 COMMENT（幂等：重复 MODIFY 仅更新注释，continue-on-error 可容错列不存在）。
-- 列类型与 Hibernate 6 + MySQL 方言一致；在 ddl-auto 建表之后执行。

-- ========== users ==========
ALTER TABLE users COMMENT = '系统用户（顾客与管理员）';
ALTER TABLE users MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE users MODIFY COLUMN username VARCHAR(64) NOT NULL UNIQUE COMMENT '登录用户名，全局唯一';
ALTER TABLE users MODIFY COLUMN password_hash VARCHAR(128) NULL COMMENT 'BCrypt 密码哈希；验证码注册用户可为空';
ALTER TABLE users MODIFY COLUMN role VARCHAR(32) NOT NULL COMMENT '角色：CUSTOMER/ADMIN_HQ/ADMIN_BRANCH';
ALTER TABLE users MODIFY COLUMN branch_id BIGINT NULL COMMENT '绑定网点 ID（ADMIN_BRANCH 必填）';
ALTER TABLE users MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '账号创建时间';
ALTER TABLE users MODIFY COLUMN points INT NOT NULL DEFAULT 0 COMMENT '消费积分余额（legacy，新逻辑见 user_point）';
ALTER TABLE users MODIFY COLUMN last_login_at DATETIME(6) NULL COMMENT '上次登录时间（赠券回流判定）';

-- ========== branches ==========
ALTER TABLE branches COMMENT = '奶茶分店/网点';
ALTER TABLE branches MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE branches MODIFY COLUMN name VARCHAR(200) NOT NULL COMMENT '分店名称';
ALTER TABLE branches MODIFY COLUMN code VARCHAR(64) NULL UNIQUE COMMENT '分店编码，全局唯一';
ALTER TABLE branches MODIFY COLUMN address VARCHAR(512) NULL COMMENT '门店地址';
ALTER TABLE branches MODIFY COLUMN phone VARCHAR(32) NULL COMMENT '联系电话';
ALTER TABLE branches MODIFY COLUMN status VARCHAR(16) NOT NULL COMMENT '营业状态：OPEN/CLOSED';
ALTER TABLE branches MODIFY COLUMN sort_order INT NOT NULL COMMENT '列表排序权重，升序';
ALTER TABLE branches MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '创建时间';
ALTER TABLE branches MODIFY COLUMN updated_at DATETIME(6) NOT NULL COMMENT '最后更新时间';
ALTER TABLE branches MODIFY COLUMN deleted BIT(1) NOT NULL COMMENT '是否软删除：0 否 1 是';

-- ========== products ==========
ALTER TABLE products COMMENT = '全局商品主档';
ALTER TABLE products MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE products MODIFY COLUMN name VARCHAR(200) NOT NULL COMMENT '商品名称';
ALTER TABLE products MODIFY COLUMN price DECIMAL(10,2) NOT NULL COMMENT '标价（元）';
ALTER TABLE products MODIFY COLUMN description VARCHAR(2048) NOT NULL COMMENT '商品描述';
ALTER TABLE products MODIFY COLUMN image_url VARCHAR(1024) NOT NULL COMMENT '商品图片 URL';
ALTER TABLE products MODIFY COLUMN shelf_status VARCHAR(32) NOT NULL COMMENT '全局上下架：ON_SHELF/OFF_SHELF';
ALTER TABLE products MODIFY COLUMN inventory INT NOT NULL COMMENT '当前可售库存（legacy，分店库存见 branch_products）';
ALTER TABLE products MODIFY COLUMN daily_inventory INT NOT NULL COMMENT '日库存上限（legacy）';
ALTER TABLE products MODIFY COLUMN prep_seconds INT NOT NULL DEFAULT 180 COMMENT '单杯制作时长（秒）';
ALTER TABLE products MODIFY COLUMN is_deleted BIT(1) NOT NULL COMMENT '是否软删除：0 否 1 是';
ALTER TABLE products MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '创建时间';
ALTER TABLE products MODIFY COLUMN updated_at DATETIME(6) NOT NULL COMMENT '最后更新时间';

-- ========== branch_products ==========
ALTER TABLE branch_products COMMENT = '分店维度商品库存与可售状态';
ALTER TABLE branch_products MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE branch_products MODIFY COLUMN branch_id BIGINT NOT NULL COMMENT '分店 ID';
ALTER TABLE branch_products MODIFY COLUMN product_id BIGINT NOT NULL COMMENT '商品 ID';
ALTER TABLE branch_products MODIFY COLUMN inventory INT NOT NULL COMMENT '当前可售库存';
ALTER TABLE branch_products MODIFY COLUMN daily_inventory INT NOT NULL COMMENT '日库存上限';
ALTER TABLE branch_products MODIFY COLUMN sellable_status VARCHAR(16) NOT NULL COMMENT '分店可售状态：ONLINE/OFFLINE';
ALTER TABLE branch_products MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '创建时间';
ALTER TABLE branch_products MODIFY COLUMN updated_at DATETIME(6) NOT NULL COMMENT '最后更新时间';

-- ========== product_option_groups ==========
ALTER TABLE product_option_groups COMMENT = '商品规格栏（如甜度、冰量）';
ALTER TABLE product_option_groups MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE product_option_groups MODIFY COLUMN product_id BIGINT NOT NULL COMMENT '所属商品 ID';
ALTER TABLE product_option_groups MODIFY COLUMN name VARCHAR(100) NOT NULL COMMENT '规格栏名称';
ALTER TABLE product_option_groups MODIFY COLUMN sort_order INT NOT NULL COMMENT '展示排序，升序';

-- ========== product_option_values ==========
ALTER TABLE product_option_values COMMENT = '规格栏下的可选标签';
ALTER TABLE product_option_values MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE product_option_values MODIFY COLUMN group_id BIGINT NOT NULL COMMENT '所属规格栏 ID';
ALTER TABLE product_option_values MODIFY COLUMN label VARCHAR(100) NOT NULL COMMENT '选项展示文案';
ALTER TABLE product_option_values MODIFY COLUMN sort_order INT NOT NULL COMMENT '展示排序，升序';

-- ========== product_tag_definitions ==========
ALTER TABLE product_tag_definitions COMMENT = '商品标签字典（智能点单用）';
ALTER TABLE product_tag_definitions MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE product_tag_definitions MODIFY COLUMN code VARCHAR(64) NOT NULL UNIQUE COMMENT '全局唯一英文键，供 LLM 与规则使用';
ALTER TABLE product_tag_definitions MODIFY COLUMN name VARCHAR(64) NOT NULL COMMENT '中文展示名';
ALTER TABLE product_tag_definitions MODIFY COLUMN category VARCHAR(32) NOT NULL COMMENT '标签分类：category/temperature/price_tier/flavor/feature';
ALTER TABLE product_tag_definitions MODIFY COLUMN sort_order INT NOT NULL DEFAULT 0 COMMENT '展示排序，升序';
ALTER TABLE product_tag_definitions MODIFY COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

-- ========== product_tags ==========
ALTER TABLE product_tags COMMENT = '商品与标签多对多关联';
ALTER TABLE product_tags MODIFY COLUMN product_id BIGINT NOT NULL COMMENT '商品 ID';
ALTER TABLE product_tags MODIFY COLUMN tag_id BIGINT NOT NULL COMMENT '标签 ID';

-- ========== orders ==========
ALTER TABLE orders COMMENT = '顾客订单';
ALTER TABLE orders MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE orders MODIFY COLUMN order_no VARCHAR(48) NOT NULL UNIQUE COMMENT '业务订单号，全局唯一';
ALTER TABLE orders MODIFY COLUMN user_id BIGINT NOT NULL COMMENT '下单顾客 ID';
ALTER TABLE orders MODIFY COLUMN branch_id BIGINT NOT NULL COMMENT '取餐/制作分店 ID';
ALTER TABLE orders MODIFY COLUMN status VARCHAR(32) NOT NULL COMMENT '订单状态：PENDING_PAYMENT/PREPARING/PICKED_UP/CANCELLED 等';
ALTER TABLE orders MODIFY COLUMN total_amount DECIMAL(10,2) NOT NULL COMMENT '应付总额（元，过渡期与 payable_amount 同步）';
ALTER TABLE orders MODIFY COLUMN subtotal_amount DECIMAL(10,2) NOT NULL COMMENT '商品原价合计（元），创建订单时写入';
ALTER TABLE orders MODIFY COLUMN coupon_discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '支付时优惠券抵扣额快照（元）';
ALTER TABLE orders MODIFY COLUMN payable_amount DECIMAL(10,2) NOT NULL COMMENT '顾客实付金额（元，券后应付）';
ALTER TABLE orders MODIFY COLUMN user_coupon_id BIGINT NULL COMMENT '支付核销的用户优惠券 id';
ALTER TABLE orders MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '下单时间';
ALTER TABLE orders MODIFY COLUMN updated_at DATETIME(6) NOT NULL COMMENT '最后更新时间';
ALTER TABLE orders MODIFY COLUMN paid_at DATETIME(6) NULL COMMENT '支付成功时间';
ALTER TABLE orders MODIFY COLUMN prep_seconds_total INT NULL COMMENT '支付时本单制作秒数快照';
ALTER TABLE orders MODIFY COLUMN estimated_pickup_at DATETIME(6) NULL COMMENT '预估取餐时刻';
ALTER TABLE orders MODIFY COLUMN picked_up_at DATETIME(6) NULL COMMENT '确认已取餐时刻';
ALTER TABLE orders MODIFY COLUMN cancelled_at DATETIME(6) NULL COMMENT '取消/退单时间';
ALTER TABLE orders MODIFY COLUMN cancel_reason VARCHAR(48) NULL COMMENT '取消原因：TIMEOUT_CLOSE/USER_CANCEL/USER_PAY_WINDOW/STOCK_ERROR 等';

-- ========== order_items ==========
ALTER TABLE order_items COMMENT = '订单明细行';
ALTER TABLE order_items MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE order_items MODIFY COLUMN order_id BIGINT NOT NULL COMMENT '所属订单 ID';
ALTER TABLE order_items MODIFY COLUMN product_id BIGINT NOT NULL COMMENT '商品 ID';
ALTER TABLE order_items MODIFY COLUMN product_name_snapshot VARCHAR(200) NOT NULL COMMENT '下单时商品名称快照';
ALTER TABLE order_items MODIFY COLUMN unit_price_snapshot DECIMAL(10,2) NOT NULL COMMENT '下单时单价快照（元）';
ALTER TABLE order_items MODIFY COLUMN quantity INT NOT NULL COMMENT '购买数量';
ALTER TABLE order_items MODIFY COLUMN line_total DECIMAL(10,2) NOT NULL COMMENT '行小计（元）';
ALTER TABLE order_items MODIFY COLUMN options_snapshot TEXT NULL COMMENT '下单时规格选项快照（JSON 数组）';

-- ========== cart_items ==========
ALTER TABLE cart_items COMMENT = '顾客购物车行';
ALTER TABLE cart_items MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE cart_items MODIFY COLUMN user_id BIGINT NOT NULL COMMENT '顾客 ID';
ALTER TABLE cart_items MODIFY COLUMN branch_id BIGINT NOT NULL COMMENT '所属分店 ID';
ALTER TABLE cart_items MODIFY COLUMN product_id BIGINT NOT NULL COMMENT '商品 ID';
ALTER TABLE cart_items MODIFY COLUMN quantity INT NOT NULL COMMENT '数量';
ALTER TABLE cart_items MODIFY COLUMN selected_option_value_ids_json VARCHAR(512) NOT NULL COMMENT '已选规格值 ID 升序 JSON 数组，无规格为 []';
ALTER TABLE cart_items MODIFY COLUMN status VARCHAR(24) NOT NULL COMMENT '行状态：IN_CART/PENDING_PAYMENT/PAID';
ALTER TABLE cart_items MODIFY COLUMN order_id BIGINT NULL COMMENT '关联订单 ID（下单后回填）';
ALTER TABLE cart_items MODIFY COLUMN product_name_snapshot VARCHAR(200) NOT NULL COMMENT '加购时商品名称快照';
ALTER TABLE cart_items MODIFY COLUMN unit_price_snapshot DECIMAL(10,2) NOT NULL COMMENT '加购时单价快照（元）';
ALTER TABLE cart_items MODIFY COLUMN image_url_snapshot VARCHAR(1024) NOT NULL COMMENT '加购时商品图片 URL 快照';
ALTER TABLE cart_items MODIFY COLUMN options_label_snapshot VARCHAR(512) NOT NULL COMMENT '已选规格展示文案快照';
ALTER TABLE cart_items MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '加入购物车时间';
ALTER TABLE cart_items MODIFY COLUMN updated_at DATETIME(6) NOT NULL COMMENT '最后更新时间';

-- ========== coupon ==========
ALTER TABLE coupon COMMENT = '积分兑换优惠券模板';
ALTER TABLE coupon MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE coupon MODIFY COLUMN title VARCHAR(128) NOT NULL COMMENT '优惠券标题';
ALTER TABLE coupon MODIFY COLUMN deduct_amount DECIMAL(10,2) NOT NULL COMMENT '抵扣金额（元）';
ALTER TABLE coupon MODIFY COLUMN points_required INT NOT NULL COMMENT '兑换所需积分';
ALTER TABLE coupon MODIFY COLUMN valid_until DATE NOT NULL COMMENT '有效期截止日期';
ALTER TABLE coupon MODIFY COLUMN listed_at DATETIME(6) NOT NULL COMMENT '上架时间';
ALTER TABLE coupon MODIFY COLUMN status VARCHAR(16) NOT NULL COMMENT '上架状态：ON_SHELF/OFF_SHELF';
ALTER TABLE coupon MODIFY COLUMN issue_channel VARCHAR(32) NOT NULL DEFAULT 'POINTS_MALL' COMMENT '发放渠道：POINTS_MALL/PROMO_NEW_USER/PROMO_RETURN_USER';
ALTER TABLE coupon MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '创建时间';
ALTER TABLE coupon MODIFY COLUMN updated_at DATETIME(6) NOT NULL COMMENT '最后更新时间';

-- ========== user_coupon ==========
ALTER TABLE user_coupon COMMENT = '顾客持有的优惠券实例';
ALTER TABLE user_coupon MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE user_coupon MODIFY COLUMN user_id BIGINT NOT NULL COMMENT '持有顾客 ID';
ALTER TABLE user_coupon MODIFY COLUMN coupon_id BIGINT NOT NULL COMMENT '来源优惠券模板 ID';
ALTER TABLE user_coupon MODIFY COLUMN status VARCHAR(16) NOT NULL COMMENT '使用状态：UNUSED/USED/EXPIRED';
ALTER TABLE user_coupon MODIFY COLUMN deduct_amount_snapshot DECIMAL(10,2) NOT NULL COMMENT '领取时抵扣金额快照（元）';
ALTER TABLE user_coupon MODIFY COLUMN valid_until_snapshot DATE NOT NULL COMMENT '领取时有效期截止日期快照';
ALTER TABLE user_coupon MODIFY COLUMN obtained_at DATETIME(6) NOT NULL COMMENT '领取/兑换时间';
ALTER TABLE user_coupon MODIFY COLUMN used_order_id BIGINT NULL COMMENT '核销订单 ID';
ALTER TABLE user_coupon MODIFY COLUMN obtain_source VARCHAR(32) NOT NULL DEFAULT 'REDEEM' COMMENT '获取来源：REDEEM/PROMO_NEW_USER/PROMO_RETURN_USER';

-- ========== points_exchange ==========
ALTER TABLE points_exchange COMMENT = '积分兑换流水';
ALTER TABLE points_exchange MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE points_exchange MODIFY COLUMN user_id BIGINT NOT NULL COMMENT '顾客 ID';
ALTER TABLE points_exchange MODIFY COLUMN target_type VARCHAR(16) NOT NULL COMMENT '兑换目标类型：COUPON 等';
ALTER TABLE points_exchange MODIFY COLUMN target_id BIGINT NOT NULL COMMENT '兑换目标 ID（如 coupon.id）';
ALTER TABLE points_exchange MODIFY COLUMN points_spent INT NOT NULL COMMENT '消耗积分数';
ALTER TABLE points_exchange MODIFY COLUMN exchange_no VARCHAR(32) NOT NULL UNIQUE COMMENT '兑换流水号，全局唯一';
ALTER TABLE points_exchange MODIFY COLUMN user_coupon_id BIGINT NULL COMMENT '生成的 user_coupon ID（兑换券时）';
ALTER TABLE points_exchange MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '兑换时间';

-- ========== user_point ==========
ALTER TABLE user_point COMMENT = '顾客积分余额（与 user_point_log 对账）';
ALTER TABLE user_point MODIFY COLUMN user_id BIGINT NOT NULL COMMENT '顾客 ID，主键';
ALTER TABLE user_point MODIFY COLUMN total_points INT NOT NULL COMMENT '当前积分余额';
ALTER TABLE user_point MODIFY COLUMN updated_at DATETIME(6) NOT NULL COMMENT '余额最后变更时间';

-- ========== user_point_log ==========
ALTER TABLE user_point_log COMMENT = '积分变动明细';
ALTER TABLE user_point_log MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE user_point_log MODIFY COLUMN user_id BIGINT NOT NULL COMMENT '顾客 ID';
ALTER TABLE user_point_log MODIFY COLUMN change_type VARCHAR(16) NOT NULL COMMENT '变动类型：EARN/DEDUCT';
ALTER TABLE user_point_log MODIFY COLUMN delta INT NOT NULL COMMENT '变动积分（获取为正，抵扣为负）';
ALTER TABLE user_point_log MODIFY COLUMN related_no VARCHAR(64) NOT NULL COMMENT '关联业务单号（订单号/兑换号等）';
ALTER TABLE user_point_log MODIFY COLUMN balance_after INT NULL COMMENT '变动后余额快照';
ALTER TABLE user_point_log MODIFY COLUMN remark VARCHAR(255) NULL COMMENT '备注说明';
ALTER TABLE user_point_log MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '记录时间';

-- ========== user_promo_popup_log ==========
ALTER TABLE user_promo_popup_log COMMENT = '赠券弹窗频控与关闭/领取审计';
ALTER TABLE user_promo_popup_log MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE user_promo_popup_log MODIFY COLUMN user_id BIGINT NOT NULL COMMENT '顾客 ID';
ALTER TABLE user_promo_popup_log MODIFY COLUMN popup_date DATE NOT NULL COMMENT '自然日（Asia/Shanghai 时区）';
ALTER TABLE user_promo_popup_log MODIFY COLUMN campaign VARCHAR(32) NULL COMMENT '活动类型：NEW_USER/RETURN_USER';
ALTER TABLE user_promo_popup_log MODIFY COLUMN action VARCHAR(16) NOT NULL COMMENT '动作：SHOWN/DISMISSED/CLAIMED';
ALTER TABLE user_promo_popup_log MODIFY COLUMN return_event_key VARCHAR(64) NULL COMMENT '回流弹窗展示时写入，供领取接口还原事件键';
ALTER TABLE user_promo_popup_log MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '记录时间';

-- ========== user_promo_claim ==========
ALTER TABLE user_promo_claim COMMENT = '赠送券领取审计（新人终身一次；回流按事件一次）';
ALTER TABLE user_promo_claim MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键';
ALTER TABLE user_promo_claim MODIFY COLUMN user_id BIGINT NOT NULL COMMENT '顾客 ID';
ALTER TABLE user_promo_claim MODIFY COLUMN campaign VARCHAR(32) NOT NULL COMMENT '活动类型：NEW_USER/RETURN_USER';
ALTER TABLE user_promo_claim MODIFY COLUMN coupon_id BIGINT NOT NULL COMMENT '优惠券模板 ID';
ALTER TABLE user_promo_claim MODIFY COLUMN user_coupon_id BIGINT NOT NULL COMMENT '生成的用户优惠券 ID';
ALTER TABLE user_promo_claim MODIFY COLUMN return_event_key VARCHAR(64) NOT NULL COMMENT '幂等键：NEW_USER:{userId} 或 {userId}:{上次登录日期}';
ALTER TABLE user_promo_claim MODIFY COLUMN created_at DATETIME(6) NOT NULL COMMENT '领取时间';
