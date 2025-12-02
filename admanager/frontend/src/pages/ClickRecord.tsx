import React, { useEffect, useMemo, useRef, useState } from 'react'
import { Card, Table, Form, Input, Button, Space, message, Modal, InputNumber, Select, Popover, Grid, Tabs } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { useLocation } from 'react-router-dom'
import { getState, setState, getTabContentState, setTabContentState } from './clickRecordStore'
import type { FormQuery } from './clickRecordStore'

type ClickRecordItem = {
  id: string
  adId?: number
  adName?: string
  channelId?: number
  channelName?: string
  mac?: string
  ip?: string
  createTime?: string
  status?: string
  param?: string
  clickUrl?: string
  clickResp?: string
}

type Query = {
  adId?: number
  adName?: string
  channelId?: number
  mac?: string
  date?: string
  ip?: string
  id?: string
  pageIndex: number
  pageSize: number
}

type TabItem = {
  key: string
  title: string
  adId?: number
}

type TabState = {
  form: Query
  loading: boolean
  dataSource: ClickRecordItem[]
  total: number
  pagination: { current: number; pageSize: number }
  selectedRecords: string[]
  hasSearched: boolean
}

// 单个标签页内容组件
function TabContent({ 
  tabKey, 
  initialAdId, 
  initialAutoSearch,
  onClose
}: { 
  tabKey: string
  initialAdId?: number
  initialAutoSearch?: boolean
  onClose?: () => void
}) {
  const [form] = Form.useForm<Query>()
  const [loading, setLoading] = useState(false)
  const [dataSource, setDataSource] = useState<ClickRecordItem[]>([])
  const [total, setTotal] = useState(0)
  const [pagination, setPagination] = useState({ current: 1, pageSize: 10 })
  const [selectedRecords, setSelectedRecords] = useState<string[]>([])
  const [jsonModalVisible, setJsonModalVisible] = useState(false)
  const [jsonModalContent, setJsonModalContent] = useState('')
  const [jsonModalTitle, setJsonModalTitle] = useState('')
  const [jsonRawContent, setJsonRawContent] = useState('')
  const [jsonIsUrl, setJsonIsUrl] = useState(false)
  const [jsonParsable, setJsonParsable] = useState(false)
  const [jsonPretty, setJsonPretty] = useState(true)
  const [convertMenuVisible, setConvertMenuVisible] = useState<string | null>(null)
  const [hasSearched, setHasSearched] = useState(false)
  const COUNT_LIMIT = Number((import.meta as any).env?.VITE_CLICK_COUNT_LIMIT) || 50000
  const [batchConvertType, setBatchConvertType] = useState<string | undefined>(undefined)
  const [batchConverting, setBatchConverting] = useState(false)

  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md
  const [searchCollapsed, setSearchCollapsed] = useState(false)

  const COLUMN_WIDTH_KEY = `click_record_list_col_widths_${tabKey}`
  const [colWidths, setColWidths] = useState<Record<string, number>>(() => {
    try { return {} } catch { return {} }
  })

  useEffect(() => {
    if (isMobile) return
    try {
      const s = localStorage.getItem(COLUMN_WIDTH_KEY)
      if (s) setColWidths(JSON.parse(s))
    } catch { }
  }, [isMobile, COLUMN_WIDTH_KEY])

  useEffect(() => {
    setSearchCollapsed(isMobile)
  }, [isMobile])

  const setWidth = (key: string, w: number) => {
    if (isMobile) return
    setColWidths(prev => ({ ...prev, [key]: w }))
    if (!isMobile) localStorage.setItem(COLUMN_WIDTH_KEY, JSON.stringify({ ...colWidths, [key]: w }))
  }

  const resetWidths = () => {
    if (isMobile) return
    localStorage.removeItem(COLUMN_WIDTH_KEY)
    setColWidths({})
    message.success('列宽已恢复')
  }

  // 可拖拽表头单元格（与 AdPromotionList 一致风格）
  function ResizableTh(props: any) {
    const { children, width, onResize, columnKey, ...rest } = props
    const thRef = useRef<HTMLTableHeaderCellElement | null>(null)
    const startX = useRef(0)
    const startW = useRef<number>(width || 80)

    const onMouseDown = (e: React.MouseEvent) => {
      e.preventDefault()
      e.stopPropagation()
      startX.current = e.clientX
      startW.current = (thRef.current?.getBoundingClientRect().width || width || 80)

      const onMouseMove = (ev: MouseEvent) => {
        const delta = ev.clientX - startX.current
        const next = Math.max(40, Math.round(startW.current + delta))
        onResize && onResize(next)
      }
      const onMouseUp = () => {
        window.removeEventListener('mousemove', onMouseMove)
        window.removeEventListener('mouseup', onMouseUp)
      }
      window.addEventListener('mousemove', onMouseMove)
      window.addEventListener('mouseup', onMouseUp)
    }

    return (
      <th ref={thRef} {...rest} style={{ ...(rest.style || {}), position: 'relative', width }}>
        {children}
        <div
          onMouseDown={onMouseDown}
          style={{ position: 'absolute', right: 0, top: 0, height: '100%', width: 6, cursor: 'col-resize', userSelect: 'none' }}
        />
      </th>
    )
  }

  const columns: ColumnsType<ClickRecordItem> = useMemo(
    () => [
      {
        title: '选择',
        key: 'selection',
        width: colWidths.selection || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.selection || 80, columnKey: 'selection', onResize: (w: number) => setWidth('selection', w) } as any) : ({} as any)),
        render: (_, record) => (
          <input
            type="checkbox"
            checked={selectedRecords.includes(record.id)}
            onChange={(e) => {
              if (e.target.checked) {
                setSelectedRecords([...selectedRecords, record.id])
              } else {
                setSelectedRecords(selectedRecords.filter(id => id !== record.id))
              }
            }}
          />
        ),
      },
      { title: 'ID', dataIndex: 'id', key: 'id', width: colWidths.id || 120, ellipsis: true, onHeaderCell: () => (!isMobile ? ({ width: colWidths.id || 120, columnKey: 'id', onResize: (w: number) => setWidth('id', w) } as any) : ({} as any)) },
      {
        title: '广告',
        key: 'ad',
        width: colWidths.ad || 220,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.ad || 220, columnKey: 'ad', onResize: (w: number) => setWidth('ad', w) } as any) : ({} as any)),
        render: (_, record) => (
          <div style={{ display: 'flex', flexDirection: 'column', lineHeight: 1.4 }}>
            <span>ID: {record.adId ?? '-'}</span>
            <span style={{ color: '#888' }}>{record.adName || '-'}</span>
          </div>
        ),
      },
      {
        title: '渠道',
        key: 'channel',
        width: colWidths.channel || 200,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.channel || 200, columnKey: 'channel', onResize: (w: number) => setWidth('channel', w) } as any) : ({} as any)),
        render: (_, record) => (
          <div style={{ display: 'flex', flexDirection: 'column', lineHeight: 1.4 }}>
            <span>ID: {record.channelId ?? '-'}</span>
            <span style={{ color: '#888' }}>{record.channelName || '-'}</span>
          </div>
        ),
      },
      {
        title: '创建时间',
        dataIndex: 'createTime',
        key: 'createTime',
        width: colWidths.createTime || 180,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.createTime || 180, columnKey: 'createTime', onResize: (w: number) => setWidth('createTime', w) } as any) : ({} as any)),
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : ''),
      },
      { title: 'MAC', dataIndex: 'mac', key: 'mac', width: colWidths.mac || 140, ellipsis: true, onHeaderCell: () => (!isMobile ? ({ width: colWidths.mac || 140, columnKey: 'mac', onResize: (w: number) => setWidth('mac', w) } as any) : ({} as any)) },
      { title: 'IP', dataIndex: 'ip', key: 'ip', width: colWidths.ip || 140, ellipsis: true, onHeaderCell: () => (!isMobile ? ({ width: colWidths.ip || 140, columnKey: 'ip', onResize: (w: number) => setWidth('ip', w) } as any) : ({} as any)) },
      {
        title: '状态',
        dataIndex: 'status',
        key: 'status',
        width: colWidths.status || 100,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.status || 100, columnKey: 'status', onResize: (w: number) => setWidth('status', w) } as any) : ({} as any)),
        render: (v?: string) => {
          const statusText = getStatusText(v)
          const statusNum = getStatusNumber(v)
          return <span style={{
            padding: '2px 8px',
            borderRadius: '12px',
            fontSize: '12px',
            fontWeight: 500,
            ...getStatusStyle(statusNum)
          }}>{statusText}</span>
        },
      },
      {
        title: '参数',
        dataIndex: 'param',
        key: 'param',
        width: colWidths.param || 260,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.param || 100, columnKey: 'param', onResize: (w: number) => setWidth('param', w) } as any) : ({} as any)),
        render: (v?: string) => {
          if (!v || v.trim() === '') return <span style={{ color: '#999' }}>无</span>
          const truncated = v.length > 50 ? v.substring(0, 50) + '...' : v
          return (
            <span
              onClick={() => showJsonModal('参数内容', v)}
              style={{ cursor: 'pointer', color: '#1890ff', textDecoration: 'underline' }}
            >
              {truncated}
            </span>
          )
        },
      },
      {
        title: '点击URL',
        dataIndex: 'clickUrl',
        key: 'clickUrl',
        width: colWidths.clickUrl || 260,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.clickUrl || 120, columnKey: 'clickUrl', onResize: (w: number) => setWidth('clickUrl', w) } as any) : ({} as any)),
        render: (v?: string) => {
          if (!v || v.trim() === '') return <span style={{ color: '#999' }}>无</span>
          const truncated = v.length > 50 ? v.substring(0, 50) + '...' : v
          return (
            <span
              onClick={() => showJsonModal('点击URL', v, true)}
              style={{ cursor: 'pointer', color: '#1890ff', textDecoration: 'underline' }}
            >
              {truncated}
            </span>
          )
        },
      },
      {
        title: '点击响应',
        dataIndex: 'clickResp',
        key: 'clickResp',
        width: colWidths.clickResp || 260,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.clickResp || 100, columnKey: 'clickResp', onResize: (w: number) => setWidth('clickResp', w) } as any) : ({} as any)),
        render: (v?: string) => {
          if (!v || v.trim() === '') return <span style={{ color: '#999' }}>无</span>
          const truncated = v.length > 50 ? v.substring(0, 50) + '...' : v
          return (
            <span
              onClick={() => showJsonModal('点击响应', v)}
              style={{ cursor: 'pointer', color: '#1890ff', textDecoration: 'underline' }}
            >
              {truncated}
            </span>
          )
        },
      },
      {
        title: '操作',
        key: 'action',
        width: colWidths.action || 240,
        fixed: isMobile ? undefined : 'right',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.action || 240, columnKey: 'action', onResize: (w: number) => setWidth('action', w) } as any) : ({} as any)),
        render: (_, record) => (
          <Space size="small">
            <Button type="primary" size="small" onClick={() => copyId(record.id)} style={{ background: '#21b9bb', borderColor: '#21b9bb'  }}>复制ID</Button>
            <Popover
              content={
                <div style={{ minWidth: 150 }}>
                  <div style={{ padding: '6px 12px', cursor: 'pointer' }} onClick={() => handleConvert('0', record.id)}>唤醒(wake)</div>
                  <div style={{ padding: '6px 12px', cursor: 'pointer' }} onClick={() => handleConvert('1', record.id)}>激活(activate)</div>
                  <div style={{ padding: '6px 12px', cursor: 'pointer' }} onClick={() => handleConvert('2', record.id)}>注册(register)</div>
                  <div style={{ padding: '6px 12px', cursor: 'pointer' }} onClick={() => handleConvert('3', record.id)}>次留(day1)</div>
                  <div style={{ padding: '6px 12px', cursor: 'pointer' }} onClick={() => handleConvert('4', record.id)}>付费(pay)</div>
                  <div style={{ padding: '6px 12px', cursor: 'pointer' }} onClick={() => handleConvert('5', record.id)}>周留(day7)</div>
                  <div style={{ padding: '6px 12px', cursor: 'pointer' }} onClick={() => handleConvert('6', record.id)}>下单(order)</div>
                  <div style={{ padding: '6px 12px', cursor: 'pointer' }} onClick={() => handleConvert('8', record.id)}>关键行为(diy)</div>
                </div>
              }
              title="转化类型"
              trigger="click"
              open={convertMenuVisible === record.id}
              onOpenChange={(visible) => setConvertMenuVisible(visible ? record.id : null)}
            >
              <Button type="primary" size="small" style={{ background: '#67C23A', borderColor: '#67C23A'  }}>转化 ▼</Button>
            </Popover>
          </Space>
        ),
      },
    ],
    [selectedRecords, convertMenuVisible, colWidths, isMobile],
  )

  const getStatusText = (status?: string) => {
    const numStatus = getStatusNumber(status)
    const statusMap: Record<number, string> = {
      0: '未知',
      1: '未转化',
      2: '已转化',
      3: '已核减'
    }
    return statusMap[numStatus] || '未知'
  }

  const getStatusNumber = (status?: string) => {
    if (!status) return 0
    if (typeof status === 'number') return status
    const strStatus = String(status)
    if (/^\d+$/.test(strStatus)) return parseInt(strStatus)
    const lowerStatus = strStatus.toLowerCase().trim()
    if (lowerStatus === '已转化' || lowerStatus === 'converted' || lowerStatus === 'success' || lowerStatus.includes('转化')) return 2
    if (lowerStatus === '收到' || lowerStatus === 'pending') return 0
    if (lowerStatus === '未转化' || lowerStatus === 'failed' || lowerStatus === '失败') return 1
    return 0
  }

  const getStatusStyle = (statusNum: number) => {
    const styles: Record<number, any> = {
      0: { background: '#f5f6fa', color: '#888888' },
      1: { background: '#fff7e6', color: '#fa8c16' },
      2: { background: '#f6ffed', color: '#52c41a' },
      3: { background: '#f9f0ff', color: '#722ed1' },
    }
    return styles[statusNum] || { background: '#f5f5f5', color: '#666' }
  }

  const showJsonModal = (title: string, content: string, isUrl = false) => {
    setJsonModalTitle(title)
    setJsonRawContent(content || '')
    setJsonIsUrl(!!isUrl)
    setJsonPretty(true)
    if (isUrl && content) {
      try {
        const urlObj = new URL(content)
        const params = Array.from(urlObj.searchParams.entries())
        let tableHtml = '<table style="width: 100%; border-collapse: collapse;">'
        tableHtml += '<thead><tr style="background: #f5f5f5;"><th style="padding: 8px; text-align: left; border: 1px solid #ddd;">参数名</th><th style="padding: 8px; text-align: left; border: 1px solid #ddd;">参数值</th></tr></thead>'
        tableHtml += '<tbody>'
        if (params.length === 0) {
          tableHtml += '<tr><td colspan="2" style="padding: 8px; border: 1px solid #ddd; text-align: center; color: #999;">无URL参数</td></tr>'
        } else {
          params.forEach(([key, value]) => {
            tableHtml += `<tr><td style="padding: 8px; border: 1px solid #ddd; font-weight: 500;">${key}</td><td style="padding: 8px; border: 1px solid #ddd; word-break: break-all;">${value}</td></tr>`
          })
        }
        tableHtml += '</tbody></table>'
        setJsonModalContent(tableHtml)
        setJsonParsable(false)
      } catch (e) {
        setJsonModalContent(`<pre>${content}</pre>`)
        setJsonParsable(false)
      }
    } else {
      try {
        const obj = JSON.parse(content)
        const formatted = JSON.stringify(obj, null, 2)
        setJsonModalContent(`<pre style="white-space: pre-wrap; word-break: break-all;">${formatted}</pre>`)
        setJsonParsable(true)
      } catch (e) {
        setJsonModalContent(`<pre style="white-space: pre-wrap; word-break: break-all;">${content}</pre>`)
        setJsonParsable(false)
      }
    }
    setJsonModalVisible(true)
  }

  const toggleJsonPretty = () => {
    if (!jsonParsable || jsonIsUrl) return
    try {
      const obj = JSON.parse(jsonRawContent)
      const nextPretty = !jsonPretty
      setJsonPretty(nextPretty)
      const display = nextPretty ? JSON.stringify(obj, null, 2) : JSON.stringify(obj)
      setJsonModalContent(`<pre style="white-space: pre-wrap; word-break: break-all;">${display}</pre>`)
    } catch (e) {
      // ignore
    }
  }

  const copyId = async (id: string) => {
    try {
      await navigator.clipboard.writeText(id)
      message.success('已复制')
    } catch (e) {
      message.error('复制失败')
    }
  }

  // 获取转化字段配置的辅助函数
  const getConvertFieldConfig = async (adId?: number): Promise<any | null> => {
    if (!adId) return null
    
    try {
      const resp = await fetch(`/click-record/api/company-convert-config?adId=${adId}`, { credentials: 'include' })
      const json = await resp.json()
      if (json.success && json.data) {
        return json.data
      }
    } catch (e) {
      console.error('获取转化字段配置失败:', e)
    }
    return null
  }

  // 根据转化类型获取对应的字段值
  const getConvertValue = (config: any, convertType: string): string | null => {
    if (!config) return null
    
    const typeMap: Record<string, string> = {
      '0': 'wake_value',      // 唤醒
      '1': 'activate_value',  // 激活
      '2': 'register_value',  // 注册
      '3': 'day1_value',      // 次留
      '4': 'pay_value',       // 付费
      '5': 'day7_value',      // 周留
      '6': 'order_value',     // 下单
      '8': 'diy_value',       // 关键行为
    }
    
    const fieldName = typeMap[convertType]
    return fieldName && config[fieldName] ? String(config[fieldName]) : null
  }

  const handleConvert = async (convertType: string, recordId: string) => {
    setConvertMenuVisible(null)
    
    // 从列表中找到对应的记录
    const record = dataSource.find(r => r.id === recordId)
    if (!record || !record.adId) {
      message.error('无法获取广告ID')
      return
    }
    
    const rawDate = form.getFieldValue('date')
    const date = rawDate ? dayjs(rawDate).format('YYYYMMDD') : dayjs().format('YYYYMMDD')
    
    // 获取公司的转化字段配置
    const config = await getConvertFieldConfig(record.adId)
    const convertKey = config?.convert_key
    const convertValue = getConvertValue(config, convertType)
    
    const params = new URLSearchParams()
    params.append('date', date)
    params.append('reportId', recordId)
    params.append('testConvert', date)
    
    // 如果有转化字段配置，添加到参数中
    if (convertKey && convertValue) {
      params.append(convertKey, convertValue)
    }
    
    try {
      // API 基础URL，可通过环境变量配置
      const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin
      const url = `${apiBaseUrl}/admin/api/convert?${params}`
      const resp = await fetch(url, { credentials: 'include' })
      let json: any = { success: false, message: '' }
      try {
        json = await resp.json()
      } catch (e) {
        const text = await resp.text()
        json = { success: false, message: text || `HTTP ${resp.status}` }
      }
      if (json.success) {
        message.success('转化成功')
        fetchList()
      } else {
        message.error('转化失败: ' + json.message)
      }
    } catch (e) {
      message.error('转化失败')
    }
  }

  const handleBatchConvert = async () => {
    if (!batchConvertType) {
      message.warning('请选择转化类型')
      return
    }
    if (selectedRecords.length === 0) {
      message.warning('请先选择记录')
      return
    }
    const rawDate = form.getFieldValue('date')
    const date = rawDate ? dayjs(rawDate).format('YYYYMMDD') : dayjs().format('YYYYMMDD')

    setBatchConverting(true)
    try {
      // 获取所有记录的adId，并去重获取配置
      const adIds = new Set<number>()
      selectedRecords.forEach(recordId => {
        const record = dataSource.find(r => r.id === recordId)
        if (record?.adId) {
          adIds.add(record.adId)
        }
      })
      
      // 获取所有广告主的转化字段配置
      const configMap = new Map<number, any>()
      await Promise.all(Array.from(adIds).map(async (adId) => {
        const config = await getConvertFieldConfig(adId)
        if (config) {
          configMap.set(adId, config)
        }
      }))
      
      const results = await Promise.allSettled(selectedRecords.map(async (recordId) => {
        const record = dataSource.find(r => r.id === recordId)
        if (!record || !record.adId) {
          return { success: false, message: '无法获取广告ID' }
        }
        
        const config = configMap.get(record.adId)
        const convertKey = config?.convert_key
        const convertValue = getConvertValue(config, batchConvertType)
        
        const params = new URLSearchParams()
        params.append('date', date)
        params.append('reportId', recordId)
        params.append('testConvert', date)
        
        // 如果有转化字段配置，添加到参数中
        if (convertKey && convertValue) {
          params.append(convertKey, convertValue)
        }
        
        // API 基础URL，可通过环境变量配置
        const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin
        const url = `${apiBaseUrl}/admin/api/convert?${params.toString()}`
        return fetch(url, { credentials: 'include' }).then(async (resp) => {
          try {
            return await resp.json()
          } catch (e) {
            const text = await resp.text()
            return { success: false, message: text || `HTTP ${resp.status}` }
          }
        })
      }))

      let successCount = 0
      let failCount = 0
      const failMsgs: string[] = []
      results.forEach((r, idx) => {
        if (r.status === 'fulfilled' && r.value && r.value.success) {
          successCount += 1
        } else {
          failCount += 1
          const msg = r.status === 'fulfilled' ? (r.value?.message || '失败') : (r.reason?.message || '异常')
          failMsgs.push(`${selectedRecords[idx]}: ${msg}`)
        }
      })

      if (successCount > 0) {
        message.success(`批量转化成功 ${successCount} 条`)
      }
      if (failCount > 0) {
        message.error(`批量转化失败 ${failCount} 条`)
        // 可选：详细错误放在控制台
        // eslint-disable-next-line no-console
        console.error('批量转化失败详情:', failMsgs)
      }

      if (successCount > 0) {
        fetchList()
      }
      setSelectedRecords([])
    } finally {
      setBatchConverting(false)
    }
  }

  const fetchList = async () => {
    const values = form.getFieldsValue()
    const params = new URLSearchParams()
    if (values.adId) params.set('adId', String(values.adId))
    if (values.adName) params.set('adName', values.adName)
    if (values.channelId) params.set('channelId', String(values.channelId))
    if (values.mac) params.set('mac', values.mac)
    if (values.date) params.set('date', values.date)
    if (values.ip) params.set('ip', values.ip)
    if (values.id) params.set('id', values.id)
    params.set('pageIndex', String(pagination.current))
    params.set('pageSize', String(pagination.pageSize))
    
    setLoading(true)
    try {
      const resp = await fetch(`/click-record/api/list?${params.toString()}`)
      const json = await resp.json()
      if (json.success) {
        setDataSource(json.data || [])
        setTotal(json.total || 0)
      } else {
        message.error(json.message || '加载失败')
      }
    } catch (e) {
      message.error('加载失败')
      setDataSource([])
    } finally {
      setLoading(false)
    }
  }

  const hasInitializedRef = useRef(false)

  // 从内存状态恢复
  useEffect(() => {
    if (hasInitializedRef.current) return
    
    const savedState = getTabContentState(tabKey)
    
    // 如果内存中有保存的状态，恢复它
    if (savedState.formValues || savedState.pagination || savedState.hasSearched !== undefined) {
      if (savedState.formValues) {
        form.setFieldsValue(savedState.formValues)
      }
      if (savedState.pagination) {
        setPagination(savedState.pagination)
      }
      if (savedState.hasSearched !== undefined) {
        setHasSearched(savedState.hasSearched)
      }
    } else {
      // 否则使用默认值或初始值
      form.setFieldsValue({ date: dayjs().format('YYYY-MM-DD') })
      if (initialAdId !== undefined) {
        form.setFieldsValue({ adId: initialAdId, date: dayjs().format('YYYY-MM-DD') })
        if (initialAutoSearch) {
          setPagination(prev => ({ ...prev, current: 1 }))
          setHasSearched(true)
        }
      }
    }
    
    hasInitializedRef.current = true
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tabKey, initialAdId, initialAutoSearch])

  // 保存状态到内存（当表单值、分页或搜索状态改变时）
  // 使用 debounce 避免频繁保存（但这里用简单的延迟，如果表单变化频繁）
  useEffect(() => {
    if (!hasInitializedRef.current) return
    
    // 从表单获取最新值（不包含 pageIndex 和 pageSize）
    const values = form.getFieldsValue()
    const { pageIndex, pageSize, ...formQuery } = values
    
    setTabContentState(tabKey, {
      formValues: formQuery as FormQuery,
      pagination,
      hasSearched,
    })
  }, [tabKey, form, pagination, hasSearched])

  useEffect(() => {
    if (hasSearched) {
      fetchList()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [pagination.current, pagination.pageSize, hasSearched])

  return (
    <>
      {isMobile && (
        <div style={{ marginBottom: 12 }}>
          <Button size="small" onClick={() => setSearchCollapsed(v => !v)}>
            {searchCollapsed ? '展开筛选' : '收起筛选'}
          </Button>
        </div>
      )}
      {(!isMobile || !searchCollapsed) && (
        <Form form={form} layout="inline" onFinish={() => {
          setPagination({ ...pagination, current: 1 })
          setHasSearched(true)
          fetchList()
        }} style={{ marginBottom: 16 }}>
          <Form.Item name="adId">
            <InputNumber placeholder="广告ID" style={{ width: 120 }} />
          </Form.Item>
          <Form.Item name="adName">
            <Input placeholder="广告名称" allowClear style={{ width: 180 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item name="channelId">
            <InputNumber placeholder="渠道ID" style={{ width: 120 }} />
          </Form.Item>
          <Form.Item name="mac">
            <Input placeholder="MAC地址" allowClear style={{ width: 180 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item name="date" label="日期">
            <Input type="date" style={{ width: 140 }} />
          </Form.Item>
          <Form.Item name="ip">
            <Input placeholder="IP地址" allowClear style={{ width: 140 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item name="id">
            <Input placeholder="记录ID" allowClear style={{ width: 180 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit">查询</Button>
              <Button onClick={() => {
                form.resetFields()
                form.setFieldsValue({ date: dayjs().format('YYYY-MM-DD') })
                setPagination({ ...pagination, current: 1 })
                setHasSearched(false)
                setSelectedRecords([])
                setDataSource([])
                setTotal(0)
              }}>重置</Button>
              <Button onClick={async () => {
                const values = form.getFieldsValue()
                const params = new URLSearchParams()
                if (values.adId) params.set('adId', String(values.adId))
                if (values.adName) params.set('adName', values.adName)
                if (values.channelId) params.set('channelId', String(values.channelId))
                if (values.mac) params.set('mac', values.mac)
                if (values.date) params.set('date', values.date)
                if (values.ip) params.set('ip', values.ip)
                if (values.id) params.set('id', values.id)

                const doExport = async () => {
                  try {
                    const apiBase = (import.meta as any).env?.VITE_EXPORT_API_BASE || ''
                    const apiPath = (import.meta as any).env?.VITE_CLICK_EXPORT_PATH || '/admin/api/clickRecord/export'
                    const base = apiBase.replace(/\/$/, '')
                    const path = apiPath.startsWith('/') ? apiPath : `/${apiPath}`
                    const url = `${base}${path}?${params.toString()}`
                    const resp = await fetch(url, { credentials: 'include' })
                    const blob = await resp.blob()
                    const a = document.createElement('a')
                    const objectUrl = URL.createObjectURL(blob)
                    a.href = objectUrl
                    const dateStr = (values.date || dayjs().format('YYYY-MM-DD')).replace(/[^0-9]/g, '')
                    a.download = `click-record-${dateStr}.xlsx`
                    document.body.appendChild(a)
                    a.click()
                    a.remove()
                    URL.revokeObjectURL(objectUrl)
                  } catch (e) {
                    message.error('导出失败')
                  }
                }

                // 先根据条件重新查询一次总数（最小页尺寸），确保导出以条件为准
                const countParams = new URLSearchParams(params)
                countParams.set('pageIndex', '1')
                countParams.set('pageSize', '1')
                try {
                  const countResp = await fetch(`/click-record/api/list?${countParams.toString()}`, { credentials: 'include' })
                  const countJson = await countResp.json()
                  const conditionTotal = countJson?.total ?? 0
                  const threshold = Number((import.meta as any).env?.VITE_EXPORT_CONFIRM_THRESHOLD) || 10000
                  if (conditionTotal > threshold) {
                    Modal.confirm({
                      title: '导出数据量较大',
                      content: `当前条件下有超过 ${conditionTotal} 条记录，确认导出吗？`,
                      onOk: doExport,
                    })
                  } else {
                    doExport()
                  }
                } catch (e) {
                  // 回退：统计失败也允许导出，但给提示
                  Modal.confirm({
                    title: '无法预估导出数量',
                    content: '统计失败，是否仍然继续导出？',
                    onOk: doExport,
                  })
                }
              }}>导出</Button>
            </Space>
          </Form.Item>
        </Form>
      )}

      <div style={{ marginBottom: 8, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <span />
        {!isMobile && <Button onClick={resetWidths}>恢复列宽</Button>}
      </div>

      {selectedRecords.length > 0 && (
        <div style={{ marginTop: 16, padding: 12, background: '#f0f9ff', border: '1px solid #bae7ff', borderRadius: 6 }}>
          <Space>
            <span style={{ color: '#1890ff', fontWeight: 600 }}>已选择 {selectedRecords.length} 条记录</span>
            <Select placeholder="选择转化类型" style={{ width: 200 }} value={batchConvertType} onChange={(v) => setBatchConvertType(v)}>
              <Select.Option value="0">唤醒(wake)</Select.Option>
              <Select.Option value="1">激活(activate)</Select.Option>
              <Select.Option value="2">注册(register)</Select.Option>
              <Select.Option value="3">次留(day1)</Select.Option>
              <Select.Option value="4">付费(pay)</Select.Option>
              <Select.Option value="5">周留(day7)</Select.Option>
              <Select.Option value="6">下单(order)</Select.Option>
              <Select.Option value="8">关键行为(diy)</Select.Option>
            </Select>
            <Button type="primary" onClick={handleBatchConvert} loading={batchConverting} disabled={!batchConvertType || selectedRecords.length === 0}>批量转化</Button>
            <Button onClick={() => setSelectedRecords([])}>清除选择</Button>
          </Space>
        </div>
      )}

      <Table
        style={{ marginTop: 16 }}
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={dataSource}
        tableLayout="fixed"
        bordered
        components={!isMobile ? { header: { cell: ResizableTh } } : undefined}
        scroll={{ y: 'max(500px, calc(100vh - 350px))', x: 1800 }}
        pagination={{
          current: pagination.current,
          pageSize: pagination.pageSize,
          total,
          showSizeChanger: true,
          showTotal: (t) => (t >= COUNT_LIMIT ? `共 ${COUNT_LIMIT}+ 条` : `共 ${t} 条`),
          onChange: (p, ps) => setPagination({ current: p, pageSize: ps }),
          onShowSizeChange: (_, ps) => setPagination({ current: 1, pageSize: ps }),
        }}
      />

      <Modal
        title={<div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', width: '100%' }}>
          <span>{jsonModalTitle}</span>
          <Space>
            {jsonParsable && !jsonIsUrl && (
              <Button onClick={toggleJsonPretty}>{jsonPretty ? '压缩显示' : '格式化显示'}</Button>
            )}
            <Button onClick={() => {
              if (jsonIsUrl) {
                navigator.clipboard.writeText(jsonRawContent || '')
                message.success('已复制原始URL')
                return
              }
              const modal = document.querySelector('.ant-modal-body')
              const content = modal?.querySelector('pre, table')
              if (content) {
                navigator.clipboard.writeText(content.textContent || '')
                message.success('已复制')
              }
            }}>复制内容</Button>
          </Space>
        </div>}
        open={jsonModalVisible}
        onCancel={() => setJsonModalVisible(false)}
        footer={null}
        width={800}
        styles={{ body: { height: 500, overflow: 'auto' } }}
      >
        <div dangerouslySetInnerHTML={{ __html: jsonModalContent }} />
      </Modal>
    </>
  )
}

// 主组件
export default function ClickRecord() {
  const location = useLocation()
  
  // 从全局内存状态初始化（如果组件重新挂载，会从内存恢复状态）
  const initialState = getState()
  const [tabs, setTabs] = useState<TabItem[]>(initialState.tabs)
  const [activeTabKey, setActiveTabKey] = useState<string>(initialState.activeTabKey)
  const nextTabIdRef = useRef<number>(initialState.nextTabId)

  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md

  // 同步状态到全局内存（状态改变时更新全局状态）
  useEffect(() => {
    setState(state => ({
      ...state,
      tabs,
      activeTabKey,
      nextTabId: nextTabIdRef.current,
    }))
  }, [tabs, activeTabKey])

  // 从 URL 参数创建或切换到标签页（监听 location.search 变化）
  useEffect(() => {
    try {
      const usp = new URLSearchParams(location.search)
      const adIdParam = usp.get('adId')
      if (adIdParam) {
        const numAdId = Number(adIdParam)
        if (!Number.isNaN(numAdId)) {
          setTabs(prev => {
            // 检查是否已有该广告ID的标签页
            const existingTab = prev.find(t => t.adId === numAdId)
            if (existingTab) {
              // 如果已有标签页，切换到它
              setActiveTabKey(existingTab.key)
              return prev
            }
            // 创建新标签页
            const newKey = `tab-${nextTabIdRef.current}`
            const newTab: TabItem = {
              key: newKey,
              title: `广告 ${numAdId}`,
              adId: numAdId
            }
            setActiveTabKey(newKey)
            nextTabIdRef.current += 1
            return [...prev, newTab]
          })
        }
      }
    } catch {}
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [location.search])

  const handleAddTab = () => {
    const newKey = `tab-${nextTabIdRef.current}`
    const newTab: TabItem = {
      key: newKey,
      title: '新建查询',
      adId: undefined
    }
    setTabs(prev => [...prev, newTab])
    setActiveTabKey(newKey)
    nextTabIdRef.current += 1
  }

  const handleRemoveTab = (targetKey: string) => {
    // 不允许关闭默认标签页
    if (targetKey === 'default') {
      return
    }
    if (tabs.length <= 1) {
      message.warning('至少需要保留一个标签页')
      return
    }
    const targetIndex = tabs.findIndex(t => t.key === targetKey)
    const newTabs = tabs.filter(t => t.key !== targetKey)
    setTabs(newTabs)
    
    // 如果关闭的是当前活动标签页，切换到相邻的标签页，优先切换到默认标签页
    if (activeTabKey === targetKey) {
      const newActiveKey = targetIndex > 0 ? newTabs[targetIndex - 1].key : (newTabs.find(t => t.key === 'default')?.key || newTabs[0].key)
      setActiveTabKey(newActiveKey)
    }
  }

  const handleTabChange = (key: string) => {
    setActiveTabKey(key)
  }

  return (
    <Card bodyStyle={{ padding: 0 }} style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      <Tabs
        style={{ marginBottom: 20, marginLeft: -1, marginRight: -1, marginTop: -1 }}
        size={isMobile ? 'small' : 'middle'}
        activeKey={activeTabKey}
        onChange={handleTabChange}
        type="editable-card"
        hideAdd={true}
        tabBarStyle={{ marginBottom: 0, paddingLeft: 24, paddingRight: 24 }}
        tabBarGutter={4}
        onEdit={(targetKey, action) => {
          if (action === 'remove') {
            handleRemoveTab(targetKey as string)
          }
        }}
        // 只提供标签，children 留空避免内容渲染在标签栏
        items={tabs.map(tab => {
          const baseStyle = {
            display: 'inline-block',
            maxWidth: isMobile ? 80 : 120,
            overflow: 'hidden',
            textOverflow: 'ellipsis',
            whiteSpace: 'nowrap',
          }
          // 默认标签页（"点击记录"）使用与 Card title 一致的样式
          const labelStyle = tab.key === 'default' 
            ? {
                ...baseStyle,
                fontSize: '16px',
                fontWeight: 500,
                color: 'rgba(0, 0, 0, 0.85)'
              }
            : baseStyle
          
          return {
            key: tab.key,
            label: (
              <span style={labelStyle}>
                {tab.title}
              </span>
            ),
            // 默认标签页不可关闭，其他标签页根据数量决定是否可关闭
            closable: tab.key === 'default' ? false : tabs.length > 1,
            children: null,
          }
        })}
      />
      {/* 只渲染当前活动标签页的内容 */}
      <div style={{ padding: '0 24px 24px 24px' }}>
        {tabs
          .filter(tab => tab.key === activeTabKey)
          .map(tab => (
            <TabContent
              key={tab.key}
              tabKey={tab.key}
              initialAdId={tab.adId}
              initialAutoSearch={tab.adId !== undefined}
            />
          ))}
      </div>
    </Card>
  )
}


