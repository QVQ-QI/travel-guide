import request from './request'

export const auth = {
  captcha: () => request.get('/auth/captcha'),
  login: data => request.post('/auth/login', data),
  register: data => request.post('/auth/register', data),
}
export const userApi = {
  profile: () => request.get('/user/profile'),
  updateProfile: data => request.put('/user/profile', data),
  changePassword: (oldPassword, newPassword) => request.post('/user/password', null, { params: { oldPassword, newPassword } }),
  list: keyword => request.get('/user/admin/list', { params: { keyword } }),
  setStatus: (id, status) => request.put('/user/admin/status', null, { params: { id, status } }),
  setRole: (userId, roleCode) => request.put('/user/admin/role', null, { params: { userId, roleCode } }),
}
export const guideApi = {
  list: params => request.get('/guide/list', { params }),
  detail: id => request.get(`/guide/detail/${id}`),
  categories: () => request.get('/guide/categories'),
  tags: () => request.get('/guide/tags'),
  tagDetail: (id, params) => request.get(`/guide/tag/${id}`, { params }),
  publish: data => request.post('/guide/publish', data),
  update: data => request.put('/guide/update', data),
  remove: id => request.delete(`/guide/delete/${id}`),
  my: params => request.get('/guide/my', { params }),
  adminList: params => request.get('/guide/admin/list', { params }),
  audit: (id, status, remark) => request.post('/guide/admin/audit', null, { params: { id, status, remark } }),
  mark: (id, type, value) => request.post('/guide/admin/mark', null, { params: { id, type, value } }),
  comments: guideId => request.get(`/guide/comments/${guideId}`),
  addComment: data => request.post('/guide/comment', data),
  delComment: id => request.delete(`/guide/comment/${id}`),
  like: (targetType, targetId) => request.post('/guide/like', null, { params: { targetType, targetId } }),
  collect: (targetType, targetId) => request.post('/guide/collect', null, { params: { targetType, targetId } }),
  myCollects: targetType => request.get('/guide/my-collects', { params: { targetType } }),
  myLikes: targetType => request.get('/guide/my-likes', { params: { targetType } }),
}
export const resourceApi = {
  destinations: () => request.get('/destination/list'),
  destinationDetail: id => request.get(`/destination/detail/${id}`),
  search: keyword => request.get('/search', { params: { keyword } }),
  spots: params => request.get('/spot/list', { params }),
  spotDetail: id => request.get(`/spot/detail/${id}`),
  products: spotId => request.get('/product/list', { params: { spotId } }),
  adminDestinations: () => request.get('/admin/destinations'),
  saveDestination: data => request.post('/admin/destination/save', data),
  delDestination: id => request.delete(`/admin/destination/${id}`),
  adminSpots: () => request.get('/admin/spots'),
  saveSpot: data => request.post('/admin/spot/save', data),
  delSpot: id => request.delete(`/admin/spot/${id}`),
  adminProducts: () => request.get('/admin/products'),
  saveProduct: data => request.post('/admin/product/save', data),
  delProduct: id => request.delete(`/admin/product/${id}`),
}
export const orderApi = {
  cart: () => request.get('/order/cart'),
  addCart: (productId, quantity) => request.post('/order/cart/add', null, { params: { productId, quantity } }),
  updateCart: (cartId, quantity, selected) => request.put('/order/cart/update', null, { params: { cartId, quantity, selected } }),
  delCart: id => request.delete(`/order/cart/${id}`),
  submit: data => request.post('/order/submit', data),
  pay: (orderId, payType) => request.post('/order/pay', null, { params: { orderId, payType } }),
  cancel: orderId => request.post('/order/cancel', null, { params: { orderId } }),
  my: params => request.get('/order/my', { params }),
  detail: id => request.get(`/order/${id}`),
  adminList: params => request.get('/order/admin/list', { params }),
  markUsed: orderId => request.post('/order/admin/used', null, { params: { orderId } }),
  stats: () => request.get('/order/admin/stats'),
}
export const reviewApi = {
  submit: data => request.post('/review/submit', data),
  bySpot: (spotId, params) => request.get(`/review/spot/${spotId}`, { params }),
  my: params => request.get('/review/my', { params }),
  pending: () => request.get('/review/pending'),
  adminList: params => request.get('/review/admin/list', { params }),
  setStatus: (id, status) => request.put('/review/admin/status', null, { params: { id, status } }),
  reply: (id, reply) => request.post('/review/admin/reply', null, { params: { id, reply } }),
  del: id => request.delete(`/review/admin/${id}`),
}
export const uploadApi = {
  image: file => { const fd = new FormData(); fd.append('file', file); return request.post('/upload/image', fd) }
}
export const followApi = {
  toggle: userId => request.post(`/follow/${userId}`),
  profile: id => request.get(`/user/${id}/profile`),
  relations: (id, params) => request.get(`/user/${id}/relations`, { params }),
}
export const notifyApi = {
  list: params => request.get('/notification/list', { params }),
  unread: () => request.get('/notification/unread'),
  read: id => request.put(`/notification/read/${id}`),
  readAll: () => request.put('/notification/read-all'),
  remove: id => request.delete(`/notification/${id}`),
}
export const historyApi = {
  record: (targetType, targetId) => request.post('/history/record', null, { params: { targetType, targetId } }),
  list: params => request.get('/history', { params }),
  remove: id => request.delete(`/history/${id}`),
  clear: targetType => request.delete('/history', { params: { targetType } }),
}
export const adminApi = {
  overview: () => request.get('/admin/overview'),
  comments: params => request.get('/admin/comments', { params }),
  delComment: id => request.delete(`/admin/comment/${id}`),
  setCommentStatus: (id, status) => request.put(`/admin/comment/${id}/status`, null, { params: { status } }),
  // 标签 / 分类：攻略发布的字典数据
  tags: params => request.get('/admin/tags', { params }),
  createTag: data => request.post('/admin/tags', data),
  updateTag: (id, data) => request.put(`/admin/tags/${id}`, data),
  delTag: (id, force) => request.delete(`/admin/tags/${id}`, { params: { force } }),
  categories: () => request.get('/admin/categories'),
  createCategory: data => request.post('/admin/categories', data),
  updateCategory: (id, data) => request.put(`/admin/categories/${id}`, data),
  delCategory: id => request.delete(`/admin/categories/${id}`),
}
export const couponApi = {
  center: () => request.get('/coupon/center'),
  receive: couponId => request.post(`/coupon/receive/${couponId}`),
  my: status => request.get('/coupon/my', { params: { status } }),
  usable: (amount, cartIds) => request.get('/coupon/usable', { params: { amount, cartIds } }),
  adminList: () => request.get('/coupon/admin/list'),
  save: data => request.post('/coupon/admin/save', data),
  setStatus: (id, status) => request.put('/coupon/admin/status', null, { params: { id, status } }),
  del: id => request.delete(`/coupon/admin/${id}`),
}
export const refundApi = {
  apply: (orderId, reason) => request.post('/refund/apply', null, { params: { orderId, reason } }),
  my: params => request.get('/refund/my', { params }),
  adminList: params => request.get('/refund/admin/list', { params }),
  pending: () => request.get('/refund/admin/pending'),
  audit: (id, pass, rejectReason) => request.post('/refund/admin/audit', null, { params: { id, pass, rejectReason } }),
}
export const reportApi = {
  submit: data => request.post('/report/submit', data),
  appeal: data => request.post('/report/appeal', data),
  mine: params => request.get('/report/mine', { params }),
  adminList: params => request.get('/report/admin/list', { params }),
  detail: id => request.get(`/report/admin/detail/${id}`),
  handle: (id, pass, action, remark) => request.post('/report/admin/handle', null, { params: { id, pass, action, remark } }),
  stats: () => request.get('/report/admin/stats'),
  pending: () => request.get('/report/admin/pending'),
}
