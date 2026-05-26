<script>
export default {
  /** 处理launch。 */
  onLaunch() {},
  /** 处理show。 */
  onShow() {},
  /** 处理hide。 */
  onHide() {}
}
</script>

<style lang="scss">
page {
  background-color: #f5f5f5;
}

/* Tab 栏：接近瑞幸 — 轻顶边、略收紧的图标与文案 */
uni-tabbar .uni-tabbar {
  box-shadow: 0 -1px 0 rgba(0, 0, 0, 0.04);
}

uni-tabbar .uni-tabbar__icon img {
  object-fit: contain;
  display: block;
}
</style>
