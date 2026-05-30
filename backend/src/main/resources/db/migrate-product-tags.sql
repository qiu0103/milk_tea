-- 商品标签字典与商品-标签关联（智能点单）
CREATE TABLE IF NOT EXISTS product_tag_definitions (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
  code VARCHAR(64) NOT NULL COMMENT '全局唯一英文键，供 LLM 与规则使用',
  name VARCHAR(64) NOT NULL COMMENT '中文展示名',
  category VARCHAR(32) NOT NULL COMMENT '标签分类：category/temperature/price_tier/flavor/feature',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '展示排序，升序',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  UNIQUE KEY uk_tag_code (code)
) COMMENT='商品标签字典（智能点单用）';

CREATE TABLE IF NOT EXISTS product_tags (
  product_id BIGINT NOT NULL COMMENT '商品 ID',
  tag_id BIGINT NOT NULL COMMENT '标签 ID',
  PRIMARY KEY (product_id, tag_id),
  CONSTRAINT fk_pt_product FOREIGN KEY (product_id) REFERENCES products(id),
  CONSTRAINT fk_pt_tag FOREIGN KEY (tag_id) REFERENCES product_tag_definitions(id)
) COMMENT='商品与标签多对多关联';
