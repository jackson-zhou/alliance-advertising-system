import React, { useEffect, useMemo, useRef, useState } from 'react'
import { Card, DatePicker, Button, Space, Table, Select, message, Form, Input, Modal, Descriptions, Grid, Progress } from 'antd'
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table'
import type { SorterResult } from 'antd/es/table/interface'

type ReportRow = {
  id?: string | number
  companyId?: number
  adDate?: string
  adId?: number
  adName?: string
  channelId?: number
  channelName?: string
  clickSum?: number
  deduplicateClickSum?: number
  srcConvertSum?: number
  convertSum?: number
  srcConvertActivate?: number
  srcConvertRegister?: number
  srcConvertDay1?: number
  srcConvertPay?: number
  srcConvertWake?: number
  srcConvertDay7?: number
  srcConvertOrder?: number
  srcConvertSubmit?: number
  srcConvertDiy?: number
  convertActivate?: number
  convertRegister?: number
  convertDay1?: number
  convertPay?: number
  convertWake?: number
  convertDay7?: number
  convertOrder?: number
  convertSubmit?: number
  convertDiy?: number
  convertRate?: number
  activateRate?: number
  registerRate?: number
  day1Rate?: number
  payRate?: number
  income?: number
  expend?: number
  profit?: number
  profitRate?: number
  updateTime?: string
}

type OptionItem = { label: string; value: number }

type SearchReq = {
  beginDate?: string | null
  endDate?: string | null
  adName?: string | null
  adIdList?: number[]
  channelIdList?: number[]
  companyIdList?: number[]
  sortVo?: { column: string | null; order: 'ascend' | 'descend' | null }
}

const BASE_COLUMNS = ['companyId', 'adDate', 'adId', 'adName', 'channelId', 'channelName'] as const
const STAT_COLUMNS = ['clickSum', 'deduplicateClickSum', 'srcConvertSum', 'convertSum', 'convertRate', 'income', 'expend', 'profit', 'profitRate'] as const
const SRC_COLUMNS = ['srcConvertActivate', 'srcConvertRegister', 'srcConvertDay1', 'srcConvertPay', 'activateRate', 'registerRate', 'day1Rate', 'payRate', 'srcConvertWake', 'srcConvertDay7', 'srcConvertOrder', 'srcConvertSubmit', 'srcConvertDiy'] as const
const ACTUAL_COLUMNS = ['convertActivate', 'convertRegister', 'convertDay1', 'convertPay', 'convertWake', 'convertDay7', 'convertOrder', 'convertSubmit', 'convertDiy'] as const

const DEFAULT_SHOW_COLUMNS: string[] = [
  'companyId', 'adDate', 'adId', 'adName', 'channelId', 'channelName',
  'clickSum', 'deduplicateClickSum', 'srcConvertSum',
  'srcConvertActivate', 'srcConvertRegister', 'srcConvertDay1', 'srcConvertPay',
  'convertRate', 'activateRate', 'registerRate', 'day1Rate', 'payRate',
  'income', 'expend', 'profit', 'profitRate',
  'srcConvertWake', 'srcConvertDay7', 'srcConvertOrder', 'srcConvertSubmit', 'srcConvertDiy',
]

