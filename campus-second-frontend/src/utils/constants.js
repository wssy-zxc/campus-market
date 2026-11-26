/**
 * 用户角色。取值必须和后端 com.campus.market.common.RoleConstants 保持一致。
 *
 * 校园二手平台只有两种身份，学生买卖一体：同一个账号既能下单买别人的闲置，
 * 也能直接发布自己的闲置，不用再单独申请卖家资格。
 */
export const ROLES = {
  USER: 0, // 学生：浏览、下单、发布闲置，管理自己的商品与订单
  ADMIN: 1 // 管理员：用户管理、闲置审核、订单纠纷、系统配置，自己不发布商品
}

/**
 * 商品成色（新旧程度）。取值和后端 product.productCondition 对应。
 * 二手平台的核心字段：买家一眼看出东西新不新。
 */
export const CONDITION = {
  NEW: 0,
  NINETY_FIVE: 1,
  NINETY: 2,
  EIGHTY: 3,
  BELOW_EIGHTY: 4
}

export const CONDITION_LABELS = {
  [CONDITION.NEW]: '全新',
  [CONDITION.NINETY_FIVE]: '95新',
  [CONDITION.NINETY]: '9成新',
  [CONDITION.EIGHTY]: '8成新',
  [CONDITION.BELOW_EIGHTY]: '7成新及以下'
}

/** 是否可小刀（可议价）。0-不可，1-可 */
export const CAN_BARGAIN = {
  NO: 0,
  YES: 1
}

export const CAN_BARGAIN_LABELS = {
  [CAN_BARGAIN.NO]: '不可议价',
  [CAN_BARGAIN.YES]: '可小刀'
}

/** 校园二手平台常见分类（发布/筛选共用） */
export const CAMPUS_CATEGORIES = [
  '教材书籍', '数码电子', '自行车', '宿舍用品', '服饰鞋包', '考研资料', '其他'
]

/** 角色的中文名 */
export const ROLE_LABELS = {
  [ROLES.USER]: '学生',
  [ROLES.ADMIN]: '管理员'
}

export const ROLE_TAG_TYPES = {
  [ROLES.USER]: 'info',
  [ROLES.ADMIN]: 'danger'
}

/** 是否已登录（能进后台）。学生和管理员共用一套后台，只看的到的数据范围不同。 */
export function canManage(role) {
  return role != null
}

export function isAdmin(role) {
  return role === ROLES.ADMIN
}

export function isStudent(role) {
  return role === ROLES.USER
}

/**
 * 登录后该落在哪一页。
 * 学生和管理员都进 /admin，只是菜单不同：管理员看平台整体数据，学生看自己的闲置和订单。
 */
export function adminHome(role) {
  return canManage(role) ? '/admin' : '/'
}

/**
 * 审核状态。取值必须和后端 com.campus.market.common.AuditStatus 保持一致。
 * 现在只剩闲置审核用得上（product.audit_status）：发布即上架，审核留给事后。
 */
export const AUDIT_STATUS = {
  PENDING: 0,
  APPROVED: 1,
  REJECTED: 2
}

export const AUDIT_TAG_TYPES = {
  [AUDIT_STATUS.PENDING]: 'warning',
  [AUDIT_STATUS.APPROVED]: 'success',
  [AUDIT_STATUS.REJECTED]: 'danger'
}

/** 商品审核用的文案：同一个状态，商品上叫「已驳回」更贴切 */
export const PRODUCT_AUDIT_LABELS = {
  [AUDIT_STATUS.PENDING]: '待审核',
  [AUDIT_STATUS.APPROVED]: '已通过',
  [AUDIT_STATUS.REJECTED]: '已驳回'
}

/**
 * 账号状态。取值必须和后端 com.campus.market.common.UserStatus 保持一致。
 * 管理员禁用违规账号用，被禁用的不能登录，已登录的也会立刻失效。
 */
export const USER_STATUS = {
  DISABLED: 0,
  NORMAL: 1
}

export const USER_STATUS_LABELS = {
  [USER_STATUS.DISABLED]: '已禁用',
  [USER_STATUS.NORMAL]: '正常'
}

