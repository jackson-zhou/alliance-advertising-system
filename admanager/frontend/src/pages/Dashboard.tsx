import React, { useEffect, useState } from 'react'
import { Card, Row, Col } from 'antd'

export default function Dashboard() {
  const [stats, setStats] = useState<any>({})
  useEffect(() => {
    fetch('/admin/api/dashboard/stats').then(r=>r.json()).then(res=>{
      if (res?.code === 0) setStats(res.data || {})
    }).catch(()=>{})
  }, [])
  return (
    <div style={{ padding: 24, minHeight: 'calc(100vh - 60px - 32px)' }}>
      <Row gutter={16}>
        <Col span={6}><Card title="总广告主数">{stats.totalCompanies ?? '-'}</Card></Col>
        <Col span={6}><Card title="今日点击量">{stats.todayClicks ?? '-'}</Card></Col>
        <Col span={6}><Card title="今日转化数">{stats.todayConverts ?? '-'}</Card></Col>
        <Col span={6}><Card title="今日转化率">{(stats.conversionRate ?? '0.00') + '%'}</Card></Col>
      </Row>
    </div>
  )
}


