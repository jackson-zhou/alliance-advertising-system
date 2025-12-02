import React, { useState, useEffect } from 'react'
import { Card, Form, Button, Space, message, Select, InputNumber, Row, Col, Grid, Empty } from 'antd'
import { Line, Column } from '@ant-design/plots'
import { RightOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'

type Ad = { id: number; adName: string; traceStatus?: boolean }
type Channel = { id: number; channelName: string }

type ChartData = {
  duration?: number
  clickCounts?: Array<{ time: string; count: number }>
  clickTimes?: Array<{ time: string; avg: string }>
  clickDelays?: Array<{ level: string; count: number }>
  clickSuccess?: Array<{ time: string; rate: number }>
  clickLimits?: Array<{ time: string; count: number }>
  topClickAds?: Array<{ adId: number; adName: string; clickCount: number }>
  topLimitAds?: Array<{ adId: number; adName: string; limitCount: number }>
}

export default function ClickStat() {
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md
  const [form] = Form.useForm()
  const [searchCollapsed, setSearchCollapsed] = useState(isMobile)
  const [searching, setSearching] = useState(false)
  const [chartData, setChartData] = useState<ChartData>({})
  const [adList, setAdList] = useState<Ad[]>([])
  const [channelList, setChannelList] = useState<Channel[]>([])

  // 用户代码参数已在后端调整为可选，这里不再拼接

  // 加载广告列表
  const loadAdList = async () => {
    try {
      const url = `/admin/api/report/adList`
      const resp = await fetch(url)
      const json = await resp.json().catch(() => ({}))
      if (json?.code === 0 && Array.isArray(json?.data)) {
        setAdList(json.data)
      }
    } catch (e) {
      console.error('加载广告列表失败', e)
    }
  }

  // 加载渠道列表
  const loadChannelList = async () => {
    try {
      const url = `/admin/api/report/channelList`
      const resp = await fetch(url)
      const json = await resp.json().catch(() => ({}))
      if (json?.code === 0 && Array.isArray(json?.data)) {
        setChannelList(json.data)
      }
    } catch (e) {
      console.error('加载渠道列表失败', e)
    }
  }

  // 格式化时间
  const formatTime = (date: Date): string => {
    return dayjs(date).format('YYYY-MM-DD HH:mm:ss')
  }

  // 构建查询参数
  const buildParams = (): string => {
    const values = form.getFieldsValue()
    const params = new URLSearchParams()
    
    const now = new Date()
    const hours = values.hours || 1
    const beginTime = new Date(now.getTime() - hours * 3600000)
    params.set('beginTime', formatTime(beginTime))
    params.set('endTime', formatTime(now))

    if (values.adIdList?.length) {
      params.set('adIds', values.adIdList.join(','))
    }
    if (values.channelIdList?.length) {
      params.set('channelIds', values.channelIdList.join(','))
    }
    if (values.topN) {
      params.set('topN', String(values.topN))
    }

    // 后端已不强制要求 userCode

    return params.toString()
  }

  // 查询数据
  const handleSearch = async () => {
    setSearching(true)
    try {
      const params = buildParams()
      const resp = await fetch(`/admin/api/clickStat?${params}`)
      const json = await resp.json().catch(() => ({}))
      if (json?.code === 0) {
        setChartData({
          duration: json.data?.duration || 1,
          clickCounts: json.data?.clickCounts || [],
          clickTimes: json.data?.clickTimes || [],
          clickDelays: json.data?.clickDelays || [],
          clickSuccess: json.data?.clickSuccess || [],
          clickLimits: json.data?.clickLimits || [],
          topClickAds: json.data?.topClickAds || [],
          topLimitAds: json.data?.topLimitAds || [],
        })
      } else {
        message.error('查询失败')
        setChartData({})
      }
    } catch (e) {
      message.error('查询失败')
      setChartData({})
    } finally {
      setSearching(false)
    }
  }

  // 清空表单
  const handleClear = () => {
    form.resetFields()
    setChartData({})
  }

  useEffect(() => {
    loadAdList()
    loadChannelList()
    form.setFieldsValue({ hours: 24, topN: 10 })
    // 初始化时执行搜索
    const initSearch = async () => {
      setSearching(true)
      try {
        const values = { hours: 24, topN: 10 }
        const params = new URLSearchParams()
        const now = new Date()
        const beginTime = new Date(now.getTime() - 24 * 3600000)
        params.set('beginTime', formatTime(beginTime))
        params.set('endTime', formatTime(now))
        if (values.topN) {
          params.set('topN', String(values.topN))
        }
        // 后端已不强制要求 userCode
        const resp = await fetch(`/admin/api/clickStat?${params.toString()}`)
        const json = await resp.json().catch(() => ({}))
        if (json?.code === 0) {
          setChartData({
            duration: json.data?.duration || 1,
            clickCounts: json.data?.clickCounts || [],
            clickTimes: json.data?.clickTimes || [],
            clickDelays: json.data?.clickDelays || [],
            clickSuccess: json.data?.clickSuccess || [],
            clickLimits: json.data?.clickLimits || [],
            topClickAds: json.data?.topClickAds || [],
            topLimitAds: json.data?.topLimitAds || [],
          })
        }
      } catch (e) {
        console.error('初始化查询失败', e)
      } finally {
        setSearching(false)
      }
    }
    initSearch()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    setSearchCollapsed(isMobile)
  }, [isMobile])

  const chartHeight = 400

  return (
    <div style={{ padding: '10px', minHeight: 'calc(100vh - 60px - 32px)' }}>
      <Card>
        <Space style={{ marginBottom: 16 }}>
          <Button
            icon={<RightOutlined style={{ transform: searchCollapsed ? 'rotate(0deg)' : 'rotate(90deg)', transition: 'transform 0.2s' }} />}
            onClick={() => setSearchCollapsed(!searchCollapsed)}
            size="small"
            style={{ width: 28, height: 28, padding: 0 }}
          />
          <span>搜索条件</span>
        </Space>
        
        <div style={{ maxHeight: searchCollapsed ? 0 : 500, opacity: searchCollapsed ? 0 : 1, overflow: 'hidden', transition: 'max-height 0.3s, opacity 0.3s' }}>
          <Form form={form} layout="inline" size="small">
            <Form.Item label="时间" name="hours">
              <Select style={{ width: 150 }} placeholder="时间">
                <Select.Option value={1}>1小时内</Select.Option>
                <Select.Option value={3}>3小时内</Select.Option>
                <Select.Option value={6}>6小时内</Select.Option>
                <Select.Option value={12}>12小时内</Select.Option>
                <Select.Option value={24}>24小时内</Select.Option>
              </Select>
            </Form.Item>
            <Form.Item label="广告" name="adIdList">
              <Select
                mode="multiple"
                style={{ width: 150 }}
                placeholder="广告"
                allowClear
                filterOption={(input, option) =>
                  String(option?.label || '').toLowerCase().includes(input.toLowerCase())
                }
                options={adList.map(ad => ({
                  value: ad.id,
                  label: `${ad.id}-${ad.adName}`,
                }))}
              />
            </Form.Item>
            <Form.Item label="渠道" name="channelIdList">
              <Select
                mode="multiple"
                style={{ width: 150 }}
                placeholder="渠道"
                allowClear
                filterOption={(input, option) =>
                  String(option?.label || '').toLowerCase().includes(input.toLowerCase())
                }
                options={channelList.map(ch => ({
                  value: ch.id,
                  label: `${ch.id}-${ch.channelName}`,
                }))}
              />
            </Form.Item>
            <Form.Item label="Top N" name="topN">
              <InputNumber min={5} max={50} style={{ width: 100 }} />
            </Form.Item>
            <Form.Item>
              <Button type="primary" onClick={handleSearch} loading={searching}>查询</Button>
            </Form.Item>
            <Form.Item>
              <Button onClick={handleClear}>清空</Button>
            </Form.Item>
          </Form>
        </div>
      </Card>

      <Row gutter={[10, 10]} style={{ marginTop: 10 }}>
        <Col xs={24} sm={12}>
          <Card title={`每${chartData.duration || 1}分钟点击数`}>
            <Line
              data={chartData.clickCounts?.map(item => ({ time: item.time, value: item.count })) || []}
              xField="time"
              yField="value"
              height={chartHeight}
            />
          </Card>
        </Col>
        <Col xs={24} sm={12}>
          <Card title="点击平均耗时(毫秒)">
            <Line
              data={chartData.clickTimes?.map(item => ({ time: item.time, value: parseFloat(item.avg) })) || []}
              xField="time"
              yField="value"
              height={chartHeight}
            />
          </Card>
        </Col>
        <Col xs={24} sm={12}>
          <Card title="点击耗时分布(毫秒)">
            <Column
              data={chartData.clickDelays?.map(item => ({ level: item.level, count: item.count })) || []}
              xField="level"
              yField="count"
              height={chartHeight}
            />
          </Card>
        </Col>
        <Col xs={24} sm={12}>
          <Card title="点击成功率">
            <Line
              data={chartData.clickSuccess?.map(item => ({ time: item.time, value: item.rate })) || []}
              xField="time"
              yField="value"
              height={chartHeight}
            />
          </Card>
        </Col>
        <Col xs={24} sm={12}>
          <Card title={`每${chartData.duration || 1}分钟限制点击数`}>
            <Line
              data={chartData.clickLimits?.map(item => ({ time: item.time, value: item.count })) || []}
              xField="time"
              yField="value"
              height={chartHeight}
              color="#ff7f0e"
            />
          </Card>
        </Col>
        <Col xs={24} sm={12}>
          <Card title={`Top ${form.getFieldValue('topN') || 10} 点击数广告`}>
            <Column
              data={chartData.topClickAds?.map(item => ({ 
                name: `${item.adId}-${item.adName}`, 
                value: item.clickCount 
              })) || []}
              xField="name"
              yField="value"
              height={chartHeight}
              color="#2ca02c"
            />
          </Card>
        </Col>
        <Col xs={24} sm={12}>
          <Card title={`Top ${form.getFieldValue('topN') || 10} 限制点击数广告`}>
            <Column
              data={chartData.topLimitAds?.map(item => ({ 
                name: `${item.adId}-${item.adName}`, 
                value: item.limitCount 
              })) || []}
              xField="name"
              yField="value"
              height={chartHeight}
              color="#d62728"
            />
          </Card>
        </Col>
      </Row>
    </div>
  )
}


