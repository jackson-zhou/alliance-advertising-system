import React, { useEffect, useMemo, useRef, useState } from 'react'
import { Card, Table, Form, Input, Button, Space, Modal, Select, Grid, App } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate, useSearchParams } from 'react-router-dom'
import dayjs from 'dayjs'

type Channel = {
  id: number
  channel_name: string
  channel_type: number
  convert_key?: string
  activate_value?: string
  register_value?: string
  day1_value?: string
  pay_value?: string
  wake_value?: string
  day7_value?: string
  order_value?: string
  diy_value?: string
  creator?: string
  create_time?: string
  editor?: string
  edit_time?: string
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

const COLUMN_WIDTH_KEY = 'channel_list_col_widths'

export default function ChannelList() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const [form] = Form.useForm<{ channelId?: string; channelName?: string }>()
  const [loading, setLoading] = useState(false)
  const [dataSource, setDataSource] = useState<Channel[]>([])
  const [total, setTotal] = useState(0)
  const [pagination, setPagination] = useState({ current: 1, pageSize: 20 })
  const [selectedChannelId, setSelectedChannelId] = useState<number | null>(null)
  const [selectedRowKeys, setSelectedRowKeys] = useState<React.Key[]>([])
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md
  const [searchCollapsed, setSearchCollapsed] = useState(false)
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

  const getSelectedRecord = (): Channel | undefined => {
    const key = selectedRowKeys[0]
    return dataSource.find(d => d.id === key)
  }

  const handleEditSelected = () => {
    const rec = getSelectedRecord()
    if (!rec) {
      message.warning('请选择一行')
      return
    }
    handleEdit(rec.id)
  }

  const handleViewSelected = () => {
    const rec = getSelectedRecord()
    if (!rec) {
      message.warning('请选择一行')
      return
    }
    handleView(rec.id)
  }

  const columns: ColumnsType<Channel> = useMemo(
    () => [
      { 
        title: 'ID', 
        dataIndex: 'id', 
        key: 'id', 
        width: colWidths.id || 80,
        ellipsis: true,
        sorter: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.id || 80, columnKey: 'id', onResize: (w: number) => setWidth('id', w) } as any) : ({} as any))
      },
      { 
        title: '媒体名称', 
        dataIndex: 'channel_name', 
        key: 'channel_name',
        width: colWidths.channel_name || 120,
        ellipsis: true,
        sorter: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.channel_name || 120, columnKey: 'channel_name', onResize: (w: number) => setWidth('channel_name', w) } as any) : ({} as any))
      },
      { 
        title: '类型', 
        dataIndex: 'channel_type', 
        key: 'channel_type',
        width: colWidths.channel_type || 80,
        render: (type: number) => type === 1 ? '官方' : type === 2 ? '代理' : '-',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.channel_type || 80, columnKey: 'channel_type', onResize: (w: number) => setWidth('channel_type', w) } as any) : ({} as any))
      },
      { 
        title: '转化字段', 
        dataIndex: 'convert_key', 
        key: 'convert_key',
        width: colWidths.convert_key || 100,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convert_key || 100, columnKey: 'convert_key', onResize: (w: number) => setWidth('convert_key', w) } as any) : ({} as any))
      },
      { 
        title: '激活', 
        dataIndex: 'activate_value', 
        key: 'activate_value',
        width: colWidths.activate_value || 60,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.activate_value || 60, columnKey: 'activate_value', onResize: (w: number) => setWidth('activate_value', w) } as any) : ({} as any))
      },
      { 
        title: '注册', 
        dataIndex: 'register_value', 
        key: 'register_value',
        width: colWidths.register_value || 60,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.register_value || 60, columnKey: 'register_value', onResize: (w: number) => setWidth('register_value', w) } as any) : ({} as any))
      },
      { 
        title: '次留', 
        dataIndex: 'day1_value', 
        key: 'day1_value',
        width: colWidths.day1_value || 60,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.day1_value || 60, columnKey: 'day1_value', onResize: (w: number) => setWidth('day1_value', w) } as any) : ({} as any))
      },
      { 
        title: '付费', 
        dataIndex: 'pay_value', 
        key: 'pay_value',
        width: colWidths.pay_value || 60,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.pay_value || 60, columnKey: 'pay_value', onResize: (w: number) => setWidth('pay_value', w) } as any) : ({} as any))
      },
      { 
        title: '唤醒', 
        dataIndex: 'wake_value', 
        key: 'wake_value',
        width: colWidths.wake_value || 60,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.wake_value || 60, columnKey: 'wake_value', onResize: (w: number) => setWidth('wake_value', w) } as any) : ({} as any))
      },
      { 
        title: '周留', 
        dataIndex: 'day7_value', 
        key: 'day7_value',
        width: colWidths.day7_value || 60,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.day7_value || 60, columnKey: 'day7_value', onResize: (w: number) => setWidth('day7_value', w) } as any) : ({} as any))
      },
      { 
        title: '下单', 
        dataIndex: 'order_value', 
        key: 'order_value',
        width: colWidths.order_value || 60,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.order_value || 60, columnKey: 'order_value', onResize: (w: number) => setWidth('order_value', w) } as any) : ({} as any))
      },
      { 
        title: '关键行为', 
        dataIndex: 'diy_value', 
        key: 'diy_value',
        width: colWidths.diy_value || 80,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.diy_value || 80, columnKey: 'diy_value', onResize: (w: number) => setWidth('diy_value', w) } as any) : ({} as any))
      },
      { 
        title: '创建人', 
        dataIndex: 'creator', 
        key: 'creator',
        width: colWidths.creator || 80,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.creator || 80, columnKey: 'creator', onResize: (w: number) => setWidth('creator', w) } as any) : ({} as any))
      },
      { 
        title: '创建时间', 
        dataIndex: 'create_time', 
        key: 'create_time',
        width: colWidths.create_time || 160,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.create_time || 160, columnKey: 'create_time', onResize: (w: number) => setWidth('create_time', w) } as any) : ({} as any)),
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-')
      },
      { 
        title: '编辑人', 
        dataIndex: 'editor', 
        key: 'editor',
        width: colWidths.editor || 80,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.editor || 80, columnKey: 'editor', onResize: (w: number) => setWidth('editor', w) } as any) : ({} as any))
      },
      { 
        title: '编辑时间', 
        dataIndex: 'edit_time', 
        key: 'edit_time',
        width: colWidths.edit_time || 160,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.edit_time || 160, columnKey: 'edit_time', onResize: (w: number) => setWidth('edit_time', w) } as any) : ({} as any)),
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-')
      },
      {
        title: '操作',
        key: 'action',
        width: colWidths.action || 200,
        fixed: isMobile ? undefined : 'right',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.action || 200, columnKey: 'action', onResize: (w: number) => setWidth('action', w) } as any) : ({} as any)),
        render: (_, record) => (
          <Space size="small" direction={isMobile ? 'vertical' : 'horizontal'} onClick={(e) => e.stopPropagation()}>
            <Button type="link" size="small" onClick={(e) => { e.stopPropagation(); handleCopy(record.id); }}>
              复制
            </Button>
            <Button type="link" size="small" danger onClick={(e) => { e.stopPropagation(); handleDelete(record.id); }}>
              删除
            </Button>
          </Space>
        ),
      },
    ],
    [colWidths, isMobile],
  )

  const fetchList = async (pageNum = 1, pageSize = pagination.pageSize, sort = 'id', order = 'desc') => {
    const { channelId, channelName } = form.getFieldsValue()
    const params = new URLSearchParams()
    params.set('page', String(pageNum))
    params.set('rows', String(pageSize))
    params.set('sort', sort)
    params.set('order', order)
    if (channelId) params.set('channelId', channelId)
    if (channelName) params.set('channelName', channelName)
    
    setLoading(true)
    try {
      const resp = await fetch(`/channel/api/list?${params.toString()}`)
      const json = await resp.json()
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
      message.error('加载失败')
      setDataSource([])
      return Promise.reject(e)
    } finally {
      setLoading(false)
    }
  }

  const handleAdd = () => {
    const searchParamsStr = buildSearchParams()
    navigate(`/channel_detail?mode=add${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }

  const handleEdit = (id: number) => {
    const searchParamsStr = buildSearchParams()
    navigate(`/channel_detail?id=${id}&mode=edit${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }

  const handleView = (id: number) => {
    const searchParamsStr = buildSearchParams()
    navigate(`/channel_detail?id=${id}&mode=view${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }

  // 构建查询条件URL参数
  const buildSearchParams = () => {
    const { channelId, channelName } = form.getFieldsValue()
    const params = new URLSearchParams()
    if (channelId) params.set('search_channelId', channelId)
    if (channelName) params.set('search_channelName', channelName)
    // 保存选中的记录ID
    if (selectedRowKeys.length > 0) {
      params.set('selectedId', String(selectedRowKeys[0]))
    }
    return params.toString()
  }

  const handleCopy = async (id: number) => {
    Modal.confirm({
      title: '确认复制',
      content: '确定要复制这个媒体吗？',
      onOk: async () => {
        try {
          const formData = new FormData()
          formData.append('channelId', String(id))
          const resp = await fetch('/channel/api/copy', {
            method: 'POST',
            body: formData
          })
          const json = await resp.json()
          if (json.code === 0) {
            message.success('复制成功')
            fetchList()
          } else {
            message.error('复制失败: ' + json.message)
          }
        } catch (e) {
          message.error('复制失败')
        }
      }
    })
  }

  const handleDelete = async (id: number) => {
    Modal.confirm({
      title: '确认删除',
      content: '确定要删除这个媒体吗？',
      onOk: async () => {
        try {
          const formData = new FormData()
          formData.append('channelId', String(id))
          const resp = await fetch('/channel/api/delete', {
            method: 'POST',
            body: formData
          })
          const json = await resp.json()
          if (json.code === 0) {
            message.success('删除成功')
            fetchList()
          } else {
            message.error('删除失败: ' + json.message)
          }
        } catch (e) {
          message.error('删除失败')
        }
      }
    })
  }

  const handleTableChange = (pagination: any, filters: any, sorter: any) => {
    const order = sorter.order === 'ascend' ? 'asc' : 'desc'
    const sort = sorter.field || 'id'
    fetchList(pagination.current, pagination.pageSize, sort, order)
  }

  // 从URL参数恢复查询条件
  useEffect(() => {
    const searchChannelId = searchParams.get('search_channelId')
    const searchChannelName = searchParams.get('search_channelName')
    const selectedId = searchParams.get('selectedId')
    
    if (searchChannelId || searchChannelName) {
      const formValues: any = {}
      if (searchChannelId) formValues.channelId = searchChannelId
      if (searchChannelName) formValues.channelName = searchChannelName
      form.setFieldsValue(formValues)
      // 恢复查询条件后自动执行搜索
      fetchList(1, pagination.pageSize).then(() => {
        // 数据加载完成后恢复选中状态
        if (selectedId) {
          const id = Number(selectedId)
          if (!isNaN(id)) {
            setSelectedRowKeys([id])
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
          }
        }
      })
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <Card title="媒体管理" style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      {isMobile && (
        <div style={{ marginBottom: 12 }}>
          <Button size="small" onClick={() => setSearchCollapsed(v => !v)}>
            {searchCollapsed ? '展开筛选' : '收起筛选'}
          </Button>
        </div>
      )}
      {(!isMobile || !searchCollapsed) && (
        <Form form={form} layout="inline" onFinish={() => fetchList(1, pagination.pageSize)} style={{ marginBottom: 16 }}>
          <Form.Item name="channelId">
            <Input placeholder="搜索ID" allowClear style={{ width: 150 }} />
          </Form.Item>
          <Form.Item name="channelName">
            <Input placeholder="搜索名称" allowClear style={{ width: 200 }} />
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
          <Button onClick={handleEditSelected} disabled={selectedRowKeys.length === 0}>修改</Button>
          <Button onClick={handleViewSelected} disabled={selectedRowKeys.length === 0}>查看</Button>
        </Space>
        {!isMobile && <Button onClick={resetWidths}>恢复列宽</Button>}
      </div>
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
        scroll={{ y: 'max(500px, calc(100vh - 350px))', x: 1400 }}
        tableLayout="fixed"
        components={!isMobile ? { header: { cell: ResizableTh } } : undefined}
        bordered
        onChange={handleTableChange}
        pagination={{
          current: pagination.current,
          pageSize: pagination.pageSize,
          total,
          showSizeChanger: true,
          showTotal: (t) => `共 ${t} 条`,
          onChange: (p, ps) => fetchList(p, ps),
        }}
      />
    </Card>
  )
}
