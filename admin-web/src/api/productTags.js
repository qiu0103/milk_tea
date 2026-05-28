import api from './client'

/** 获取商品标签字典（按 category 分组展示） */
export async function fetchProductTags() {
  const { data } = await api.get('/admin/product-tags')
  return data
}
