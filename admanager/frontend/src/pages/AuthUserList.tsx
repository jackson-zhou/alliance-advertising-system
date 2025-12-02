import React, { useEffect, useMemo, useState, useRef } from 'react'
import { Card, Table, Form, Input, Button, Space, Select, message, Modal, Grid, App } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate } from 'react-router-dom'
import { EditOutlined, DeleteOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'

type AuthUser = {
  id: number
  user_code: string
  ad_id?: number
  ad_name?: string
  create_time?: string
}

// 用户代码到名称的映射
const USER_CODE_MAP: Record<string, string> = {
  'xinmeijinfeng': '新美金丰',
  'dingyouyuansu': '丁酉元素',
  'hengweichangxiang': '恒伟畅想',
  'zhongyi': '众熠',
  'maocheng': '懋诚',
  'youhuikeji': '优惠科技',
  'shenzhenlanyu': '深圳蓝宇',
  'yixinghudong': '意星互动',
  'youqiankeji': '优仟科技'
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

const COLUMN_WIDTH_KEY = 'auth_user_list_col_widths'

export default function AuthUserList() {
  const { message: msg } = App.useApp()
  const navigate = useNavigate()
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [dataSource, setDataSource] = useState<AuthUser[]>([])
  const [total, setTotal] = useState(0)
  const [pagination, setPagination] = useState({ current: 1, pageSize: 20 })
  const [userOptions, setUserOptions] = useState<Array<{ label: string; value: string }>>([])
  const [adOptions, setAdOptions] = useState<Array<{ label: string; value: number }>>([])
  const [selectedRowKeys, setSelectedRowKeys] = useState<React.Key[]>([])
  const [searchCollapsed, setSearchCollapsed] = useState(false)
  const [colWidths, setColWidths] = useState<Record<string, number>>(() => {
    try { return {} } catch { return {} }
  })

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

  const columns: ColumnsType<AuthUser> = useMemo(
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
        title: '用户',
        dataIndex: 'user_code',
        key: 'user_code',
        width: colWidths.user_code || 150,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.user_code || 150, columnKey: 'user_code', onResize: (w: number) => setWidth('user_code', w) } as any) : ({} as any)),
        render: (code: string) => USER_CODE_MAP[code] || code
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
        title: '创建时间',
        dataIndex: 'create_time',
        key: 'create_time',
        width: colWidths.create_time || 180,
        ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.create_time || 180, columnKey: 'create_time', onResize: (w: number) => setWidth('create_time', w) } as any) : ({} as any)),
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-')
      },
      {
        title: '操作',
        key: 'action',
        width: colWidths.action || 150,
        fixed: isMobile ? undefined : 'right',
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.action || 150, columnKey: 'action', onResize: (w: number) => setWidth('action', w) } as any) : ({} as any)),
        render: (_, record) => (
          <Space size={2} wrap>
            <Button
              type="primary"
              size="small"
              style={{ padding: '0 6px', fontSize: '11px', height: '22px', background: '#40a9ff', borderColor: '#40a9ff' }}
              icon={<EditOutlined />}
              onClick={(e) => { e.stopPropagation(); handleEdit(record.id) }}
            >
              编辑
            </Button>
            <Button
              type="primary"
              danger
              size="small"
              style={{ padding: '0 6px', fontSize: '11px', height: '22px', background: '#ff7875', borderColor: '#ff7875' }}
              icon={<DeleteOutlined />}
              onClick={(e) => { e.stopPropagation(); handleDelete(record.id) }}
            >
              删除
            </Button>
          </Space>
        ),
      },
    ],
    [colWidths, isMobile, pagination.current, pagination.pageSize],
  )

  const fetchOptions = async () => {
    try {
      const [usersResp, adsResp] = await Promise.all([
        fetch('/auth-user/api/userOptions', { credentials: 'include' as RequestCredentials }).then(r => r.json()).catch(() => ({})),
        fetch('/auth-user/api/adOptions', { credentials: 'include' as RequestCredentials }).then(r => r.json()).catch(() => ({}))
      ])
      if (usersResp.code === 0) {
        setUserOptions((usersResp.data || []).map((u: any) => ({ label: u.label, value: u.value })))
      }
      if (adsResp.code === 0) {
        setAdOptions((adsResp.data || []).map((a: any) => ({ label: a.label, value: a.value })))
      }
    } catch { }
  }

  const fetchList = async (pageNum = 1, pageSize = pagination.pageSize) => {
    const values = form.getFieldsValue()
    const params = new URLSearchParams()
    params.set('page', String(pageNum))
    params.set('rows', String(pageSize))
    if (values.userCode) params.set('userCode', values.userCode)
    if (values.adId) params.set('adId', String(values.adId))
    
    setLoading(true)
    try {
      const resp = await fetch(`/auth-user/api/list?${params.toString()}`, { credentials: 'include' as RequestCredentials })
      const json = await resp.json().catch(() => ({}))
      if (json.code !== 0 && json.message) {
        msg.error('加载失败: ' + json.message)
      }
      const list = Array.isArray(json?.data) ? json.data : []
      setDataSource(list)
      setTotal(json?.total || 0)
      setPagination({ current: pageNum, pageSize })
      if (list.length > 0) setSelectedRowKeys([list[0].id])
    } catch (e) {
      msg.error('加载失败')
      setDataSource([])
    } finally {
      setLoading(false)
    }
  }

  const handleEdit = (id: number) => {
    navigate(`/auth-user-detail?id=${id}&mode=edit`)
  }

  const handleAdd = () => {
    navigate('/auth-user-detail?mode=add')
  }

  const handleDelete = (id: number) => {
    Modal.confirm({
      title: '确认删除',
      content: '确定要删除这条授权记录吗？',
      onOk: async () => {
        try {
          const formData = new FormData()
          formData.append('id', String(id))
          const resp = await fetch('/auth-user/api/delete', { method: 'POST', body: formData, credentials: 'include' as RequestCredentials })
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

  useEffect(() => {
    fetchOptions()
    fetchList(1, pagination.pageSize)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <Card title="授权用户管理" style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      {isMobile && (
        <div style={{ marginBottom: 12 }}>
          <Button size="small" onClick={() => setSearchCollapsed(v => !v)}>
            {searchCollapsed ? '展开筛选' : '收起筛选'}
          </Button>
        </div>
      )}
      {(!isMobile || !searchCollapsed) && (
        <Form form={form} layout="inline" onFinish={() => fetchList(1, pagination.pageSize)} style={{ marginBottom: 16 }}>
          <Form.Item name="userCode">
            <Select 
              allowClear 
              placeholder="用户" 
              style={{ width: 150 }} 
              options={userOptions}
              showSearch
              filterOption={(input, option) =>
                (option?.label ?? '').toLowerCase().includes(input.toLowerCase())
              }
            />
          </Form.Item>
          <Form.Item name="adId">
            <Select 
              allowClear 
              placeholder="广告ID" 
              style={{ width: 150 }} 
              options={adOptions}
              showSearch
              filterOption={(input, option) =>
                (option?.label ?? '').toLowerCase().includes(input.toLowerCase())
              }
            />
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
    </Card>
  )
}

