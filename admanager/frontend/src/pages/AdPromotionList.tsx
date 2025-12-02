import React, { useEffect, useMemo, useState, useRef } from 'react'
import { Card, Table, Form, Input, Button, Space, Select, message, Modal, Grid, App } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { DeleteOutlined, PauseCircleOutlined, PlayCircleOutlined, CopyOutlined, ThunderboltOutlined, SwapRightOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'

type Option = { label: string; value: number }

type AdPromotion = {
  ad_id?: number // advertisement.id (主表主键，用于编辑/删除等操作，广告ID，对外展示)
  ad_name: string
  company_name: string
  channel_name: string
  status: number
  settle_type?: number
  mock_convert?: string
  mock_type?: number
  deduct_rate?: number
  randomExpose?: number
  remark?: string
  secret_key?: string
  pkg_name?: string
  click_minute_limit?: number
  click_hour_limit?: number
  click_day_limit?: number
  creator?: string
  create_time?: string
  editor?: string
  edit_time?: string
  gen_trace_url?: string
  gen_expose_url?: string
  trace_url?: string
  expose_url?: string
  rta_url?: string
}

// 可拖拽表头单元格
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

const COLUMN_WIDTH_KEY = 'ad_promotion_list_col_widths'

export default function AdPromotionList() {
  const { message: msg } = App.useApp()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [dataSource, setDataSource] = useState<AdPromotion[]>([])
  const [total, setTotal] = useState(0)
  const [pagination, setPagination] = useState({ current: 1, pageSize: 20 })
  const [companyOptions, setCompanyOptions] = useState<Option[]>([])
  const [channelOptions, setChannelOptions] = useState<Option[]>([])
  const [selectedRowKeys, setSelectedRowKeys] = useState<React.Key[]>([])
  const [searchCollapsed, setSearchCollapsed] = useState(false)
  const [colWidths, setColWidths] = useState<Record<string, number>>(() => {
    try { return {} } catch { return {} }
  })
  const tableRef = useRef<HTMLDivElement>(null)
  const scrollToSelectedRef = useRef<boolean>(false)

  useEffect(() => {
    if (isMobile) return
    try {
      const s = localStorage.getItem(COLUMN_WIDTH_KEY)
      if (s) setColWidths(JSON.parse(s))
    } catch { }
  }, [isMobile])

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
    msg.success('列宽已恢复')
  }

  const getSelectedRecord = (): AdPromotion | undefined => {
    const key = selectedRowKeys[0]
    return dataSource.find(d => d.ad_id === key)
  }

  const columns: ColumnsType<AdPromotion> = useMemo(
    () => [
      {
        title: '#',
        dataIndex: 'index',
        key: 'index',
        width: colWidths.index || 50,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.index || 50, columnKey: 'index', onResize: (w: number) => setWidth('index', w) } as any) : ({} as any)),
        render: (_: any, __: any, index: number) => (pagination.current - 1) * pagination.pageSize + index + 1
      },
      {
        // 删除了显示用的 ID 列
      },
      {
        title: '广告ID',
        dataIndex: 'ad_id',
        key: 'id_display',
        width: colWidths.ad_id || 100,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.ad_id || 100, columnKey: 'ad_id', onResize: (w: number) => setWidth('ad_id', w) } as any) : ({} as any))
      },
      {
        title: '广告名',
        dataIndex: 'ad_name',
        key: 'ad_name',
        width: colWidths.ad_name || 150,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.ad_name || 150, columnKey: 'ad_name', onResize: (w: number) => setWidth('ad_name', w) } as any) : ({} as any))
      },
      {
        title: '媒体监测链接',
        dataIndex: 'gen_trace_url',
        key: 'gen_trace_url',
        width: colWidths.gen_trace_url || 100,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.gen_trace_url || 100, columnKey: 'gen_trace_url', onResize: (w: number) => setWidth('gen_trace_url', w) } as any) : ({} as any)),
        render: (text) => text ? <Button type="primary" size="small" style={{ padding: '0 4px', height: '20px', fontSize: '12px' , background: '#21b9bb', borderColor: '#21b9bb'  }} icon={<CopyOutlined />} onClick={async (e) => { e.stopPropagation(); try { await navigator.clipboard.writeText(text || ''); msg.success('已复制'); } catch (err) { msg.error('复制失败'); } }}>复制</Button> : '-'
      },
      {
        title: '媒体曝光链接',
        dataIndex: 'gen_expose_url',
        key: 'gen_expose_url',
        width: colWidths.gen_expose_url || 100,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.gen_expose_url || 100, columnKey: 'gen_expose_url', onResize: (w: number) => setWidth('gen_expose_url', w) } as any) : ({} as any)),
        render: (text) => text ? <Button type="primary" size="small" style={{ padding: '0 4px', height: '20px', fontSize: '12px', background: '#21b9bb', borderColor: '#21b9bb'   }}
          icon={<CopyOutlined />}
          onClick={async (e) => { e.stopPropagation(); try { await navigator.clipboard.writeText(text || ''); msg.success('已复制'); } catch (err) { msg.error('复制失败'); } }}>复制</Button> : '-'
      },
      {
        title: '广告主',
        dataIndex: 'company_name',
        key: 'company_name',
        width: colWidths.company_name || 120,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.company_name || 120, columnKey: 'company_name', onResize: (w: number) => setWidth('company_name', w) } as any) : ({} as any))
      },
      {
        title: '媒体',
        dataIndex: 'channel_name',
        key: 'channel_name',
        width: colWidths.channel_name || 120,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.channel_name || 120, columnKey: 'channel_name', onResize: (w: number) => setWidth('channel_name', w) } as any) : ({} as any))
      },
      {
        title: '核减类型',
        dataIndex: 'settle_type',
        key: 'settle_type',
        width: colWidths.settle_type || 100,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.settle_type || 100, columnKey: 'settle_type', onResize: (w: number) => setWidth('settle_type', w) } as any) : ({} as any)),
        render: (type?: number) => {
          const map: Record<number, string> = { [-1]: '无', 0: '唤醒', 1: '激活', 2: '注册', 3: '次留', 4: '付费', 5: '周留', 6: '下单', 8: '关键行为' }
          return map[type || -1] || '-'
        }
      },
      {
        title: '自动曝光',
        dataIndex: 'randomExpose',
        key: 'randomExpose',
        width: colWidths.randomExpose || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.randomExpose || 80, columnKey: 'randomExpose', onResize: (w: number) => setWidth('randomExpose', w) } as any) : ({} as any))
      },
      {
        title: '状态',
        dataIndex: 'status',
        key: 'status',
        width: colWidths.status || 80,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.status || 80, columnKey: 'status', onResize: (w: number) => setWidth('status', w) } as any) : ({} as any)),
        render: (status: number) => {
          const map: Record<number, { text: string; color: string }> = { 0: { text: '生成中', color: '#1890ff' }, 1: { text: '运行', color: '#52c41a' }, 2: { text: '暂停', color: '#faad14' } }
          const info = map[status] || { text: '-', color: '#999' }
          return <span style={{ color: info.color, fontWeight: 600 }}>{info.text}</span>
        }
      },
      {
        title: '虚拟回传比例',
        dataIndex: 'mock_convert',
        key: 'mock_convert',
        width: colWidths.mock_convert || 120,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.mock_convert || 120, columnKey: 'mock_convert', onResize: (w: number) => setWidth('mock_convert', w) } as any) : ({} as any))
      },
      {
        title: '虚拟回传类型',
        dataIndex: 'mock_type',
        key: 'mock_type',
        width: colWidths.mock_type || 120,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.mock_type || 120, columnKey: 'mock_type', onResize: (w: number) => setWidth('mock_type', w) } as any) : ({} as any))
      },
      {
        title: '扣量比例',
        dataIndex: 'deduct_rate',
        key: 'deduct_rate',
        width: colWidths.deduct_rate || 100,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.deduct_rate || 100, columnKey: 'deduct_rate', onResize: (w: number) => setWidth('deduct_rate', w) } as any) : ({} as any)),
        render: (rate?: number) => rate !== undefined ? `${rate}%` : '-'
      },
      {
        title: '备注',
        dataIndex: 'remark',
        key: 'remark',
        width: colWidths.remark || 100,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.remark || 100, columnKey: 'remark', onResize: (w: number) => setWidth('remark', w) } as any) : ({} as any))
      },
      {
        title: '密钥',
        dataIndex: 'secret_key',
        key: 'secret_key',
        width: colWidths.secret_key || 100,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.secret_key || 100, columnKey: 'secret_key', onResize: (w: number) => setWidth('secret_key', w) } as any) : ({} as any))
      },
      {
        title: '包名',
        dataIndex: 'pkg_name',
        key: 'pkg_name',
        width: colWidths.pkg_name || 120,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.pkg_name || 120, columnKey: 'pkg_name', onResize: (w: number) => setWidth('pkg_name', w) } as any) : ({} as any))
      },
      {
        title: '分钟点击上限',
        dataIndex: 'click_minute_limit',
        key: 'click_minute_limit',
        width: colWidths.click_minute_limit || 120,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.click_minute_limit || 120, columnKey: 'click_minute_limit', onResize: (w: number) => setWidth('click_minute_limit', w) } as any) : ({} as any))
      },
      {
        title: '小时点击上限',
        dataIndex: 'click_hour_limit',
        key: 'click_hour_limit',
        width: colWidths.click_hour_limit || 120,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.click_hour_limit || 120, columnKey: 'click_hour_limit', onResize: (w: number) => setWidth('click_hour_limit', w) } as any) : ({} as any))
      },
      {
        title: '日点击上限',
        dataIndex: 'click_day_limit',
        key: 'click_day_limit',
        width: colWidths.click_day_limit || 120,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.click_day_limit || 120, columnKey: 'click_day_limit', onResize: (w: number) => setWidth('click_day_limit', w) } as any) : ({} as any))
      },
      {
        title: '创建人',
        dataIndex: 'creator',
        key: 'creator',
        width: colWidths.creator || 100,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.creator || 100, columnKey: 'creator', onResize: (w: number) => setWidth('creator', w) } as any) : ({} as any))
      },
      {
        title: '创建时间',
        dataIndex: 'create_time',
        key: 'create_time',
        width: colWidths.create_time || 180,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.create_time || 180, columnKey: 'create_time', onResize: (w: number) => setWidth('create_time', w) } as any) : ({} as any)),
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-')
      },
      {
        title: '编辑人',
        dataIndex: 'editor',
        key: 'editor',
        width: colWidths.editor || 100,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.editor || 100, columnKey: 'editor', onResize: (w: number) => setWidth('editor', w) } as any) : ({} as any))
      },
      {
        title: '编辑时间',
        dataIndex: 'edit_time',
        key: 'edit_time',
        width: colWidths.edit_time || 180,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.edit_time || 180, columnKey: 'edit_time', onResize: (w: number) => setWidth('edit_time', w) } as any) : ({} as any)),
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-')
      },
      {
        title: '操作',
        key: 'action',
        width: colWidths.action || 210,
        fixed: isMobile ? undefined : 'right',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.action || 210, columnKey: 'action', onResize: (w: number) => setWidth('action', w) } as any) : ({} as any)),
        render: (_, record) => (
          <Space size={2} wrap>
            <Button
              type="primary"
              danger
              size="small"
              style={{ padding: '0 6px', fontSize: '11px', height: '22px', background: '#ff7875', borderColor: '#ff7875'  }}
              icon={<DeleteOutlined />}
              onClick={(e) => { e.stopPropagation(); handleDelete(record.ad_id!) }}
            >
              删除
            </Button>
            <Button
              type="primary"
              danger={record.status === 1}
              size="small"
              style={{ padding: '0 6px', fontSize: '11px', height: '22px', background: '#ffc53d', borderColor: '#ffc53d'  }}
              icon={record.status === 1 ? <PauseCircleOutlined /> : <PlayCircleOutlined />}
              onClick={(e) => { e.stopPropagation(); handlePause(record.ad_id!, record.status) }}
            >
              {record.status === 1 ? '暂停' : '运行'}
            </Button>
            <Button
              type="primary"
              size="small"
              style={{ padding: '0 6px', fontSize: '11px', height: '22px', background: '#36cfc9', borderColor: '#36cfc9' }}
              icon={<PlayCircleOutlined />}
              onClick={(e) => { e.stopPropagation(); record.ad_id && handleGenerate(record.ad_id) }}
            >
              生成
            </Button>
            <Button
              type="primary"
              size="small"
              style={{ padding: '0 6px', fontSize: '11px', height: '22px', background: '#5cdbd3', borderColor: '#5cdbd3'  }}
              icon={<CopyOutlined />}
              onClick={(e) => { e.stopPropagation(); handleCopy(record.ad_id!) }}
            >
              复制
            </Button>
            <Button
              type="primary"
              size="small"
              style={{ padding: '0 6px', fontSize: '11px', height: '22px', background: '#73d13d', borderColor: '#73d13d'  }}
              icon={<ThunderboltOutlined />}
              onClick={(e) => { e.stopPropagation(); handleClick(record) }}
            >
              点击
            </Button>
            <Button
              type="primary"
              size="small"
              style={{ padding: '0 6px', fontSize: '11px', height: '22px', background: '#40a9ff', borderColor: '#40a9ff'  }}
              icon={<SwapRightOutlined />}
              onClick={(e) => { e.stopPropagation(); handleConvert(record) }}
            >
              转化
            </Button>
          </Space>
        ),
      },
    ],
    [colWidths, isMobile, pagination.current, pagination.pageSize],
  )

  const fetchOptions = async () => {
    try {
      const [companies, channels] = await Promise.all([
        fetch('/company/api/options').then(r => r.json()).catch(() => []),
        fetch('/channel/api/options').then(r => r.json()).catch(() => []),
      ])
      setCompanyOptions((companies || []).map((c: any) => ({ label: c.company_name || c.name, value: c.code || c.id })))
      setChannelOptions((channels || []).map((c: any) => ({ label: c.channel_name || c.name, value: c.code || c.id })))
    } catch { }
  }

  const fetchList = async (pageNum = 1, pageSize = pagination.pageSize) => {
    const values = form.getFieldsValue()
    const params = new URLSearchParams()
    params.set('page', String(pageNum))
    params.set('rows', String(pageSize))
    if (values.adId) params.set('adId', String(values.adId))
    if (values.adName) params.set('adName', values.adName)
    if (values.companyId) params.set('companyId', String(values.companyId))
    if (values.channelId) params.set('channelId', String(values.channelId))
    if (values.status !== undefined && values.status !== '') params.set('status', String(values.status))
    if (values.remark) params.set('remark', values.remark)
    if (values.traceUrl) params.set('traceUrl', values.traceUrl)
    if (values.secretKey) params.set('secretKey', values.secretKey)
    
    setLoading(true)
    try {
      const resp = await fetch(`/ad-promotion/api/list?${params.toString()}`)
      const json = await resp.json().catch(() => ({}))
      const list = Array.isArray(json?.data) ? json.data : []
      setDataSource(list)
      setTotal(json?.total || 0)
      setPagination({ current: pageNum, pageSize })
      // 如果没有选中记录，默认选中第一条
      if (list.length > 0 && selectedRowKeys.length === 0) {
        setSelectedRowKeys([list[0].ad_id!])
      }
      return Promise.resolve()
    } catch (e) {
      msg.error('加载失败')
      setDataSource([])
      return Promise.reject(e)
    } finally {
      setLoading(false)
    }
  }

  // 滚动到选中行的函数
  const scrollToSelectedRow = () => {
    if (selectedRowKeys.length === 0) return
    
    setTimeout(() => {
      const selectedId = selectedRowKeys[0]
      // 检查当前数据中是否包含选中的记录
      const recordExists = dataSource.some(r => r.ad_id === selectedId)
      if (!recordExists) {
        // 如果记录不在当前页，需要查询该记录所在的页面
        // 使用相同的查询条件，但遍历所有页面找到该记录
        findRecordPage(Number(selectedId))
        return
      }
      
      // 如果记录在当前页，滚动到该行
      const tableElement = tableRef.current?.querySelector('.ant-table-body')
      if (!tableElement) return
      
      // 查找选中行的DOM元素
      const rowElement = tableElement.querySelector(`tr[data-row-key="${selectedId}"]`)
      if (rowElement) {
        rowElement.scrollIntoView({ behavior: 'smooth', block: 'center' })
        // 高亮选中行
        const allRows = tableElement.querySelectorAll('tr')
        allRows.forEach(row => {
          row.classList.remove('ant-table-row-selected')
        })
        rowElement.classList.add('ant-table-row-selected')
      }
    }, 100)
  }

  // 查找记录所在的页面
  const findRecordPage = async (targetId: number) => {
    const values = form.getFieldsValue()
    const pageSize = pagination.pageSize
    
    // 先查询第一页获取总数
    const params = new URLSearchParams()
    params.set('page', '1')
    params.set('rows', String(pageSize))
    params.set('sort', 'ad_id')
    params.set('order', 'desc')
    if (values.adId) params.set('adId', String(values.adId))
    if (values.adName) params.set('adName', values.adName)
    if (values.companyId) params.set('companyId', String(values.companyId))
    if (values.channelId) params.set('channelId', String(values.channelId))
    if (values.status !== undefined && values.status !== '') params.set('status', String(values.status))
    if (values.remark) params.set('remark', values.remark)
    if (values.traceUrl) params.set('traceUrl', values.traceUrl)
    if (values.secretKey) params.set('secretKey', values.secretKey)
    
    try {
      const firstResp = await fetch(`/ad-promotion/api/list?${params.toString()}`)
      const firstJson = await firstResp.json()
      const total = firstJson?.total || 0
      
      // 检查第一页是否包含目标记录
      const firstList = Array.isArray(firstJson?.data) ? firstJson.data : []
      const foundInFirst = firstList.find((r: AdPromotion) => r.ad_id === targetId)
      if (foundInFirst) {
        await fetchList(1, pageSize)
        setSelectedRowKeys([targetId])
        setTimeout(() => {
          scrollToSelectedRef.current = true
          scrollToSelectedRow()
        }, 200)
        return
      }
      
      // 遍历其他页面查找记录
      const maxPages = Math.ceil(total / pageSize)
      for (let page = 2; page <= maxPages; page++) {
        params.set('page', String(page))
        try {
          const resp = await fetch(`/ad-promotion/api/list?${params.toString()}`)
          const json = await resp.json()
          const list = Array.isArray(json?.data) ? json.data : []
          const found = list.find((r: AdPromotion) => r.ad_id === targetId)
          if (found) {
            // 找到了记录所在的页面，跳转到该页
            await fetchList(page, pageSize)
            setSelectedRowKeys([targetId])
            setTimeout(() => {
              scrollToSelectedRef.current = true
              scrollToSelectedRow()
            }, 200)
            return
          }
        } catch (e) {
          // 继续查找下一页
        }
      }
    } catch (e) {
      // 查询失败，至少保持选中状态
    }
  }

  // 监听选中行变化，滚动到选中行
  useEffect(() => {
    if (selectedRowKeys.length > 0 && scrollToSelectedRef.current) {
      scrollToSelectedRow()
      scrollToSelectedRef.current = false
    }
  }, [selectedRowKeys, dataSource])

  const handleGenerate = async (id: number) => {
    Modal.confirm({
      title: '确认生成',
      content: '确定要生成链接吗？',
      onOk: async () => {
        try {
          const formData = new FormData()
          formData.append('id', String(id))
          const resp = await fetch('/ad-promotion/api/generate', { method: 'POST', body: formData })
          const json = await resp.json()
          if (json.code === 0) {
            msg.success('生成成功')
            fetchList()
          } else {
            msg.error('生成失败: ' + json.message)
          }
        } catch (e) {
          msg.error('生成失败')
        }
      }
    })
  }

  const handleCopy = async (id: number) => {
    Modal.confirm({
      title: '确认复制',
      content: '确定要复制这个广告投放吗？',
      onOk: async () => {
        try {
          const formData = new FormData()
          formData.append('id', String(id))
          const resp = await fetch('/ad-promotion/api/copy', { method: 'POST', body: formData })
          const json = await resp.json()
          if (json.code === 0) {
            msg.success('复制成功')
            fetchList()
          } else {
            msg.error('复制失败: ' + json.message)
          }
        } catch (e) {
          msg.error('复制失败')
        }
      }
    })
  }

  const handleClick = (record: AdPromotion) => {
    if (!record) {
      msg.warning('记录不存在')
      return
    }
    const adId = record.ad_id // 使用 advertisement.id
    if (!adId) {
      msg.warning('该记录没有关联的广告ID')
      return
    }
    navigate(`/click-record?adId=${encodeURIComponent(String(adId))}&autoSearch=1`)
  }

  const handleConvert = (record: AdPromotion) => {
    if (!record) {
      msg.warning('记录不存在')
      return
    }
    const adId = record.ad_id // 使用 advertisement.id
    if (!adId) {
      msg.warning('该记录没有关联的广告ID')
      return
    }
    navigate(`/convert-record?adId=${encodeURIComponent(String(adId))}&autoSearch=1`)
  }

  const handleEditSelected = () => {
    const record = getSelectedRecord()
    if (!record) {
      msg.warning('请先选择一行')
      return
    }
    // 使用当前选中记录构建查询参数，确保selectedId是当前记录的ad_id
    const searchParamsStr = buildSearchParams(record.ad_id)
    navigate(`/ad-promotion-detail?id=${record.ad_id}&mode=edit${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }

  const handleViewSelected = () => {
    const record = getSelectedRecord()
    if (!record) {
      msg.warning('请先选择一行')
      return
    }
    // 使用当前选中记录构建查询参数，确保selectedId是当前记录的ad_id
    const searchParamsStr = buildSearchParams(record.ad_id)
    navigate(`/ad-promotion-detail?id=${record.ad_id}&mode=view${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }

  const handleAdd = () => {
    const searchParamsStr = buildSearchParams()
    navigate(`/ad-promotion-detail?mode=add${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }

  // 构建查询条件URL参数
  const buildSearchParams = (forceSelectedId?: number) => {
    const values = form.getFieldsValue()
    const params = new URLSearchParams()
    if (values.adId) params.set('search_adId', String(values.adId))
    if (values.adName) params.set('search_adName', values.adName)
    if (values.companyId) params.set('search_companyId', String(values.companyId))
    if (values.channelId) params.set('search_channelId', String(values.channelId))
    if (values.status !== undefined && values.status !== '') params.set('search_status', String(values.status))
    if (values.remark) params.set('search_remark', values.remark)
    if (values.traceUrl) params.set('search_traceUrl', values.traceUrl)
    if (values.secretKey) params.set('search_secretKey', values.secretKey)
    // 保存选中的记录ID，优先使用传入的ID，否则使用当前选中的ID
    if (forceSelectedId !== undefined) {
      params.set('selectedId', String(forceSelectedId))
    } else if (selectedRowKeys.length > 0) {
      params.set('selectedId', String(selectedRowKeys[0]))
    }
    return params.toString()
  }

  const handleDelete = (id: number) => {
    Modal.confirm({
      title: '确认删除',
      content: '确定要删除这个广告投放吗？',
      onOk: async () => {
        try {
          const record = dataSource.find(r => r.ad_id === id)
          if (!record) {
            msg.error('未找到记录')
            return
          }
          const formData = new FormData()
          formData.append('id', String(id))
          const resp = await fetch('/ad-promotion/api/delete', { method: 'POST', body: formData })
          const json = await resp.json()
          if (json.code === 0) {
            msg.success('删除成功')
            fetchList()
          } else {
            msg.error('删除失败: ' + json.message)
          }
        } catch (e) {
          msg.error('删除失败')
        }
      }
    })
  }

  const handlePause = async (id: number, status: number) => {
    try {
      const formData = new FormData()
      formData.append('id', String(id))
      const resp = await fetch('/ad-promotion/api/pause', { method: 'POST', body: formData })
      const json = await resp.json()
      if (json.code === 0) {
        msg.success('状态切换成功')
        fetchList()
      } else {
        msg.error('状态切换失败: ' + json.message)
      }
    } catch (e) {
      msg.error('状态切换失败')
    }
  }

  useEffect(() => {
    fetchOptions()
    // 从URL参数恢复查询条件
    const searchAdId = searchParams.get('search_adId')
    const searchAdName = searchParams.get('search_adName')
    const searchCompanyId = searchParams.get('search_companyId')
    const searchChannelId = searchParams.get('search_channelId')
    const searchStatus = searchParams.get('search_status')
    const searchRemark = searchParams.get('search_remark')
    const searchTraceUrl = searchParams.get('search_traceUrl')
    const searchSecretKey = searchParams.get('search_secretKey')
    const selectedId = searchParams.get('selectedId')
    
    if (searchAdId || searchAdName || searchCompanyId || searchChannelId || searchStatus || searchRemark || searchTraceUrl || searchSecretKey) {
      const formValues: any = {}
      if (searchAdId) formValues.adId = searchAdId
      if (searchAdName) formValues.adName = searchAdName
      if (searchCompanyId) formValues.companyId = Number(searchCompanyId)
      if (searchChannelId) formValues.channelId = Number(searchChannelId)
      if (searchStatus !== null) formValues.status = Number(searchStatus)
      if (searchRemark) formValues.remark = searchRemark
      if (searchTraceUrl) formValues.traceUrl = searchTraceUrl
      if (searchSecretKey) formValues.secretKey = searchSecretKey
      form.setFieldsValue(formValues)
      // 恢复查询条件后自动执行搜索
      fetchList(1, pagination.pageSize).then(() => {
        // 数据加载完成后恢复选中状态
        if (selectedId) {
          const id = Number(selectedId)
          if (!isNaN(id)) {
            setSelectedRowKeys([id])
            scrollToSelectedRef.current = true // 标记需要滚动到选中行
          }
        }
      })
    } else {
      // 如果没有查询参数，执行默认加载
      fetchList(1, pagination.pageSize).then(() => {
        // 即使没有查询条件，也尝试恢复选中状态
        if (selectedId) {
          const id = Number(selectedId)
          if (!isNaN(id)) {
            setSelectedRowKeys([id])
            scrollToSelectedRef.current = true // 标记需要滚动到选中行
          }
        }
      })
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <Card title="广告投放列表" style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      {isMobile && (
        <div style={{ marginBottom: 12 }}>
          <Button size="small" onClick={() => setSearchCollapsed(v => !v)}>
            {searchCollapsed ? '展开筛选' : '收起筛选'}
          </Button>
        </div>
      )}
      {(!isMobile || !searchCollapsed) && (
        <Form form={form} layout="inline" onFinish={() => fetchList(1, pagination.pageSize)} style={{ marginBottom: 16 }}>
          <Form.Item name="adId">
            <Input placeholder="广告ID" allowClear style={{ width: 120 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item name="adName">
            <Input placeholder="广告名称" allowClear style={{ width: 150 }} onPressEnter={() => form.submit()} />
        </Form.Item>
        <Form.Item name="companyId">
            <Select 
              allowClear 
              placeholder="广告主" 
              style={{ width: 150 }} 
              options={companyOptions}
              showSearch
              filterOption={(input, option) =>
                (option?.label ?? '').toLowerCase().includes(input.toLowerCase())
              }
            />
        </Form.Item>
        <Form.Item name="channelId">
            <Select 
              allowClear 
              placeholder="媒体" 
              style={{ width: 150 }} 
              options={channelOptions}
              showSearch
              filterOption={(input, option) =>
                (option?.label ?? '').toLowerCase().includes(input.toLowerCase())
              }
            />
          </Form.Item>
          <Form.Item name="status">
            <Select allowClear placeholder="状态" style={{ width: 100 }}>
              <Select.Option value={0}>生成中</Select.Option>
              <Select.Option value={1}>运行</Select.Option>
              <Select.Option value={2}>暂停</Select.Option>
            </Select>
          </Form.Item>
          <Form.Item name="remark">
            <Input placeholder="备注" allowClear style={{ width: 150 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item name="traceUrl">
            <Input placeholder="广告主监测链接" allowClear style={{ width: 180 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item name="secretKey">
            <Input placeholder="密钥" allowClear style={{ width: 120 }} onPressEnter={() => form.submit()} />
        </Form.Item>
        <Form.Item>
          <Space>
            <Button type="primary" htmlType="submit">查询</Button>
            <Button onClick={() => { form.resetFields(); fetchList(1, pagination.pageSize) }}>重置</Button>
          </Space>
        </Form.Item>
      </Form>
      )}
      <div style={{ marginBottom: 8, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Space>
          <Button type="primary" onClick={handleAdd}>新增</Button>
          <Button onClick={handleEditSelected} disabled={selectedRowKeys.length === 0}>编辑</Button>
          <Button onClick={handleViewSelected} disabled={selectedRowKeys.length === 0}>查看</Button>
        </Space>
        {!isMobile && <Button onClick={resetWidths}>恢复列宽</Button>}
      </div>
      <div ref={tableRef}>
        <Table
          rowKey="ad_id"
          loading={loading}
          columns={columns}
          dataSource={dataSource}
          rowSelection={{
            selectedRowKeys,
            onChange: (keys) => setSelectedRowKeys(keys),
            type: 'radio'
          }}
          onRow={(record) => ({
            onClick: () => setSelectedRowKeys([record.ad_id!])
          })}
          scroll={{ y: 'max(500px, calc(100vh - 350px))', x: 2500 }}
          tableLayout="fixed"
          components={!isMobile ? { header: { cell: ResizableTh } } : undefined}
          bordered
          pagination={{
            current: pagination.current,
            pageSize: pagination.pageSize,
            total,
            showSizeChanger: true,
            showTotal: (t) => `共 ${t} 条`,
            onChange: (p, ps) => fetchList(p, ps),
          }}
        />
      </div>
    </Card>
  )
}