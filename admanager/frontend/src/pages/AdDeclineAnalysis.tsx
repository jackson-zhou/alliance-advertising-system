import React, { useState } from 'react'
import { Card, DatePicker, Button, Space, Table, Select, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { Dayjs } from 'dayjs'

type Row = { date?: string; adId?: number; adName?: string; clicks?: number; converts?: number; decline?: number }

export default function AdDeclineAnalysis() {
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null)
  const [loading, setLoading] = useState(false)
  const [rows, setRows] = useState<Row[]>([])
  const [adList, setAdList] = useState<{ label: string; value: number }[]>([])

  const columns: ColumnsType<Row> = [
    { title: '日期', dataIndex: 'date', key: 'date', width: 140 },
    { title: '广告ID', dataIndex: 'adId', key: 'adId', width: 100 },
    { title: '广告名称', dataIndex: 'adName', key: 'adName' },
    { title: '点击数', dataIndex: 'clicks', key: 'clicks' },
    { title: '转化数', dataIndex: 'converts', key: 'converts' },
    { title: '衰退值', dataIndex: 'decline', key: 'decline' },
  ]

  const fetchData = async () => {
    const params = new URLSearchParams()
    if (range) {
      params.set('start', range[0].format('YYYY-MM-DD'))
      params.set('end', range[1].format('YYYY-MM-DD'))
    }
    setLoading(true)
    try {
      const resp = await fetch(`/admin/api/decline/analysis?${params.toString()}`)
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
    <Card title="衰退分析" style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      <Space wrap>
        <DatePicker.RangePicker value={range as any} onChange={(v) => setRange(v as any)} />
        <Select style={{ width: 220 }} placeholder="广告" allowClear options={adList} onDropdownVisibleChange={async (open) => {
          if (open && adList.length === 0) {
            try { const r = await fetch('/admin/api/decline/adList'); const j = await r.json(); setAdList((j||[]).map((x:any)=>({label:x.name||x.adName,value:x.id||x.adId}))) } catch {}
          }
        }} />
        <Button type="primary" onClick={fetchData}>查询</Button>
      </Space>
      <Table style={{ marginTop: 16 }} rowKey={(r, i) => String(i)} loading={loading} columns={columns} dataSource={rows} pagination={false} />
    </Card>
  )
}


