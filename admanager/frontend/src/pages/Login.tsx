import React, { useState, useMemo, useRef } from 'react'
import { Card, Typography, Form, Input, Button, message } from 'antd'
import { UserOutlined, LockOutlined } from '@ant-design/icons'
import SliderCaptcha, { ActionType, VerifyParam } from 'rc-slider-captcha'
import type { JigsawRefType } from 'rc-slider-captcha/types/Jigsaw'

// 验证码图片列表（支持100张图片）
const CAPTCHA_IMAGES = Array.from({ length: 100 }, (_, i) => 
  `/images/captcha/captcha-${String(i + 1).padStart(3, '0')}.jpg`
)

// 图片尺寸配置（与下载的图片尺寸一致）
const IMAGE_WIDTH = 300
const IMAGE_HEIGHT = 150

// 定义多种随机拼图形状
const PUZZLE_SHAPES = [
  // L形
  'polygon(0% 0%, 60% 0%, 60% 40%, 100% 40%, 100% 100%, 0% 100%)',
  // 反L形
  'polygon(40% 0%, 100% 0%, 100% 100%, 0% 100%, 0% 60%, 40% 60%)',
  // T形
  'polygon(0% 0%, 100% 0%, 100% 40%, 60% 40%, 60% 100%, 40% 100%, 40% 40%, 0% 40%)',
  // 倒T形
  'polygon(0% 60%, 40% 60%, 40% 100%, 60% 100%, 60% 60%, 100% 60%, 100% 0%, 0% 0%)',
  // 不规则形状1 - 左上缺口
  'polygon(0% 0%, 70% 0%, 70% 30%, 100% 30%, 100% 100%, 0% 100%)',
  // 不规则形状2 - 右上缺口
  'polygon(30% 0%, 100% 0%, 100% 100%, 0% 100%, 0% 30%)',
  // 不规则形状3 - 左下缺口
  'polygon(0% 0%, 100% 0%, 100% 70%, 70% 70%, 70% 100%, 0% 100%)',
  // 不规则形状4 - 右下缺口
  'polygon(0% 0%, 100% 0%, 100% 100%, 30% 100%, 30% 70%, 0% 70%)',
  // 波浪形
  'polygon(0% 20%, 20% 0%, 40% 20%, 60% 0%, 80% 20%, 100% 0%, 100% 100%, 0% 100%)',
  // 锯齿形
  'polygon(0% 0%, 25% 0%, 25% 30%, 50% 0%, 75% 30%, 75% 0%, 100% 0%, 100% 100%, 0% 100%)',
  // 梯形
  'polygon(20% 0%, 80% 0%, 100% 100%, 0% 100%)',
  // 五边形
  'polygon(50% 0%, 100% 30%, 85% 100%, 15% 100%, 0% 30%)',
  // 不规则缺口1 - 左侧凸出
  'polygon(0% 0%, 100% 0%, 100% 100%, 0% 100%, 0% 70%, 25% 70%, 25% 30%, 0% 30%)',
  // 不规则缺口2 - 右侧凸出
  'polygon(0% 0%, 100% 0%, 100% 30%, 75% 30%, 75% 70%, 100% 70%, 100% 100%, 0% 100%)',
  // 不规则缺口3 - 上方凸出
  'polygon(0% 0%, 100% 0%, 100% 100%, 0% 100%, 0% 70%, 30% 70%, 30% 30%, 0% 30%)',
  // 不规则缺口4 - 下方凸出
  'polygon(0% 0%, 100% 0%, 100% 30%, 70% 30%, 70% 70%, 100% 70%, 100% 100%, 0% 100%)',
  // 星形
  'polygon(50% 0%, 61% 35%, 98% 35%, 68% 57%, 79% 91%, 50% 70%, 21% 91%, 32% 57%, 2% 35%, 39% 35%)',
  // 圆形
  'circle(50% at 50% 50%)',
  // 椭圆
  'ellipse(45% 40% at 50% 50%)',
  // 弯月形（新月1）- 左侧弯月
  'path("M 25,25 C 25,10 35,5 45,15 C 40,20 35,25 30,30 C 25,30 25,25 25,25 Z")',
  // 弯月形（新月2）- 右侧弯月
  'path("M 25,25 C 25,10 15,5 5,15 C 10,20 15,25 20,30 C 25,30 25,25 25,25 Z")',
  // 弯月形（新月3）- 使用圆切
  'path("M 12,25 A 18,18 0 1,1 38,25 A 12,12 0 1,0 12,25 Z")',
  // 心形
  'path("M 25,40 C 25,40 10,25 10,15 C 10,8 15,5 20,5 C 22.5,5 25,8 25,10 C 25,8 27.5,5 30,5 C 35,5 40,8 40,15 C 40,25 25,40 25,40 Z")',
  // 钻石形
  'polygon(50% 0%, 100% 50%, 50% 100%, 0% 50%)',
  // 六边形
  'polygon(25% 0%, 75% 0%, 100% 50%, 75% 100%, 25% 100%, 0% 50%)',
  // 八角形
  'polygon(30% 0%, 70% 0%, 100% 30%, 100% 70%, 70% 100%, 30% 100%, 0% 70%, 0% 30%)',
  // 云朵形
  'path("M 20,30 C 15,30 10,25 10,20 C 10,15 15,10 20,10 C 22,8 25,8 27,10 C 30,8 35,10 35,15 C 40,15 40,20 35,22 C 37,24 37,27 35,30 C 30,32 25,32 20,30 Z")',
  // 水滴形（更大）
  'path("M 25,2 C 30,2 45,8 45,25 C 45,38 32,48 25,48 C 18,48 5,38 5,25 C 5,8 20,2 25,2 Z")',
  // 花瓣形
  'path("M 25,5 C 30,5 35,10 35,15 C 35,20 30,25 25,25 C 20,25 15,20 15,15 C 15,10 20,5 25,5 Z M 25,35 C 30,35 35,40 35,45 C 35,45 30,45 25,45 C 20,45 15,45 15,45 C 15,40 20,35 25,35 Z")',
  // 叶子形
  'path("M 25,5 C 35,5 45,15 45,25 C 45,35 35,40 25,45 C 15,40 5,35 5,25 C 5,15 15,5 25,5 Z")',
  // 花朵形
  'path("M 25,5 C 28,5 30,8 30,12 C 30,15 28,18 25,18 C 22,18 20,15 20,12 C 20,8 22,5 25,5 Z M 38,20 C 35,20 33,23 33,27 C 33,30 35,33 38,33 C 41,33 43,30 43,27 C 43,23 41,20 38,20 Z M 25,32 C 28,32 30,35 30,38 C 30,41 28,44 25,44 C 22,44 20,41 20,38 C 20,35 22,32 25,32 Z M 12,20 C 9,20 7,23 7,27 C 7,30 9,33 12,33 C 15,33 17,30 17,27 C 17,23 15,20 12,20 Z")',
  // 扇形
  'path("M 25,25 L 25,5 A 20,20 0 0,1 40,20 Z")',
  // 半圆形
  'path("M 5,25 A 20,20 0 0,1 45,25 L 45,45 L 5,45 Z")',
]

