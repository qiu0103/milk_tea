import { request } from '../utils/request'

/**
 * 智能点单：根据自然语言返回 Top3 推荐。
 * @param {number} branchId 当前分店
 * @param {string} query 用户描述（1-500 字）
 */
export function recommend(branchId, query) {
  return request({
    url: '/smart-order/recommend',
    method: 'POST',
    data: { branchId: Number(branchId), query }
  })
}