export default function AdReport() {
  const [form] = Form.useForm()
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md
  const [userCode, setUserCode] = useState<string | null>(null)
  const [searchReq, setSearchReq] = useState<SearchReq>({
    beginDate: null,
    endDate: null,
    adName: null,
    adIdList: [],
    channelIdList: [],
    companyIdList: [],
    sortVo: { column: null, order: null },
  })
  const [pageInfo, setPageInfo] = useState<{ page: number; size: number; total: number }>({ page: 1, size: 100, total: 0 })
  const [listLoading, setListLoading] = useState(false)
  const [rows, setRows] = useState<ReportRow[]>([])
  const [detailVisible, setDetailVisible] = useState(false)
  const [detailItem, setDetailItem] = useState<ReportRow | null>(null)
  const [showColumns, setShowColumns] = useState<string[]>(DEFAULT_SHOW_COLUMNS)
  const [adList, setAdList] = useState<OptionItem[]>([])
  const [channelList, setChannelList] = useState<OptionItem[]>([])
  const [companyList, setCompanyList] = useState<OptionItem[]>([])
  const [exporting, setExporting] = useState(false)
  const [summary, setSummary] = useState<Record<string, any>>({})
  const requestVersionRef = useRef(0) // 用于匹配异步请求
  const [loadingSummary, setLoadingSummary] = useState(false)
  const [searchOpen, setSearchOpen] = useState(true)

  // 列宽可拖拽（PC）
  const COLUMN_WIDTH_KEY = 'ad_report_col_widths'
  const [colWidths, setColWidths] = useState<Record<string, number>>(() => {
    try { return {} } catch { return {} }
  })
  useEffect(() => {
    if (isMobile) return
    try {
      const s = localStorage.getItem(COLUMN_WIDTH_KEY)
      if (s) setColWidths(JSON.parse(s))
    } catch {}
  }, [isMobile])
  const setWidth = (key: string, w: number) => {
    if (isMobile) return
    setColWidths(prev => ({ ...prev, [key]: w }))
    if (!isMobile) localStorage.setItem(COLUMN_WIDTH_KEY, JSON.stringify({ ...colWidths, [key]: w }))
  }
  const resetWidths = () => {
    if (isMobile) return
    try { localStorage.removeItem(COLUMN_WIDTH_KEY) } catch {}
    setColWidths({})
    message.success('列宽已恢复')
  }

  function ResizableTh(props: any) {
    const { children, width, onResize, columnKey, ...rest } = props
    const thRef = useRef<HTMLTableHeaderCellElement | null>(null)
    const startX = useRef(0)
    const startW = useRef<number>(width || 80)
    const onMouseDown = (e: React.MouseEvent) => {
      e.preventDefault(); e.stopPropagation()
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
        <div onMouseDown={onMouseDown} style={{ position: 'absolute', right: 0, top: 0, height: '100%', width: 6, cursor: 'col-resize', userSelect: 'none' }} />
      </th>
    )
  }

  useEffect(() => {
    setSearchOpen(!isMobile)
  }, [isMobile])

  useEffect(() => {
    const url = new URL(window.location.href)
    const params = new URLSearchParams(url.search)
    const adId = params.get('adId')
    if (adId) {
      setSearchReq(prev => ({ ...prev, adIdList: [...(prev.adIdList || []), Number(adId)] }))
    }
    fetch('/myUser.do')
      .then(res => res.json())
      .then(info => {
        setUserCode(info?.userName || null)
        searchFirst()
        listAdList()
        listChannelList()
        listCompanyList()
      })
      .catch(() => {
        // 兼容旧页面行为：静默失败，不中断 SPA
        searchFirst()
        listAdList()
        listChannelList()
        listCompanyList()
      })
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const columns = useMemo<ColumnsType<ReportRow>>(() => {
    const visible = (key: string) => showColumns.indexOf(key) >= 0
    const cols: ColumnsType<ReportRow> = [
      {
        title: '#',
        key: 'index',
        width: colWidths.index || 60,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.index || 60, columnKey: 'index', onResize: (w: number) => setWidth('index', w) } as any) : ({} as any)),
        render: (_v, _r, idx) => (pageInfo.page - 1) * pageInfo.size + idx + 1,
      },
    ]
    if (visible('companyId')) cols.push({ title: '广告主ID', dataIndex: 'companyId', key: 'companyId', width: colWidths.companyId || 80, onHeaderCell: () => (!isMobile ? ({ width: colWidths.companyId || 80, columnKey: 'companyId', onResize: (w: number) => setWidth('companyId', w) } as any) : ({} as any)) })
    if (visible('adDate')) cols.push({ title: '日期', dataIndex: 'adDate', key: 'adDate', sorter: true, width: colWidths.adDate || 100, onHeaderCell: () => (!isMobile ? ({ width: colWidths.adDate || 100, columnKey: 'adDate', onResize: (w: number) => setWidth('adDate', w) } as any) : ({} as any)) })
    if (visible('adId')) cols.push({ title: '广告ID', dataIndex: 'adId', key: 'adId', sorter: true, width: colWidths.adId || 100, onHeaderCell: () => (!isMobile ? ({ width: colWidths.adId || 100, columnKey: 'adId', onResize: (w: number) => setWidth('adId', w) } as any) : ({} as any)) })
    if (visible('adName')) cols.push({ title: '广告名', dataIndex: 'adName', key: 'adName', width: colWidths.adName || 200, ellipsis: true, onHeaderCell: () => (!isMobile ? ({ width: colWidths.adName || 200, columnKey: 'adName', onResize: (w: number) => setWidth('adName', w) } as any) : ({} as any)) })
    if (visible('channelId')) cols.push({ title: '媒体ID', dataIndex: 'channelId', key: 'channelId', sorter: true, width: colWidths.channelId || 100, onHeaderCell: () => (!isMobile ? ({ width: colWidths.channelId || 100, columnKey: 'channelId', onResize: (w: number) => setWidth('channelId', w) } as any) : ({} as any)) })
    if (visible('channelName')) cols.push({ title: '媒体', dataIndex: 'channelName', key: 'channelName', width: colWidths.channelName || 140, ellipsis: true, onHeaderCell: () => (!isMobile ? ({ width: colWidths.channelName || 140, columnKey: 'channelName', onResize: (w: number) => setWidth('channelName', w) } as any) : ({} as any)) })
    if (visible('clickSum')) cols.push({ title: '点击', dataIndex: 'clickSum', key: 'clickSum', sorter: true, width: colWidths.clickSum || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.clickSum || 90, columnKey: 'clickSum', onResize: (w: number) => setWidth('clickSum', w) } as any) : ({} as any)) })
    if (visible('deduplicateClickSum')) cols.push({ title: '去重', dataIndex: 'deduplicateClickSum', key: 'deduplicateClickSum', sorter: true, width: colWidths.deduplicateClickSum || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.deduplicateClickSum || 90, columnKey: 'deduplicateClickSum', onResize: (w: number) => setWidth('deduplicateClickSum', w) } as any) : ({} as any)) })
    if (visible('srcConvertSum')) cols.push({ title: '原转化', dataIndex: 'srcConvertSum', key: 'srcConvertSum', sorter: true, width: colWidths.srcConvertSum || 100, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertSum || 100, columnKey: 'srcConvertSum', onResize: (w: number) => setWidth('srcConvertSum', w) } as any) : ({} as any)) })
    if (visible('convertSum')) cols.push({ title: '转化', dataIndex: 'convertSum', key: 'convertSum', sorter: true, width: colWidths.convertSum || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertSum || 90, columnKey: 'convertSum', onResize: (w: number) => setWidth('convertSum', w) } as any) : ({} as any)) })

    if (visible('srcConvertActivate')) cols.push({ title: '原激活', dataIndex: 'srcConvertActivate', key: 'srcConvertActivate', sorter: true, width: colWidths.srcConvertActivate || 100, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertActivate || 100, columnKey: 'srcConvertActivate', onResize: (w: number) => setWidth('srcConvertActivate', w) } as any) : ({} as any)) })
    if (visible('srcConvertRegister')) cols.push({ title: '原注册', dataIndex: 'srcConvertRegister', key: 'srcConvertRegister', sorter: true, width: colWidths.srcConvertRegister || 100, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertRegister || 100, columnKey: 'srcConvertRegister', onResize: (w: number) => setWidth('srcConvertRegister', w) } as any) : ({} as any)) })
    if (visible('srcConvertDay1')) cols.push({ title: '原次留', dataIndex: 'srcConvertDay1', key: 'srcConvertDay1', width: colWidths.srcConvertDay1 || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertDay1 || 90, columnKey: 'srcConvertDay1', onResize: (w: number) => setWidth('srcConvertDay1', w) } as any) : ({} as any)) })
    if (visible('srcConvertPay')) cols.push({ title: '原付费', dataIndex: 'srcConvertPay', key: 'srcConvertPay', width: colWidths.srcConvertPay || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertPay || 90, columnKey: 'srcConvertPay', onResize: (w: number) => setWidth('srcConvertPay', w) } as any) : ({} as any)) })
    if (visible('srcConvertWake')) cols.push({ title: '原唤醒', dataIndex: 'srcConvertWake', key: 'srcConvertWake', width: colWidths.srcConvertWake || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertWake || 90, columnKey: 'srcConvertWake', onResize: (w: number) => setWidth('srcConvertWake', w) } as any) : ({} as any)) })
    if (visible('srcConvertDay7')) cols.push({ title: '原周留', dataIndex: 'srcConvertDay7', key: 'srcConvertDay7', width: colWidths.srcConvertDay7 || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertDay7 || 90, columnKey: 'srcConvertDay7', onResize: (w: number) => setWidth('srcConvertDay7', w) } as any) : ({} as any)) })
    if (visible('srcConvertOrder')) cols.push({ title: '原下单', dataIndex: 'srcConvertOrder', key: 'srcConvertOrder', width: colWidths.srcConvertOrder || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertOrder || 90, columnKey: 'srcConvertOrder', onResize: (w: number) => setWidth('srcConvertOrder', w) } as any) : ({} as any)) })
    if (visible('srcConvertSubmit')) cols.push({ title: '原提交', dataIndex: 'srcConvertSubmit', key: 'srcConvertSubmit', width: colWidths.srcConvertSubmit || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertSubmit || 90, columnKey: 'srcConvertSubmit', onResize: (w: number) => setWidth('srcConvertSubmit', w) } as any) : ({} as any)) })
    if (visible('srcConvertDiy')) cols.push({ title: '原关键行为', dataIndex: 'srcConvertDiy', key: 'srcConvertDiy', width: colWidths.srcConvertDiy || 110, onHeaderCell: () => (!isMobile ? ({ width: colWidths.srcConvertDiy || 110, columnKey: 'srcConvertDiy', onResize: (w: number) => setWidth('srcConvertDiy', w) } as any) : ({} as any)) })

    if (visible('convertRate')) cols.push({ title: '转化率', dataIndex: 'convertRate', key: 'convertRate', width: colWidths.convertRate || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertRate || 90, columnKey: 'convertRate', onResize: (w: number) => setWidth('convertRate', w) } as any) : ({} as any)), render: (v?: number) => v != null ? `${v}%` : '-' })
    if (visible('activateRate')) cols.push({ title: '激活率', dataIndex: 'activateRate', key: 'activateRate', width: colWidths.activateRate || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.activateRate || 90, columnKey: 'activateRate', onResize: (w: number) => setWidth('activateRate', w) } as any) : ({} as any)), render: (v?: number) => v != null ? `${v}%` : '-' })
    if (visible('registerRate')) cols.push({ title: '注册率', dataIndex: 'registerRate', key: 'registerRate', width: colWidths.registerRate || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.registerRate || 90, columnKey: 'registerRate', onResize: (w: number) => setWidth('registerRate', w) } as any) : ({} as any)), render: (v?: number) => v != null ? `${v}%` : '-' })
    if (visible('day1Rate')) cols.push({ title: '次留率', dataIndex: 'day1Rate', key: 'day1Rate', width: colWidths.day1Rate || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.day1Rate || 90, columnKey: 'day1Rate', onResize: (w: number) => setWidth('day1Rate', w) } as any) : ({} as any)), render: (v?: number) => v != null ? `${v}%` : '-' })
    if (visible('payRate')) cols.push({ title: '付费率', dataIndex: 'payRate', key: 'payRate', width: colWidths.payRate || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.payRate || 90, columnKey: 'payRate', onResize: (w: number) => setWidth('payRate', w) } as any) : ({} as any)), render: (v?: number) => v != null ? `${v}%` : '-' })

    if (visible('convertActivate')) cols.push({ title: '激活', dataIndex: 'convertActivate', key: 'convertActivate', sorter: true, width: colWidths.convertActivate || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertActivate || 90, columnKey: 'convertActivate', onResize: (w: number) => setWidth('convertActivate', w) } as any) : ({} as any)) })
    if (visible('convertRegister')) cols.push({ title: '注册', dataIndex: 'convertRegister', key: 'convertRegister', sorter: true, width: colWidths.convertRegister || 90, onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertRegister || 90, columnKey: 'convertRegister', onResize: (w: number) => setWidth('convertRegister', w) } as any) : ({} as any)) })
    if (visible('convertDay1')) cols.push({ title: '次留', dataIndex: 'convertDay1', key: 'convertDay1', width: colWidths.convertDay1 || 80, onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertDay1 || 80, columnKey: 'convertDay1', onResize: (w: number) => setWidth('convertDay1', w) } as any) : ({} as any)) })
    if (visible('convertPay')) cols.push({ title: '付费', dataIndex: 'convertPay', key: 'convertPay', width: colWidths.convertPay || 80, onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertPay || 80, columnKey: 'convertPay', onResize: (w: number) => setWidth('convertPay', w) } as any) : ({} as any)) })
    if (visible('convertWake')) cols.push({ title: '唤醒', dataIndex: 'convertWake', key: 'convertWake', width: colWidths.convertWake || 80, onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertWake || 80, columnKey: 'convertWake', onResize: (w: number) => setWidth('convertWake', w) } as any) : ({} as any)) })

    if (visible('updateTime')) cols.push({ title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: colWidths.updateTime || 160, onHeaderCell: () => (!isMobile ? ({ width: colWidths.updateTime || 160, columnKey: 'updateTime', onResize: (w: number) => setWidth('updateTime', w) } as any) : ({} as any)) })

    // 操作列已移除
    return cols
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [showColumns, pageInfo.page, pageInfo.size, colWidths, isMobile])

  function buildParam(nextPage?: number, nextSize?: number) {
    const page = nextPage ?? pageInfo.page
    const size = nextSize ?? pageInfo.size
    let param = `?page=${page}&size=${size}`
    if (searchReq.beginDate) param += `&beginDate=${searchReq.beginDate}`
    if (searchReq.endDate) param += `&endDate=${searchReq.endDate}`
    if (searchReq.adName) param += `&adName=${encodeURIComponent(searchReq.adName)}`
    const companyIds = (searchReq.companyIdList || []).join(',')
    if (companyIds) param += `&companyIds=${companyIds}`
    const adIds = (searchReq.adIdList || []).join(',')
    if (adIds) param += `&adIds=${adIds}`
    const channelIds = (searchReq.channelIdList || []).join(',')
    if (channelIds) param += `&channelIds=${channelIds}`
    if (searchReq.sortVo) {
      if (searchReq.sortVo.column) param += `&column=${searchReq.sortVo.column}`
      if (searchReq.sortVo.order) param += `&order=${searchReq.sortVo.order}`
    }
    if (userCode) param += `&userCode=${encodeURIComponent(userCode)}`
    return param
  }

  function onTableChange(pagination: TablePaginationConfig, _filters: any, sorter: SorterResult<ReportRow> | SorterResult<ReportRow>[]) {
    const s = Array.isArray(sorter) ? sorter[0] : sorter
    setSearchReq(prev => ({
      ...prev,
      sortVo: { column: (s?.field as string) || null, order: (s?.order as any) || null },
    }))
    search(pageInfo.page, pageInfo.size)
  }

  function formatDate(d: Date) {
    const y = d.getFullYear()
    const m = d.getMonth() + 1
    const day = d.getDate()
    return `${y}-${m}-${day}`
  }

  async function search(nextPage?: number, nextSize?: number) {
    setListLoading(true)
    try {
      const param = buildParam(nextPage, nextSize)
      const res = await fetch(`/admin/api/report/adReport${param}`)
      const json = await res.json()
      if (json?.code === 0) {
        setRows(Array.isArray(json.data) ? json.data : [])
        setPageInfo({ page: json.pageIndex || nextPage || pageInfo.page, size: json.pageSize || nextSize || pageInfo.size, total: json.total || 0 })
        
        // 不清空 summary，让异步加载更新
        
        // 异步加载全量统计
        loadSummary()
      } else {
        setRows([])
        setSummary({})
        setPageInfo(prev => ({ ...prev, total: 0 }))
      }
    } catch (e) {
      message.error('加载失败')
      setRows([])
      setSummary({})
    } finally {
      setListLoading(false)
    }
  }
  
  async function loadSummary() {
    const currentVersion = requestVersionRef.current + 1
    requestVersionRef.current = currentVersion
    setLoadingSummary(true)
    
    try {
      // 使用分页1/1来获取全量统计
      const param = buildParam(1, 1)
      const res = await fetch(`/admin/api/report/adReport${param}`)
      const json = await res.json()
      
      // 检查版本号是否匹配（只有最新的请求才能更新）
      if (currentVersion === requestVersionRef.current) {
        if (json?.code === 0 && json.summary && typeof json.summary === 'object') {
          setSummary(json.summary)
        } else {
          setSummary({})
        }
      }
    } catch (e) {
      // 检查版本号是否匹配
      if (currentVersion === requestVersionRef.current) {
        setSummary({})
      }
    } finally {
      setLoadingSummary(false)
    }
  }
  
  // 计算本页统计
  function calculatePageSummary() {
    if (!rows.length) return {}
    
    const pageSummary: Record<string, number> = {}
    
    // 数字字段求和
    const numericFields = [
      'clickSum', 'deduplicateClickSum', 'srcConvertSum', 'convertSum',
      'srcConvertActivate', 'srcConvertRegister', 'srcConvertDay1', 'srcConvertPay',
      'srcConvertWake', 'srcConvertDay7', 'srcConvertOrder', 'srcConvertSubmit', 'srcConvertDiy',
      'convertActivate', 'convertRegister', 'convertDay1', 'convertPay',
      'convertWake', 'convertDay7', 'convertOrder', 'convertSubmit', 'convertDiy',
      'income', 'expend', 'profit'
    ]
    
    numericFields.forEach(field => {
      pageSummary[field] = rows.reduce((sum, row) => sum + (Number(row[field as keyof ReportRow]) || 0), 0)
    })
    
    // 计算比率
    pageSummary.convertRate = pageSummary.deduplicateClickSum > 0 
      ? Math.round(pageSummary.srcConvertSum / pageSummary.deduplicateClickSum * 10000) / 100
      : 0
    pageSummary.activateRate = pageSummary.deduplicateClickSum > 0
      ? Math.round(pageSummary.srcConvertActivate / pageSummary.deduplicateClickSum * 10000) / 100
      : 0
    pageSummary.registerRate = pageSummary.srcConvertActivate > 0
      ? Math.round(pageSummary.srcConvertRegister / pageSummary.srcConvertActivate * 10000) / 100
      : 0
    pageSummary.day1Rate = pageSummary.srcConvertActivate > 0
      ? Math.round(pageSummary.srcConvertDay1 / pageSummary.srcConvertActivate * 10000) / 100
      : 0
    pageSummary.payRate = pageSummary.srcConvertActivate > 0
      ? Math.round(pageSummary.srcConvertPay / pageSummary.srcConvertActivate * 10000) / 100
      : 0
    pageSummary.profitRate = pageSummary.income > 0
      ? Math.round(pageSummary.profit / pageSummary.income * 10000) / 100
      : 0
    
    return pageSummary
  }

  function searchFirst() {
    setPageInfo(prev => ({ ...prev, page: 1 }))
    search(1, pageInfo.size)
  }

  async function exportData() {
    try {
      // 先检查总数
      const checkParam = buildParam(1, 1)
      const checkRes = await fetch(`/admin/api/report/adReport${checkParam}`)
      const checkJson = await checkRes.json()
      
      const total = checkJson?.total || 0
      
      // 根据数据量给出不同的提示
      if (total === 0) {
        message.warning('暂无数据可导出')
        return
      }
      
      if (total > 50000) {
        // 超过50000条，使用带进度条的导出
        Modal.confirm({
          title: '数据量巨大',
          content: (
            <div>
              <p>当前查询结果共有 <strong>{total.toLocaleString()}</strong> 条数据。</p>
              <p style={{ color: '#ff4d4f', marginTop: 8 }}>⚠️ 导出可能需要几分钟时间，请耐心等待，期间请勿关闭页面。</p>
              <p style={{ marginTop: 8 }}>是否继续导出？</p>
            </div>
          ),
          okText: '确认导出',
          cancelText: '取消',
          onOk: async () => {
            await doExportWithProgress(total)
          }
        })
      } else if (total > 10000) {
        // 超过10000条，友好提示
        Modal.confirm({
          title: '数据量较大',
          content: (
            <div>
              <p>当前查询结果共有 <strong>{total.toLocaleString()}</strong> 条数据。</p>
              <p style={{ marginTop: 8 }}>导出可能需要较长时间，请耐心等待。</p>
              <p style={{ marginTop: 8 }}>是否继续导出？</p>
            </div>
          ),
          okText: '确认导出',
          cancelText: '取消',
          onOk: async () => {
            await doExport(total)
          }
        })
      } else {
        // 少于10000条，直接导出，简单提示
        message.loading('正在准备导出...', 0.5)
        await doExport(total)
      }
    } catch (e: any) {
      message.error(e?.message || '导出失败')
    }
  }
  
  async function doExport(total: number) {
    const hideLoading = message.loading({
      content: `正在导出 ${total.toLocaleString()} 条数据，请稍候...`,
      duration: 0, // 不自动关闭
      key: 'export-loading'
    })
    
    try {
      setExporting(true)
      const param = buildParam()
      const response = await fetch(`/admin/api/report/adReportExport${param}`)
      
      if (!response.ok) {
        throw new Error(`导出失败: ${response.status} ${response.statusText}`)
      }
      
      const contentDisposition = response.headers.get('content-disposition')
      if (!contentDisposition) throw new Error('无法从响应头中提取文件名')
      
      const filenameEncode = contentDisposition.substring(contentDisposition.indexOf('filename') + 9)
      const filename = decodeURIComponent(filenameEncode)
      const blob = await response.blob()
      
      const url = window.URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = filename
      document.body.appendChild(a)
      a.click()
      document.body.removeChild(a)
      window.URL.revokeObjectURL(url)
      
      hideLoading()
      message.success('导出成功！文件已开始下载')
    } catch (e: any) {
      hideLoading()
      message.error(e?.message || '导出失败')
    } finally {
      setExporting(false)
    }
  }
  
  async function doExportWithProgress(total: number) {
    // 使用 Modal 显示进度条
    const modal = Modal.info({
      title: '正在导出数据',
      content: (
        <div>
          <Progress 
            percent={0} 
            status="active"
            format={(percent) => `已处理: ${percent}%`}
          />
          <p style={{ marginTop: 16, textAlign: 'center', color: '#666' }}>
            预计需要几分钟时间，请耐心等待...
          </p>
        </div>
      ),
      okButtonProps: { style: { display: 'none' } },
      maskClosable: false,
      closable: false,
      width: 500
    })
    
    try {
      setExporting(true)
      const param = buildParam()
      const response = await fetch(`/admin/api/report/adReportExport${param}`)
      
      if (!response.ok) {
        throw new Error(`导出失败: ${response.status} ${response.statusText}`)
      }
      
      const contentDisposition = response.headers.get('content-disposition')
      if (!contentDisposition) throw new Error('无法从响应头中提取文件名')
      
      const filenameEncode = contentDisposition.substring(contentDisposition.indexOf('filename') + 9)
      const filename = decodeURIComponent(filenameEncode)
      
      // 流式读取响应体并更新进度
      const reader = response.body?.getReader()
      if (!reader) throw new Error('无法读取响应流')
      
      const contentLength = response.headers.get('content-length')
      const totalBytes = contentLength ? parseInt(contentLength, 10) : null
      let receivedBytes = 0
      const chunks: BlobPart[] = []
      
      // 更新进度条的函数
      const updateProgress = (currentPercent: number) => {
        modal.update({
          content: (
            <div>
              <Progress 
                percent={currentPercent} 
                status="active"
                format={(percent) => `已处理: ${percent}%`}
              />
              <p style={{ marginTop: 16, textAlign: 'center', color: '#666' }}>
                预计需要几分钟时间，请耐心等待...
              </p>
            </div>
          )
        })
      }
      
      while (true) {
        const { done, value } = await reader.read()
        
        if (done) break
        
        chunks.push(value)
        receivedBytes += value.length
        
        // 如果有总大小，计算精确进度；否则使用模拟进度
        if (totalBytes) {
          const percent = Math.min(95, Math.round((receivedBytes / totalBytes) * 100))
          updateProgress(percent)
        } else {
          // 模拟进度：基于数据量估算，达到90%后缓慢增长直到完成
          const estimatedPercent = Math.min(90, Math.round((receivedBytes / (total * 1000)) * 100))
          updateProgress(estimatedPercent)
        }
      }
      
      // 合并所有 chunks
      const blob = new Blob(chunks)
      
      // 触发下载
      const url = window.URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = filename
      document.body.appendChild(a)
      a.click()
      document.body.removeChild(a)
      window.URL.revokeObjectURL(url)
      
      // 显示100%进度
      modal.update({
        content: (
          <div>
            <Progress percent={100} status="success" format={() => '导出完成！'} />
            <p style={{ marginTop: 16, textAlign: 'center', color: '#52c41a' }}>
              文件已开始下载
            </p>
          </div>
        )
      })
      
      // 1秒后关闭 Modal
      setTimeout(() => {
        modal.destroy()
        message.success('导出成功！')
      }, 1000)
      
    } catch (e: any) {
      modal.destroy()
      message.error(e?.message || '导出失败')
    } finally {
      setExporting(false)
    }
  }

  function openDetail(item: ReportRow) {
    setDetailItem(item)
    setDetailVisible(true)
  }

  async function listAdList() {
    try {
      const res = await fetch(`/admin/api/report/adList${userCode ? `?userCode=${encodeURIComponent(userCode)}` : ''}`)
      const json = await res.json()
      if (json?.code === 0) {
        setAdList((json.data || []).map((x: any) => ({ label: `${x.id}-${x.adName}`, value: x.id })))
      }
    } catch {}
  }

  async function listChannelList() {
    try {
      const res = await fetch(`/admin/api/report/channelList${userCode ? `?userCode=${encodeURIComponent(userCode)}` : ''}`)
      const json = await res.json()
      if (json?.code === 0) {
        setChannelList((json.data || []).map((x: any) => ({ label: `${x.id}-${x.channelName}`, value: x.id })))
      }
    } catch {}
  }

  async function listCompanyList() {
    try {
      const res = await fetch(`/admin/api/report/companyList${userCode ? `?userCode=${encodeURIComponent(userCode)}` : ''}`)
      const json = await res.json()
      if (json?.code === 0) {
        setCompanyList((json.data || []).map((x: any) => ({ label: `${x.id}-${x.companyName}`, value: x.id })))
      }
    } catch {}
  }

  function handleFormChange(_: any, allValues: any) {
    const { dateRange, adName, adIdList, channelIdList, companyIdList } = allValues
    setSearchReq(prev => ({
      ...prev,
      beginDate: dateRange?.[0] ? formatDate(dateRange[0].toDate()) : null,
      endDate: dateRange?.[1] ? formatDate(dateRange[1].toDate()) : null,
      adName: adName || null,
      adIdList: adIdList || [],
      channelIdList: channelIdList || [],
      companyIdList: companyIdList || [],
    }))
  }

  function renderSummary() {
    if (!rows.length) return null
    const items = columns
    const pageSummary = calculatePageSummary()
    const formatValue = (key: string, val: any): string => {
      if (val == null || val === '') return '-'
      // 比率字段添加百分号
      if (['convertRate', 'activateRate', 'registerRate', 'day1Rate', 'payRate', 'profitRate'].includes(key)) {
        return typeof val === 'number' ? `${val}%` : String(val)
      }
      // 数字字段四舍五入
      if (typeof val === 'number') {
        return String(Math.round(val * 10) / 10)
      }
      return String(val)
    }
    
    // 查找基础字段的列数 - 找到第一个数据列的索引
    const baseColCount = items.findIndex((col: any) => {
      const key = col.dataIndex
      return key && ['clickSum', 'deduplicateClickSum', 'srcConvertSum', 'convertSum'].includes(key)
    })
    // 如果没找到，默认使用6列作为合并宽度
    const mergeCols = baseColCount > 0 ? baseColCount : 6
    
    return (
      <Table.Summary fixed>
        {/* 本页统计 */}
        <Table.Summary.Row>
          <Table.Summary.Cell index={0} colSpan={mergeCols}>
            <strong>本页统计</strong>
          </Table.Summary.Cell>
          {items.slice(mergeCols).map((col, idx) => {
            const key = (("dataIndex" in (col as any)) ? ((col as any).dataIndex as string) : '') || ''
            const val = pageSummary[key] ?? ''
            return <Table.Summary.Cell key={`page-${key}`} index={idx + mergeCols}>{formatValue(key, val)}</Table.Summary.Cell>
          })}
        </Table.Summary.Row>
        {/* 全量统计 */}
        {summary && Object.keys(summary).length > 0 && (
          <Table.Summary.Row>
            <Table.Summary.Cell index={0} colSpan={mergeCols}>
              <strong>全量统计{loadingSummary ? ' (加载中...)' : ''}</strong>
            </Table.Summary.Cell>
            {items.slice(mergeCols).map((col, idx) => {
              const key = (("dataIndex" in (col as any)) ? ((col as any).dataIndex as string) : '') || ''
              const val = summary[key] ?? ''
              return <Table.Summary.Cell key={`total-${key}`} index={idx + mergeCols}>{formatValue(key, val)}</Table.Summary.Cell>
            })}
          </Table.Summary.Row>
        )}
      </Table.Summary>
    )
  }

  return (
    <Card title="广告报表" style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      {/* 表格横向滚动与省略 */}
      <style>{`
        .ad-report-table .ant-table-cell { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
      `}</style>
      {isMobile && (
        <div style={{ marginBottom: 12 }}>
          <Button size="small" onClick={() => setSearchOpen(v => !v)}>
            {searchOpen ? '收起筛选' : '展开筛选'}
          </Button>
        </div>
      )}
      {(!isMobile || searchOpen) && (
        <Form form={form} layout="inline" onValuesChange={handleFormChange}>
          {companyList.length > 0 && (
            <Form.Item name="companyIdList">
              <Select mode="multiple" style={{ width: 220 }} placeholder="广告主" allowClear options={companyList} />
            </Form.Item>
          )}
          <Form.Item name="adIdList">
            <Select mode="multiple" style={{ width: 200 }} placeholder="广告" allowClear options={adList} />
          </Form.Item>
          <Form.Item name="adName">
            <Input placeholder="广告名" style={{ width: 180 }} allowClear />
          </Form.Item>
          {channelList.length > 0 && (
            <Form.Item name="channelIdList">
              <Select mode="multiple" style={{ width: 200 }} placeholder="媒体" allowClear options={channelList} />
            </Form.Item>
          )}
          <Form.Item label="日期" name="dateRange">
            <DatePicker.RangePicker allowClear />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" onClick={searchFirst}>查询</Button>
              <Button onClick={() => { form.resetFields(); setSearchReq({ ...searchReq, beginDate: null, endDate: null, adName: null, adIdList: [], channelIdList: [], companyIdList: [] }) }}>清空</Button>
              <Button loading={exporting} onClick={exportData}>导出</Button>
              {!isMobile && <Button onClick={resetWidths}>恢复列宽</Button>}
            </Space>
          </Form.Item>
        </Form>
      )}

      <Table
        id="adReport"
        style={{ marginTop: 16, minHeight: '400px' }}
        rowKey={(r, i) => String(r.id ?? `${r.adId}-${r.channelId}-${r.adDate}-${i}`)}
        loading={listLoading}
        columns={columns}
        dataSource={rows}
        className="ad-report-table"
        tableLayout="fixed"
        components={!isMobile ? { header: { cell: ResizableTh } } : undefined}
        scroll={{ x: 1400, y: 'max(500px, calc(100vh - 310px))' }}
        pagination={{
          current: pageInfo.page,
          pageSize: pageInfo.size,
          total: pageInfo.total,
          showSizeChanger: true,
          pageSizeOptions: ['20', '50', '100', '200', '500', '1000'],
          onChange: (p, s) => search(p, s),
        }}
        onChange={onTableChange}
        summary={renderSummary}
      />

      <Modal title="详情" open={detailVisible} onCancel={() => setDetailVisible(false)} footer={null} width={680}>
        {detailItem && (
          <Descriptions column={1} bordered>
            <Descriptions.Item label="广告主ID">{detailItem.companyId}</Descriptions.Item>
            <Descriptions.Item label="日期">{detailItem.adDate}</Descriptions.Item>
            <Descriptions.Item label="广告ID">{detailItem.adId}</Descriptions.Item>
            <Descriptions.Item label="广告名">{detailItem.adName}</Descriptions.Item>
            <Descriptions.Item label="媒体ID">{detailItem.channelId}</Descriptions.Item>
            <Descriptions.Item label="媒体名">{detailItem.channelName}</Descriptions.Item>
            <Descriptions.Item label="点击">{detailItem.clickSum}</Descriptions.Item>
            <Descriptions.Item label="去重点击">{detailItem.deduplicateClickSum}</Descriptions.Item>
            <Descriptions.Item label="原转化">{detailItem.srcConvertSum}</Descriptions.Item>
            <Descriptions.Item label="转化">{detailItem.convertSum}</Descriptions.Item>
            <Descriptions.Item label="原激活">{detailItem.srcConvertActivate}</Descriptions.Item>
            <Descriptions.Item label="原注册">{detailItem.srcConvertRegister}</Descriptions.Item>
            <Descriptions.Item label="原次留">{detailItem.srcConvertDay1}</Descriptions.Item>
            <Descriptions.Item label="原付费">{detailItem.srcConvertPay}</Descriptions.Item>
            <Descriptions.Item label="原唤醒">{detailItem.srcConvertWake}</Descriptions.Item>
            <Descriptions.Item label="激活">{detailItem.convertActivate}</Descriptions.Item>
            <Descriptions.Item label="注册">{detailItem.convertRegister}</Descriptions.Item>
            <Descriptions.Item label="次留">{detailItem.convertDay1}</Descriptions.Item>
            <Descriptions.Item label="付费">{detailItem.convertPay}</Descriptions.Item>
            <Descriptions.Item label="唤醒">{detailItem.convertWake}</Descriptions.Item>
            <Descriptions.Item label="转化率">{detailItem.convertRate}</Descriptions.Item>
            <Descriptions.Item label="激活率">{detailItem.activateRate}</Descriptions.Item>
            <Descriptions.Item label="注册率">{detailItem.registerRate}</Descriptions.Item>
            <Descriptions.Item label="次留率">{detailItem.day1Rate}</Descriptions.Item>
            <Descriptions.Item label="付费率">{detailItem.payRate}</Descriptions.Item>
            <Descriptions.Item label="收入">{detailItem.income}</Descriptions.Item>
            <Descriptions.Item label="支出">{detailItem.expend}</Descriptions.Item>
            <Descriptions.Item label="毛利">{detailItem.profit}</Descriptions.Item>
            <Descriptions.Item label="毛利率">{detailItem.profitRate}</Descriptions.Item>
          </Descriptions>
        )}
      </Modal>
    </Card>
  )
}


