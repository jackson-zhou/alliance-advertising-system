import React, { useEffect, useMemo, useRef, useState } from 'react'
import { Card, Form, Input, Select, Button, Space, App, Tabs, Table, Modal, Upload, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useSearchParams, useNavigate } from 'react-router-dom'
import { Editor } from '@toast-ui/react-editor'
import '@toast-ui/editor/dist/toastui-editor.css'
import colorSyntax from '@toast-ui/editor-plugin-color-syntax'
import '@toast-ui/editor-plugin-color-syntax/dist/toastui-editor-plugin-color-syntax.css'
import { UploadOutlined, EyeOutlined, DownloadOutlined, DeleteOutlined, LinkOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'

export default function ChannelDetail() {
  const { message: msg } = App.useApp()
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const id = searchParams.get('id')
  const mode = (searchParams.get('mode') || (id ? 'edit' : 'add')) as 'add' | 'edit' | 'view'
  const viewOnly = mode === 'view'

  const [loading, setLoading] = useState(false)
  const [form] = Form.useForm()

  // Layout
  const containerRef = useRef<HTMLDivElement | null>(null)
  const [isSmallScreen, setIsSmallScreen] = useState(false)
  const [leftWidth, setLeftWidth] = useState<number | undefined>(undefined)
  const dragStateRef = useRef<{ dragging: boolean; startX: number; startLeftWidth: number }>({ dragging: false, startX: 0, startLeftWidth: 0 })

  // Notes
  const [notesContent, setNotesContent] = useState('')
  const [notesLoading, setNotesLoading] = useState(false)
  const editorRef = useRef<Editor | null>(null)
  const [editorHeight, setEditorHeight] = useState<number>(500)
  const resizeStateRef = useRef<{ dragging: boolean; startY: number; startH: number }>({ dragging: false, startY: 0, startH: 500 })

  // Documents
  type Doc = { id: number; title: string; file_type?: string; document_type?: string; file_size?: number; create_time?: string; download_count?: number; url?: string }
  const [docs, setDocs] = useState<Doc[]>([])
  const [docsLoading, setDocsLoading] = useState(false)
  const [uploading, setUploading] = useState(false)
  const [preview, setPreview] = useState<{ open: boolean; doc?: Doc; content?: string; type?: string }>({ open: false })
  const uploadTitleRef = useRef<HTMLInputElement | null>(null)
  const uploadFileRef = useRef<HTMLInputElement | null>(null)
  const uploadLinkRef = useRef<HTMLInputElement | null>(null)
  const [uploadType, setUploadType] = useState<'file' | 'link'>('file')
  const [uploadOpen, setUploadOpen] = useState(true)

  // 快捷键：Cmd/Ctrl + S 保存
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const isSave = (e.key === 's' || e.key === 'S') && (e.metaKey || e.ctrlKey)
      if (!isSave) return
      e.preventDefault()
      if (!viewOnly) {
        form.submit()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [viewOnly, form])

  // 响应式与拖拽
  useEffect(() => {
    const handleResize = () => {
      const threshold = 600 + 308
      const small = window.innerWidth < threshold
      setIsSmallScreen(small)
      if (small) setLeftWidth(undefined)
    }
    handleResize()
    window.addEventListener('resize', handleResize)
    return () => window.removeEventListener('resize', handleResize)
  }, [])

  useEffect(() => {
    // 移动端默认收起上传面板；非移动端始终展开
    setUploadOpen(!isSmallScreen)
  }, [isSmallScreen])

  const onStartDrag = (e: React.MouseEvent) => {
    if (isSmallScreen) return
    const leftEl = containerRef.current?.querySelector<HTMLDivElement>('.left-column')
    const wrapEl = containerRef.current
    if (!leftEl || !wrapEl) return
    const startLeft = leftEl.getBoundingClientRect().width
    dragStateRef.current = { dragging: true, startX: e.clientX, startLeftWidth: startLeft }
    document.body.style.cursor = 'col-resize'
    document.body.style.userSelect = 'none'
    const onMove = (ev: MouseEvent) => {
      if (!dragStateRef.current.dragging) return
      const delta = ev.clientX - dragStateRef.current.startX
      const containerWidth = wrapEl.getBoundingClientRect().width
      const handleWidth = 8
      const available = containerWidth - handleWidth
      const newLeft = dragStateRef.current.startLeftWidth + delta
      const minLeft = 300
      const minRight = 308
      if (newLeft >= minLeft && (available - newLeft) >= minRight) {
        setLeftWidth(newLeft)
      }
    }
    const onUp = () => {
      dragStateRef.current.dragging = false
      document.body.style.cursor = ''
      document.body.style.userSelect = ''
      document.removeEventListener('mousemove', onMove)
      document.removeEventListener('mouseup', onUp)
    }
    document.addEventListener('mousemove', onMove)
    document.addEventListener('mouseup', onUp)
  }

  // 数据加载
  useEffect(() => {
    if (id && mode !== 'add') {
      loadData()
    }
  }, [id, mode])

  const loadData = async () => {
    if (!id) return
    setLoading(true)
    try {
      const resp = await fetch(`/channel/api/list?page=1&rows=1&channelId=${id}`)
      const json = await resp.json()
      const data = Array.isArray(json.data) && json.data.length > 0 ? json.data[0] : null
      if (data) {
        // 字段名映射：驼峰转下划线
        const mappedData: any = {}
        Object.keys(data).forEach(key => {
          if (key === 'channelName') mappedData['channel_name'] = data[key]
          else if (key === 'channelType') mappedData['channel_type'] = data[key]
          else if (key === 'convertKey') mappedData['convert_key'] = data[key]
          else if (key === 'activateValue') mappedData['activate_value'] = data[key]
          else if (key === 'registerValue') mappedData['register_value'] = data[key]
          else if (key === 'day1Value') mappedData['day1_value'] = data[key]
          else if (key === 'payValue') mappedData['pay_value'] = data[key]
          else if (key === 'wakeValue') mappedData['wake_value'] = data[key]
          else if (key === 'day7Value') mappedData['day7_value'] = data[key]
          else if (key === 'orderValue') mappedData['order_value'] = data[key]
          else if (key === 'diyValue') mappedData['diy_value'] = data[key]
          else mappedData[key] = data[key]
        })
        form.setFieldsValue(mappedData)
      }
    } catch (e) {
      console.error('Load data failed', e)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (id && mode !== 'add') {
      loadNotes()
    }
  }, [id, mode])

  const loadNotes = async () => {
    if (!id) return
    setNotesLoading(true)
    try {
      const resp = await fetch(`/channel/api/notes/${id}`)
      const json = await resp.json()
      if (json.code === 0 && json.data) {
        setNotesContent(json.data.content || '')
      }
    } catch (e) {
      console.error('Load notes failed', e)
    } finally {
      setNotesLoading(false)
    }
  }

  useEffect(() => {
    if (id && mode !== 'add') {
      loadDocs()
    }
  }, [id, mode])

  const loadDocs = async () => {
    if (!id) return
    setDocsLoading(true)
    try {
      const resp = await fetch(`/api/documents/list?entityType=channel&entityId=${id}`)
      const json = await resp.json()
      if (json.code === 0) {
        setDocs(Array.isArray(json.data) ? json.data : [])
      }
    } catch (e) {
      console.error('Load docs failed', e)
    } finally {
      setDocsLoading(false)
    }
  }

  const onFinish = async (values: any) => {
    setLoading(true)
    try {
      let finalNotesContent = notesContent
      try {
        const inst: any = (editorRef.current as any)?.getInstance?.()
        if (inst) {
          const md = inst.getMarkdown() || ''
          if (md) finalNotesContent = md
        }
      } catch {}

      const formData = new FormData()
      if (id) formData.append('channelId', id)
      
      // 字段名映射：下划线转驼峰
      const fieldMap: Record<string, string> = {
        'id': 'id',
        'channel_name': 'channelName',
        'channel_type': 'channelType',
        'convert_key': 'convertKey',
        'activate_value': 'activateValue',
        'register_value': 'registerValue',
        'day1_value': 'day1Value',
        'pay_value': 'payValue',
        'wake_value': 'wakeValue',
        'day7_value': 'day7Value',
        'order_value': 'orderValue',
        'diy_value': 'diyValue'
      }
      
      Object.entries(values).forEach(([k, v]) => {
        if (v !== undefined && v !== null) {
          const mappedKey = fieldMap[k] || k
          formData.append(mappedKey, String(v))
        }
      })
      if (finalNotesContent) formData.append('notesContent', finalNotesContent)
      
      // 统一使用 update 接口，新增时id为空
      const resp = await fetch('/channel/api/update', {
        method: 'POST',
        body: formData
      })
      const json = await resp.json()
      if (json.code === 0) {
        msg.success('保存成功')
        if (!id) {
          // 新增模式：如果返回了新的id，跳转到编辑页面
          if (json.data?.id) {
            const searchParamsStr = buildReturnSearchParams()
            navigate(`/channel_detail?id=${json.data.id}&mode=edit${searchParamsStr ? '&' + searchParamsStr : ''}`)
          } else {
            // 没有返回id，返回列表页
            const searchParamsStr = buildReturnSearchParams()
            navigate(`/channel${searchParamsStr ? '?' + searchParamsStr : ''}`)
          }
        } else {
          // 编辑模式：保存成功后重新加载数据
          loadData()
          loadNotes()
          loadDocs()
        }
      } else {
        msg.error('保存失败: ' + json.message)
      }
    } catch (e) {
      msg.error('保存失败')
    } finally {
      setLoading(false)
    }
  }

  // 构建返回列表页的查询条件参数
  const buildReturnSearchParams = () => {
    const params = new URLSearchParams()
    const searchChannelId = searchParams.get('search_channelId')
    const searchChannelName = searchParams.get('search_channelName')
    const selectedId = searchParams.get('selectedId')
    if (searchChannelId) params.set('search_channelId', searchChannelId)
    if (searchChannelName) params.set('search_channelName', searchChannelName)
    // 保存选中的记录ID
    if (selectedId) {
      params.set('selectedId', selectedId)
    } else if (id) {
      // 如果没有从列表页传递的selectedId，使用当前详情页的id
      params.set('selectedId', id)
    }
    return params.toString()
  }

  const uploadDoc = async () => {
    if (uploading) return // 防止重复提交
    if (!id) {
      msg.error('请先保存基本信息，然后再上传文档')
      return
    }
    const title = uploadTitleRef.current?.value?.trim()
    const file = uploadFileRef.current?.files?.[0]
    const link = uploadLinkRef.current?.value?.trim()
    if (uploadType === 'file' && !file) {
      msg.error('请选择文件')
      return
    }
    if (uploadType === 'link' && !link) {
      msg.error('请输入链接')
      return
    }
    if (!title) {
      msg.error('请输入文档标题')
      return
    }
    setUploading(true)
    const formData = new FormData()
    if (uploadType === 'file') {
      formData.append('file', file!)
      formData.append('documentType', 'FILE')
    } else {
      formData.append('url', link!)
      formData.append('documentType', 'URL')
    }
    formData.append('entityType', 'channel')
    formData.append('entityId', id)
    formData.append('title', title)
    try {
      const resp = await fetch('/api/documents/upload', { method: 'POST', body: formData })
      const json = await resp.json()
      if (json.code === 0) {
        msg.success('上传成功')
        if (uploadTitleRef.current) uploadTitleRef.current.value = ''
        if (uploadFileRef.current) uploadFileRef.current.value = ''
        if (uploadLinkRef.current) uploadLinkRef.current.value = ''
        loadDocs()
      } else {
        msg.error('上传失败: ' + json.message)
      }
    } catch (e) {
      msg.error('上传失败: ' + (e as Error).message)
    } finally {
      setUploading(false)
    }
  }

  const deleteDoc = async (docId: number) => {
    Modal.confirm({
      title: '确认删除',
      content: '确定要删除这个文档吗？',
      onOk: async () => {
        try {
          const resp = await fetch(`/api/documents/delete/${docId}`, { method: 'POST' })
          const json = await resp.json()
          if (json.code === 0) {
            msg.success('删除成功')
            loadDocs()
          } else {
            msg.error('删除失败')
          }
        } catch (e) {
          msg.error('删除失败')
        }
      }
    })
  }

  const previewDoc = async (doc: Doc) => {
    if (doc.url) {
      setPreview({ open: true, doc, type: 'link', content: doc.url })
    } else {
      const resp = await fetch(`/api/documents/download/${doc.id}`)
      if (resp.ok) {
        const blob = await resp.blob()
        const url = URL.createObjectURL(blob)
        setPreview({ open: true, doc, type: doc.file_type, content: url })
      }
    }
  }

  const downloadDoc = (doc: Doc) => {
    if (doc.url) {
      window.open(doc.url, '_blank')
    } else {
      window.open(`/api/documents/download/${doc.id}`, '_blank')
    }
  }

  const formatFileSize = (bytes?: number) => {
    if (!bytes) return '0 B'
    const k = 1024
    const sizes = ['B', 'KB', 'MB', 'GB']
    const i = Math.floor(Math.log(bytes) / Math.log(k))
    return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
  }

  const docColumns: ColumnsType<Doc> = useMemo(() => [
    { title: '文档名称', dataIndex: 'title', key: 'title' },
    {
      title: '操作',
      key: 'action',
      width: 200,
      render: (_, r) => (
        <Space>
          <Button type="link" size="small" icon={<EyeOutlined />} onClick={() => previewDoc(r)}>预览</Button>
          <Button type="link" size="small" icon={<DownloadOutlined />} onClick={() => downloadDoc(r)}>下载</Button>
          {!viewOnly && <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={() => deleteDoc(r.id)}>删除</Button>}
        </Space>
      )
    }
  ], [viewOnly])

  const basicForm = useMemo(() => (
    <Form form={form} layout="vertical" onFinish={onFinish}>
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
        <Form.Item label="ID" name="id">
          <Input readOnly />
        </Form.Item>
        <Form.Item label="媒体名称" name="channel_name" rules={[{ required: true, message: '请输入媒体名称' }]}>
          <Input placeholder="请输入媒体名称" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="媒体类型" name="channel_type" rules={[{ required: true, message: '请选择媒体类型' }]}>
          <Select placeholder="请选择" disabled={viewOnly}>
            <Select.Option value={1}>官方</Select.Option>
            <Select.Option value={2}>代理</Select.Option>
          </Select>
        </Form.Item>
        <Form.Item label="转化字段" name="convert_key">
          <Input placeholder="请输入转化字段" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="激活值" name="activate_value">
          <Input placeholder="请输入激活值" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="注册值" name="register_value">
          <Input placeholder="请输入注册值" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="次留值" name="day1_value">
          <Input placeholder="请输入次留值" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="付费值" name="pay_value">
          <Input placeholder="请输入付费值" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="唤醒值" name="wake_value">
          <Input placeholder="请输入唤醒值" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="周留值" name="day7_value">
          <Input placeholder="请输入周留值" readOnly={viewOnly} />
        </Form.Item>
        <Form.Item label="下单值" name="order_value">
          <Input placeholder="请输入下单值" readOnly={viewOnly} />
        </Form.Item>
      </div>
      <Form.Item label="关键行为" name="diy_value">
        <Input placeholder="请输入关键行为" readOnly={viewOnly} />
      </Form.Item>
    </Form>
  ), [form, viewOnly])

  const docsPanel = useMemo(() => (
    <div>
      {!viewOnly && isSmallScreen && (
        <div style={{ marginBottom: 12 }}>
          <Button size="small" onClick={() => setUploadOpen(v => !v)}>
            {uploadOpen ? '收起筛选' : '展开筛选'}
          </Button>
        </div>
      )}
      {!viewOnly && (!isSmallScreen || uploadOpen) && (
        <div style={{ marginBottom: 12, display: 'flex', gap: 12, alignItems: 'end', flexWrap: 'wrap' }}>
          <div style={{ display: 'flex', flexDirection: 'column' }}>
            <label style={{ fontSize: 12, color: '#666' }}>类型</label>
            <Select value={uploadType} style={{ width: 120 }} onChange={(v) => setUploadType(v)}
                    options={[{ value: 'file', label: '文件' }, { value: 'link', label: '链接' }]} />
          </div>
          <div style={{ display: 'flex', flexDirection: 'column' }}>
            <label style={{ fontSize: 12, color: '#666' }}>文档标题</label>
            <input ref={uploadTitleRef} placeholder="请输入标题" style={{ padding: 8, border: '1px solid #d9d9d9', borderRadius: 4, width: 240 }} />
          </div>
          {uploadType === 'file' ? (
            <div style={{ display: 'flex', flexDirection: 'column' }}>
              <label style={{ fontSize: 12, color: '#666' }}>选择文件</label>
              <input ref={uploadFileRef} type="file" onChange={(e) => {
                const file = e.target.files?.[0]
                if (file && uploadTitleRef.current) {
                  // 如果标题为空，自动填入文件名
                  if (!uploadTitleRef.current.value.trim()) {
                    uploadTitleRef.current.value = file.name
                  }
                }
              }} />
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column' }}>
              <label style={{ fontSize: 12, color: '#666' }}>链接地址</label>
              <input ref={uploadLinkRef} placeholder="https://" style={{ padding: 8, border: '1px solid #d9d9d9', borderRadius: 4, width: 320 }} />
            </div>
          )}
          <Button type="primary" onClick={uploadDoc} loading={uploading} disabled={uploading}>提交</Button>
        </div>
      )}
      <Table
        columns={docColumns}
        dataSource={docs}
        rowKey="id"
        loading={docsLoading}
        size="small"
        pagination={false}
      />
    </div>
  ), [viewOnly, isSmallScreen, uploadOpen, uploadType, uploading, docs, docsLoading, docColumns])

  const notesPanel = useMemo(() => (
    <div style={{ background: 'white', borderRadius: 8, border: '1px solid #f0f0f0', padding: 20, height: '100%', display: 'flex', flexDirection: 'column' }}>
      <div style={{ marginBottom: 16, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <h3 style={{ margin: 0, fontSize: 16 }}>注意事项</h3>
      </div>
      <div style={{ flex: 1, overflow: 'auto' }}>
        {notesLoading ? (
          <div style={{ textAlign: 'center', color: '#999', padding: '50px 0' }}>加载中…</div>
        ) : viewOnly ? (
          <div style={{ minHeight: 400 }}>
            <Editor
              {...{ ref: editorRef } as any}
              initialEditType="wysiwyg"
              previewStyle="tab"
              height={`${editorHeight}px`}
              initialValue={notesContent || ''}
              hideModeSwitch={true}
              toolbarItems={[]}
              plugins={[colorSyntax]}
              events={{
                load: (editor: any) => {
                  if (editor) {
                    editor.setReadOnly(true)
                  }
                }
              }}
            />
            <div
              onMouseDown={(e) => {
                resizeStateRef.current = { dragging: true, startY: e.clientY, startH: editorHeight }
                document.body.style.cursor = 'row-resize'
                document.body.style.userSelect = 'none'
                const onMove = (ev: MouseEvent) => {
                  if (!resizeStateRef.current.dragging) return
                  const delta = ev.clientY - resizeStateRef.current.startY
                  const next = Math.max(300, Math.min(1200, Math.round(resizeStateRef.current.startH + delta)))
                  setEditorHeight(next)
                }
                const onUp = () => {
                  resizeStateRef.current.dragging = false
                  document.body.style.cursor = ''
                  document.body.style.userSelect = ''
                  document.removeEventListener('mousemove', onMove)
                  document.removeEventListener('mouseup', onUp)
                }
                document.addEventListener('mousemove', onMove)
                document.addEventListener('mouseup', onUp)
              }}
              style={{ height: 8, cursor: 'row-resize', background: '#eee', marginTop: 4 }}
            />
          </div>
        ) : (
          <div style={{ minHeight: 400 }}>
            <Editor
              {...{ ref: editorRef } as any}
              initialEditType="wysiwyg"
              previewStyle="vertical"
              height={`${editorHeight}px`}
              initialValue={notesContent || ''}
              plugins={[colorSyntax]}
            />
            <div
              onMouseDown={(e) => {
                resizeStateRef.current = { dragging: true, startY: e.clientY, startH: editorHeight }
                document.body.style.cursor = 'row-resize'
                document.body.style.userSelect = 'none'
                const onMove = (ev: MouseEvent) => {
                  if (!resizeStateRef.current.dragging) return
                  const delta = ev.clientY - resizeStateRef.current.startY
                  const next = Math.max(300, Math.min(1200, Math.round(resizeStateRef.current.startH + delta)))
                  setEditorHeight(next)
                }
                const onUp = () => {
                  resizeStateRef.current.dragging = false
                  document.body.style.cursor = ''
                  document.body.style.userSelect = ''
                  document.removeEventListener('mousemove', onMove)
                  document.removeEventListener('mouseup', onUp)
                }
                document.addEventListener('mousemove', onMove)
                document.addEventListener('mouseup', onUp)
              }}
              style={{ height: 8, cursor: 'row-resize', background: '#eee', marginTop: 4 }}
            />
          </div>
        )}
      </div>
    </div>
  ), [notesLoading, notesContent, viewOnly])

  const leftTabsItems = useMemo(() => [
    { key: 'basic', label: '基本信息', children: basicForm },
    { key: 'docs', label: '媒体文档', children: docsPanel },
    ...(isSmallScreen ? [{ key: 'notes', label: '注意事项', children: notesPanel }] : []),
  ], [isSmallScreen, basicForm, docsPanel, notesPanel])

  return (
    <Card title={`媒体详情 ${viewOnly ? '（查看）' : mode === 'add' ? '（新增）' : '（编辑）'}`} loading={loading}
          style={{ minHeight: 'calc(100vh - 60px - 32px)' }}
          extra={(
            <Space>
              <Button onClick={() => {
                const searchParamsStr = buildReturnSearchParams()
                navigate(`/channel${searchParamsStr ? '?' + searchParamsStr : ''}`)
              }}>返回列表</Button>
              {!viewOnly && <Button type="primary" onClick={() => form.submit()}>保存</Button>}
            </Space>
          )}
    >
      <div ref={containerRef} style={{ display: 'flex', gap: 0, height: 'calc(100vh - 160px)', position: 'relative', flexDirection: isSmallScreen ? 'column' as const : 'row' as const, overflow: 'hidden' }}>
        <div className="left-column" style={{ flex: isSmallScreen ? '1 1 auto' : (leftWidth ? 'none' : '1 1 50%'), width: leftWidth ? leftWidth : undefined, minWidth: 300, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
          <div style={{ flex: 1, overflow: 'auto' }}>
            <Tabs defaultActiveKey="basic" items={leftTabsItems} />
          </div>
        </div>
        {!isSmallScreen && (
          <div onMouseDown={onStartDrag} style={{ width: 8, background: '#e8e8e8', cursor: 'col-resize', position: 'relative', flexShrink: 0 }} />
        )}
        {!isSmallScreen && (
          <div className="right-column" style={{ flex: leftWidth ? 'none' : '1 1 50%', minWidth: 300, overflow: 'auto' }}>
            {notesPanel}
          </div>
        )}
      </div>
      <Modal
        open={preview.open}
        title={`预览: ${preview.doc?.title}`}
        onCancel={() => setPreview({ open: false })}
        width={900}
        footer={null}
      >
        {preview.type === 'link' ? (
          <iframe src={preview.content} style={{ width: '100%', height: 600 }} />
        ) : (
          <iframe src={preview.content} style={{ width: '100%', height: 600 }} />
        )}
      </Modal>
    </Card>
  )
}
