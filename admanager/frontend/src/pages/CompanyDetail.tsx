import React, { useEffect, useMemo, useRef, useState } from 'react'
import { Card, Descriptions, Form, Input, Select, Button, Space, App, Tabs, Table, Modal } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useSearchParams, useNavigate } from 'react-router-dom'
import { Editor } from '@toast-ui/react-editor'
import '@toast-ui/editor/dist/toastui-editor.css'
import colorSyntax from '@toast-ui/editor-plugin-color-syntax'
import '@toast-ui/editor-plugin-color-syntax/dist/toastui-editor-plugin-color-syntax.css'
import dayjs from 'dayjs'

export default function CompanyDetail() {
  const { message } = App.useApp()
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const id = searchParams.get('id')
  const mode = (searchParams.get('mode') || (id ? 'edit' : 'add')) as 'add' | 'edit' | 'view'
  const viewOnly = mode === 'view'

  const [loading, setLoading] = useState(false)
  const [form] = Form.useForm()

  // Layout: 两栏与拖拽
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
  const [preview, setPreview] = useState<{ open: boolean; doc?: Doc; content?: string; type?: string }>(() => ({ open: false }))
  const uploadTitleRef = useRef<HTMLInputElement | null>(null)
  const uploadFileRef = useRef<HTMLInputElement | null>(null)
  const uploadLinkRef = useRef<HTMLInputElement | null>(null)
  const [uploadType, setUploadType] = useState<'file' | 'link'>('file')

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

  const loadDetail = async () => {
    if (!id) return
    setLoading(true)
    try {
      const resp = await fetch(`/company/api/get/${id}`, { credentials: 'include' as RequestCredentials })
      const json = await resp.json().catch(() => ({}))
      if (resp.ok && (json.code === 0 || json.data)) {
        const data = json.data || json
        form.setFieldsValue({
          companyId: data.id,
          companyName: data.company_name,
          companyType: String(data.company_type ?? ''),
          convertKey: data.convert_key,
          activateValue: data.activate_value,
          registerValue: data.register_value,
          day1Value: data.day1_value,
          payValue: data.pay_value,
          wakeValue: data.wake_value,
          day7Value: data.day7_value,
          orderValue: data.order_value,
          diyValue: data.diy_value,
        })
      } else {
        message.error(json?.message || '加载失败')
      }
    } catch {
      message.error('加载失败')
    } finally {
      setLoading(false)
    }
  }

  const loadNotes = async () => {
    if (!id) { setNotesContent(''); return }
    setNotesLoading(true)
    try {
      const resp = await fetch(`/company/api/notes/${id}`, { credentials: 'include' as RequestCredentials })
      const json = await resp.json().catch(() => ({}))
      if (resp.ok && json.code === 0) {
        setNotesContent(json?.data?.content || '')
      } else {
        setNotesContent('')
      }
    } catch {
      setNotesContent('')
    } finally {
      setNotesLoading(false)
    }
  }

  const loadDocs = async () => {
    if (!id) { setDocs([]); return }
    setDocsLoading(true)
    try {
      const resp = await fetch(`/api/documents/list?entityType=company&entityId=${id}`, { credentials: 'include' as RequestCredentials })
      const json = await resp.json().catch(() => ({}))
      if (resp.ok && json.code === 0) {
        const list: Doc[] = (json.data || []).map((d: any) => ({
          ...d,
          // 兼容后端两种字段：document_type=URL/FILE，file_type 可能为空
          file_type: d.document_type ? (d.document_type === 'URL' ? 'link' : (d.file_type || 'file')) : d.file_type,
        }))
        setDocs(list)
      } else {
        setDocs([])
      }
    } catch {
      setDocs([])
    } finally {
      setDocsLoading(false)
    }
  }

  useEffect(() => { loadDetail(); loadNotes(); loadDocs() }, [id])

  const onSave = async (values: any) => {
    // 从 Toast UI Editor 获取最新的内容
    let finalNotesContent = notesContent
    try {
      const inst: any = (editorRef.current as any)?.getInstance?.()
      if (inst) {
        const md = inst.getMarkdown() || ''
        if (md) finalNotesContent = md
      }
    } catch {}

    const body = new URLSearchParams()
    if (values.companyId) body.set('companyId', String(values.companyId))
    body.set('companyName', values.companyName)
    body.set('companyType', values.companyType)
    if (values.convertKey) body.set('convertKey', values.convertKey)
    if (values.activateValue) body.set('activateValue', values.activateValue)
    if (values.registerValue) body.set('registerValue', values.registerValue)
    if (values.day1Value) body.set('day1Value', values.day1Value)
    if (values.payValue) body.set('payValue', values.payValue)
    if (values.wakeValue) body.set('wakeValue', values.wakeValue)
    if (values.day7Value) body.set('day7Value', values.day7Value)
    if (values.orderValue) body.set('orderValue', values.orderValue)
    if (values.diyValue) body.set('diyValue', values.diyValue)
    if (finalNotesContent) body.set('notesContent', finalNotesContent)

    const isAdd = mode === 'add'
    const url = isAdd ? '/company/api/add' : '/company/api/update'
    try {
      const resp = await fetch(url, { method: 'POST', body, credentials: 'include' as RequestCredentials })
      const json = await resp.json().catch(() => ({}))
      if (resp.ok && (json.code === undefined || json.code === 0)) {
        message.success(isAdd ? '新增成功' : '保存成功')
        if (isAdd) {
          // 新增模式下，返回列表页，携带查询条件
          const searchParamsStr = buildReturnSearchParams()
          navigate(`/company${searchParamsStr ? '?' + searchParamsStr : ''}`)
        } else {
          // 编辑模式下，重新加载数据，保持在当前页面
          loadDetail()
          loadNotes()
          loadDocs()
        }
      } else {
        message.error(json?.message || '保存失败')
      }
    } catch {
      message.error('保存失败')
    }
  }

  // 构建返回列表页的查询条件参数
  const buildReturnSearchParams = () => {
    const params = new URLSearchParams()
    const searchCompanyId = searchParams.get('search_companyId')
    const searchCompanyName = searchParams.get('search_companyName')
    const selectedId = searchParams.get('selectedId')
    if (searchCompanyId) params.set('search_companyId', searchCompanyId)
    if (searchCompanyName) params.set('search_companyName', searchCompanyName)
    // 保存选中的记录ID
    if (selectedId) {
      params.set('selectedId', selectedId)
    } else if (id) {
      // 如果没有从列表页传递的selectedId，使用当前详情页的id
      params.set('selectedId', id)
    }
    return params.toString()
  }

  // 上传文档：支持文件与链接
  const handleUpload = async () => {
    if (!id) { message.warning('请先保存基本信息后再上传文档'); return }
    const title = uploadTitleRef.current?.value?.trim()
    if (!title) { message.warning('请输入文档标题'); return }

    if (uploadType === 'link') {
      const url = uploadLinkRef.current?.value?.trim()
      if (!url) { message.warning('请输入链接地址'); return }
      if (!/^https?:\/\//i.test(url)) { message.warning('请输入以 http(s) 开头的链接'); return }

      const formData = new FormData()
      formData.append('entityType', 'company')
      formData.append('entityId', id!)
      formData.append('title', title)
      // 新接口
      formData.append('documentType', 'URL')
      formData.append('url', url)
      // 兼容老接口字段
      formData.append('docType', 'link')
      formData.append('linkUrl', url)
      setUploading(true)
      try {
        const resp = await fetch('/api/documents/upload', { method: 'POST', body: formData, credentials: 'include' as RequestCredentials })
        const json = await resp.json().catch(() => ({}))
        if (resp.ok && json.code === 0) {
          message.success('链接已保存')
          if (uploadTitleRef.current) uploadTitleRef.current.value = ''
          if (uploadLinkRef.current) uploadLinkRef.current.value = ''
          loadDocs()
        } else {
          message.error(json?.message || '保存失败')
        }
      } catch {
        message.error('保存失败')
      } finally {
        setUploading(false)
      }
      return
    }

    // 文件上传
    const file = uploadFileRef.current?.files?.[0]
    if (!file) { message.warning('请选择文件'); return }
    if (file.size > 10 * 1024 * 1024) { message.warning('文件大小不能超过10MB'); return }

    const formData = new FormData()
    formData.append('file', file)
    formData.append('entityType', 'company')
    formData.append('entityId', id!)
    formData.append('title', title)
    // 新接口
    formData.append('documentType', 'FILE')

    setUploading(true)
    try {
      const resp = await fetch('/api/documents/upload', { method: 'POST', body: formData, credentials: 'include' as RequestCredentials })
      const json = await resp.json().catch(() => ({}))
      if (resp.ok && json.code === 0) {
        message.success('上传成功')
        if (uploadTitleRef.current) uploadTitleRef.current.value = ''
        if (uploadFileRef.current) uploadFileRef.current.value = ''
        loadDocs()
      } else {
        message.error(json?.message || '上传失败')
      }
    } catch {
      message.error('上传失败')
    } finally {
      setUploading(false)
    }
  }

  const handleDeleteDoc = async (docId: number) => {
    if (viewOnly) return
    if (!confirm('确定要删除这个文档吗？')) return
    try {
      const resp = await fetch(`/api/documents/delete/${docId}`, { method: 'POST', credentials: 'include' as RequestCredentials })
      const json = await resp.json().catch(() => ({}))
      if (resp.ok && json.code === 0) {
        message.success('删除成功')
        loadDocs()
      } else {
        message.error(json?.message || '删除失败')
      }
    } catch {
      message.error('删除失败')
    }
  }

  const handleDownloadDoc = (doc: Doc) => {
    const isLink = ((doc.file_type || '').toLowerCase() === 'link') || (doc.document_type === 'URL')
    if (isLink && doc.url) {
      window.open(doc.url, '_blank')
      return
    }
    window.open(`/api/documents/download/${doc.id}`, '_blank')
  }

  const handlePreviewDoc = async (doc: Doc) => {
    const type = (doc.file_type || '').toLowerCase()
    const isLink = type === 'link' || doc.document_type === 'URL'
    if (isLink && doc.url) {
      window.open(doc.url, '_blank'); return
    }
    if (type === 'pdf') {
      setPreview({ open: true, doc, type: 'pdf', content: `/api/documents/download/${doc.id}` })
      return
    }
    if (type === 'txt') {
      try {
        const resp = await fetch(`/api/documents/download/${doc.id}`, { credentials: 'include' as RequestCredentials })
        const txt = await resp.text()
        setPreview({ open: true, doc, type: 'txt', content: txt })
      } catch (e: any) {
        message.error('预览失败')
      }
      return
    }
    message.info('此文件类型暂不支持在线预览，请下载查看')
  }

  const docColumns: ColumnsType<Doc> = useMemo(() => [
    { title: '文档名称', dataIndex: 'title', key: 'title' },
    { title: '操作', key: 'action', width: 240, render: (_, r) => (
      <Space>
        <Button size="small" onClick={() => handlePreviewDoc(r)}>预览</Button>
        <Button size="small" onClick={() => handleDownloadDoc(r)}>打开/下载</Button>
        {!viewOnly && <Button size="small" danger onClick={() => handleDeleteDoc(r.id)}>删除</Button>}
      </Space>
    ) },
  ], [viewOnly])

  const formatSize = (bytes?: number) => {
    if (!bytes) return '-'
    const k = 1024
    const sizes = ['B', 'KB', 'MB', 'GB']
    const i = Math.floor(Math.log(bytes) / Math.log(k))
    return `${(bytes / Math.pow(k, i)).toFixed(2)} ${sizes[i]}`
  }

  const basicForm = (
    <Form form={form} layout="vertical" onFinish={onSave} disabled={viewOnly}>
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
        <Form.Item name="companyId" label="ID"><Input disabled /></Form.Item>
        <Form.Item name="companyName" label="公司名称" rules={[{ required: true, message: '请输入公司名称' }]}><Input placeholder="公司名称" /></Form.Item>
        <Form.Item name="companyType" label="公司类型" rules={[{ required: true, message: '请选择公司类型' }]}>
          <Select placeholder="请选择" options={[{ value: '1', label: '官方' }, { value: '2', label: '代理' }]} />
        </Form.Item>
        <Form.Item name="convertKey" label="转化字段"><Input /></Form.Item>
        <Form.Item name="activateValue" label="激活值"><Input /></Form.Item>
        <Form.Item name="day1Value" label="次留值"><Input /></Form.Item>
        <Form.Item name="wakeValue" label="唤醒值"><Input /></Form.Item>
        <Form.Item name="orderValue" label="下单值"><Input /></Form.Item>
        <Form.Item name="registerValue" label="注册值"><Input /></Form.Item>
        <Form.Item name="payValue" label="付费值"><Input /></Form.Item>
        <Form.Item name="day7Value" label="周留值"><Input /></Form.Item>
        <Form.Item name="diyValue" label="关键行为"><Input /></Form.Item>
      </div>
    </Form>
  )

  const docsPanel = (
    <div>
      {!viewOnly && (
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
              <input ref={uploadFileRef} type="file" />
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column' }}>
              <label style={{ fontSize: 12, color: '#666' }}>链接地址</label>
              <input ref={uploadLinkRef} placeholder="https://" style={{ padding: 8, border: '1px solid #d9d9d9', borderRadius: 4, width: 320 }} />
            </div>
          )}
          <Button type="primary" loading={uploading} onClick={handleUpload}>提交</Button>
        </div>
      )}
      <Table
        rowKey={(r) => String(r.id)}
        loading={docsLoading}
        dataSource={docs}
        columns={docColumns}
        pagination={false}
      />
      <Modal open={preview.open} onCancel={() => setPreview({ open: false })} footer={null} title={preview.doc?.title} width={900}>
        {preview.type === 'pdf' && (
          <iframe src={preview.content} style={{ width: '100%', height: 600, border: 'none' }} />
        )}
        {preview.type === 'txt' && (
          <pre style={{ whiteSpace: 'pre-wrap' }}>{preview.content}</pre>
        )}
        {!preview.type && <div>此文件类型暂不支持在线预览</div>}
      </Modal>
    </div>
  )

  const handleNotesChange = () => {
    const inst: any = (editorRef.current as any)?.getInstance?.()
    if (inst) {
      try { 
        const md = inst.getMarkdown() || ''
        setNotesContent(md)
      } catch {}
    }
  }

  const notesPanel = (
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
              onChange={handleNotesChange}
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
  )

  const leftTabsItems = useMemo(() => {
    const items: any[] = [
      { key: 'basic', label: '基本信息', children: basicForm },
      { key: 'docs', label: '文档', children: docsPanel },
    ]
    if (isSmallScreen) {
      items.push({ key: 'notes', label: '注意事项', children: notesPanel })
    }
    return items
  }, [isSmallScreen, viewOnly, notesLoading, notesContent, uploadType, docsLoading, docs, preview])

  return (
    <Card title={`广告主详情 ${viewOnly ? '（查看）' : mode === 'add' ? '（新增）' : '（编辑）'}`} loading={loading}
          style={{ minHeight: 'calc(100vh - 60px - 32px)' }}
          extra={(
            <Space>
              <Button onClick={() => {
                const searchParamsStr = buildReturnSearchParams()
                navigate(`/company${searchParamsStr ? '?' + searchParamsStr : ''}`)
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
    </Card>
  )
}


