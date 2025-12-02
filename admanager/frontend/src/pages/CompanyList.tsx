import React, { useEffect, useMemo, useRef, useState } from 'react'
import { Card, Table, Form, Input, Button, Space, Alert, App, Tag, Popconfirm, Modal, Descriptions, Select, Grid } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate, useSearchParams } from 'react-router-dom'
import dayjs from 'dayjs'

type Company = {
  id: number
  company_name: string
  company_type: number
  convert_key: string
  activate_value: string
  register_value: string
  day1_value: string
  pay_value: string
  wake_value: string
  day7_value: string
  order_value: string
  diy_value: string
  creator: string
  create_time: string
  editor: string
  edit_time: string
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

const COLUMN_WIDTH_KEY = 'company_list_col_widths'

export default function CompanyList() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const [form] = Form.useForm<{ companyId?: string; companyName?: string }>()
  const [loading, setLoading] = useState(false)
  const [dataSource, setDataSource] = useState<Company[]>([])
  const [total, setTotal] = useState(0)
  const [pagination, setPagination] = useState({ current: 1, pageSize: 10 })
  const [errorText, setErrorText] = useState<string | null>(null)
  const [selectedRowKeys, setSelectedRowKeys] = useState<React.Key[]>([])
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md // 小于 md 视为移动端
  const [colWidths, setColWidths] = useState<Record<string, number>>(() => {
    try { return {} } catch { return {} }
  })
  const [searchOpen, setSearchOpen] = useState(true)

  useEffect(() => {
    if (isMobile) return
    try {
      const s = localStorage.getItem(COLUMN_WIDTH_KEY)
      if (s) setColWidths(JSON.parse(s))
    } catch {}
  }, [isMobile])

  useEffect(() => {
    // 移动端默认收起筛选；非移动端始终展开
    setSearchOpen(!isMobile)
  }, [isMobile])

  // 弹窗与表单
  const [addVisible, setAddVisible] = useState(false)
  const [editVisible, setEditVisible] = useState(false)
  const [viewVisible, setViewVisible] = useState(false)
  const [detailLoading, setDetailLoading] = useState(false)
  const [detail, setDetail] = useState<any>(null)
  const [addForm] = Form.useForm()
  const [editForm] = Form.useForm()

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

  const getSelectedRecord = (): Company | undefined => {
    const key = selectedRowKeys[0]
    return dataSource.find(d => d.id === key)
  }

  const fetchDetail = async (id: number) => {
    setDetailLoading(true)
    try {
      const resp = await fetch(`/company/api/get/${id}`, { credentials: 'include' as RequestCredentials })
      if (!resp.ok) throw new Error(`HTTP ${resp.status}`)
      const json = await resp.json()
      if (json?.code === 0) { setDetail(json.data); return json.data }
      throw new Error(json?.message || '获取失败')
    } catch (e: any) {
      message.error(e.message || '获取失败')
      return null
    } finally { setDetailLoading(false) }
  }

  const handleCopy = async (record: Company) => {
    try {
      const body = new URLSearchParams(); body.set('companyId', String(record.id))
      const resp = await fetch('/company/api/copy', { method: 'POST', body, credentials: 'include' as RequestCredentials })
      const json = await resp.json().catch(() => ({}))
      if (resp.ok && (json.code === undefined || json.code === 0)) { message.success('复制成功'); fetchList(pagination.current, pagination.pageSize) }
      else { message.error(json?.message || '复制失败') }
    } catch { message.error('复制失败') }
  }

  const handleDelete = async (record: Company) => {
    try {
      const body = new URLSearchParams(); body.set('companyId', String(record.id))
      const resp = await fetch('/company/api/delete', { method: 'POST', body, credentials: 'include' as RequestCredentials })
      const json = await resp.json().catch(() => ({}))
      if (resp.ok && (json.code === undefined || json.code === 0)) { message.success('删除成功'); fetchList(1, pagination.pageSize) }
      else { message.error(json?.message || '删除失败') }
    } catch { message.error('删除失败') }
  }

  // 构建查询条件URL参数
  const buildSearchParams = () => {
    const { companyId, companyName } = form.getFieldsValue()
    const params = new URLSearchParams()
    if (companyId) params.set('search_companyId', companyId)
    if (companyName) params.set('search_companyName', companyName)
    // 保存选中的记录ID
    if (selectedRowKeys.length > 0) {
      params.set('selectedId', String(selectedRowKeys[0]))
    }
    return params.toString()
  }

  // 路由跳转版本：新增/修改/查看
  const openAdd = () => {
    const searchParamsStr = buildSearchParams()
    navigate(`/company_detail?mode=add${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }
  const openEdit = () => {
    const rec = getSelectedRecord(); if (!rec) { message.warning('请选择一行'); return }
    const searchParamsStr = buildSearchParams()
    navigate(`/company_detail?id=${rec.id}&mode=edit${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }
  const openView = () => {
    const rec = getSelectedRecord(); if (!rec) { message.warning('请选择一行'); return }
    const searchParamsStr = buildSearchParams()
    navigate(`/company_detail?id=${rec.id}&mode=view${searchParamsStr ? '&' + searchParamsStr : ''}`)
  }

  const columns: ColumnsType<Company> = useMemo(
    () => [
      { title: '#', dataIndex: 'index', key: 'index', width: colWidths.index || 50, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.index || 50, columnKey: 'index', onResize: (w: number) => setWidth('index', w) } as any) : ({} as any)),
        render: (_: any, __: any, index: number) => (pagination.current - 1) * pagination.pageSize + index + 1 },
      { title: 'ID', dataIndex: 'id', key: 'id', width: colWidths.id || 80, ellipsis: true, defaultSortOrder: 'descend',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.id || 80, columnKey: 'id', onResize: (w: number) => setWidth('id', w) } as any) : ({} as any)) },
      { title: '公司名', dataIndex: 'company_name', key: 'company_name', width: colWidths.company_name || 120, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.company_name || 120, columnKey: 'company_name', onResize: (w: number) => setWidth('company_name', w) } as any) : ({} as any)) },
      { title: '类型', dataIndex: 'company_type', key: 'company_type', width: colWidths.company_type || 60,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.company_type || 60, columnKey: 'company_type', onResize: (w: number) => setWidth('company_type', w) } as any) : ({} as any)),
        render: (v: number) => {
          const typeMap: Record<string, { label: string; color: string }> = { 
            '1': { label: '官方', color: 'blue' }, 
            '2': { label: '代理', color: 'orange' } 
          }
          const type = typeMap[String(v)] || { label: '未知', color: 'default' }
          return <Tag color={type.color}>{type.label}</Tag>
        }},
      { title: '转化字段', dataIndex: 'convert_key', key: 'convert_key', width: colWidths.convert_key || 80, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convert_key || 80, columnKey: 'convert_key', onResize: (w: number) => setWidth('convert_key', w) } as any) : ({} as any)) },
      { title: '激活', dataIndex: 'activate_value', key: 'activate_value', width: colWidths.activate_value || 60, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.activate_value || 60, columnKey: 'activate_value', onResize: (w: number) => setWidth('activate_value', w) } as any) : ({} as any)) },
      { title: '注册', dataIndex: 'register_value', key: 'register_value', width: colWidths.register_value || 60, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.register_value || 60, columnKey: 'register_value', onResize: (w: number) => setWidth('register_value', w) } as any) : ({} as any)) },
      { title: '次留', dataIndex: 'day1_value', key: 'day1_value', width: colWidths.day1_value || 60, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.day1_value || 60, columnKey: 'day1_value', onResize: (w: number) => setWidth('day1_value', w) } as any) : ({} as any)) },
      { title: '付费', dataIndex: 'pay_value', key: 'pay_value', width: colWidths.pay_value || 60, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.pay_value || 60, columnKey: 'pay_value', onResize: (w: number) => setWidth('pay_value', w) } as any) : ({} as any)) },
      { title: '唤醒', dataIndex: 'wake_value', key: 'wake_value', width: colWidths.wake_value || 60, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.wake_value || 60, columnKey: 'wake_value', onResize: (w: number) => setWidth('wake_value', w) } as any) : ({} as any)) },
      { title: '周留', dataIndex: 'day7_value', key: 'day7_value', width: colWidths.day7_value || 60, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.day7_value || 60, columnKey: 'day7_value', onResize: (w: number) => setWidth('day7_value', w) } as any) : ({} as any)) },
      { title: '下单', dataIndex: 'order_value', key: 'order_value', width: colWidths.order_value || 60, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.order_value || 60, columnKey: 'order_value', onResize: (w: number) => setWidth('order_value', w) } as any) : ({} as any)) },
      { title: '关键行为', dataIndex: 'diy_value', key: 'diy_value', width: colWidths.diy_value || 80, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.diy_value || 80, columnKey: 'diy_value', onResize: (w: number) => setWidth('diy_value', w) } as any) : ({} as any)) },
      { title: '创建人', dataIndex: 'creator', key: 'creator', width: colWidths.creator || 80, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.creator || 80, columnKey: 'creator', onResize: (w: number) => setWidth('creator', w) } as any) : ({} as any)) },
      { title: '创建时间', dataIndex: 'create_time', key: 'create_time', width: colWidths.create_time || 140, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.create_time || 140, columnKey: 'create_time', onResize: (w: number) => setWidth('create_time', w) } as any) : ({} as any)),
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-') },
      { title: '编辑人', dataIndex: 'editor', key: 'editor', width: colWidths.editor || 80, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.editor || 80, columnKey: 'editor', onResize: (w: number) => setWidth('editor', w) } as any) : ({} as any)) },
      { title: '编辑时间', dataIndex: 'edit_time', key: 'edit_time', width: colWidths.edit_time || 140, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.edit_time || 140, columnKey: 'edit_time', onResize: (w: number) => setWidth('edit_time', w) } as any) : ({} as any)),
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-') },
      { title: '操作', key: 'action', width: colWidths.action || 160, fixed: isMobile ? undefined : 'right',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.action || 160, columnKey: 'action', onResize: (w: number) => setWidth('action', w) } as any) : ({} as any)),
        render: (_, record) => (
          <Space>
            <Popconfirm title="确认删除此记录？" onConfirm={() => handleDelete(record)}>
              <Button type="link" size="small" danger>删除</Button>
            </Popconfirm>
            <Button type="link" size="small" onClick={() => handleCopy(record)}>复制</Button>
          </Space>
        ) },
    ],
    [colWidths, isMobile, pagination.current, pagination.pageSize],
  )

  const fetchList = async (pageNum = 1, pageSize = pagination.pageSize) => {
    const { companyId, companyName } = form.getFieldsValue()
    const params = new URLSearchParams()
    params.set('page', String(pageNum))
    params.set('rows', String(pageSize))
    params.set('sort', 'id'); params.set('order', 'desc')
    if (companyId) params.set('companyId', companyId)
    if (companyName) params.set('companyName', companyName)

    setLoading(true); setErrorText(null)
    try {
      const url = `/company/api/list?${params.toString()}`
      const resp = await fetch(url, { credentials: 'include' as RequestCredentials })
      if (!resp.ok) { const txt = await resp.text().catch(()=>'' ); setErrorText(`HTTP ${resp.status}: ${txt.slice(0,200)}`); message.error(`加载失败(${resp.status})`); return }
      const json = await resp.json()
      if (json?.code !== 0 && typeof json?.code !== 'undefined') { const msg = json.message || json.msg || '接口返回错误'; setErrorText(`后端错误: code=${json.code}, message=${msg}`); message.error(`接口错误: ${msg}`); return }
      const rawList: any[] = json?.data || json?.rows || json?.list || []
      const list: Company[] = (rawList || []).map((it: any) => ({
        id: it.id, company_name: it.company_name, company_type: it.company_type,
        convert_key: it.convert_key, activate_value: it.activate_value, register_value: it.register_value,
        day1_value: it.day1_value, pay_value: it.pay_value, wake_value: it.wake_value,
        day7_value: it.day7_value, order_value: it.order_value, diy_value: it.diy_value,
        creator: it.creator, create_time: it.create_time, editor: it.editor, edit_time: it.edit_time,
      }))
      setDataSource(list); setTotal(json?.total ?? 0); setErrorText(null); setPagination({ current: pageNum, pageSize })
      // 如果没有选中记录，默认选中第一条
      if (list.length > 0 && selectedRowKeys.length === 0) {
        setSelectedRowKeys([list[0].id])
      }
      return Promise.resolve()
    } catch (e) { message.error('加载失败'); setErrorText(String(e)); return Promise.reject(e) } finally { setLoading(false) }
  }

  const handleView = (record: Company) => { console.log('View company:', record) }
  const handleEdit = (record: Company) => { selectedRowKeys.length === 0 && setSelectedRowKeys([record.id]); openEdit() }

  // 从URL参数恢复查询条件
  useEffect(() => {
    const searchCompanyId = searchParams.get('search_companyId')
    const searchCompanyName = searchParams.get('search_companyName')
    const selectedId = searchParams.get('selectedId')
    
    if (searchCompanyId || searchCompanyName) {
      const formValues: any = {}
      if (searchCompanyId) formValues.companyId = searchCompanyId
      if (searchCompanyName) formValues.companyName = searchCompanyName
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
    <Card title="广告主列表" style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      {isMobile && (
        <div style={{ marginBottom: 6 }}>
          <Button size="small" onClick={() => setSearchOpen(v => !v)}>
            {searchOpen ? '收起筛选' : '展开筛选'}
          </Button>
        </div>
      )}
      {errorText && <Alert type="error" showIcon message="加载失败" description={<pre style={{whiteSpace:'pre-wrap'}}>{errorText}</pre>} style={{ marginBottom: 6 }} />}
      {(!isMobile || searchOpen) && (
        <Form form={form} layout="inline" onFinish={() => fetchList(1, pagination.pageSize)} style={{ marginBottom: 6 }}>
          <Form.Item name="companyId">
            <Input placeholder="ID" allowClear style={{ width: 120 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item name="companyName">
            <Input placeholder="公司名" allowClear style={{ width: 180 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit">搜索</Button>
              <Button onClick={() => { form.resetFields(); fetchList(1, pagination.pageSize) }}>重置</Button>
            </Space>
          </Form.Item>
        </Form>
      )}
      <div style={{ marginBottom: 8, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Space>
          <Button type="primary" onClick={openAdd}>新增</Button>
          <Button onClick={openEdit} disabled={selectedRowKeys.length === 0}>修改</Button>
          <Button onClick={openView} disabled={selectedRowKeys.length === 0}>查看</Button>
        </Space>
        {!isMobile && <Button onClick={resetWidths}>恢复列宽</Button>}
      </div>
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={dataSource}
        rowSelection={{ selectedRowKeys, onChange: (keys) => setSelectedRowKeys(keys), type: 'radio' }}
        onRow={(record) => ({ onClick: () => setSelectedRowKeys([record.id]) })}
        pagination={{ current: pagination.current, pageSize: pagination.pageSize, total, showSizeChanger: true, pageSizeOptions: ['10','20','50','100'], showTotal: (t) => `共 ${t} 条`, onChange: (p, ps) => fetchList(p, ps) }}
        scroll={{ y: 'max(500px, calc(100vh - 350px))', x: 1400 }}
        tableLayout="fixed"
        components={!isMobile ? { header: { cell: ResizableTh } } : undefined}
        bordered
      />

      {/* 路由版已启用，旧的弹窗实现移除以避免未定义回调 */}
    </Card>
  )
}