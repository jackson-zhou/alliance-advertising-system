import React, { useEffect, useState, useMemo, useRef } from 'react'
import { Card, Descriptions, Form, Input, Select, Button, message, Tabs, Modal, App } from 'antd'
import { ToolOutlined } from '@ant-design/icons'
import { useSearchParams, useNavigate } from 'react-router-dom'
import { Editor } from '@toast-ui/react-editor'
import '@toast-ui/editor/dist/toastui-editor.css'
import colorSyntax from '@toast-ui/editor-plugin-color-syntax'
import '@toast-ui/editor-plugin-color-syntax/dist/toastui-editor-plugin-color-syntax.css'

const { TextArea } = Input

type AdPromotionDetail = {
  ad_id?: number // advertisement.id (主表主键，用于编辑/删除等操作，广告ID，对外展示)
  ad_name?: string
  company_id?: number
  channel_id?: number
  status?: number
  settle_type?: number
  trace_url?: string
  expose_url?: string
  rta_url?: string
  mock_convert?: string
  mock_type?: number
  deduct_rate?: number
  preview_url?: string
  secret_key?: string
  pkg_name?: string
  click_minute_limit?: number
  click_hour_limit?: number
  click_day_limit?: number
  convert_day_limit?: number
  out_price?: number
  income?: number
  convert_limit?: number
  gen_trace_url?: string
  gen_expose_url?: string
  company_name?: string
  channel_name?: string
}