/**
 * 订单纠纷状态。取值必须和后端 com.campus.market.common.DisputeStatus 保持一致。
 * 买卖双方协商不下来时管理员介入，处理说明两边都能看到。
 */
export const DISPUTE_STATUS = {
  NONE: 0,
  PROCESSING: 1,
  RESOLVED: 2
}

export const DISPUTE_LABELS = {
  [DISPUTE_STATUS.NONE]: '无纠纷',
  [DISPUTE_STATUS.PROCESSING]: '平台介入中',
  [DISPUTE_STATUS.RESOLVED]: '已处理'
}

export const DISPUTE_TAG_TYPES = {
  [DISPUTE_STATUS.NONE]: 'info',
  [DISPUTE_STATUS.PROCESSING]: 'warning',
  [DISPUTE_STATUS.RESOLVED]: 'success'
}

/** 订单状态：和后端 OrderServiceImpl 里的状态值对应 */
export const ORDER_STATUS_MAP = {
  0: { label: '待付款', type: 'warning' },
  1: { label: '待交付', type: 'primary' },
  2: { label: '已交付', type: 'primary' },
  3: { label: '已完成', type: 'success' },
  4: { label: '已取消', type: 'info' },
  5: { label: '取消待确认', type: 'danger' }
}

/**
 * 资金结算状态。取值必须和后端 com.campus.market.common.SettleStatus 保持一致。
 *
 * 校园集市走平台资金托管：买家付款后钱由平台保管，买家确认收到后
 * 管理员才放款给卖家。所以「买家说收到了」和「卖家拿到钱」是两件事。
 */
export const SETTLE_STATUS = {
  PENDING: 0,
  SETTLED: 1
}

/** 交易流程四步，订单详情里用来画进度。学生看自己的单，管理员看全平台的单。 */
export const TRADE_STEPS = [
  { title: '买家付款', desc: '款项由平台托管' },
  { title: '卖家交付', desc: '按约定地点当面交易' },
  { title: '确认收到', desc: '买家确认东西没问题' },
  { title: '平台放款', desc: '管理员结算给卖家' }
]

/** 订单走到第几步了，用于高亮进度条。取消的单返回 -1。 */
export function tradeStepIndex(status) {
  switch (status) {
    case 0: return 0
    case 1: return 1
    case 2: return 2
    case 3: return 3
    case 5: return 1 // 取消待确认：还没交付，进度停在「卖家交付」之前
    default: return -1
  }
}

/**
 * 退款状态。取值必须和后端 com.campus.market.common.RefundStatus 保持一致。
 * 买家申请，卖家在订单管理里同意或拒绝。
 */
export const REFUND_STATUS = {
  NONE: 0,
  PENDING: 1,
  REFUNDED: 4,
  REJECTED: 3
}

export const REFUND_LABELS = {
  [REFUND_STATUS.NONE]: '无退款',
  [REFUND_STATUS.PENDING]: '退款申请中',
  [REFUND_STATUS.REFUNDED]: '已退款',
  [REFUND_STATUS.REJECTED]: '退款被拒'
}

export const REFUND_TAG_TYPES = {
  [REFUND_STATUS.NONE]: 'info',
  [REFUND_STATUS.PENDING]: 'warning',
  [REFUND_STATUS.REFUNDED]: 'success',
  [REFUND_STATUS.REJECTED]: 'danger'
}

/** 退款类型：1-仅退款，2-退货退款 */
export const REFUND_TYPE = {
  MONEY_ONLY: 1,
  RETURN_GOODS: 2
}

export const REFUND_TYPE_LABELS = {
  [REFUND_TYPE.MONEY_ONLY]: '仅退款',
  [REFUND_TYPE.RETURN_GOODS]: '退货退款'
}

/** 支付方式。后端的 PayRequest 用同样的取值校验。 */
export const PAY_METHODS = [
  { value: 'alipay', label: '支付宝', desc: '推荐使用支付宝扫码支付' },
  { value: 'wechat', label: '微信支付', desc: '微信扫码即可完成付款' },
  { value: 'card', label: '银行卡', desc: '支持储蓄卡与信用卡' }
]

export const PAY_METHOD_LABELS = {
  alipay: '支付宝',
  wechat: '微信支付',
  card: '银行卡'
}
