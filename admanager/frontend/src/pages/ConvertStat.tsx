import React, { useState } from 'react'
import { Card, DatePicker, Button, Space, message, Table } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { Dayjs } from 'dayjs'

type Row = { date?: string; converts?: number; rate?: number }

export default function ConvertStat() {
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null)
  const [loading, setLoading] = useState(false)
  const [rows, setRows] = useState<Row[]>([])

  const columns: ColumnsType<Row> = [
    { title: '日期', dataIndex: 'date', key: 'date', width: 140 },
    { title: '转化数', dataIndex: 'converts', key: 'converts' },
    { title: '转化率', dataIndex: 'rate', key: 'rate', render: (v?: number) => v != null ? `${(v * 100).toFixed(2)}%` : '-' },
  ]

  const fetchData = async () => {
    const params = new URLSearchParams()
    if (range) {
      params.set('start', range[0].format('YYYY-MM-DD'))
      params.set('end', range[1].format('YYYY-MM-DD'))
    }
    setLoading(true)
    try {
      const resp = await fetch(`/admin/api/convert/chart?${params.toString()}`)
      const json = await resp.json().catch(() => ({}))
      // 确保始终是数组
      const rawList = json?.list || json?.rows || json?.data
      setRows(Array.isArray(rawList) ? rawList : [])
    } catch (e) {
      message.error('加载失败')
      setRows([])
    } finally {
      setLoading(false)
    }
  }

  return (
    <Card title="转化统计" style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      <Space>
        <DatePicker.RangePicker value={range as any} onChange={(v) => setRange(v as any)} />
        <Button type="primary" onClick={fetchData}>查询</Button>
      </Space>
      <Table style={{ marginTop: 16 }} rowKey={(r, i) => String(i)} loading={loading} columns={columns} dataSource={rows} pagination={false} />
    </Card>
  )
}


