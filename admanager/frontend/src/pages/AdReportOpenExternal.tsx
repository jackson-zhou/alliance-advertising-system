import React, { useEffect, useMemo, useRef, useState } from 'react'
import { Card, DatePicker, Button, Space, Table, Select, message, Form, Input, Grid, Modal, Progress } from 'antd'
import type { ColumnsType, TablePaginationConfig } from 'antd/es/table'
import type { SorterResult } from 'antd/es/table/interface'
import dayjs from 'dayjs'

type Row = {
  companyId?: number
  adDate?: string
  adId?: number
  adName?: string
  channelId?: number
  channelName?: string
  clickSum?: number
  deduplicateClickSum?: number
  convertSum?: number
  convertActivate?: number
  convertRegister?: number
  convertDay1?: number
  convertPay?: number
  convertWake?: number
  convertDay7?: number
  convertOrder?: number
  convertDiy?: number
  convertRate?: number
  activateRate?: number
  registerRate?: number
  day1Rate?: number
  payRate?: number
  updateTime?: string
}

// 可拖拽表头（参考 CompanyList.tsx）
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

const COLUMN_WIDTH_KEY = 'ad_report_open_external_col_widths'

export default function AdReportOpenExternal() {
  const [form] = Form.useForm<{ companyIds?: number[]; adIds?: number[]; channelIds?: number[]; adName?: string; range?: [dayjs.Dayjs, dayjs.Dayjs] }>()
  const [loading, setLoading] = useState(false)
  const [rows, setRows] = useState<Row[]>([])
  const [total, setTotal] = useState(0)
  const [pagination, setPagination] = useState({ current: 1, pageSize: 100 })
  const [sorter, setSorter] = useState<{ column?: string; order?: 'ascend' | 'descend' | null }>({ column: undefined, order: null })
  const [companyOptions, setCompanyOptions] = useState<{ label: string; value: number }[]>([])
  const [adOptions, setAdOptions] = useState<{ label: string; value: number }[]>([])
  const [channelOptions, setChannelOptions] = useState<{ label: string; value: number }[]>([])
  const [userRoles, setUserRoles] = useState<string[]>([])
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md
  const [searchOpen, setSearchOpen] = useState(true)
  const [summary, setSummary] = useState<Record<string, any>>({})
  const requestVersionRef = useRef(0)
  const [loadingSummary, setLoadingSummary] = useState(false)
  const [exporting, setExporting] = useState(false)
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

  useEffect(() => {
    setSearchOpen(!isMobile)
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

  const columns: ColumnsType<Row> = useMemo(
    () => [
      { title: '#', dataIndex: 'index', key: 'index', width: colWidths.index || 50,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.index || 50, columnKey: 'index', onResize: (w: number) => setWidth('index', w) } as any) : ({} as any)),
        render: (_: any, __: any, index: number) => (pagination.current - 1) * pagination.pageSize + index + 1 },
      { title: '广告主ID', dataIndex: 'companyId', key: 'companyId', width: colWidths.companyId || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.companyId || 80, columnKey: 'companyId', onResize: (w: number) => setWidth('companyId', w) } as any) : ({} as any)) },
      { title: '日期', dataIndex: 'adDate', key: 'adDate', width: colWidths.adDate || 110, sorter: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.adDate || 110, columnKey: 'adDate', onResize: (w: number) => setWidth('adDate', w) } as any) : ({} as any)) },
      { title: '广告ID', dataIndex: 'adId', key: 'adId', width: colWidths.adId || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.adId || 80, columnKey: 'adId', onResize: (w: number) => setWidth('adId', w) } as any) : ({} as any)) },
      { title: '广告名', dataIndex: 'adName', key: 'adName', width: colWidths.adName || 220, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.adName || 220, columnKey: 'adName', onResize: (w: number) => setWidth('adName', w) } as any) : ({} as any)) },
      { title: '媒体ID', dataIndex: 'channelId', key: 'channelId', width: colWidths.channelId || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.channelId || 80, columnKey: 'channelId', onResize: (w: number) => setWidth('channelId', w) } as any) : ({} as any)) },
      { title: '媒体名', dataIndex: 'channelName', key: 'channelName', width: colWidths.channelName || 140, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.channelName || 140, columnKey: 'channelName', onResize: (w: number) => setWidth('channelName', w) } as any) : ({} as any)) },
      { title: '点击', dataIndex: 'clickSum', key: 'clickSum', width: colWidths.clickSum || 90, sorter: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.clickSum || 90, columnKey: 'clickSum', onResize: (w: number) => setWidth('clickSum', w) } as any) : ({} as any)) },
      { title: '去重', dataIndex: 'deduplicateClickSum', key: 'deduplicateClickSum', width: colWidths.deduplicateClickSum || 90, sorter: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.deduplicateClickSum || 90, columnKey: 'deduplicateClickSum', onResize: (w: number) => setWidth('deduplicateClickSum', w) } as any) : ({} as any)) },
      { title: '转化', dataIndex: 'convertSum', key: 'convertSum', width: colWidths.convertSum || 90, sorter: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertSum || 90, columnKey: 'convertSum', onResize: (w: number) => setWidth('convertSum', w) } as any) : ({} as any)) },
      { title: '激活', dataIndex: 'convertActivate', key: 'convertActivate', width: colWidths.convertActivate || 90, sorter: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertActivate || 90, columnKey: 'convertActivate', onResize: (w: number) => setWidth('convertActivate', w) } as any) : ({} as any)) },
      { title: '注册', dataIndex: 'convertRegister', key: 'convertRegister', width: colWidths.convertRegister || 90, sorter: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertRegister || 90, columnKey: 'convertRegister', onResize: (w: number) => setWidth('convertRegister', w) } as any) : ({} as any)) },
      { title: '次留', dataIndex: 'convertDay1', key: 'convertDay1', width: colWidths.convertDay1 || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertDay1 || 80, columnKey: 'convertDay1', onResize: (w: number) => setWidth('convertDay1', w) } as any) : ({} as any)) },
      { title: '付费', dataIndex: 'convertPay', key: 'convertPay', width: colWidths.convertPay || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertPay || 80, columnKey: 'convertPay', onResize: (w: number) => setWidth('convertPay', w) } as any) : ({} as any)) },
      { title: '唤醒', dataIndex: 'convertWake', key: 'convertWake', width: colWidths.convertWake || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertWake || 80, columnKey: 'convertWake', onResize: (w: number) => setWidth('convertWake', w) } as any) : ({} as any)) },
      { title: '周留', dataIndex: 'convertDay7', key: 'convertDay7', width: colWidths.convertDay7 || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertDay7 || 80, columnKey: 'convertDay7', onResize: (w: number) => setWidth('convertDay7', w) } as any) : ({} as any)) },
      { title: '下单', dataIndex: 'convertOrder', key: 'convertOrder', width: colWidths.convertOrder || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertOrder || 80, columnKey: 'convertOrder', onResize: (w: number) => setWidth('convertOrder', w) } as any) : ({} as any)) },
      { title: '关键行为', dataIndex: 'convertDiy', key: 'convertDiy', width: colWidths.convertDiy || 100,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertDiy || 100, columnKey: 'convertDiy', onResize: (w: number) => setWidth('convertDiy', w) } as any) : ({} as any)) },
      { title: '转化率', dataIndex: 'convertRate', key: 'convertRate', width: colWidths.convertRate || 90,
        render: (v?: number) => v != null ? `${Number(v).toFixed(2)}%` : '-',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertRate || 90, columnKey: 'convertRate', onResize: (w: number) => setWidth('convertRate', w) } as any) : ({} as any)) },
      { title: '激活率', dataIndex: 'activateRate', key: 'activateRate', width: colWidths.activateRate || 90,
        render: (v?: number) => v != null ? `${Number(v).toFixed(2)}%` : '-',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.activateRate || 90, columnKey: 'activateRate', onResize: (w: number) => setWidth('activateRate', w) } as any) : ({} as any)) },
      { title: '注册率', dataIndex: 'registerRate', key: 'registerRate', width: colWidths.registerRate || 90,
        render: (v?: number) => v != null ? `${Number(v).toFixed(2)}%` : '-',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.registerRate || 90, columnKey: 'registerRate', onResize: (w: number) => setWidth('registerRate', w) } as any) : ({} as any)) },
      { title: '次留率', dataIndex: 'day1Rate', key: 'day1Rate', width: colWidths.day1Rate || 90,
        render: (v?: number) => v != null ? `${Number(v).toFixed(2)}%` : '-',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.day1Rate || 90, columnKey: 'day1Rate', onResize: (w: number) => setWidth('day1Rate', w) } as any) : ({} as any)) },
      { title: '付费率', dataIndex: 'payRate', key: 'payRate', width: colWidths.payRate || 90,
        render: (v?: number) => v != null ? `${Number(v).toFixed(2)}%` : '-',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.payRate || 90, columnKey: 'payRate', onResize: (w: number) => setWidth('payRate', w) } as any) : ({} as any)) },
      { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: colWidths.updateTime || 160,
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-'),
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.updateTime || 160, columnKey: 'updateTime', onResize: (w: number) => setWidth('updateTime', w) } as any) : ({} as any)) },
    ],
    [colWidths, isMobile, pagination.current, pagination.pageSize]
  )

  const buildParams = () => {
    const { companyIds, adIds, channelIds, adName, range } = form.getFieldsValue()
    const params = new URLSearchParams()
    params.set('page', String(pagination.current))
    params.set('size', String(pagination.pageSize))
    if (range && range[0] && range[1]) {
      params.set('beginDate', range[0].format('YYYY-MM-DD'))
      params.set('endDate', range[1].format('YYYY-MM-DD'))
    }
    if (companyIds && companyIds.length) params.set('companyIds', companyIds.join(','))
    if (adIds && adIds.length) params.set('adIds', adIds.join(','))
    if (channelIds && channelIds.length) params.set('channelIds', channelIds.join(','))
    if (adName) params.set('adName', adName)
    if (sorter.column && sorter.order) {
      params.set('column', sorter.column)
      params.set('order', sorter.order === 'ascend' ? 'ascending' : 'descending')
    }
    return params
  }

  const fetchList = async (pageNum = pagination.current, pageSize = pagination.pageSize) => {
    setLoading(true)
    try {
      setPagination({ current: pageNum, pageSize })
      const params = buildParams()
      params.set('page', String(pageNum))
      params.set('size', String(pageSize))
      const resp = await fetch(`/admin/api/report/adReportOpen?${params.toString()}`, { credentials: 'include' as RequestCredentials })
      if (!resp.ok) throw new Error(`HTTP ${resp.status}`)
      const json = await resp.json()
      const rawList: any[] = json?.data || json?.rows || json?.list || []
      const list: Row[] = (rawList || []).map((it: any) => ({
        companyId: it.companyId,
        adDate: it.adDate,
        adId: it.adId,
        adName: it.adName,
        channelId: it.channelId,
        channelName: it.channelName,
        clickSum: it.clickSum,
        deduplicateClickSum: it.deduplicateClickSum,
        convertSum: it.convertSum,
        convertActivate: it.convertActivate,
        convertRegister: it.convertRegister,
        convertDay1: it.convertDay1,
        convertPay: it.convertPay,
        convertWake: it.convertWake,
        convertDay7: it.convertDay7,
        convertOrder: it.convertOrder,
        convertDiy: it.convertDiy,
        convertRate: it.convertRate,
        activateRate: it.activateRate,
        registerRate: it.registerRate,
        day1Rate: it.day1Rate,
        payRate: it.payRate,
        updateTime: it.updateTime,
      }))
      setRows(list)
      setTotal(json?.total ?? json?.pageInfo?.total ?? 0)
      
      // 异步加载全量统计
      loadSummary()
    } catch (e: any) {
      message.error(e.message || '加载失败')
      setRows([])
      setTotal(0)
      setSummary({})
    } finally { setLoading(false) }
  }
  
  async function loadSummary() {
    const currentVersion = requestVersionRef.current + 1
    requestVersionRef.current = currentVersion
    setLoadingSummary(true)
    
    try {
      const params = buildParams()
      params.set('page', '1')
      params.set('size', '1')
      const res = await fetch(`/admin/api/report/adReportOpen?${params.toString()}`, { credentials: 'include' as RequestCredentials })
      const json = await res.json()
      
      if (currentVersion === requestVersionRef.current) {
        if (json?.code === 0 && json.summary && typeof json.summary === 'object') {
          setSummary(json.summary)
        } else {
          setSummary({})
        }
      }
    } catch (e) {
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
      'clickSum', 'deduplicateClickSum', 'convertSum',
      'convertActivate', 'convertRegister', 'convertDay1', 'convertPay',
      'convertWake', 'convertDay7', 'convertOrder', 'convertDiy'
    ]
    
    numericFields.forEach(field => {
      pageSummary[field] = rows.reduce((sum, row) => sum + (Number(row[field as keyof Row]) || 0), 0)
    })
    
    // 计算比率
    pageSummary.convertRate = pageSummary.deduplicateClickSum > 0
      ? Math.round(pageSummary.convertSum / pageSummary.deduplicateClickSum * 10000) / 100
      : 0
    pageSummary.activateRate = pageSummary.deduplicateClickSum > 0
      ? Math.round(pageSummary.convertActivate / pageSummary.deduplicateClickSum * 10000) / 100
      : 0
    pageSummary.registerRate = pageSummary.convertActivate > 0
      ? Math.round(pageSummary.convertRegister / pageSummary.convertActivate * 10000) / 100
      : 0
    pageSummary.day1Rate = pageSummary.convertActivate > 0
      ? Math.round(pageSummary.convertDay1 / pageSummary.convertActivate * 10000) / 100
      : 0
    pageSummary.payRate = pageSummary.convertActivate > 0
      ? Math.round(pageSummary.convertPay / pageSummary.convertActivate * 10000) / 100
      : 0
    
    return pageSummary
  }

  async function exportData() {
    try {
      // 先检查总数
      const params = buildParams()
      params.set('page', '1')
      params.set('size', '1')
      const checkRes = await fetch(`/admin/api/report/adReportOpen?${params.toString()}`, { credentials: 'include' as RequestCredentials })
      const checkJson = await checkRes.json()
      
      const exportTotal = checkJson?.total || total || 0
      
      // 根据数据量给出不同的提示
      if (exportTotal === 0) {
        message.warning('暂无数据可导出')
        return
      }
      
      if (exportTotal > 50000) {
        // 超过50000条，使用带进度条的导出
        Modal.confirm({
          title: '数据量巨大',
          content: (
            <div>
              <p>当前查询结果共有 <strong>{exportTotal.toLocaleString()}</strong> 条数据。</p>
              <p style={{ color: '#ff4d4f', marginTop: 8 }}>⚠️ 导出可能需要几分钟时间，请耐心等待，期间请勿关闭页面。</p>
              <p style={{ marginTop: 8 }}>是否继续导出？</p>
            </div>
          ),
          okText: '确认导出',
          cancelText: '取消',
          onOk: async () => {
            await doExportWithProgress(exportTotal)
          }
        })
      } else if (exportTotal > 10000) {
        // 超过10000条，友好提示
        Modal.confirm({
          title: '数据量较大',
          content: (
            <div>
              <p>当前查询结果共有 <strong>{exportTotal.toLocaleString()}</strong> 条数据。</p>
              <p style={{ marginTop: 8 }}>导出可能需要较长时间，请耐心等待。</p>
              <p style={{ marginTop: 8 }}>是否继续导出？</p>
            </div>
          ),
          okText: '确认导出',
          cancelText: '取消',
          onOk: async () => {
            await doExport(exportTotal)
          }
        })
      } else {
        // 少于10000条，直接导出，简单提示
        message.loading('正在准备导出...', 0.5)
        await doExport(exportTotal)
      }
    } catch (e: any) {
      message.error(e?.message || '导出失败')
    }
  }
  
  async function doExport(exportTotal: number) {
    const hideLoading = message.loading({
      content: `正在导出 ${exportTotal.toLocaleString()} 条数据，请稍候...`,
      duration: 0,
      key: 'export-loading'
    })
    
    try {
      setExporting(true)
      const params = buildParams()
      const response = await fetch(`/admin/api/report/adReportOpenExport?${params.toString()}`, { credentials: 'include' as RequestCredentials })
      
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
  
  async function doExportWithProgress(exportTotal: number) {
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
      const params = buildParams()
      const response = await fetch(`/admin/api/report/adReportOpenExport?${params.toString()}`, { credentials: 'include' as RequestCredentials })
      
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
          const estimatedPercent = Math.min(90, Math.round((receivedBytes / (exportTotal * 1000)) * 100))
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
  
  function renderSummary() {
    if (!rows.length) return null
    const items = columns
    const pageSummary = calculatePageSummary()
    const formatValue = (key: string, val: any): string => {
      if (val == null || val === '') return '-'
      // 比率字段添加百分号
      if (['convertRate', 'activateRate', 'registerRate', 'day1Rate', 'payRate'].includes(key)) {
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
      return key && ['clickSum', 'deduplicateClickSum', 'convertSum'].includes(key)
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

  const loadCompanyList = async () => {
    if (companyOptions.length) return
    try {
      const r = await fetch('/admin/api/report/companyList', { credentials: 'include' as RequestCredentials })
      const j = await r.json().catch(() => ({}))
      const arr = (j?.data || j || []).map((x: any) => ({ label: `${x.id}-${x.companyName || x.company_name}`, value: x.id }))
      setCompanyOptions(arr)
    } catch {}
  }
  const loadAdList = async () => {
    if (adOptions.length) return
    try {
      const r = await fetch('/admin/api/report/adList', { credentials: 'include' as RequestCredentials })
      const j = await r.json().catch(() => ({}))
      const arr = (j?.data || j || []).map((x: any) => ({ label: `${x.id}-${x.adName}`, value: x.id }))
      setAdOptions(arr)
    } catch {}
  }
  const loadChannelList = async () => {
    if (channelOptions.length) return
    try {
      const r = await fetch('/admin/api/report/channelList', { credentials: 'include' as RequestCredentials })
      const j = await r.json().catch(() => ({}))
      const arr = (j?.data || j || []).map((x: any) => ({ label: `${x.id || x.channelId}-${x.channelName || x.name}`, value: x.id || x.channelId }))
      setChannelOptions(arr)
    } catch {}
  }

  useEffect(() => { fetchList(1, pagination.pageSize) }, [])

  useEffect(() => {
    // 获取用户角色
    fetch('/myUser.do', { credentials: 'include' as RequestCredentials })
      .then(res => res.json())
      .then(data => {
        const roles = Array.isArray(data.roles) ? data.roles : []
        setUserRoles(roles)
      })
      .catch(() => {})
  }, [])

  return (
    <Card  title="媒体外投报表" style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      {isMobile && (
        <div style={{ marginBottom: 12 }}>
          <Button size="small" onClick={() => setSearchOpen(v => !v)}>
            {searchOpen ? '收起筛选' : '展开筛选'}
          </Button>
        </div>
      )}

      {(!isMobile || searchOpen) && (
        <Form form={form} layout="inline" onFinish={() => fetchList(1, pagination.pageSize)} style={{ marginBottom: 12 }}>
          {/* 除了日期外无标题，仅日期显示标题 */}
          {!userRoles.includes('report') && (
            <Form.Item name="companyIds">
              <Select
                mode="multiple"
                allowClear
                placeholder="广告主"
                style={{ width: 220 }}
                onDropdownVisibleChange={(open) => { if (open) loadCompanyList() }}
                options={companyOptions}
              />
            </Form.Item>
          )}
          <Form.Item name="adIds">
            <Select
              mode="multiple"
              allowClear
              placeholder="广告"
              style={{ width: 200 }}
              onDropdownVisibleChange={(open) => { if (open) loadAdList() }}
              options={adOptions}
            />
          </Form.Item>
          <Form.Item name="adName">
            <Input placeholder="广告名" allowClear style={{ width: 180 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          {!userRoles.includes('report') && (
            <Form.Item name="channelIds">
              <Select
                mode="multiple"
                allowClear
                placeholder="媒体"
                style={{ width: 200 }}
                onDropdownVisibleChange={(open) => { if (open) loadChannelList() }}
                options={channelOptions}
              />
            </Form.Item>
          )}
          <Form.Item label="日期" name="range">
            <DatePicker.RangePicker allowClear />
          </Form.Item>
          <Form.Item style={{ flex: 1,marginTop: 12 }}>
            <div style={{ display: 'flex', alignItems: 'center' }}>
              <Space>
                <Button type="primary" htmlType="submit">查询</Button>
                <Button onClick={() => { form.resetFields(); fetchList(1, pagination.pageSize) }}>清空</Button>
                <Button loading={exporting} onClick={exportData}>导出</Button>
              </Space>
              <div style={{ flex: 1 }} />
              {!isMobile && <Button onClick={resetWidths}>恢复列宽</Button>}
            </div>
          </Form.Item>
        </Form>
      )}

     

      <Table
        rowKey={(r, i) => String(i)}
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={{
          current: pagination.current,
          pageSize: pagination.pageSize,
          total,
          showSizeChanger: true,
          pageSizeOptions: ['20','50','100','200','500','1000'],
          showTotal: (t) => `共 ${t} 条`,
          onChange: (p, ps) => fetchList(p, ps)
        }}
        scroll={{ y: 'max(500px, calc(100vh - 350px))', x: 1800 }}
        style={{ minHeight: '400px' }}
        tableLayout="fixed"
        components={!isMobile ? { header: { cell: ResizableTh } } : undefined}
        bordered
        summary={renderSummary}
        onChange={(paginationInfo, _filters, sorterInfo: any) => {
          let next: { column?: string; order?: 'ascend' | 'descend' | null } = { column: undefined, order: null }
          if (sorterInfo && sorterInfo.field) {
            next = { column: sorterInfo.field, order: sorterInfo.order }
          }
          setSorter(next)
          const p = (paginationInfo as any).current || 1
          const ps = (paginationInfo as any).pageSize || pagination.pageSize
          fetchList(p, ps)
        }}
      />
    </Card>
  )
}


