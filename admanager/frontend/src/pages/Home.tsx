import React, { useEffect, useState } from 'react'
import { Typography, Card, Row, Col } from 'antd'
import { Line, Pie } from '@ant-design/plots'
import { useNavigate } from 'react-router-dom'

const Home: React.FC = () => {
  const navigate = useNavigate()
  const [stats, setStats] = useState<any>({})
  const [trends, setTrends] = useState<any[]>([])
  const [userRoles, setUserRoles] = useState<string[]>([])

  useEffect(() => {
    // 检查用户角色
    fetch('/myUser.do', { credentials: 'include' as RequestCredentials })
      .then(res => res.json())
      .then(data => {
        const roles = Array.isArray(data.roles) ? data.roles : []
        setUserRoles(roles)
        // 如果是 report 角色，重定向到广告外投页面
        if (roles.includes('report')) {
          navigate('/ad-promotion-external', { replace: true })
          return
        }
      })
      .catch(() => {})

    fetch('/admin/api/dashboard/stats', { credentials: 'include' as RequestCredentials })
      .then(async r => {
        if (!r.ok) {
          // 未登录或其他错误
          return { code: -1 }
        }
        try { return await r.json() } catch { return { code: -1 } }
      })
      .then(res => {
        if (res?.code === 0) {
          setStats(res.data || {})
          setTrends(Array.isArray(res.data?.trends) ? res.data.trends : [])
        } else {
          setStats({})
          setTrends([])
        }
      })
      .catch(() => { setStats({}); setTrends([]) })
  }, [navigate])

  // 如果是 report 角色，不渲染首页内容
  if (userRoles.includes('report')) {
    return null
  }

  return (
    <div style={{ minHeight: 'calc(100vh - 60px - 32px)' }}>
      <Typography.Title level={3} style={{ marginTop: 8 }}>首页</Typography.Title>

          <Row gutter={16} style={{ marginBottom: 16 }}>
            <Col span={6}><Card title="总广告主数">{stats.totalCompanies ?? '-'}</Card></Col>
            <Col span={6}><Card title="今日点击量">{stats.todayClicks ?? '-'}</Card></Col>
            <Col span={6}><Card title="今日转化数">{stats.todayConverts ?? '-'}</Card></Col>
            <Col span={6}><Card title="今日转化率">{(stats.conversionRate ?? '0.00') + '%'}</Card></Col>
          </Row>

          <Row gutter={16}>
            <Col span={16}>
              <Card title="点击趋势分析">
                <Line data={(trends || []).flatMap((t: any) => ([{ type: '点击数', date: t.date, value: t.clicks || 0 }, { type: '转化数', date: t.date, value: t.converts || 0 }]))}
                      xField="date" yField="value" seriesField="type" smooth height={320} />
              </Card>
            </Col>
            <Col span={8}>
              <Card title="转化率分布">
                <Pie data={[
                  { type: '高转化率', value: 30 },
                  { type: '中等转化率', value: 25 },
                  { type: '低转化率', value: 35 },
                  { type: '无转化', value: 10 },
                ]} angleField="value" colorField="type" radius={0.9} innerRadius={0.64} height={320} />
              </Card>
            </Col>
          </Row>

          <Row gutter={16} style={{ marginTop: 16 }}>
            <Col span={24}>
              <Card title="转化率趋势">
                <Line
                  data={(trends || []).map((t: any) => ({ date: t.date, value: t.convertRate || 0 }))}
                  xField="date"
                  yField="value"
                  smooth
                  height={320}
                  yAxis={{ label: { formatter: (v: any) => `${v}%` } }}
                />
              </Card>
            </Col>
          </Row>
    </div>
  )
}

export default Home
