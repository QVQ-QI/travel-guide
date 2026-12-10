import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

const routes = [
  { path: '/', name: 'Home', component: () => import('../views/Home.vue'), meta: { title: '首页' } },
  { path: '/login', name: 'Login', component: () => import('../views/Login.vue'), meta: { title: '登录' } },
  { path: '/register', name: 'Register', component: () => import('../views/Register.vue'), meta: { title: '注册' } },
  { path: '/guides', name: 'Guides', component: () => import('../views/Guides.vue'), meta: { title: '攻略' } },
  { path: '/tags', name: 'Tags', component: () => import('../views/Tags.vue'), meta: { title: '标签' } },
  { path: '/tag/:id', name: 'TagDetail', component: () => import('../views/TagDetail.vue'), meta: { title: '标签' } },
  { path: '/guide/:id', name: 'GuideDetail', component: () => import('../views/GuideDetail.vue'), meta: { title: '攻略详情' } },
  { path: '/guide/edit/:id?', name: 'GuideEdit', component: () => import('../views/GuideEdit.vue'), meta: { title: '写攻略', requiresLogin: true } },
  { path: '/spots', name: 'Spots', component: () => import('../views/Spots.vue'), meta: { title: '景点' } },
  { path: '/destinations', name: 'Destinations', component: () => import('../views/Destinations.vue'), meta: { title: '目的地' } },
  { path: '/destination/:id', name: 'DestinationDetail', component: () => import('../views/DestinationDetail.vue'), meta: { title: '目的地' } },
  { path: '/spot/:id', name: 'SpotDetail', component: () => import('../views/SpotDetail.vue'), meta: { title: '景点详情' } },
  { path: '/search', name: 'Search', component: () => import('../views/Search.vue'), meta: { title: '搜索' } },
  { path: '/cart', name: 'Cart', component: () => import('../views/Cart.vue'), meta: { title: '购物车', requiresLogin: true } },
  { path: '/coupons', name: 'Coupons', component: () => import('../views/Coupons.vue'), meta: { title: '领券中心' } },
  { path: '/my-coupons', name: 'MyCoupons', component: () => import('../views/MyCoupons.vue'), meta: { title: '我的优惠券', requiresLogin: true } },
  { path: '/orders', name: 'Orders', component: () => import('../views/Orders.vue'), meta: { title: '我的订单', requiresLogin: true } },
  { path: '/order/:id', name: 'OrderDetail', component: () => import('../views/OrderDetail.vue'), meta: { title: '订单详情', requiresLogin: true } },
  { path: '/profile', name: 'Profile', component: () => import('../views/Profile.vue'), meta: { title: '个人中心', requiresLogin: true } },
  { path: '/my-guides', name: 'MyGuides', component: () => import('../views/MyGuides.vue'), meta: { title: '我的攻略', requiresLogin: true } },
  { path: '/my-collects', name: 'MyCollects', component: () => import('../views/MyCollects.vue'), meta: { title: '我的收藏', requiresLogin: true } },
  { path: '/my-likes', name: 'MyLikes', component: () => import('../views/MyLikes.vue'), meta: { title: '我赞过的', requiresLogin: true } },
  { path: '/history', name: 'History', component: () => import('../views/History.vue'), meta: { title: '浏览足迹', requiresLogin: true } },
  { path: '/my-reviews', name: 'MyReviews', component: () => import('../views/MyReviews.vue'), meta: { title: '我的评价', requiresLogin: true } },
  { path: '/user/:id', name: 'UserProfile', component: () => import('../views/UserProfile.vue'), meta: { title: '作者主页' } },
  { path: '/notifications', name: 'Notifications', component: () => import('../views/Notifications.vue'), meta: { title: '消息中心', requiresLogin: true } },
  { path: '/my-reports', name: 'MyReports', component: () => import('../views/MyReports.vue'), meta: { title: '举报与申诉', requiresLogin: true } },
  {
    path: '/admin',
    component: () => import('../views/admin/AdminLayout.vue'),
    meta: { requiresAdmin: true },
    redirect: '/admin/dashboard',
    children: [
      { path: 'dashboard', name: 'AdminDashboard', component: () => import('../views/admin/Dashboard.vue'), meta: { title: '数据看板' } },
      { path: 'guides', name: 'AdminGuides', component: () => import('../views/admin/Guides.vue'), meta: { title: '攻略审核' } },
      { path: 'comments', name: 'AdminComments', component: () => import('../views/admin/Comments.vue'), meta: { title: '评论管理' } },
      { path: 'reviews', name: 'AdminReviews', component: () => import('../views/admin/Reviews.vue'), meta: { title: '评价管理' } },
      { path: 'tags', name: 'AdminTags', component: () => import('../views/admin/Tags.vue'), meta: { title: '标签管理' } },
      { path: 'categories', name: 'AdminCategories', component: () => import('../views/admin/Categories.vue'), meta: { title: '分类管理' } },
      { path: 'reports', name: 'AdminReports', component: () => import('../views/admin/Reports.vue'), meta: { title: '举报处理' } },
      { path: 'users', name: 'AdminUsers', component: () => import('../views/admin/Users.vue'), meta: { title: '用户管理' } },
      { path: 'orders', name: 'AdminOrders', component: () => import('../views/admin/Orders.vue'), meta: { title: '订单管理' } },
      { path: 'refunds', name: 'AdminRefunds', component: () => import('../views/admin/Refunds.vue'), meta: { title: '退款审核' } },
      { path: 'coupons', name: 'AdminCoupons', component: () => import('../views/admin/Coupons.vue'), meta: { title: '优惠券' } },
      { path: 'spots', name: 'AdminSpots', component: () => import('../views/admin/Spots.vue'), meta: { title: '景点管理' } },
      { path: 'products', name: 'AdminProducts', component: () => import('../views/admin/Products.vue'), meta: { title: '票种与库存' } },
      { path: 'destinations', name: 'AdminDestinations', component: () => import('../views/admin/Destinations.vue'), meta: { title: '目的地管理' } },
    ]
  },
  // 兜底：所有未匹配的路径走 404，避免白屏
  { path: '/:pathMatch(.*)*', name: 'NotFound', component: () => import('../views/NotFound.vue'), meta: { title: '页面不存在' } },
]

const router = createRouter({ history: createWebHistory(), routes, scrollBehavior: () => ({ top: 0 }) })

router.beforeEach((to, from, next) => {
  document.title = (to.meta.title || '旅游攻略') + ' - 旅游攻略分享平台'
  const store = useUserStore()
  if (to.meta.requiresLogin && !store.isLogin()) return next({ path: '/login', query: { redirect: to.fullPath } })
  if (to.meta.requiresAdmin && !store.isAdmin()) return next('/')
  next()
})

export default router