const Login: React.FC = () => {
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [msg, contextHolder] = message.useMessage()
  const [captchaVerified, setCaptchaVerified] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0) // 用于触发重新获取图片
  const actionRef = useRef<ActionType>(undefined)
  const jigsawRef = useRef<JigsawRefType>(null) // 用于获取拼图位置信息
  const [puzzlePosition, setPuzzlePosition] = useState<{ left: number; top: number }>({ left: 0, top: 0 }) // 存储拼图块在背景图中的位置
  const [puzzleShape, setPuzzleShape] = useState<string>(PUZZLE_SHAPES[0]) // 存储当前拼图形状

  // 随机选择一张图片
  const getRandomImage = () => {
    const randomIndex = Math.floor(Math.random() * CAPTCHA_IMAGES.length)
    const imageUrl = CAPTCHA_IMAGES[randomIndex]
    console.log('选择验证码图片:', imageUrl)
    return imageUrl
  }

  // 重置验证（登录失败后）
  const resetVerification = () => {
    setCaptchaVerified(false)
    setRefreshKey(prev => prev + 1) // 触发重新获取图片
    // 通过 actionRef 刷新验证码
    if (actionRef.current) {
      actionRef.current.refresh(true)
    }
  }

  const onFinish = async (values: { username: string; password: string }) => {
    // 检查拼图验证是否通过
    if (!captchaVerified) {
      msg.warning('请先完成拼图验证')
      return
    }

    setLoading(true)
    try {
      const body = new URLSearchParams()
      body.set('username', values.username)
      body.set('password', values.password)
      const resp = await fetch('/loginController.do', { method: 'POST', body })
      const json = await resp.json()
      if (json?.success) {
        msg.success('登录成功！')
        setTimeout(() => (window.location.href = '/'), 600)
      } else {
        msg.error(json?.message || '登录失败，请检查用户名和密码')
        // 登录失败后重置滑块验证
        resetVerification()
      }
    } catch (e) {
      msg.error('登录失败，请稍后重试')
      // 登录失败后重置滑块验证
      resetVerification()
    } finally {
      setLoading(false)
    }
  }

  return (
    <div
      style={{
        minHeight: '100vh',
        background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
        display: 'flex',
        justifyContent: 'center',
        alignItems: 'center',
        padding: '20px',
      }}
    >
      {contextHolder}
      <Card
        bordered
        style={{
          width: '100%',
          maxWidth: 400,
          borderRadius: 10,
          boxShadow: '0 15px 35px rgba(0, 0, 0, 0.1)',
        }}
        bodyStyle={{ padding: 40 }}
      >
        <div style={{ textAlign: 'center', marginBottom: 30 }}>
          <Typography.Title level={1} style={{ margin: '0 0 10px 0', fontSize: 28, fontWeight: 300 }}>
            广告投放管理系统
          </Typography.Title>
          <Typography.Paragraph style={{ color: '#666', margin: 0, fontSize: 14 }}>
            请登录您的账户
          </Typography.Paragraph>
        </div>
        <Form form={form} layout="vertical" onFinish={onFinish}>
          <Form.Item name="username" rules={[{ required: true, message: '请输入用户名' }]}>
            <Input
              size="large"
              prefix={<UserOutlined />}
              placeholder="用户名"
              autoComplete="username"
            />
          </Form.Item>
          
          <Form.Item name="password" rules={[{ required: true, message: '请输入密码' }]}>
            <Input.Password
              size="large"
              prefix={<LockOutlined />}
              placeholder="密码"
              autoComplete="current-password"
              onPressEnter={() => form.submit()}
            />
          </Form.Item>
          
          {/* 拼图验证码 */}
          <Form.Item>
            <SliderCaptcha
              actionRef={actionRef}
              bgSize={{ width: IMAGE_WIDTH, height: IMAGE_HEIGHT }}
              puzzleSize={{ 
                width: 50, 
                height: 50,
                left: 0,  // 拼图块的初始 left 位置（组件会自动处理）
                top: (IMAGE_HEIGHT - 50) / 2  // 拼图块的垂直位置（居中）
              }}
              request={async () => {
                // 使用本地图片，每次请求时随机选择
                const bgImage = getRandomImage()
                
                // 随机选择一个拼图形状
                const randomShapeIndex = Math.floor(Math.random() * PUZZLE_SHAPES.length)
                const selectedShape = PUZZLE_SHAPES[randomShapeIndex]
                setPuzzleShape(selectedShape)
                
                // 随机生成拼图块在背景图中的位置（用于定位图片显示区域）
                // 拼图块宽度为 50，高度为 50
                // 水平方向：留出左右边距
                const minX = 50
                const maxX = IMAGE_WIDTH - 100
                const puzzleLeft = Math.random() * (maxX - minX) + minX
                
                // 垂直方向：拼图块应该垂直居中（在背景图高度范围内）
                // 拼图块高度 50，背景图高度 150，所以可以移动的范围是 0 到 100
                // 但通常拼图块会垂直居中，所以 top 应该是 (IMAGE_HEIGHT - 50) / 2 = 50
                const puzzleTop = (IMAGE_HEIGHT - 50) / 2 // 垂直居中
                
                setPuzzlePosition({ left: puzzleLeft, top: puzzleTop })
                
                console.log('验证码请求图片:', { bgImage, puzzleLeft, puzzleTop, shape: selectedShape })
                
                // 使用同一张图片，通过 CSS 裁剪显示拼图块
                return {
                  bgUrl: bgImage,
                  puzzleUrl: bgImage // 同一张图片，通过 CSS 裁剪
                }
              }}
              styles={{
                puzzleImg: {
                  // 使用 object-fit: none 和 object-position 来显示图片的特定区域
                  objectFit: 'none',
                  // object-position 设置为拼图块在背景图中的位置（负值表示向左上方偏移）
                  objectPosition: `${-puzzlePosition.left}px ${-puzzlePosition.top}px`,
                  // 使用 clip-path 裁剪出拼图形状（使用随机选择的形状）
                  clipPath: puzzleShape,
                  // 确保拼图块可见且在最前面
                  position: 'absolute',
                  zIndex: 2,
                },
                bgImg: {
                  // 背景图样式，添加灰色背景以便在缺口处显示
                  position: 'relative',
                  zIndex: 0,
                  backgroundColor: '#cccccc', // 灰色背景，当图片被挖掉时会显示
                },
                jigsaw: {
                  position: 'relative',
                }
              }}
              jigsawContent={
                // 在背景图上添加缺口遮罩，显示拼图块应该填补的位置
                // 使用灰色背景显示被挖掉的部分，增强对比度
                <div
                  style={{
                    position: 'absolute',
                    left: `${puzzlePosition.left}px`,
                    top: `${puzzlePosition.top}px`,
                    width: '50px',
                    height: '50px',
                    // 使用灰色背景显示被挖掉的部分
                    backgroundColor: '#cccccc',
                    pointerEvents: 'none',
                    zIndex: 1, // 遮罩在背景图上方，但在拼图块下方
                    // 使用 clip-path 创建拼图形状的缺口（使用随机选择的形状）
                    clipPath: puzzleShape,
                    boxShadow: '0 0 0 1px rgba(0, 0, 0, 0.3) inset, 0 0 8px rgba(0, 0, 0, 0.2)',
                  }}
                />
              }
              onVerify={async (data: VerifyParam) => {
                // 验证用户拖动的位置
                // data.x 是拼图块移动的距离，需要验证是否接近目标位置
                console.log('验证数据:', data)
                
                // 验证条件：
                // 1. 移动距离必须接近目标位置（允许误差）
                // 2. 移动时间必须合理（不能太快，也不能太慢）
                // 3. 移动轨迹必须存在（防止直接跳转）
                
                const ALLOWED_ERROR = 3  // 允许的误差范围（像素）
                const targetX = puzzlePosition.left  // 目标位置
                const distance = Math.abs(data.x - targetX)
                
                const minDuration = 300  // 最小移动时间（毫秒）
                const maxDuration = 6000  // 最大移动时间（毫秒）
                
                // 检查移动距离是否接近目标位置
                if (distance > ALLOWED_ERROR) {
                  console.log(`验证失败：移动距离 ${data.x.toFixed(2)}px，目标位置 ${targetX.toFixed(2)}px，误差 ${distance.toFixed(2)}px`)
                  msg.error('验证失败，请重试')
                  setCaptchaVerified(false)
                  return Promise.reject(new Error('移动距离不正确'))
                }
                
                // 检查移动时间
                if (data.duration < minDuration || data.duration > maxDuration) {
                  console.log(`验证失败：移动时间 ${data.duration}ms 不合理 [${minDuration}, ${maxDuration}]`)
                  msg.error('验证失败，请重试')
                  setCaptchaVerified(false)
                  return Promise.reject(new Error('移动时间不合理'))
                }
                
                // 检查移动轨迹（必须有轨迹点）
                if (!data.trail || data.trail.length < 3) {
                  console.log(`验证失败：移动轨迹点数不足 ${data.trail?.length || 0}`)
                  msg.error('验证失败，请重试')
                  setCaptchaVerified(false)
                  return Promise.reject(new Error('移动轨迹异常'))
                }
                
                // 验证通过
                setCaptchaVerified(true)
                msg.success('验证成功！')
                
                // 验证通过后，如果账号密码已填写，自动登录
                const formValues = form.getFieldsValue()
                if (formValues.username && formValues.password) {
                  // 延迟一下，让用户看到验证成功的提示
                  setTimeout(() => {
                    form.submit()
                  }, 300)
                }
                
                return Promise.resolve()
              }}
              autoRefreshOnError={true}
              errorHoldDuration={1000}
            />
          </Form.Item>
          
          <Form.Item>
            <Button 
              type="primary" 
              htmlType="submit" 
              block 
              size="large" 
              loading={loading}
            >
              {loading ? '登录中...' : '登录'}
            </Button>
          </Form.Item>
        </Form>
        <div style={{ textAlign: 'center', marginTop: 20, color: '#999', fontSize: 12 }}>
          © 2025 广告投放管理系统
        </div>
      </Card>
    </div>
  )
}

export default Login