export default function AdPromotionDetail() {
  const { message } = App.useApp()
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const id = searchParams.get('id')
  const mode = (searchParams.get('mode') || (id ? 'edit' : 'add')) as 'add' | 'edit' | 'view'
  const viewOnly = mode === 'view'

  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<AdPromotionDetail | null>(null)
  const [form] = Form.useForm()
  const [companyOptions, setCompanyOptions] = useState<Array<{ value: number; label: string }>>([])
  const [channelOptions, setChannelOptions] = useState<Array<{ value: number; label: string }>>([])
  const [isDirty, setIsDirty] = useState(false)

  // 三种注意事项的状态
  const [promotionNotesContent, setPromotionNotesContent] = useState('')
  const [companyNotesContent, setCompanyNotesContent] = useState('')
  const [channelNotesContent, setChannelNotesContent] = useState('')
  
  // 当前选中的广告主和媒体ID（用于动态加载注意事项）
  const [currentCompanyId, setCurrentCompanyId] = useState<number | null>(null)
  const [currentChannelId, setCurrentChannelId] = useState<number | null>(null)
  
  // 控制默认显示的标签页
  const [activeNotesTab, setActiveNotesTab] = useState<string>('promotion')

  const [notesLoading, setNotesLoading] = useState(false)
  const editorRef = React.useRef<Editor | null>(null)
  const companyEditorRef = React.useRef<Editor | null>(null)
  const channelEditorRef = React.useRef<Editor | null>(null)
  const [editorHeight, setEditorHeight] = useState<number>(500)
  const resizeStateRef = useRef<{ dragging: boolean; startY: number; startH: number }>({ dragging: false, startY: 0, startH: 500 })

  // 校验相关状态
  const [validationErrors, setValidationErrors] = useState<Array<{
    field: string
    paramName: string
    expectedValue: string
    actualValue: string
    errorMessage: string
    errorPosition?: string
  }>>([])
  const [validating, setValidating] = useState(false)
  const validationTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null)

  // Layout: 两栏与拖拽
  const containerRef = useRef<HTMLDivElement | null>(null)
  const [isSmallScreen, setIsSmallScreen] = useState(false)
  const [leftWidth, setLeftWidth] = useState<number | undefined>(undefined)
  const dragStateRef = useRef<{ dragging: boolean; startX: number; startLeftWidth: number }>({ dragging: false, startX: 0, startLeftWidth: 0 })

  useEffect(() => {
    loadData()
  }, [id, mode])

  useEffect(() => {
    if (id && mode !== 'add' && data) {
      loadAllNotes()
    }
  }, [id, mode, data])

  useEffect(() => {
    loadOptions()
  }, [])

  // 监听注意事项内容变化，更新编辑器内容
  useEffect(() => {
    if (companyEditorRef.current) {
      try {
        const inst: any = (companyEditorRef.current as any)?.getInstance?.()
        if (inst) {
          // 强制只读并同步内容
          if (typeof inst.setReadOnly === 'function') {
            inst.setReadOnly(true)
          }
          inst.setMarkdown(companyNotesContent || '')
        }
      } catch (e) {
        console.error('Update company editor content failed', e)
      }
    }
  }, [companyNotesContent])

  useEffect(() => {
    if (channelEditorRef.current) {
      try {
        const inst: any = (channelEditorRef.current as any)?.getInstance?.()
        if (inst) {
          // 强制只读并同步内容
          if (typeof inst.setReadOnly === 'function') {
            inst.setReadOnly(true)
          }
          inst.setMarkdown(channelNotesContent || '')
        }
      } catch (e) {
        console.error('Update channel editor content failed', e)
      }
    }
  }, [channelNotesContent])

  // 页面关闭/刷新/离开前提示（系统级）
  useEffect(() => {
    const handler = (e: BeforeUnloadEvent) => {
      if (isDirty) {
        e.preventDefault()
        e.returnValue = ''
        return ''
      }
      return undefined
    }
    window.addEventListener('beforeunload', handler)
    return () => window.removeEventListener('beforeunload', handler)
  }, [isDirty])

  // 全局快捷键：Ctrl/Cmd+S 保存；Ctrl/Cmd+W 关闭（导航返回列表，未保存时确认）
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const isMac = navigator.platform.toLowerCase().includes('mac')
      const saveCombo = (isMac ? e.metaKey : e.ctrlKey) && (e.key === 's' || e.key === 'S')
      const closeCombo = (isMac ? e.metaKey : e.ctrlKey) && (e.key === 'w' || e.key === 'W')
      if (saveCombo) {
        e.preventDefault()
          ; (form as any).submit?.()
      } else if (closeCombo) {
        e.preventDefault()
        const doLeave = () => {
          const searchParamsStr = buildReturnSearchParams()
          navigate(`/ad-promotion${searchParamsStr ? '?' + searchParamsStr : ''}`)
        }
        if (isDirty) {
          Modal.confirm({
            title: '有未保存的更改，确定要离开吗？',
            okText: '离开',
            cancelText: '取消',
            onOk: doLeave
          })
        } else {
          doLeave()
        }
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [isDirty, form, navigate])

  // 构建返回列表页的查询条件参数
  const buildReturnSearchParams = () => {
    const params = new URLSearchParams()
    const searchAdId = searchParams.get('search_adId')
    const searchAdName = searchParams.get('search_adName')
    const searchCompanyId = searchParams.get('search_companyId')
    const searchChannelId = searchParams.get('search_channelId')
    const searchStatus = searchParams.get('search_status')
    const searchRemark = searchParams.get('search_remark')
    const searchTraceUrl = searchParams.get('search_traceUrl')
    const searchSecretKey = searchParams.get('search_secretKey')
    const selectedId = searchParams.get('selectedId')
    if (searchAdId) params.set('search_adId', searchAdId)
    if (searchAdName) params.set('search_adName', searchAdName)
    if (searchCompanyId) params.set('search_companyId', searchCompanyId)
    if (searchChannelId) params.set('search_channelId', searchChannelId)
    if (searchStatus !== null) params.set('search_status', searchStatus)
    if (searchRemark) params.set('search_remark', searchRemark)
    if (searchTraceUrl) params.set('search_traceUrl', searchTraceUrl)
    if (searchSecretKey) params.set('search_secretKey', searchSecretKey)
    // 保存选中的记录ID
    if (selectedId) {
      params.set('selectedId', selectedId)
    } else if (id) {
      // 如果没有从列表页传递的selectedId，使用当前详情页的id
      params.set('selectedId', id)
    }
    return params.toString()
  }

  // 工具：URL 规范化（去空格、全角转半角等）
  const normalizeUrl = (input?: string): string => {
    if (!input) return ''
    let s = String(input)
    // 去除首尾空白与换行，移除中间所有空白字符
    s = s.trim().replace(/\s+/g, '')
    // 常见全角符号转半角
    const map: Record<string, string> = {
      '：': ':', '；': ';', '，': ',', '。': '.', '？': '?', '！': '!', '（': '(', '）': ')', '【': '[', '】': ']', '｛': '{', '｝': '}',
      '＋': '+', '＝': '=', '＆': '&', '％': '%', '＃': '#', '＠': '@', '／': '/', '、': ',', '“': '"', '”': '"', '‘': '\'', '’': '\''
    }
    s = s.replace(/[：；，。？！（）【】｛｝＋＝＆％＃＠／、“”‘’、]/g, (ch) => map[ch] || ch)
    // 修复 http(s) 全角冒号
    s = s.replace(/^https?：\/\//i, (m) => m.replace('：', ':'))
    return s
  }

  // 实时检测：是否需要提示“刷新生成”
  const [traceNeedsTip, setTraceNeedsTip] = useState(false)
  const [exposeNeedsTip, setExposeNeedsTip] = useState(false)

  const needsRefreshTip = (input?: string): boolean => {
    if (!input) return false
    let s = String(input).trim()
    const isMacroValue = (v: string) => {
      if (!v) return false
      try { v = decodeURIComponent(v) } catch { }
      v = v.trim()
      // 放宽规则：只要值以下划线开头并以下划线结尾，即视为宏
      if (v.length < 2) return false
      return v[0] === '_' && v[v.length - 1] === '_'
    }
    try {
      if (s.includes('?')) {
        const url = new URL(s)
        for (const [, value] of url.searchParams.entries()) {
          if (isMacroValue(value)) return true
        }
      } else if (s.includes('=')) {
        const parts = s.split('&')
        for (const part of parts) {
          const [, v] = part.split('=')
          if (v && isMacroValue(v)) return true
        }
      }
    } catch {
      if (s.includes('&') || s.includes('=')) {
        const parts = s.split('&')
        for (const part of parts) {
          const [, v] = part.split('=')
          if (v && isMacroValue(v)) return true
        }
      }
    }
    return false
  }

  const traceDebounceRef = useRef<any>(null)
  const exposeDebounceRef = useRef<any>(null)

  const [traceRefreshing, setTraceRefreshing] = useState(false)
  const [exposeRefreshing, setExposeRefreshing] = useState(false)

  const handleUrlChange = (field: 'trace_url' | 'expose_url', e?: React.ChangeEvent<HTMLTextAreaElement>) => {
    const val: string | undefined = e?.target?.value ?? form.getFieldValue(field)
    setIsDirty(true)
    const need = needsRefreshTip(val)
    if (field === 'trace_url') setTraceNeedsTip(need)
    else setExposeNeedsTip(need)
    // 输入停止1秒后，自动生成媒体链接（与旧版行为一致）
    if (id && val && val.trim()) {
      if (field === 'trace_url') {
        if (traceDebounceRef.current) clearTimeout(traceDebounceRef.current)
        traceDebounceRef.current = setTimeout(() => generateMediaLinks('trace'), 1000)
      } else {
        if (exposeDebounceRef.current) clearTimeout(exposeDebounceRef.current)
        exposeDebounceRef.current = setTimeout(() => generateMediaLinks('expose'), 1000)
      }
    }
  }

  // 自动生成媒体链接
  const generateMediaLinks = async (type: 'trace' | 'expose') => {
    if (!id) return // 新增模式没有 id，跳过本地自动生成
    try {
      const adId = form.getFieldValue('ad_id') // 使用 advertisement.id
      if (!adId) return // 如果没有 ad_id，跳过生成
      if (type === 'trace') {
        const url: string | undefined = form.getFieldValue('trace_url')
        const norm = normalizeUrl(url)
        if (!norm) return
        const fd = new FormData()
        fd.append('traceUrl', norm)
        fd.append('adId', String(adId))
        const resp = await fetch('/ad-promotion/api/generate-trace', { method: 'POST', body: fd, credentials: 'include' as RequestCredentials })
        const json = await resp.json().catch(() => ({}))
        if (json.code === 0 && json.genTraceUrl) {
          form.setFieldsValue({ gen_trace_url: json.genTraceUrl })
        }
      } else {
        const url: string | undefined = form.getFieldValue('expose_url')
        const norm = normalizeUrl(url)
        if (!norm) return
        const fd = new FormData()
        fd.append('exposeUrl', norm)
        fd.append('adId', String(adId))
        const resp = await fetch('/ad-promotion/api/generate-expose', { method: 'POST', body: fd, credentials: 'include' as RequestCredentials })
        const json = await resp.json().catch(() => ({}))
        if (json.code === 0 && json.genExposeUrl) {
          form.setFieldsValue({ gen_expose_url: json.genExposeUrl })
        }
      }
    } catch { }
  }

  // 刷新：标准化输入并触发一次生成
  const handleRefresh = async (field: 'trace_url' | 'expose_url') => {
    if (field === 'trace_url') setTraceRefreshing(true); else setExposeRefreshing(true)
    try {
      const raw: string | undefined = form.getFieldValue(field)
      let norm = normalizeUrl(raw)
      // 先调用后端自动转换接口，拿到规范化后的模板
      if (norm) {
        try {
          const resp = await fetch(`/admin/api/autoUrl?url=${encodeURIComponent(norm)}`, { credentials: 'include' as RequestCredentials })
          const json = await resp.json().catch(() => ({}))
          if (resp.ok && json.code === 0 && json.data) {
            norm = String(json.data)
          }
        } catch { }
      }
      if (raw !== norm) form.setFieldsValue({ [field]: norm })
      // 更新提示状态
      const need = needsRefreshTip(norm)
      if (field === 'trace_url') setTraceNeedsTip(need); else setExposeNeedsTip(need)
      // 生成对应媒体链接
      if (norm && /^https?:\/\//i.test(norm)) {
        if (field === 'trace_url') await generateMediaLinks('trace'); else await generateMediaLinks('expose')
      }
    } finally {
      if (field === 'trace_url') setTraceRefreshing(false); else setExposeRefreshing(false)
    }
  }

  // 失焦时：校验并规范化输入，同时尝试自动生成媒体链接
  const handleUrlBlur = (field: 'trace_url' | 'expose_url') => {
    const raw: string | undefined = form.getFieldValue(field)
    const norm = normalizeUrl(raw)
    if (raw !== norm) {
      form.setFieldsValue({ [field]: norm })
      setIsDirty(true)
    }
    // blur时也同步更新提示标记
    const need = needsRefreshTip(norm)
    if (field === 'trace_url') setTraceNeedsTip(need)
    else setExposeNeedsTip(need)
    if (norm && !/^https?:\/\//i.test(norm)) {
      message.warning('请输入以 http(s) 开头的链接')
      return
    }
    if (field === 'trace_url') generateMediaLinks('trace')
    else generateMediaLinks('expose')
  }

  // 初次加载或表单赋值后，同步计算提示状态
  useEffect(() => {
    const t = form.getFieldValue('trace_url')
    const e = form.getFieldValue('expose_url')
    setTraceNeedsTip(needsRefreshTip(t))
    setExposeNeedsTip(needsRefreshTip(e))
  }, [data, id])

  // 响应式与拖拽
  useEffect(() => {
    const handleResize = () => {
      const threshold = 600 + 308
      const small = window.innerWidth < threshold
      setIsSmallScreen(small)
      if (small) setLeftWidth(undefined)
    }
    handleResize()
    window.addEventListener('resize', handleResize)
    return () => window.removeEventListener('resize', handleResize)
  }, [])

  const onStartDrag = (e: React.MouseEvent) => {
    if (isSmallScreen) return
    const leftEl = containerRef.current?.querySelector<HTMLDivElement>('.left-column')
    const wrapEl = containerRef.current
    if (!leftEl || !wrapEl) return
    const startLeft = leftEl.getBoundingClientRect().width
    dragStateRef.current = { dragging: true, startX: e.clientX, startLeftWidth: startLeft }
    document.body.style.cursor = 'col-resize'
    document.body.style.userSelect = 'none'
    const onMove = (ev: MouseEvent) => {
      if (!dragStateRef.current.dragging) return
      const delta = ev.clientX - dragStateRef.current.startX
      const containerWidth = wrapEl.getBoundingClientRect().width
      const handleWidth = 8
      const available = containerWidth - handleWidth
      const newLeft = dragStateRef.current.startLeftWidth + delta
      const minLeft = 300
      const minRight = 308
      if (newLeft >= minLeft && (available - newLeft) >= minRight) {
        setLeftWidth(newLeft)
      }
    }
    const onUp = () => {
      dragStateRef.current.dragging = false
      document.body.style.cursor = ''
      document.body.style.userSelect = ''
      document.removeEventListener('mousemove', onMove)
      document.removeEventListener('mouseup', onUp)
    }
    document.addEventListener('mousemove', onMove)
    document.addEventListener('mouseup', onUp)
  }

  const loadData = async () => {
    if (!id || mode === 'add') return
    setLoading(true)
    try {
      // 后端API期望的参数名是adId，而不是id
      const resp = await fetch(`/ad-promotion/api/list?page=1&rows=1&adId=${id}`)
      const json = await resp.json()
      const list = Array.isArray(json?.data) ? json.data : []
      const item = list[0] || null
      setData(item)
      if (item) {
        form.setFieldsValue({
          ad_id: item.ad_id,
          ad_name: item.ad_name,
          company_id: item.company_id,
          channel_id: item.channel_id,
          settle_type: item.settle_type,
          trace_url: item.trace_url,
          expose_url: item.expose_url,
          rta_url: item.rta_url,
          mock_convert: item.mock_convert,
          mock_type: item.mock_type,
          deduct_rate: item.deduct_rate,
          preview_url: item.preview_url,
          secret_key: item.secret_key,
          pkg_name: item.pkg_name,
          click_minute_limit: item.click_minute_limit,
          click_hour_limit: item.click_hour_limit,
          click_day_limit: item.click_day_limit,
          convert_day_limit: item.convert_day_limit,
          out_price: item.out_price,
          income: item.income,
          convert_limit: item.convert_limit,
          gen_trace_url: item.gen_trace_url,
          gen_expose_url: item.gen_expose_url,
          deep_link: item.deep_link,
        })
        
        // 设置当前选中的广告主和媒体ID（用于加载注意事项）
        if (item.company_id) {
          setCurrentCompanyId(item.company_id)
        }
        if (item.channel_id) {
          setCurrentChannelId(item.channel_id)
        }
        
        // 加载完成后触发校验
        setTimeout(() => {
          performValidation()
        }, 300)
      }
    } catch (e) {
      message.error('加载失败')
    } finally {
      setLoading(false)
    }
  }

  const loadOptions = async () => {
    try {
      const [companiesResp, channelsResp] = await Promise.all([
        fetch('/company/api/options').then(r => r.json()).catch(() => ([] as any)),
        fetch('/channel/api/options').then(r => r.json()).catch(() => ([] as any)),
      ])
      const companies = Array.isArray(companiesResp?.data) ? companiesResp.data : (Array.isArray(companiesResp) ? companiesResp : [])
      const channels = Array.isArray(channelsResp?.data) ? channelsResp.data : (Array.isArray(channelsResp) ? channelsResp : [])

      const mappedCompanies = companies.map((c: any) => ({
        label: c.company_name || c.name || String(c.id ?? c.code ?? ''),
        value: Number(c.id ?? c.code)
      })).filter((o: any) => !Number.isNaN(o.value))
      const mappedChannels = channels.map((c: any) => ({
        label: c.channel_name || c.name || String(c.id ?? c.code ?? ''),
        value: Number(c.id ?? c.code)
      })).filter((o: any) => !Number.isNaN(o.value))

      setCompanyOptions(mappedCompanies)
      setChannelOptions(mappedChannels)
    } catch { }
  }

  // 加载广告投放的注意事项
  const loadPromotionNotes = async () => {
    if (!id) return
    try {
      const resp = await fetch(`/ad-promotion/api/notes/${id}`).then(r => r.json()).catch(() => ({}))
      if (resp.code === 0 && resp.data) {
        setPromotionNotesContent(resp.data.content || '')
      }
    } catch (e) {
      console.error('Load promotion notes failed', e)
    }
  }

  // 加载指定广告主的注意事项
  const loadCompanyNotes = async (companyId: number): Promise<string> => {
    if (!companyId) {
      setCompanyNotesContent('')
      return ''
    }
    try {
      const resp = await fetch(`/company/api/notes/${companyId}`).then(r => r.json()).catch(() => ({}))
      if (resp.code === 0 && resp.data) {
        const content = resp.data.content || ''
        setCompanyNotesContent(content)
        return content
      } else {
        setCompanyNotesContent('')
        return ''
      }
    } catch (e) {
      console.error('Load company notes failed', e)
      setCompanyNotesContent('')
      return ''
    }
  }

  // 加载指定媒体的注意事项
  const loadChannelNotes = async (channelId: number): Promise<string> => {
    if (!channelId) {
      setChannelNotesContent('')
      return ''
    }
    try {
      const resp = await fetch(`/channel/api/notes/${channelId}`).then(r => r.json()).catch(() => ({}))
      if (resp.code === 0 && resp.data) {
        const content = resp.data.content || ''
        setChannelNotesContent(content)
        return content
      } else {
        setChannelNotesContent('')
        return ''
      }
    } catch (e) {
      console.error('Load channel notes failed', e)
      setChannelNotesContent('')
      return ''
    }
  }

  // 加载所有注意事项（兼容旧代码）
  const loadAllNotes = async () => {
    if (!id || !data) return
    setNotesLoading(true)
    try {
      // 并行加载三种注意事项
      const [promoNotes, companyNotes, channelNotes] = await Promise.all([
        fetch(`/ad-promotion/api/notes/${id}`).then(r => r.json()).catch(() => ({})),
        data.company_id ? fetch(`/company/api/notes/${data.company_id}`).then(r => r.json()).catch(() => ({})) : Promise.resolve({}),
        data.channel_id ? fetch(`/channel/api/notes/${data.channel_id}`).then(r => r.json()).catch(() => ({})) : Promise.resolve({})
      ])

      // 广告投放注意事项（可编辑）
      if (promoNotes.code === 0 && promoNotes.data) {
        setPromotionNotesContent(promoNotes.data.content || '')
      }

      // 广告主注意事项（只读）
      if (companyNotes.code === 0 && companyNotes.data) {
        setCompanyNotesContent(companyNotes.data.content || '')
      }

      // 媒体注意事项（只读）
      if (channelNotes.code === 0 && channelNotes.data) {
        setChannelNotesContent(channelNotes.data.content || '')
      }

      // 设置当前选中的ID
      setCurrentCompanyId(data.company_id || null)
      setCurrentChannelId(data.channel_id || null)
      
      // 决定默认显示的标签页：优先显示广告主注意事项，其次媒体注意事项，最后是自己的注意事项
      if (companyNotes.code === 0 && companyNotes.data && companyNotes.data.content?.trim()) {
        setActiveNotesTab('company')
      } else if (channelNotes.code === 0 && channelNotes.data && channelNotes.data.content?.trim()) {
        setActiveNotesTab('channel')
      } else {
        setActiveNotesTab('promotion')
      }
    } catch (e) {
      console.error('Load notes failed', e)
    } finally {
      setNotesLoading(false)
    }
  }

  // 高亮 deep link 中的错误值
  const highlightDeepLink = (text: string, actualValue: string): string => {
    if (!text || !actualValue) return text
    
    // 转义实际值用于正则匹配
    const escapedActualValue = actualValue.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
    
    // 转义 HTML 特殊字符
    let highlighted = text.replace(/</g, '&lt;').replace(/>/g, '&gt;')
    
    // 策略1: 匹配未编码的格式 clickid=__CLICKID__ 或 clickid~__CLICKID__
    highlighted = highlighted.replace(
      new RegExp(`(clickid[=~])(${escapedActualValue})(?=[&~%]|$)`, 'gi'),
      (match, prefix, val) => `${prefix}<span style="background-color: #ffccc7; color: #ff4d4f; padding: 2px 4px; border-radius: 2px; font-weight: bold;">${val}</span>`
    )
    
    // 策略2: 匹配 URL 编码的分隔符格式 clickid%7E__CLICKID__ 或 clickid%3D__CLICKID__
    highlighted = highlighted.replace(
      new RegExp(`(clickid(?:%7E|%3D))(${escapedActualValue})(?=%26|$)`, 'gi'),
      (match, prefix, val) => `${prefix}<span style="background-color: #ffccc7; color: #ff4d4f; padding: 2px 4px; border-radius: 2px; font-weight: bold;">${val}</span>`
    )
    
    // 策略3: 匹配编码后的实际值
    const encodedActualValue = encodeURIComponent(actualValue)
    if (encodedActualValue !== actualValue) {
      const escapedEncodedValue = encodedActualValue.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
      highlighted = highlighted.replace(
        new RegExp(`(clickid[=~])(${escapedEncodedValue})(?=[&~%]|$)`, 'gi'),
        (match, prefix, val) => `${prefix}<span style="background-color: #ffccc7; color: #ff4d4f; padding: 2px 4px; border-radius: 2px; font-weight: bold;">${val}</span>`
      )
      highlighted = highlighted.replace(
        new RegExp(`(clickid(?:%7E|%3D))(${escapedEncodedValue})(?=[&~%]|$)`, 'gi'),
        (match, prefix, val) => `${prefix}<span style="background-color: #ffccc7; color: #ff4d4f; padding: 2px 4px; border-radius: 2px; font-weight: bold;">${val}</span>`
      )
    }
    
    // 策略4: 如果还没匹配到，尝试简单的匹配 clickid%7E 或 ~，然后是 actualValue
    if (!highlighted.includes('<span style="background-color: #ffccc7')) {
      highlighted = highlighted.replace(
        new RegExp(`(clickid(?:%7E|~))(${escapedActualValue})`, 'gi'),
        (match, prefix, val) => `${prefix}<span style="background-color: #ffccc7; color: #ff4d4f; padding: 2px 4px; border-radius: 2px; font-weight: bold;">${val}</span>`
      )
      
      // 如果还是没匹配到，尝试直接查找 actualValue（检查前面是否有 clickid）
      if (!highlighted.includes('<span style="background-color: #ffccc7')) {
        const directPattern = new RegExp(`(${escapedActualValue})(?=%26|[&~%]|$)`, 'gi')
        highlighted = highlighted.replace(directPattern, (match, val, offset) => {
          if (match.includes('<span')) return match
          const beforeMatch = highlighted.substring(Math.max(0, offset - 30), offset)
          if (/clickid/i.test(beforeMatch)) {
            return `<span style="background-color: #ffccc7; color: #ff4d4f; padding: 2px 4px; border-radius: 2px; font-weight: bold;">${val}</span>`
          }
          return match
        })
      }
    }
    
    return highlighted
  }

  // 实时校验函数（防抖）
  const performValidation = async () => {
    console.log('[校验] performValidation 被调用')
    if (validationTimerRef.current) {
      clearTimeout(validationTimerRef.current)
    }
    
    validationTimerRef.current = setTimeout(async () => {
      const companyId = form.getFieldValue('company_id')
      const channelId = form.getFieldValue('channel_id')
      const traceUrl = form.getFieldValue('trace_url')
      const exposeUrl = form.getFieldValue('expose_url')
      const deepLink = form.getFieldValue('deep_link')
      
      console.log('[校验] 获取表单值:', { companyId, channelId, traceUrl, exposeUrl, deepLink })
      
      // 如果必要字段为空，不进行校验
      if (!companyId || !channelId) {
        console.log('[校验] 广告主或媒体为空，跳过校验')
        setValidationErrors([])
        return
      }
      
      console.log('[校验] 开始发送校验请求')
      setValidating(true)
      try {
        const formData = new FormData()
        if (companyId) formData.append('company_id', String(companyId))
        if (channelId) formData.append('channel_id', String(channelId))
        if (traceUrl) formData.append('trace_url', traceUrl)
        if (exposeUrl) formData.append('expose_url', exposeUrl)
        if (deepLink) formData.append('deep_link', deepLink)
        
        const resp = await fetch('/ad-promotion/api/validate', {
          method: 'POST',
          body: formData,
          credentials: 'include' as RequestCredentials
        })
        
        const json = await resp.json()
        console.log('[校验] 校验响应:', json)
        if (json.errors && json.errors.length > 0) {
          console.log('[校验] 发现错误:', json.errors)
          setValidationErrors(json.errors)
        } else {
          console.log('[校验] 校验通过')
          setValidationErrors([])
        }
      } catch (e) {
        console.error('[校验] 校验失败', e)
      } finally {
        setValidating(false)
      }
    }, 500) // 500ms 防抖
  }

  // 修复 URL（trace_url 或 expose_url）
  const handleFixUrl = async (fieldName: 'trace_url' | 'expose_url') => {
    const url = form.getFieldValue(fieldName)
    
    if (!url) {
      message.warning(`${fieldName === 'trace_url' ? '广告主监测链接' : '广告主曝光链接'}不能为空`)
      return
    }
    
    // 查找该字段的错误信息，获取期望值
    const errors = validationErrors.filter((e: any) => e.field === fieldName && e.paramName === 'click_id')
    if (errors.length === 0) {
      message.warning('没有找到需要修复的错误')
      return
    }
    
    const expectedValue = errors[0].expectedValue
    
    try {
      const formData = new FormData()
      formData.append('url', url)
      formData.append('expected_value', expectedValue)
      
      const resp = await fetch('/ad-promotion/api/fix-url', {
        method: 'POST',
        body: formData,
        credentials: 'include' as RequestCredentials
      })
      
      const json = await resp.json()
      if (json.code === 0 && json.url) {
        form.setFieldsValue({ [fieldName]: json.url })
        setIsDirty(true)
        message.success('修复成功')
        // 修复后触发校验
        setTimeout(() => performValidation(), 100)
      } else {
        message.error('修复失败: ' + (json.message || '未知错误'))
      }
    } catch (e) {
      message.error('修复失败')
      console.error('修复失败', e)
    }
  }

  // 修复 deep link
  const handleFixDeepLink = async () => {
    const deepLink = form.getFieldValue('deep_link')
    
    if (!deepLink) {
      message.warning('deep link 不能为空')
      return
    }
    
    // 查找错误信息，获取期望值
    const errors = validationErrors.filter((e: any) => e.field === 'deep_link' && e.paramName === 'clickid')
    if (errors.length === 0) {
      message.warning('没有找到需要修复的错误')
      return
    }
    
    const expectedValue = errors[0].expectedValue
    
    try {
      const formData = new FormData()
      formData.append('deep_link', deepLink)
      formData.append('expected_value', expectedValue)
      
      const resp = await fetch('/ad-promotion/api/fix-deeplink-by-expected', {
        method: 'POST',
        body: formData,
        credentials: 'include' as RequestCredentials
      })
      
      const json = await resp.json()
      if (json.code === 0 && json.deep_link) {
        form.setFieldsValue({ deep_link: json.deep_link })
        setIsDirty(true)
        message.success('修复成功')
        // 修复后触发校验
        setTimeout(() => performValidation(), 100)
      } else {
        message.error('修复失败: ' + (json.message || '未知错误'))
      }
    } catch (e) {
      message.error('修复失败')
      console.error('修复失败', e)
    }
  }

  // 使用 Form.useWatch 获取表单值
  const traceUrlValue = Form.useWatch('trace_url', form)
  const exposeUrlValue = Form.useWatch('expose_url', form)
  const deepLinkValue = Form.useWatch('deep_link', form)
  
  // 调试：监听 deepLinkValue 变化
  useEffect(() => {
    console.log('[useWatch] deepLinkValue 变化:', deepLinkValue)
  }, [deepLinkValue])
  
  const onFinish = async (values: any) => {
    setLoading(true)
    try {
      let finalNotesContent = promotionNotesContent
      try {
        const inst: any = (editorRef.current as any)?.getInstance?.()
        if (inst) {
          const md = inst.getMarkdown() || ''
          if (md) finalNotesContent = md
        }
      } catch { }

      const formData = new FormData()
      if (id) formData.append('id', id)

      Object.entries(values).forEach(([k, v]) => {
        if (v !== undefined && v !== null && v !== '') {
          formData.append(k, String(v))
        }
      })

      let url
      if (mode === 'add') {
        url = '/ad-promotion/api/add'
      } else {
        url = '/ad-promotion/api/edit'
      }

      const resp = await fetch(url, {
        method: 'POST',
        body: formData
      })
      const json = await resp.json()

      if (json.code === 0) {
        message.success('保存成功')
        setIsDirty(false)
        setValidationErrors([])
        if (finalNotesContent && id) {
          await saveNotes(id, finalNotesContent)
        }
        const searchParamsStr = buildReturnSearchParams()
        if (!id && json.id) {
          navigate(`/ad-promotion-detail?id=${json.id}&mode=edit${searchParamsStr ? '&' + searchParamsStr : ''}`)
        } else {
          navigate(`/ad-promotion${searchParamsStr ? '?' + searchParamsStr : ''}`)
        }
      } else {
        // 处理校验错误
        if (json.errors && json.errors.length > 0) {
          setValidationErrors(json.errors)
          // 显示错误提示
          const errorMessages = json.errors.map((e: any) => e.errorMessage).join('; ')
          message.error('保存失败: ' + errorMessages)
        } else {
          message.error('保存失败: ' + (json.message || '未知错误'))
        }
      }
    } catch (e) {
      message.error('保存失败')
    } finally {
      setLoading(false)
    }
  }

  const saveNotes = async (promoId: string, content: string) => {
    try {
      const formData = new FormData()
      formData.append('content', content)
      const resp = await fetch(`/ad-promotion/api/notes/${promoId}`, {
        method: 'POST',
        body: formData
      })
      const json = await resp.json()
      if (json.code === 0) {
        setIsDirty(false)
      } else {
        message.error('保存注意事项失败: ' + (json.message || '未知错误'))
        throw new Error(json.message || '保存失败')
      }
    } catch (e) {
      console.error('Save notes failed', e)
      if (!(e instanceof Error && e.message.includes('保存失败'))) {
        message.error('保存注意事项失败')
      }
    }
  }

  // 监听表单值变化，特别是广告主和媒体的选择
  const handleFormValuesChange = async (changedValues: any) => {
    console.log('[表单变化] handleFormValuesChange 触发, changedValues:', changedValues)
    let companyContent: string | null = null
    let channelContent: string | null = null
    
    // 如果广告主变化了
    if ('company_id' in changedValues) {
      console.log('[表单变化] company_id 变化:', changedValues.company_id)
      const newCompanyId = changedValues.company_id
      setCurrentCompanyId(newCompanyId)
      if (newCompanyId) {
        companyContent = await loadCompanyNotes(newCompanyId)
      } else {
        setCompanyNotesContent('')
        companyContent = ''
      }
      // 触发校验
      console.log('[表单变化] 触发校验 (company_id)')
      performValidation()
    }
    
    // 如果媒体变化了
    if ('channel_id' in changedValues) {
      console.log('[表单变化] channel_id 变化:', changedValues.channel_id)
      const newChannelId = changedValues.channel_id
      setCurrentChannelId(newChannelId)
      if (newChannelId) {
        channelContent = await loadChannelNotes(newChannelId)
      } else {
        setChannelNotesContent('')
        channelContent = ''
      }
      // 触发校验
      console.log('[表单变化] 触发校验 (channel_id)')
      performValidation()
    }
    
    // 如果 trace_url、expose_url 或 deep_link 变化了，触发校验
    if ('trace_url' in changedValues || 'expose_url' in changedValues || 'deep_link' in changedValues) {
      console.log('[表单变化] URL 字段变化:', {
        trace_url: changedValues.trace_url,
        expose_url: changedValues.expose_url,
        deep_link: changedValues.deep_link
      })
      console.log('[表单变化] 触发校验 (URL字段)')
      performValidation()
    }
    
    // 如果本次变化加载了新的内容，使用新内容；否则使用state中的现有内容
    const finalCompanyContent = companyContent !== null ? companyContent : companyNotesContent
    const finalChannelContent = channelContent !== null ? channelContent : channelNotesContent
    
    // 根据内容决定切换到哪个标签页
    if (finalCompanyContent?.trim()) {
      setActiveNotesTab('company')
    } else if (finalChannelContent?.trim()) {
      setActiveNotesTab('channel')
    } else {
      setActiveNotesTab('promotion')
    }
  }

  const basicForm = (
    <Form
      form={form}
      layout="vertical"
      onFinish={onFinish}
      onValuesChange={handleFormValuesChange}
      disabled={viewOnly}
    >
      <Form.Item name="ad_id" style={{ display: 'none' }}>
        <Input />
      </Form.Item>
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
        {mode === 'add' ? (
          <Form.Item label="广告ID">
            <Input readOnly value="自动生成" />
          </Form.Item>
        ) : (
          <Form.Item label="广告ID" name="ad_id">
            <Input readOnly />
          </Form.Item>
        )}
        <Form.Item label="广告名" name="ad_name" rules={[{ required: true, message: '请输入广告名称' }]}>
          <Input placeholder="请输入广告名称" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="广告主" name="company_id" rules={[{ required: true, message: '请选择广告主' }]}>
          <Select placeholder="请选择广告主" disabled={viewOnly} options={companyOptions} showSearch filterOption={(input, option) => ((option?.label as string) || '').toLowerCase().includes(input.toLowerCase())} />
        </Form.Item>
        <Form.Item label="媒体" name="channel_id" rules={[{ required: true, message: '请选择媒体' }]}>
          <Select placeholder="请选择媒体" disabled={viewOnly} options={channelOptions} showSearch filterOption={(input, option) => ((option?.label as string) || '').toLowerCase().includes(input.toLowerCase())} />
        </Form.Item>

      </div>

      <div style={{ display: 'flex', flexDirection: 'column' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}>
          <span style={{ fontSize: 14, color: '#666' }}>
            <span style={{ color: '#ff4d4f', marginRight: 4 }}>*</span>
            广告主监测链接
          </span>
          {!viewOnly && (
            <>
              <Button size="small" loading={traceRefreshing} onClick={() => handleRefresh('trace_url')}>刷新</Button>
              {validationErrors.some((e: any) => e.field === 'trace_url' && e.paramName === 'click_id') && (
                <ToolOutlined 
                  style={{ color: '#ff4d4f', cursor: 'pointer', fontSize: 16 }} 
                  title="修复"
                  onClick={() => handleFixUrl('trace_url')}
                />
              )}
            </>
          )}
        </div>
        <div style={{ display: traceNeedsTip ? 'block' : 'none', color: '#ff4d4f', background: '#fff2f0', border: '1px solid #ffccc7', borderRadius: 4, padding: '4px 8px', marginBottom: 6 }}>
          链接地址有宏，记得点击刷新按钮转成正确格式
        </div>
        {validationErrors.filter((e: any) => e.field === 'trace_url').length > 0 && (
          <div style={{ color: '#ff4d4f', background: '#fff2f0', border: '1px solid #ffccc7', borderRadius: 4, padding: '4px 8px', marginBottom: 6 }}>
            {validationErrors.filter((e: any) => e.field === 'trace_url').map((e: any) => e.errorMessage).join('; ')}
          </div>
        )}
        <Form.Item 
          name="trace_url" 
          validateStatus={(traceNeedsTip || validationErrors.some((e: any) => e.field === 'trace_url')) ? 'error' : undefined} 
          rules={[{ required: true, message: '请输入广告主监测链接' }]}
        >
          <div style={{ position: 'relative' }}>
            <TextArea 
              rows={6} 
              placeholder="请输入广告主监测链接" 
              readOnly={viewOnly}
              value={traceUrlValue}
              onChange={(e: any) => {
                handleUrlChange('trace_url', e)
                form.setFieldsValue({ trace_url: e.target.value })
              }}
              onBlur={() => handleUrlBlur('trace_url')}
              style={{ position: 'relative', zIndex: 1 }}
            />
            {validationErrors.filter((e: any) => e.field === 'trace_url').length > 0 && traceUrlValue && (
              <div
                style={{
                  position: 'absolute',
                  top: 0,
                  left: 0,
                  right: 0,
                  bottom: 0,
                  pointerEvents: 'none',
                  padding: '4px 11px',
                  whiteSpace: 'pre-wrap',
                  wordBreak: 'break-all',
                  color: 'transparent',
                  zIndex: 2,
                  fontSize: '14px',
                  lineHeight: '1.5',
                  border: '1px solid transparent',
                  overflow: 'hidden',
                }}
                dangerouslySetInnerHTML={{ 
                  __html: (() => {
                    let highlighted = traceUrlValue.replace(/</g, '&lt;').replace(/>/g, '&gt;')
                    validationErrors.filter((e: any) => e.field === 'trace_url').forEach((error: any) => {
                      if (error.paramName === 'click_id') {
                        highlighted = highlighted.replace(/(click_id=)([^&]*)/gi, (match, param, val) => {
                          return `${param}<span style="background-color: #ffccc7; color: #ff4d4f; padding: 2px 4px; border-radius: 2px;">${val}</span>`
                        })
                      }
                    })
                    return highlighted
                  })()
                }}
              />
            )}
          </div>
        </Form.Item>

      </div>
      <div style={{ display: 'flex', flexDirection: 'column' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}>
          <span style={{ fontSize: 14, color: '#666' }}>广告主曝光链接</span>
          {!viewOnly && (
            <>
              <Button size="small" loading={exposeRefreshing} onClick={() => handleRefresh('expose_url')}>刷新</Button>
              {validationErrors.some((e: any) => e.field === 'expose_url' && e.paramName === 'click_id') && (
                <ToolOutlined 
                  style={{ color: '#ff4d4f', cursor: 'pointer', fontSize: 16 }} 
                  title="修复"
                  onClick={() => handleFixUrl('expose_url')}
                />
              )}
            </>
          )}
        </div>
        <div style={{ display: exposeNeedsTip ? 'block' : 'none', color: '#ff4d4f', background: '#fff2f0', border: '1px solid #ffccc7', borderRadius: 4, padding: '4px 8px', marginBottom: 6 }}>
          链接地址有宏，记得点击刷新按钮转成正确格式
        </div>
        {validationErrors.filter((e: any) => e.field === 'expose_url').length > 0 && (
          <div style={{ color: '#ff4d4f', background: '#fff2f0', border: '1px solid #ffccc7', borderRadius: 4, padding: '4px 8px', marginBottom: 6 }}>
            {validationErrors.filter((e: any) => e.field === 'expose_url').map((e: any) => e.errorMessage).join('; ')}
          </div>
        )}
        <Form.Item 
          name="expose_url" 
          validateStatus={(exposeNeedsTip || validationErrors.some((e: any) => e.field === 'expose_url')) ? 'error' : undefined}
        >
          <div style={{ position: 'relative' }}>
            <TextArea 
              rows={6} 
              placeholder="请输入广告主曝光链接" 
              readOnly={viewOnly}
              value={exposeUrlValue}
              onChange={(e: any) => {
                handleUrlChange('expose_url', e)
                form.setFieldsValue({ expose_url: e.target.value })
              }}
              onBlur={() => handleUrlBlur('expose_url')}
              style={{ position: 'relative', zIndex: 1 }}
            />
            {validationErrors.filter((e: any) => e.field === 'expose_url').length > 0 && exposeUrlValue && (
              <div
                style={{
                  position: 'absolute',
                  top: 0,
                  left: 0,
                  right: 0,
                  bottom: 0,
                  pointerEvents: 'none',
                  padding: '4px 11px',
                  whiteSpace: 'pre-wrap',
                  wordBreak: 'break-all',
                  color: 'transparent',
                  zIndex: 2,
                  fontSize: '14px',
                  lineHeight: '1.5',
                  border: '1px solid transparent',
                  overflow: 'hidden',
                }}
                dangerouslySetInnerHTML={{ 
                  __html: (() => {
                    let highlighted = exposeUrlValue.replace(/</g, '&lt;').replace(/>/g, '&gt;')
                    validationErrors.filter((e: any) => e.field === 'expose_url').forEach((error: any) => {
                      if (error.paramName === 'click_id') {
                        highlighted = highlighted.replace(/(click_id=)([^&]*)/gi, (match, param, val) => {
                          return `${param}<span style="background-color: #ffccc7; color: #ff4d4f; padding: 2px 4px; border-radius: 2px;">${val}</span>`
                        })
                      }
                    })
                    return highlighted
                  })()
                }}
              />
            )}
          </div>
        </Form.Item>

        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}>
          <span style={{ fontSize: 14, color: '#666' }}>
            deep link
          </span>
          {!viewOnly && validationErrors.some((e: any) => e.field === 'deep_link') && (
            <ToolOutlined 
              style={{ color: '#ff4d4f', cursor: 'pointer', fontSize: 16 }} 
              title="修复"
              onClick={handleFixDeepLink}
            />
          )}
        </div>
        {validationErrors.filter((e: any) => e.field === 'deep_link').length > 0 && (
          <div style={{ color: '#ff4d4f', background: '#fff2f0', border: '1px solid #ffccc7', borderRadius: 4, padding: '4px 8px', marginBottom: 6 }}>
            {validationErrors.filter((e: any) => e.field === 'deep_link').map((e: any) => e.errorMessage).join('; ')}
          </div>
        )}
        <Form.Item 
          name="deep_link" 
          validateStatus={validationErrors.some((e: any) => e.field === 'deep_link') ? 'error' : undefined}
        >
          <div style={{ position: 'relative', width: '100%' }}>
            <TextArea 
              rows={6} 
              placeholder="请输入dp链接" 
              readOnly={viewOnly}
              value={deepLinkValue}
              onChange={(e: any) => {
                console.log('[deep_link] onChange 触发, 新值:', e.target.value)
                form.setFieldsValue({ deep_link: e.target.value })
                console.log('[deep_link] setFieldsValue 完成')
                // 手动触发校验
                console.log('[deep_link] 准备调用 performValidation')
                performValidation()
                console.log('[deep_link] performValidation 调用完成')
              }}
              style={{ position: 'relative', zIndex: 1 }}
            />
            {validationErrors.filter((e: any) => e.field === 'deep_link').length > 0 && deepLinkValue && (
              <div
                style={{
                  position: 'absolute',
                  top: 0,
                  left: 0,
                  right: 0,
                  bottom: 0,
                  pointerEvents: 'none',
                  padding: '4px 11px',
                  whiteSpace: 'pre-wrap',
                  wordBreak: 'break-all',
                  color: 'transparent',
                  zIndex: 2,
                  fontSize: '14px',
                  lineHeight: '1.5',
                  border: '1px solid transparent',
                  overflow: 'hidden',
                }}
                dangerouslySetInnerHTML={{ 
                  __html: (() => {
                    const deepLinkErrors = validationErrors.filter((e: any) => e.field === 'deep_link')
                    let highlighted = deepLinkValue
                    
                    deepLinkErrors.forEach((error: any) => {
                      if (error.paramName === 'clickid' && error.actualValue) {
                        highlighted = highlightDeepLink(highlighted, error.actualValue)
                      }
                    })
                    
                    return highlighted
                  })()
                }}
              />
            )}
          </div>
        </Form.Item>
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
        <Form.Item label="核减类型" name="settle_type" initialValue={mode === 'add' ? -1 : undefined}>
          <Select placeholder="请选择核减类型" disabled={viewOnly}>
            <Select.Option value={-1}>无</Select.Option>
            <Select.Option value={0}>唤醒</Select.Option>
            <Select.Option value={1}>激活</Select.Option>
            <Select.Option value={2}>注册</Select.Option>
            <Select.Option value={3}>次留</Select.Option>
            <Select.Option value={4}>付费</Select.Option>
            <Select.Option value={5}>周留</Select.Option>
            <Select.Option value={6}>下单</Select.Option>
            <Select.Option value={8}>关键行为</Select.Option>
          </Select>
        </Form.Item>
        <Form.Item label="配额" name="convert_limit">
          <Input placeholder="请输入配额" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="虚拟回传比例" name="mock_convert" initialValue={mode === 'add' ? 0 : undefined}>
          <Input placeholder="请输入虚拟回传比例" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="虚拟回传类型" name="mock_type" initialValue={mode === 'add' ? -1 : undefined}>
          <Select placeholder="请选择虚拟回传类型" disabled={viewOnly}>
            <Select.Option value={-1}>无</Select.Option>
            <Select.Option value={1}>激活</Select.Option>
            <Select.Option value={2}>注册</Select.Option>
            <Select.Option value={3}>次留</Select.Option>
            <Select.Option value={4}>付费</Select.Option>
            <Select.Option value={0}>唤醒</Select.Option>
          </Select>
        </Form.Item>
        <Form.Item label="扣量比例" name="deduct_rate">
          <Input type="number" placeholder="请输入扣量比例" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="密钥" name="secret_key">
          <Input placeholder="请输入密钥" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="包名" name="pkg_name">
          <Input placeholder="请输入包名" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="分钟点击上限" name="click_minute_limit">
          <Input type="number" placeholder="请输入分钟点击上限" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="小时点击上限" name="click_hour_limit">
          <Input type="number" placeholder="请输入小时点击上限" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="日点击上限" name="click_day_limit">
          <Input type="number" placeholder="请输入日点击上限" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="日转化上限" name="convert_day_limit">
          <Input type="number" placeholder="请输入日转化上限" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="单价" name="out_price">
          <Input type="number" step="0.01" placeholder="请输入单价" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="收入" name="income">
          <Input type="number" step="0.01" placeholder="请输入收入" readOnly={viewOnly} />
        </Form.Item>
      </div>
      <Form.Item label="RTA链接" name="rta_url">
        <Input.TextArea rows={2} placeholder="请输入RTA链接" readOnly={viewOnly} />
      </Form.Item>


      <Form.Item label="媒体监测链接" name="gen_trace_url">
        <Input.TextArea rows={3} placeholder="自动生成" readOnly />
      </Form.Item>
      <Form.Item label="媒体曝光链接" name="gen_expose_url">
        <Input.TextArea rows={3} placeholder="自动生成" readOnly />
      </Form.Item>
    </Form>
  )

  // 渲染编辑器组件
  const renderEditor = (content: string, editorKey: string, readOnly: boolean = false) => {
    let editorRefToUse = editorRef
    if (editorKey === 'company') {
      editorRefToUse = companyEditorRef
    } else if (editorKey === 'channel') {
      editorRefToUse = channelEditorRef
    }

    return (
      <div style={{ minHeight: 400 }} key={editorKey}>
        <Editor
          {...{ ref: editorRefToUse } as any}
          initialEditType="wysiwyg"
          previewStyle={readOnly ? "tab" : "vertical"}
          height={`${editorHeight}px`}
          initialValue={content || ''}
          hideModeSwitch={true}
          plugins={[colorSyntax]}
          {...(readOnly && {
            toolbarItems: [],
            events: {
              load: (editor: any) => {
                if (editor) {
                  editor.setReadOnly(true)
                }
              }
            }
          })}
        />
        <div
          onMouseDown={(e) => {
            resizeStateRef.current = { dragging: true, startY: e.clientY, startH: editorHeight }
            document.body.style.cursor = 'row-resize'
            document.body.style.userSelect = 'none'
            const onMove = (ev: MouseEvent) => {
              if (!resizeStateRef.current.dragging) return
              const delta = ev.clientY - resizeStateRef.current.startY
              const next = Math.max(300, Math.min(1200, Math.round(resizeStateRef.current.startH + delta)))
              setEditorHeight(next)
            }
            const onUp = () => {
              resizeStateRef.current.dragging = false
              document.body.style.cursor = ''
              document.body.style.userSelect = ''
              document.removeEventListener('mousemove', onMove)
              document.removeEventListener('mouseup', onUp)
            }
            document.addEventListener('mousemove', onMove)
            document.addEventListener('mouseup', onUp)
          }}
          style={{ height: 8, cursor: 'row-resize', background: '#eee', marginTop: 4 }}
        />
      </div>
    )
  }

  const notesPanel = (
    <div style={{ background: 'white', borderRadius: 8, border: '1px solid #f0f0f0', padding: 20, height: '100%', display: 'flex', flexDirection: 'column' }}>
      <div style={{ marginBottom: 16 }}>
        <h3 style={{ margin: 0, fontSize: 16 }}>注意事项</h3>
      </div>
      <div style={{ flex: 1, overflow: 'auto' }}>
        {notesLoading ? (
          <div style={{ textAlign: 'center', color: '#999', padding: '50px 0' }}>加载中…</div>
        ) : (
          <Tabs
            activeKey={activeNotesTab}
            onChange={setActiveNotesTab}
            items={[
              {
                key: 'promotion',
                label: '广告投放',
                children: (
                  <div style={{ padding: '12px 0' }}>
                    {renderEditor(promotionNotesContent, 'promotion', viewOnly)}
                  </div>
                )
              },
              {
                key: 'company',
                label: (
                  <span style={{
                    color: companyNotesContent?.trim() ? '#d32f2f' : '#999',
                    fontWeight: companyNotesContent?.trim() ? 'bold' : 'normal'
                  }}>
                    广告主
                  </span>
                ),
                children: (
                  <div style={{ padding: '12px 0' }}>
                    {renderEditor(companyNotesContent, 'company', true)}
                  </div>
                )
              },
              {
                key: 'channel',
                label: (
                  <span style={{
                    color: channelNotesContent?.trim() ? '#d32f2f' : '#999',
                    fontWeight: channelNotesContent?.trim() ? 'bold' : 'normal'
                  }}>
                    媒体
                  </span>
                ),
                children: (
                  <div style={{ padding: '12px 0' }}>
                    {renderEditor(channelNotesContent, 'channel', true)}
                  </div>
                )
              }
            ]}
          />
        )}
      </div>
    </div>
  )

  const leftTabsItems = (
    () => {
      const items: any[] = [
        { key: 'basic', label: '基本信息', children: <div style={{ padding: 20 }}>{basicForm}</div> },
      ]
      if (isSmallScreen) {
        items.push({ key: 'notes', label: '注意事项', children: notesPanel })
      }
      return items
    }
  )()

  return (
    <Card
      title={`广告投放详情 ${viewOnly ? '（查看）' : mode === 'add' ? '（新增）' : '（编辑）'}`}
      loading={loading}
      style={{ minHeight: 'calc(100vh - 60px - 32px)' }}
      extra={
        <div style={{ display: 'flex', gap: 8 }}>
          <Button onClick={() => {
            const doLeave = () => {
              const searchParamsStr = buildReturnSearchParams()
              navigate(`/ad-promotion${searchParamsStr ? '?' + searchParamsStr : ''}`)
            }
            if (isDirty) {
              Modal.confirm({
                title: '有未保存的更改，确定要离开吗？',
                okText: '离开',
                cancelText: '取消',
                onOk: doLeave
              })
            } else {
              doLeave()
            }
          }}>返回列表</Button>
          {!viewOnly && <Button type="primary" onClick={() => form.submit()}>保存</Button>}
        </div>
      }
    >
      <div ref={containerRef} style={{ display: 'flex', gap: 0, height: 'calc(100vh - 160px)', position: 'relative', flexDirection: isSmallScreen ? 'column' as const : 'row' as const, overflow: 'hidden' }}>
        <div className="left-column" style={{ flex: isSmallScreen ? '1 1 auto' : (leftWidth ? 'none' : '1 1 50%'), width: leftWidth ? leftWidth : undefined, minWidth: 300, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
          <div style={{ flex: 1, overflow: 'auto' }}>
            <Tabs defaultActiveKey="basic" items={leftTabsItems} />
          </div>
        </div>
        {!isSmallScreen && (
          <div onMouseDown={onStartDrag} style={{ width: 8, background: '#e8e8e8', cursor: 'col-resize', position: 'relative', flexShrink: 0 }} />
        )}
        {!isSmallScreen && (
          <div className="right-column" style={{ flex: leftWidth ? 'none' : '1 1 50%', minWidth: 300, overflow: 'auto' }}>
            {notesPanel}
          </div>
        )}
      </div>
    </Card>
  )
}