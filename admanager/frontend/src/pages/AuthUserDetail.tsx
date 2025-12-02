import React, { useEffect, useState } from 'react'
import { Card, Form, Input, Select, Button, message, Modal } from 'antd'
import { useSearchParams, useNavigate } from 'react-router-dom'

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

type AuthUserDetail = {
  id?: number
  user_code?: string
  ad_id?: number
  ad_name?: string
  create_time?: string
}

export default function AuthUserDetail() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const id = searchParams.get('id')
  const mode = (searchParams.get('mode') || (id ? 'edit' : 'add')) as 'add' | 'edit' | 'view'
  const viewOnly = mode === 'view'

  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<AuthUserDetail | null>(null)
  const [form] = Form.useForm()
  const [userOptions, setUserOptions] = useState<Array<{ label: string; value: string }>>([])
  const [adOptions, setAdOptions] = useState<Array<{ label: string; value: number }>>([])
  const [isDirty, setIsDirty] = useState(false)

  useEffect(() => {
    loadData()
  }, [id, mode])

  useEffect(() => {
    loadOptions()
  }, [])

  // 页面关闭/刷新/离开前提示（系统级）
  useEffect(() => {
    const handler = (e: BeforeUnloadEvent) => {
      if (isDirty) {
        e.preventDefault()
        e.returnValue = ''
        return ''
      }
      return undefined
    }
    window.addEventListener('beforeunload', handler)
    return () => window.removeEventListener('beforeunload', handler)
  }, [isDirty])

  // 全局快捷键：Ctrl/Cmd+S 保存；Ctrl/Cmd+W 关闭
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const isMac = navigator.platform.toLowerCase().includes('mac')
      const saveCombo = (isMac ? e.metaKey : e.ctrlKey) && (e.key === 's' || e.key === 'S')
      const closeCombo = (isMac ? e.metaKey : e.ctrlKey) && (e.key === 'w' || e.key === 'W')
      if (saveCombo) {
        e.preventDefault()
        ; (form as any).submit?.()
      } else if (closeCombo) {
        e.preventDefault()
        const doLeave = () => navigate('/auth-user')
        if (isDirty) {
          Modal.confirm({
            title: '有未保存的更改，确定要离开吗？',
            okText: '离开',
            cancelText: '取消',
            onOk: doLeave
          })
        } else {
          doLeave()
        }
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [isDirty, form, navigate])

  const loadData = async () => {
    if (!id || mode === 'add') return
    setLoading(true)
    try {
      const resp = await fetch(`/auth-user/api/detail?id=${id}`, { credentials: 'include' as RequestCredentials })
      const json = await resp.json()
      if (json.code === 0 && json.data) {
        setData(json.data)
        form.setFieldsValue({
          id: json.data.id,
          user_code: json.data.user_code,
          ad_id: json.data.ad_id,
        })
      } else {
        message.error('加载失败')
      }
    } catch (e) {
      message.error('加载失败')
    } finally {
      setLoading(false)
    }
  }

  const loadOptions = async () => {
    try {
      // 用户选项：使用固定的映射
      const userOpts = Object.entries(USER_CODE_MAP).map(([code, name]) => ({
        label: name,
        value: code
      }))
      setUserOptions(userOpts)

      // 广告选项：从API获取
      const adsResp = await fetch('/auth-user/api/adOptions', { credentials: 'include' as RequestCredentials }).then(r => r.json()).catch(() => ({}))
      if (adsResp.code === 0) {
        setAdOptions((adsResp.data || []).map((a: any) => ({ label: a.label, value: a.value })))
      }
    } catch { }
  }

  const onFinish = async (values: any) => {
    setLoading(true)
    try {
      const formData = new FormData()
      if (id) formData.append('id', id)
      formData.append('userCode', values.user_code)
      formData.append('adId', String(values.ad_id))

      let url
      if (mode === 'add') {
        url = '/auth-user/api/add'
      } else {
        url = '/auth-user/api/edit'
      }

      const resp = await fetch(url, {
        method: 'POST',
        body: formData,
        credentials: 'include' as RequestCredentials
      })
      const json = await resp.json()

      if (json.code === 0) {
        message.success('保存成功')
        setIsDirty(false)
        navigate('/auth-user')
      } else {
        message.error('保存失败: ' + json.message)
      }
    } catch (e) {
      message.error('保存失败')
    } finally {
      setLoading(false)
    }
  }

  return (
    <Card
      title={`授权用户管理 ${viewOnly ? '（查看）' : mode === 'add' ? '（新增）' : '（编辑）'}`}
      loading={loading}
      style={{ minHeight: 'calc(100vh - 60px - 32px)' }}
      extra={
        <div style={{ display: 'flex', gap: 8 }}>
          <Button onClick={() => {
            const doLeave = () => navigate('/auth-user')
            if (isDirty) {
              Modal.confirm({
                title: '有未保存的更改，确定要离开吗？',
                okText: '离开',
                cancelText: '取消',
                onOk: doLeave
              })
            } else {
              doLeave()
            }
          }}>返回列表</Button>
          {!viewOnly && <Button type="primary" onClick={() => form.submit()}>保存</Button>}
        </div>
      }
    >
      <Form
        form={form}
        layout="vertical"
        onFinish={onFinish}
        onValuesChange={() => setIsDirty(true)}
        disabled={viewOnly}
        style={{ maxWidth: 600 }}
      >
        <Form.Item name="id" style={{ display: 'none' }}>
          <Input />
        </Form.Item>
        <Form.Item 
          label="用户" 
          name="user_code" 
          rules={[{ required: true, message: '请选择用户' }]}
        >
          <Select 
            placeholder="请选择用户" 
            disabled={viewOnly} 
            options={userOptions}
            showSearch
            filterOption={(input, option) =>
              ((option?.label as string) || '').toLowerCase().includes(input.toLowerCase())
            }
          />
        </Form.Item>
        <Form.Item 
          label="广告ID" 
          name="ad_id" 
          rules={[{ required: true, message: '请输入广告ID' }]}
        >
          <Select 
            placeholder="请选择广告ID" 
            disabled={viewOnly} 
            options={adOptions}
            showSearch
            filterOption={(input, option) =>
              ((option?.label as string) || '').toLowerCase().includes(input.toLowerCase())
            }
          />
        </Form.Item>
      </Form>
    </Card>
  )
}

