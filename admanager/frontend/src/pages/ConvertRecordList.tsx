import React, { useEffect, useMemo, useRef, useState } from 'react'
import { Card, Table, Form, Input, Button, Space, InputNumber, Select, Tag, Grid, App, message, Tabs } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { useLocation } from 'react-router-dom'
import { getState, setState, getTabContentState, setTabContentState } from './convertRecordStore'
import type { FormQuery } from './convertRecordStore'

type ConvertRecord = {
  id: string
  adId?: number
  ad_id?: number
  adName?: string
  ad_name?: string
  channelId?: number
  channel_id?: number
  companyId?: number
  company_id?: number
  mac?: string
  ip?: string
  clickTime?: string
  click_time?: string
  createDatetime?: string
  create_datetime?: string
  convertStatus?: number
  convert_status?: number
  activate?: number
  register?: number
  day1?: number
  pay?: number
  wake?: number
  day7?: number
  order?: number
  diy?: number
}

type Option = { label: string; value: number }

type Query = {
  adId?: number
  adName?: string
  channelId?: number
  channelIdNum?: number
  companyId?: number
  convertStatus?: number
  beginTime?: string
  endTime?: string
}

type TabItem = {
  key: string
  title: string
  adId?: number
}

// 单个标签页内容组件
function TabContent({ 
  tabKey, 
  initialAdId, 
  initialAutoSearch,
}: { 
  tabKey: string
  initialAdId?: number
  initialAutoSearch?: boolean
}) {
  const { message: msg } = App.useApp()
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md
  const [form] = Form.useForm<Query>()
  const [loading, setLoading] = useState(false)
  const [dataSource, setDataSource] = useState<ConvertRecord[]>([])
  const [total, setTotal] = useState(0)
  const [pagination, setPagination] = useState({ current: 1, pageSize: 20 })
  const [searchCollapsed, setSearchCollapsed] = useState(false)
  const [companyOptions, setCompanyOptions] = useState<Option[]>([])
  const [channelOptions, setChannelOptions] = useState<Option[]>([])
  const [adOptions, setAdOptions] = useState<Option[]>([])
  const [hasSearched, setHasSearched] = useState(false)

  const COLUMN_WIDTH_KEY = `convert_record_list_col_widths_${tabKey}`
  const [colWidths, setColWidths] = useState<Record<string, number>>(() => {
    try { return {} } catch { return {} }
  })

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
    msg.success('列宽已恢复')
  }

  const columns: ColumnsType<ConvertRecord> = useMemo(
    () => [
      { title: '#', key: 'index', width: colWidths.index || 40,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.index || 40, columnKey: 'index', onResize: (w: number) => setWidth('index', w) } as any) : ({} as any)),
        render: (_, __, index) => (pagination.current - 1) * pagination.pageSize + index + 1 },
      { title: 'ID', dataIndex: 'id', key: 'id', width: colWidths.id || 120, ellipsis: true, onHeaderCell: () => (!isMobile ? ({ width: colWidths.id || 120, columnKey: 'id', onResize: (w: number) => setWidth('id', w) } as any) : ({} as any)) },
    
      { title: '广告主', key: 'companyId', width: colWidths.companyId || 80, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.companyId || 80, columnKey: 'companyId', onResize: (w: number) => setWidth('companyId', w) } as any) : ({} as any)),
        render: (_, record) => {
          const companyId = record.company_id || record.companyId
          if (!companyId) return '-'
          const company = companyOptions.find(opt => opt.value === companyId)
          const companyName = company?.label || ''
          return `${companyId}${companyName ? `-${companyName}` : ''}`
        } },
      { title: '广告名', key: 'adName', width: colWidths.adName || 80, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.adName || 80, columnKey: 'adName', onResize: (w: number) => setWidth('adName', w) } as any) : ({} as any)),
        render: (_, record) => {
          const adId = record.ad_id || record.adId
          const adName = record.ad_name || record.adName || ''
          if (!adId && !adName) return '-'
          return `${adId || ''}${adId && adName ? '-' : ''}${adName || ''}`
        } },
      { title: '渠道', key: 'channelId', width: colWidths.channelId || 80, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.channelId || 80, columnKey: 'channelId', onResize: (w: number) => setWidth('channelId', w) } as any) : ({} as any)),
        render: (_, record) => {
          const channelId = record.channel_id || record.channelId
          if (!channelId) return '-'
          const channel = channelOptions.find(opt => opt.value === channelId)
          const channelName = channel?.label || ''
          return `${channelId}${channelName ? `-${channelName}` : ''}`
        } },
      { title: 'MAC', dataIndex: 'mac', key: 'mac', width: colWidths.mac || 80, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.mac || 80, columnKey: 'mac', onResize: (w: number) => setWidth('mac', w) } as any) : ({} as any)) },
      { title: 'IP', dataIndex: 'ip', key: 'ip', width: colWidths.ip || 80, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.ip || 80, columnKey: 'ip', onResize: (w: number) => setWidth('ip', w) } as any) : ({} as any)) },
      { title: '点击时间', key: 'clickTime', width: colWidths.clickTime || 80, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.clickTime || 80, columnKey: 'clickTime', onResize: (w: number) => setWidth('clickTime', w) } as any) : ({} as any)),
        render: (_, record) => {
          const v = record.click_time || record.clickTime
          return v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-'
        } },
      { title: '转化时间', key: 'createDatetime', width: colWidths.createDatetime || 120, ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.createDatetime || 120, columnKey: 'createDatetime', onResize: (w: number) => setWidth('createDatetime', w) } as any) : ({} as any)),
        render: (_, record) => {
          const v = record.create_datetime || record.createDatetime
          return v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-'
        } },
      { title: '转化状态', key: 'convertStatus', width: colWidths.convertStatus || 60, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.convertStatus || 60, columnKey: 'convertStatus', onResize: (w: number) => setWidth('convertStatus', w) } as any) : ({} as any)),
        render: (_, record) => {
          const status = record.convert_status ?? record.convertStatus
          if (status === 1) return <Tag color="warning">转化中</Tag>
          if (status === 2) return <Tag color="success">已转化</Tag>
          if (status === 3) return <Tag color="error">扣量</Tag>
          return <Tag color="default">未知</Tag>
        } },
      { title: '激活', dataIndex: 'activate', key: 'activate', width: colWidths.activate || 40, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.activate || 40, columnKey: 'activate', onResize: (w: number) => setWidth('activate', w) } as any) : ({} as any)),
        render: (v?: number) => (v ? <Tag color="green">是</Tag> : <Tag>否</Tag>) },
      { title: '注册', dataIndex: 'register', key: 'register', width: colWidths.register || 40, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.register || 40, columnKey: 'register', onResize: (w: number) => setWidth('register', w) } as any) : ({} as any)),
        render: (v?: number) => (v ? <Tag color="green">是</Tag> : <Tag>否</Tag>) },
      { title: '次留', dataIndex: 'day1', key: 'day1', width: colWidths.day1 || 40, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.day1 || 40, columnKey: 'day1', onResize: (w: number) => setWidth('day1', w) } as any) : ({} as any)),
        render: (v?: number) => (v ? <Tag color="green">是</Tag> : <Tag>否</Tag>) },
      { title: '付费', dataIndex: 'pay', key: 'pay', width: colWidths.pay || 40, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.pay || 40, columnKey: 'pay', onResize: (w: number) => setWidth('pay', w) } as any) : ({} as any)),
        render: (v?: number) => (v ? <Tag color="green">是</Tag> : <Tag>否</Tag>) },
      { title: '唤醒', dataIndex: 'wake', key: 'wake', width: colWidths.wake || 40, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.wake || 40, columnKey: 'wake', onResize: (w: number) => setWidth('wake', w) } as any) : ({} as any)),
        render: (v?: number) => (v ? <Tag color="green">是</Tag> : <Tag>否</Tag>) },
      { title: '周留', dataIndex: 'day7', key: 'day7', width: colWidths.day7 || 40, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.day7 || 40, columnKey: 'day7', onResize: (w: number) => setWidth('day7', w) } as any) : ({} as any)),
        render: (v?: number) => (v ? <Tag color="green">是</Tag> : <Tag>否</Tag>) },
      { title: '下单', dataIndex: 'order', key: 'order', width: colWidths.order || 40, align: 'left', ellipsis: true,
        onHeaderCell: () => (!isMobile ? ({ width: colWidths.order || 40, columnKey: 'order', onResize: (w: number) => setWidth('order', w) } as any) : ({} as any)),
        render: (v?: number) => (v ? <Tag color="green">是</Tag> : <Tag>否</Tag>) },
     
    ],
    [pagination.current, pagination.pageSize, colWidths, isMobile, companyOptions, channelOptions],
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

  const searchAdOptions = async (keyword: string) => {
    try {
      const params = new URLSearchParams()
      params.set('page', '1')
      params.set('rows', '20')
      if (keyword) params.set('adName', keyword)
      const resp = await fetch(`/ad-promotion/api/list?${params.toString()}`)
      const json = await resp.json().catch(() => ({} as any))
      const list = Array.isArray(json?.data) ? json.data : []
      const opts: Option[] = list.map((it: any) => ({
        label: `${it.ad_name || it.adName || it.name || ''}${it.ad_id ? ` (#${it.ad_id})` : ''}`.trim(),
        value: it.ad_id || it.id,
      })).filter((o: Option) => o.value)
      setAdOptions(opts)
    } catch {
      setAdOptions([])
    }
  }

  const fetchList = async (pageNum = pagination.current, pageSize = pagination.pageSize) => {
    const values = form.getFieldsValue()
    const params = new URLSearchParams()
    params.set('page', String(pageNum))
    params.set('rows', String(pageSize))
    if (values.adId) params.set('adId', String(values.adId))
    if (values.adName) params.set('adName', values.adName)
    // 优先使用媒体ID输入值，否则使用媒体选择值
    const channelIdValue = values.channelIdNum || values.channelId
    if (channelIdValue) params.set('channelId', String(channelIdValue))
    if (values.companyId) params.set('companyId', String(values.companyId))
    if (values.convertStatus !== undefined && values.convertStatus !== null) params.set('convertStatus', String(values.convertStatus))
    if (values.beginTime) params.set('beginTime', values.beginTime)
    if (values.endTime) params.set('endTime', values.endTime)
    
    setLoading(true)
    try {
      const resp = await fetch(`/convert-record/api/list?${params.toString()}`)
      const json = await resp.json()
      if (json.code === 0) {
        setDataSource(json.data || [])
        setTotal(json.total || 0)
        setPagination({ current: pageNum, pageSize })
      } else {
        msg.error(json.message || '加载失败')
      }
    } catch (e) {
      msg.error('加载失败')
      setDataSource([])
    } finally {
      setLoading(false)
    }
  }

  const exportData = () => {
    const values = form.getFieldsValue()
    const params = new URLSearchParams()
    if (values.adId) params.set('adId', String(values.adId))
    if (values.adName) params.set('adName', values.adName)
    // 优先使用媒体ID输入值，否则使用媒体选择值
    const channelIdValue = values.channelIdNum || values.channelId
    if (channelIdValue) params.set('channelId', String(channelIdValue))
    if (values.companyId) params.set('companyId', String(values.companyId))
    if (values.convertStatus !== undefined && values.convertStatus !== null) params.set('convertStatus', String(values.convertStatus))
    if (values.beginTime) params.set('beginTime', values.beginTime)
    if (values.endTime) params.set('endTime', values.endTime)
    
    window.location.href = `/convert-record/api/export?${params.toString()}`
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
      // 设置默认时间范围（最近7天）
      const now = dayjs()
      const sevenDaysAgo = now.subtract(7, 'day')
      form.setFieldsValue({
        beginTime: sevenDaysAgo.startOf('day').format('YYYY-MM-DD HH:mm:ss'),
        endTime: now.endOf('day').format('YYYY-MM-DD HH:mm:ss'),
      })
      if (initialAdId !== undefined) {
        form.setFieldsValue({ adId: initialAdId })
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
  useEffect(() => {
    if (!hasInitializedRef.current) return
    
    // 从表单获取最新值
    const values = form.getFieldsValue()
    
    setTabContentState(tabKey, {
      formValues: values as FormQuery,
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

  useEffect(() => {
    fetchOptions()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <>
      {/* 本页表格不换行且不超出列宽 */}
      <style>{`
        .convert-record-no-wrap .ant-table-cell { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
      `}</style>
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
          <Form.Item name="adName">
            <Input placeholder="广告名" allowClear style={{ width: 150 }} onPressEnter={() => form.submit()} />
          </Form.Item>
          <Form.Item name="adId">
            <InputNumber placeholder="广告ID" style={{ width: 120 }} />
          </Form.Item>
          <Form.Item name="adIdSelect">
            <Select
              allowClear
              placeholder="广告"
              style={{ width: 220 }}
              showSearch
              filterOption={false}
              options={adOptions}
              onSearch={(v) => searchAdOptions(v)}
              onFocus={() => adOptions.length === 0 && searchAdOptions('')}
              onChange={(v) => form.setFieldsValue({ adId: v })}
            />
          </Form.Item>
          <Form.Item name="channelIdNum">
            <InputNumber placeholder="媒体ID" style={{ width: 120 }} />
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
          <Form.Item name="beginTime" label="开始时间">
            <Input type="datetime-local" placeholder="转化开始时间" style={{ width: 180 }} />
          </Form.Item>
          <Form.Item name="endTime" label="结束时间">
            <Input type="datetime-local" placeholder="转化结束时间" style={{ width: 180 }} />
          </Form.Item>
          <Form.Item name="convertStatus">
            <Select allowClear placeholder="状态" style={{ width: 120 }}>
              <Select.Option value={1}>转化中</Select.Option>
              <Select.Option value={2}>已转化</Select.Option>
              <Select.Option value={3}>扣量</Select.Option>
            </Select>
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit">查询</Button>
              <Button onClick={() => {
                form.resetFields()
                const now = dayjs()
                const sevenDaysAgo = now.subtract(7, 'day')
                form.setFieldsValue({
                  beginTime: sevenDaysAgo.startOf('day').format('YYYY-MM-DD HH:mm:ss'),
                  endTime: now.endOf('day').format('YYYY-MM-DD HH:mm:ss'),
                })
                setPagination({ ...pagination, current: 1 })
                setHasSearched(false)
                setDataSource([])
                setTotal(0)
              }}>重置</Button>
            </Space>
          </Form.Item>
        </Form>
      )}
      <div style={{ marginBottom: 8, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Space>
          <Button type="primary" onClick={exportData}>📥 导出</Button>
        </Space>
        {!isMobile && (
          <Button onClick={resetWidths}>恢复列宽</Button>
        )}
      </div>
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={dataSource}
        className="convert-record-no-wrap"
        scroll={{ y: 'max(500px, calc(100vh - 350px))', x: 1600 }}
        tableLayout="fixed"
        components={!isMobile ? { header: { cell: ResizableTh } } : undefined}
        bordered
        pagination={{
          current: pagination.current,
          pageSize: pagination.pageSize,
          total,
          showSizeChanger: true,
          showTotal: (t) => `共 ${t} 条`,
          onChange: (p, ps) => setPagination({ current: p, pageSize: ps }),
          onShowSizeChange: (_, ps) => setPagination({ current: 1, pageSize: ps }),
        }}
      />
    </>
  )
}

// 主组件
export default function ConvertRecordList() {
  const location = useLocation()
  
  // 从全局内存状态初始化
  const initialState = getState()
  const [tabs, setTabs] = useState<TabItem[]>(initialState.tabs)
  const [activeTabKey, setActiveTabKey] = useState<string>(initialState.activeTabKey)
  const nextTabIdRef = useRef<number>(initialState.nextTabId)

  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md

  // 同步状态到全局内存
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
          // 默认标签页使用与 Card title 一致的样式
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
