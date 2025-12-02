// 转化记录页面的内存状态管理器
// 状态保存在模块变量中，关闭网页时会清空

type TabItem = {
  key: string
  title: string
  adId?: number
}

type FormQuery = {
  adId?: number
  adName?: string
  channelId?: number
  channelIdNum?: number
  companyId?: number
  convertStatus?: number
  beginTime?: string
  endTime?: string
}

type TabContentState = {
  formValues?: FormQuery
  pagination?: { current: number; pageSize: number }
  hasSearched?: boolean
}

type ConvertRecordState = {
  tabs: TabItem[]
  activeTabKey: string
  nextTabId: number
  tabContents: Record<string, TabContentState> // 每个标签页的内容状态
}

// 模块级状态变量（内存中）
let memoryState: ConvertRecordState | null = null

// 初始化状态（如果没有则创建默认值）
function getInitialState(): ConvertRecordState {
  return {
    tabs: [{ key: 'default', title: '转化记录', adId: undefined }],
    activeTabKey: 'default',
    nextTabId: 1,
    tabContents: {},
  }
}

// 获取当前状态
export function getState(): ConvertRecordState {
  if (!memoryState) {
    memoryState = getInitialState()
  }
  return memoryState
}

// 更新状态
export function setState(updater: (state: ConvertRecordState) => ConvertRecordState) {
  if (!memoryState) {
    memoryState = getInitialState()
  }
  memoryState = updater(memoryState)
}

// 清空状态（页面卸载时调用）
export function clearState() {
  memoryState = null
}

// 获取指定标签页的内容状态
export function getTabContentState(tabKey: string): TabContentState {
  const state = getState()
  return state.tabContents[tabKey] || {}
}

// 更新指定标签页的内容状态
export function setTabContentState(tabKey: string, contentState: TabContentState) {
  setState(state => ({
    ...state,
    tabContents: {
      ...state.tabContents,
      [tabKey]: contentState,
    },
  }))
}

// 导出类型供外部使用
export type { TabItem, FormQuery, TabContentState }

// 监听页面卸载事件，清空状态
if (typeof window !== 'undefined') {
  // 页面卸载时清空状态
  window.addEventListener('beforeunload', () => {
    clearState()
  })
  
  // 页面隐藏时也清空（某些浏览器可能会保存标签页状态）
  window.addEventListener('pagehide', () => {
    clearState()
  })
}

