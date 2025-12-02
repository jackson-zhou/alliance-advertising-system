import React, { useState, useEffect, useRef } from 'react'
import { Card, Form, Button, Space, message, Select, Row, Col, Grid } from 'antd'
import { Line } from '@antv/g2plot'
import { RightOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'

type RtaData = {
  statTime: string
  rtaCount: number
  reqCount: number
  successCount: number
  reqCost: number
  successRate: number
  errorRate: number
  cacheRate: number
}

export default function RtaStat() {
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md
  const [form] = Form.useForm()
  const [searchCollapsed, setSearchCollapsed] = useState(isMobile)
  const [searching, setSearching] = useState(false)
  const [rtaList, setRtaList] = useState<RtaData[]>([])
  
  // 可用的选项组合
  const [availableOptions, setAvailableOptions] = useState<{
    ads: string[]
    channels: string[]
    adToChannels: Record<string, string[]>
    channelToAds: Record<string, string[]>
  }>({
    ads: [],
    channels: [],
    adToChannels: {},
    channelToAds: {},
  })

  // 图表容器的 ref
  const countChartRef = useRef<HTMLDivElement>(null)
  const rateChartRef = useRef<HTMLDivElement>(null)
  const countChartInstance = useRef<Line | null>(null)
  const rateChartInstance = useRef<Line | null>(null)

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
    params.set('endTime', formatTime(new Date(now.getTime() - 60000))) // 减去1分钟

    if (values.ad) {
      params.set('ad', values.ad)
    }

    if (values.channel) {
      params.set('channel', values.channel)
    }

    return params.toString()
  }

  // 获取可用选项
  const fetchAvailableOptions = async () => {
    try {
      const values = form.getFieldsValue()
      const params = new URLSearchParams()
      
      const now = new Date()
      const hours = values.hours || 1
      const beginTime = new Date(now.getTime() - hours * 3600000)
      params.set('beginTime', formatTime(beginTime))
      params.set('endTime', formatTime(new Date(now.getTime() - 60000)))
      params.set('hours', String(hours))
      
      const resp = await fetch(`/admin/api/rta/options?${params}`)
      const json = await resp.json().catch(() => ({}))
      if (json?.code === 0 && json?.data) {
        console.log('[RtaStat] 获取到的可用选项数据:', json.data)
        console.log('[RtaStat] ads:', json.data.ads)
        console.log('[RtaStat] channels:', json.data.channels)
        console.log('[RtaStat] adToChannels:', json.data.adToChannels)
        console.log('[RtaStat] channelToAds:', json.data.channelToAds)
        setAvailableOptions({
          ads: json.data.ads || [],
          channels: json.data.channels || [],
          adToChannels: json.data.adToChannels || {},
          channelToAds: json.data.channelToAds || {},
        })
      }
    } catch (e) {
      console.error('获取可用选项失败:', e)
    }
  }

  // 查询数据
  const handleSearch = async () => {
    setSearching(true)
    try {
      const params = buildParams()
      const resp = await fetch(`/admin/api/rta/chart?${params}`)
      const json = await resp.json().catch(() => ({}))
      if (json?.code === 0 && Array.isArray(json?.data)) {
        setRtaList(json.data)
      } else {
        message.error('查询失败')
        setRtaList([])
      }
    } catch (e) {
      message.error('查询失败')
      setRtaList([])
    } finally {
      setSearching(false)
    }
  }

  // 清空表单
  const handleClear = () => {
    form.resetFields()
    setRtaList([])
  }

  useEffect(() => {
    form.setFieldsValue({ hours: 1, ad: 'ks', channel: 'huawei' })
    fetchAvailableOptions().then(() => {
      handleSearch()
    })
    
    // 添加窗口大小变化监听
    const handleResize = () => {
      // 图表会自动调整大小
    }
    window.addEventListener('resize', handleResize)
    return () => window.removeEventListener('resize', handleResize)
  }, [])

  // 监听时间变化，更新可用选项
  const hours = Form.useWatch('hours', form)
  useEffect(() => {
    if (hours) {
      fetchAvailableOptions()
    }
  }, [hours])

  // 监听表单值变化，更新可用选项
  const handleFormChange = () => {
    fetchAvailableOptions()
  }

  // 当下拉框打开时刷新数据
  const handleAdDropdownVisibleChange = (open: boolean) => {
    if (open) {
      fetchAvailableOptions()
    }
  }

  const handleChannelDropdownVisibleChange = (open: boolean) => {
    if (open) {
      fetchAvailableOptions()
    }
  }

  useEffect(() => {
    setSearchCollapsed(isMobile)
  }, [isMobile])

  const chartHeight = isMobile ? 400 : 400

  // 准备每分钟请求数图表数据（扁平化，每条线一个数据点）
  const countChartData = rtaList.flatMap(item => [
    { time: item.statTime, type: '收到QPS', value: Math.round(item.rtaCount / 60 * 10) / 10 },
    { time: item.statTime, type: '发出QPS', value: Math.round(item.reqCount / 60 * 10) / 10 },
    { time: item.statTime, type: '成功QPS', value: Math.round(item.successCount / 60 * 10) / 10 },
    { time: item.statTime, type: '耗时(毫秒)', value: item.reqCost },
  ])

  // 准备每分钟参竞率图表数据（扁平化，每条线一个数据点）
  const rateChartData = rtaList.flatMap(item => [
    { time: item.statTime, type: '参竞率', value: Math.round(item.successRate * 100) / 100 },
    { time: item.statTime, type: '错误率', value: Math.round(item.errorRate * 100) / 100 },
    { time: item.statTime, type: '缓存命中率', value: Math.round(item.cacheRate * 100) / 100 },
  ])

  // 初始化请求数图表
  useEffect(() => {
    if (!countChartRef.current || countChartData.length === 0) return

    // 如果图表已存在，先销毁
    if (countChartInstance.current) {
      countChartInstance.current.destroy()
    }

    // 创建新图表
    const line = new Line(countChartRef.current, {
      data: countChartData,
      xField: 'time',
      yField: 'value',
      seriesField: 'type',
      smooth: true,
      height: chartHeight,
      color: ['#1890ff', '#52c41a', '#faad14', '#f5222d'],
      legend: {
        position: 'top',
      },
    })

    line.render()
    countChartInstance.current = line

    // 清理函数
    return () => {
      if (countChartInstance.current) {
        countChartInstance.current.destroy()
        countChartInstance.current = null
      }
    }
  }, [countChartData, chartHeight])

  // 初始化参竞率图表
  useEffect(() => {
    if (!rateChartRef.current || rateChartData.length === 0) return

    // 如果图表已存在，先销毁
    if (rateChartInstance.current) {
      rateChartInstance.current.destroy()
    }

    // 创建新图表
    const line = new Line(rateChartRef.current, {
      data: rateChartData,
      xField: 'time',
      yField: 'value',
      seriesField: 'type',
      smooth: true,
      height: chartHeight,
      color: ['#722ed1', '#eb2f96', '#13c2c2'],
      legend: {
        position: 'top',
      },
    })

    line.render()
    rateChartInstance.current = line

    // 清理函数
    return () => {
      if (rateChartInstance.current) {
        rateChartInstance.current.destroy()
        rateChartInstance.current = null
      }
    }
  }, [rateChartData, chartHeight])

  // 判断广告是否有对应的媒体数据（用于设置颜色）
  const isAdAvailable = (adValue: string): boolean => {
    // 如果还没有加载可用选项数据，默认显示为正常颜色
    if (availableOptions.ads.length === 0 && Object.keys(availableOptions.adToChannels).length === 0) {
      console.log(`[RtaStat] isAdAvailable(${adValue}): 数据未加载，返回 true`)
      return true
    }
    
    const selectedChannel = form.getFieldValue('channel')
    
    // 如果该广告没有任何数据，显示为灰色
    const hasAnyData = availableOptions.adToChannels[adValue]?.length > 0
    if (!hasAnyData) {
      console.log(`[RtaStat] isAdAvailable(${adValue}): 没有任何数据，返回 false`)
      return false
    }
    
    // 如果广告有数据，即使没有选择媒体或选择的媒体不匹配，也显示为正常颜色
    console.log(`[RtaStat] isAdAvailable(${adValue}):`, {
      selectedChannel,
      adToChannels: availableOptions.adToChannels[adValue],
      hasData: true,
      result: true
    })
    return true
  }

  // 判断媒体是否有对应的广告数据（用于设置颜色）
  const isChannelAvailable = (channelValue: string): boolean => {
    // 如果还没有加载可用选项数据，默认显示为正常颜色
    if (availableOptions.channels.length === 0 && Object.keys(availableOptions.channelToAds).length === 0) {
      return true
    }
    
    const selectedAd = form.getFieldValue('ad')
    
    // 如果该媒体没有任何数据，显示为灰色
    const hasAnyData = availableOptions.channelToAds[channelValue]?.length > 0
    if (!hasAnyData) {
      return false
    }
    
    // 如果媒体有数据，即使没有选择广告或选择的广告不匹配，也显示为正常颜色
    return true
  }

  // 判断广告是否应该加粗显示（有对应数据）
  const isAdBold = (adValue: string): boolean => {
    const selectedChannel = form.getFieldValue('channel')
    if (!selectedChannel) return false
    return availableOptions.adToChannels[adValue]?.includes(selectedChannel) || false
  }

  // 判断媒体是否应该加粗显示（有对应数据）
  const isChannelBold = (channelValue: string): boolean => {
    const selectedAd = form.getFieldValue('ad')
    if (!selectedAd) return false
    return availableOptions.channelToAds[channelValue]?.includes(selectedAd) || false
  }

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
          <Form form={form} layout="inline" size="small" onValuesChange={handleFormChange}>
            <Form.Item label="时间" name="hours">
              <Select style={{ width: 150 }} placeholder="时间">
                <Select.Option value={1}>1小时内</Select.Option>
                <Select.Option value={3}>3小时内</Select.Option>
                <Select.Option value={6}>6小时内</Select.Option>
                <Select.Option value={12}>12小时内</Select.Option>
                <Select.Option value={24}>24小时内</Select.Option>
              </Select>
            </Form.Item>
            <Form.Item label="广告" name="ad">
              <Select 
                style={{ width: 150 }} 
                placeholder="广告"
                onDropdownVisibleChange={handleAdDropdownVisibleChange}
              >
                <Select.Option 
                  value="ks" 
                  style={{ 
                    fontWeight: isAdBold('ks') ? 'bold' : 'normal',
                    color: isAdAvailable('ks') ? undefined : '#999'
                  }}
                >
                  快手
                </Select.Option>
                <Select.Option 
                  value="ks_lite" 
                  style={{ 
                    fontWeight: isAdBold('ks_lite') ? 'bold' : 'normal',
                    color: isAdAvailable('ks_lite') ? undefined : '#999'
                  }}
                >
                  快手极速版
                </Select.Option>
                <Select.Option 
                  value="ks_new" 
                  style={{ 
                    fontWeight: isAdBold('ks_new') ? 'bold' : 'normal',
                    color: isAdAvailable('ks_new') ? undefined : '#999'
                  }}
                >
                  快手拉新
                </Select.Option>
                <Select.Option 
                  value="ks_lite_new" 
                  style={{ 
                    fontWeight: isAdBold('ks_lite_new') ? 'bold' : 'normal',
                    color: isAdAvailable('ks_lite_new') ? undefined : '#999'
                  }}
                >
                  快手极速版拉新
                </Select.Option>
                <Select.Option 
                  value="ks_new_v2" 
                  style={{ 
                    fontWeight: isAdBold('ks_new_v2') ? 'bold' : 'normal',
                    color: isAdAvailable('ks_new_v2') ? undefined : '#999'
                  }}
                >
                  快手拉新V2
                </Select.Option>
                <Select.Option 
                  value="ks_lite_new_v2" 
                  style={{ 
                    fontWeight: isAdBold('ks_lite_new_v2') ? 'bold' : 'normal',
                    color: isAdAvailable('ks_lite_new_v2') ? undefined : '#999'
                  }}
                >
                  快手极速版拉新V2
                </Select.Option>
                <Select.Option 
                  value="tmall" 
                  style={{ 
                    fontWeight: isAdBold('tmall') ? 'bold' : 'normal',
                    color: isAdAvailable('tmall') ? undefined : '#999'
                  }}
                >
                  天猫
                </Select.Option>
                <Select.Option 
                  value="youku" 
                  style={{ 
                    fontWeight: isAdBold('youku') ? 'bold' : 'normal',
                    color: isAdAvailable('youku') ? undefined : '#999'
                  }}
                >
                  优酷
                </Select.Option>
                <Select.Option 
                  value="aiqiyi" 
                  style={{ 
                    fontWeight: isAdBold('aiqiyi') ? 'bold' : 'normal',
                    color: isAdAvailable('aiqiyi') ? undefined : '#999'
                  }}
                >
                  爱奇艺
                </Select.Option>
                <Select.Option 
                  value="jdjr" 
                  style={{ 
                    fontWeight: isAdBold('jdjr') ? 'bold' : 'normal',
                    color: isAdAvailable('jdjr') ? undefined : '#999'
                  }}
                >
                  京东金融
                </Select.Option>
                <Select.Option 
                  value="gaode" 
                  style={{ 
                    fontWeight: isAdBold('gaode') ? 'bold' : 'normal',
                    color: isAdAvailable('gaode') ? undefined : '#999'
                  }}
                >
                  高德
                </Select.Option>
                <Select.Option 
                  value="youku_rta" 
                  style={{ 
                    fontWeight: isAdBold('youku_rta') ? 'bold' : 'normal',
                    color: isAdAvailable('youku_rta') ? undefined : '#999'
                  }}
                >
                  优酷官方
                </Select.Option>
                <Select.Option 
                  value="ximalaya" 
                  style={{ 
                    fontWeight: isAdBold('ximalaya') ? 'bold' : 'normal',
                    color: isAdAvailable('ximalaya') ? undefined : '#999'
                  }}
                >
                  喜马拉雅
                </Select.Option>
                <Select.Option 
                  value="eleme" 
                  style={{ 
                    fontWeight: isAdBold('eleme') ? 'bold' : 'normal',
                    color: isAdAvailable('eleme') ? undefined : '#999'
                  }}
                >
                  饿了么拉活(G人群)
                </Select.Option>
                <Select.Option 
                  value="shan_gou" 
                  style={{ 
                    fontWeight: isAdBold('shan_gou') ? 'bold' : 'normal',
                    color: isAdAvailable('shan_gou') ? undefined : '#999'
                  }}
                >
                  饿了么闪购(G人群)
                </Select.Option>
                <Select.Option 
                  value="baidu" 
                  style={{ 
                    fontWeight: isAdBold('baidu') ? 'bold' : 'normal',
                    color: isAdAvailable('baidu') ? undefined : '#999'
                  }}
                >
                  百度
                </Select.Option>
                <Select.Option 
                  value="tatata" 
                  style={{ 
                    fontWeight: isAdBold('tatata') ? 'bold' : 'normal',
                    color: isAdAvailable('tatata') ? undefined : '#999'
                  }}
                >
                  tatata
                </Select.Option>
                <Select.Option 
                  value="youku_media_budget_eleme" 
                  style={{ 
                    fontWeight: isAdBold('youku_media_budget_eleme') ? 'bold' : 'normal',
                    color: isAdAvailable('youku_media_budget_eleme') ? undefined : '#999'
                  }}
                >
                  优酷(媒体预算)
                </Select.Option>
                <Select.Option 
                  value="eleme_yx" 
                  style={{ 
                    fontWeight: isAdBold('eleme_yx') ? 'bold' : 'normal',
                    color: isAdAvailable('eleme_yx') ? undefined : '#999'
                  }}
                >
                  饿了么夜宵人群
                </Select.Option>
                <Select.Option 
                  value="eleme_1082" 
                  style={{ 
                    fontWeight: isAdBold('eleme_1082') ? 'bold' : 'normal',
                    color: isAdAvailable('eleme_1082') ? undefined : '#999'
                  }}
                >
                  饿了么拉活高笔单
                </Select.Option>
                <Select.Option 
                  value="shan_gou_1083" 
                  style={{ 
                    fontWeight: isAdBold('shan_gou_1083') ? 'bold' : 'normal',
                    color: isAdAvailable('shan_gou_1083') ? undefined : '#999'
                  }}
                >
                  闪购拉活高笔单
                </Select.Option>    
              </Select>
            </Form.Item>
            <Form.Item label="媒体" name="channel">
              <Select 
                style={{ width: 150 }} 
                placeholder="媒体"
                onDropdownVisibleChange={handleChannelDropdownVisibleChange}
              >
                <Select.Option 
                  value="huawei" 
                  style={{ 
                    fontWeight: isChannelBold('huawei') ? 'bold' : 'normal',
                    color: isChannelAvailable('huawei') ? undefined : '#999'
                  }}
                >
                  华为
                </Select.Option>
                <Select.Option 
                  value="xiaomi" 
                  style={{ 
                    fontWeight: isChannelBold('xiaomi') ? 'bold' : 'normal',
                    color: isChannelAvailable('xiaomi') ? undefined : '#999'
                  }}
                >
                  小米
                </Select.Option>
                <Select.Option 
                  value="honor" 
                  style={{ 
                    fontWeight: isChannelBold('honor') ? 'bold' : 'normal',
                    color: isChannelAvailable('honor') ? undefined : '#999'
                  }}
                >
                  荣耀
                </Select.Option>
                <Select.Option 
                  value="wifi" 
                  style={{ 
                    fontWeight: isChannelBold('wifi') ? 'bold' : 'normal',
                    color: isChannelAvailable('wifi') ? undefined : '#999'
                  }}
                >
                  万能钥匙
                </Select.Option>
                <Select.Option 
                  value="qtt" 
                  style={{ 
                    fontWeight: isChannelBold('qtt') ? 'bold' : 'normal',
                    color: isChannelAvailable('qtt') ? undefined : '#999'
                  }}
                >
                  趣头条
                </Select.Option>
                <Select.Option 
                  value="wangyiyunyinyue" 
                  style={{ 
                    fontWeight: isChannelBold('wangyiyunyinyue') ? 'bold' : 'normal',
                    color: isChannelAvailable('wangyiyunyinyue') ? undefined : '#999'
                  }}
                >
                  网易云音乐
                </Select.Option>
                <Select.Option 
                  value="ali" 
                  style={{ 
                    fontWeight: isChannelBold('ali') ? 'bold' : 'normal',
                    color: isChannelAvailable('ali') ? undefined : '#999'
                  }}
                >
                  阿里汇川
                </Select.Option>
                <Select.Option 
                  value="youku" 
                  style={{ 
                    fontWeight: isChannelBold('youku') ? 'bold' : 'normal',
                    color: isChannelAvailable('youku') ? undefined : '#999'
                  }}
                >
                  优酷
                </Select.Option>
                <Select.Option 
                  value="sigmob" 
                  style={{ 
                    fontWeight: isChannelBold('sigmob') ? 'bold' : 'normal',
                    color: isChannelAvailable('sigmob') ? undefined : '#999'
                  }}
                >
                  sigmob
                </Select.Option>
              </Select>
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
          <Card title="每分钟请求数">
            <div ref={countChartRef} style={{ height: chartHeight }} />
          </Card>
        </Col>
        <Col xs={24} sm={12}>
          <Card title="每分钟参竞率">
            <div ref={rateChartRef} style={{ height: chartHeight }} />
          </Card>
        </Col>
      </Row>
    </div>
  )
}
