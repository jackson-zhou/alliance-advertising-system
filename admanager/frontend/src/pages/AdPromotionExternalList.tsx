import React, { useEffect, useMemo, useState, useRef } from 'react'
import { Card, Table, Form, Input, Button, Space, Select, message, Grid, App } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { CopyOutlined } from '@ant-design/icons'

type Option = { label: string; value: number }

type AdPromotion = {
  id: number
  ad_id?: number
  ad_name: string
  gen_trace_url?: string
  gen_expose_url?: string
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

const COLUMN_WIDTH_KEY = 'ad_promotion_external_list_col_widths'

export default function AdPromotionExternalList() {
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
        title: '广告ID',
        dataIndex: 'ad_id',
        key: 'ad_id',
        width: colWidths.ad_id || 100,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.ad_id || 100, columnKey: 'ad_id', onResize: (w: number) => setWidth('ad_id', w) } as any) : ({} as any))
      },
      {
        title: '广告名',
        dataIndex: 'ad_name',
        key: 'ad_name',
        width: colWidths.ad_name || 200,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.ad_name || 200, columnKey: 'ad_name', onResize: (w: number) => setWidth('ad_name', w) } as any) : ({} as any))
      },
      {
        title: '媒体监测链接',
        dataIndex: 'gen_trace_url',
        key: 'gen_trace_url',
        width: colWidths.gen_trace_url || 200,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.gen_trace_url || 200, columnKey: 'gen_trace_url', onResize: (w: number) => setWidth('gen_trace_url', w) } as any) : ({} as any)),
        render: (text) => text ? <Button type="primary" size="small" style={{ padding: '0 4px', height: '20px', fontSize: '12px', background: '#21b9bb', borderColor: '#21b9bb' }} icon={<CopyOutlined />} onClick={async (e) => { e.stopPropagation(); try { await navigator.clipboard.writeText(text || ''); msg.success('已复制'); } catch (err) { msg.error('复制失败'); } }}>复制</Button> : '-'
      },
      {
        title: '媒体曝光链接',
        dataIndex: 'gen_expose_url',
        key: 'gen_expose_url',
        width: colWidths.gen_expose_url || 200,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.gen_expose_url || 200, columnKey: 'gen_expose_url', onResize: (w: number) => setWidth('gen_expose_url', w) } as any) : ({} as any)),
        render: (text) => text ? <Button type="primary" size="small" style={{ padding: '0 4px', height: '20px', fontSize: '12px', background: '#21b9bb', borderColor: '#21b9bb' }} icon={<CopyOutlined />} onClick={async (e) => { e.stopPropagation(); try { await navigator.clipboard.writeText(text || ''); msg.success('已复制'); } catch (err) { msg.error('复制失败'); } }}>复制</Button> : '-'
      },
    ],
    [colWidths, isMobile, pagination.current, pagination.pageSize],
  )

  const fetchList = async (pageNum = 1, pageSize = pagination.pageSize) => {
    const values = form.getFieldsValue()
    const params = new URLSearchParams()
    params.set('page', String(pageNum))
    params.set('rows', String(pageSize))
    if (values.adId) params.set('adId', String(values.adId))
    if (values.adName) params.set('adName', values.adName)
    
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
        setSelectedRowKeys([list[0].id])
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

  // 构建查询条件URL参数
  const buildSearchParams = (forceSelectedId?: number) => {
    const values = form.getFieldsValue()
    const params = new URLSearchParams()
    if (values.adId) params.set('search_adId', String(values.adId))
    if (values.adName) params.set('search_adName', values.adName)
    // 保存选中的记录ID，优先使用传入的ID，否则使用当前选中的ID
    if (forceSelectedId !== undefined) {
      params.set('selectedId', String(forceSelectedId))
    } else if (selectedRowKeys.length > 0) {
      params.set('selectedId', String(selectedRowKeys[0]))
    }
    return params.toString()
  }

  // 滚动到选中行的函数
  const scrollToSelectedRow = () => {
    if (selectedRowKeys.length === 0) return
    
    setTimeout(() => {
      const selectedId = selectedRowKeys[0]
      // 检查当前数据中是否包含选中的记录
      const recordExists = dataSource.some(r => r.id === selectedId)
      if (!recordExists) {
        // 如果记录不在当前页，需要查询该记录所在的页面
        const id = Number(selectedId)
        if (!isNaN(id)) {
          findRecordPage(id)
        }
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
    params.set('sort', 'id')
    params.set('order', 'desc')
    if (values.adId) params.set('adId', String(values.adId))
    if (values.adName) params.set('adName', values.adName)
    
    try {
      const firstResp = await fetch(`/ad-promotion/api/list?${params.toString()}`)
      const firstJson = await firstResp.json()
      const total = firstJson?.total || 0
      
      // 检查第一页是否包含目标记录
      const firstList = Array.isArray(firstJson?.data) ? firstJson.data : []
      const foundInFirst = firstList.find((r: AdPromotion) => r.id === targetId)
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
          const found = list.find((r: AdPromotion) => r.id === targetId)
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

  const handleViewSelected = () => {
    const record = dataSource.find(r => r.id === selectedRowKeys[0])
    if (!record) {
      msg.warning('请先选择一行')
      return
    }
    // 使用当前选中记录构建查询参数，确保selectedId是当前记录的ID
    const searchParamsStr = buildSearchParams(record.id)
    navigate(`/ad-promotion-external-detail?id=${record.id}&mode=view${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }

  useEffect(() => {
    // 从URL参数恢复查询条件
    const searchAdId = searchParams.get('search_adId')
    const searchAdName = searchParams.get('search_adName')
    const selectedId = searchParams.get('selectedId')
    
    if (searchAdId || searchAdName) {
      const formValues: any = {}
      if (searchAdId) formValues.adId = searchAdId
      if (searchAdName) formValues.adName = searchAdName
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
    <Card title="广告外投列表" style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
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
          <Button onClick={handleViewSelected} disabled={selectedRowKeys.length === 0}>查看</Button>
        </Space>
        {!isMobile && <Button onClick={resetWidths}>恢复列宽</Button>}
      </div>
      <div ref={tableRef}>
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={dataSource}
          rowSelection={{
            selectedRowKeys,
            onChange: (keys) => setSelectedRowKeys(keys),
            type: 'radio'
          }}
          onRow={(record) => ({
            onClick: () => setSelectedRowKeys([record.id])
          })}
          scroll={{ y: 'max(500px, calc(100vh - 350px))', x: 800 }}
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
