import React, { useEffect, useState, useMemo, useRef } from 'react'
import { Card, Form, Input, Button, message, Modal, Table, Space, Select } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useSearchParams, useNavigate } from 'react-router-dom'
import dayjs from 'dayjs'

type AdPromotionDetail = {
  id?: number
  ad_id?: number
  ad_name?: string
  company_id?: number
  channel_id?: number
  gen_trace_url?: string
  gen_expose_url?: string
  deep_link?: string
}

type Doc = { id: number; title: string; file_type?: string; document_type?: string; file_size?: number; create_time?: string; download_count?: number; url?: string }

export default function AdPromotionExternalDetail() {
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const id = searchParams.get('id')
  const viewOnly = true // 强制查看模式

  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<AdPromotionDetail | null>(null)
  const [form] = Form.useForm()

  // Documents
  const [docs, setDocs] = useState<Doc[]>([])
  const [docsLoading, setDocsLoading] = useState(false)
  const [uploading, setUploading] = useState(false)
  const [preview, setPreview] = useState<{ open: boolean; doc?: Doc; content?: string; type?: string }>(() => ({ open: false }))
  const uploadTitleRef = useRef<HTMLInputElement | null>(null)
  const uploadFileRef = useRef<HTMLInputElement | null>(null)
  const uploadLinkRef = useRef<HTMLInputElement | null>(null)
  const [uploadType, setUploadType] = useState<'file' | 'link'>('file')

  // User roles
  const [userRoles, setUserRoles] = useState<string[]>([])
  const isReportRole = useMemo(() => userRoles.includes('report'), [userRoles])

  // Layout: 两栏与拖拽
  const containerRef = useRef<HTMLDivElement | null>(null)
  const [isSmallScreen, setIsSmallScreen] = useState(false)
  const [leftWidth, setLeftWidth] = useState<number | undefined>(undefined)
  const dragStateRef = useRef<{ dragging: boolean; startX: number; startLeftWidth: number }>({ dragging: false, startX: 0, startLeftWidth: 0 })

  useEffect(() => {
    loadData()
    loadUserRoles()
    loadDocs()
  }, [id])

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

  const loadUserRoles = async () => {
    try {
      const resp = await fetch('/myUser.do', { credentials: 'include' as RequestCredentials })
      if (resp.ok) {
        const data = await resp.json()
        const roles = Array.isArray(data.roles) ? data.roles : []
        setUserRoles(roles)
      }
    } catch (e) {
      console.error('获取用户角色失败:', e)
    }
  }

  const loadData = async () => {
    if (!id) return
    setLoading(true)
    try {
      // 后端API期望的参数名是adId，而不是id
      const resp = await fetch(`/ad-promotion/api/list?page=1&rows=1&adId=${id}`)
      const json = await resp.json()
      const list = Array.isArray(json?.data) ? json.data : []
      const item = list[0] || null
      setData(item)
      if (item) {
        form.setFieldsValue({
          id: item.id,
          ad_id: item.ad_id,
          ad_name: item.ad_name,
          gen_trace_url: item.gen_trace_url,
          gen_expose_url: item.gen_expose_url,
          deep_link: item.deep_link,
        })
      }
    } catch (e) {
      message.error('加载失败')
    } finally {
      setLoading(false)
    }
  }

  // 构建返回列表页的查询条件参数
  const buildReturnSearchParams = () => {
    const params = new URLSearchParams()
    const searchAdId = searchParams.get('search_adId')
    const searchAdName = searchParams.get('search_adName')
    const selectedId = searchParams.get('selectedId')
    if (searchAdId) params.set('search_adId', searchAdId)
    if (searchAdName) params.set('search_adName', searchAdName)
    // 保存选中的记录ID
    if (selectedId) {
      params.set('selectedId', selectedId)
    } else if (id) {
      // 如果没有从列表页传递的selectedId，使用当前详情页的id
      params.set('selectedId', id)
    }
    return params.toString()
  }

  const loadDocs = async () => {
    setDocsLoading(true)
    try {
      const resp = await fetch(`/api/documents/list/external`, { credentials: 'include' as RequestCredentials })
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

  // 上传文档：支持文件与链接
  const handleUpload = async () => {
    if (isReportRole) {
      message.warning('report角色无权上传文档')
      return
    }
    const title = uploadTitleRef.current?.value?.trim()
    if (!title) { message.warning('请输入文档标题'); return }

    if (uploadType === 'link') {
      const url = uploadLinkRef.current?.value?.trim()
      if (!url) { message.warning('请输入链接地址'); return }
      if (!/^https?:\/\//i.test(url)) { message.warning('请输入以 http(s) 开头的链接'); return }

      const formData = new FormData()
      formData.append('entityType', 'ad-promotion-external')
      formData.append('entityId', '0')
      formData.append('title', title)
      formData.append('documentType', 'URL')
      formData.append('url', url)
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
    formData.append('entityType', 'ad-promotion-external')
    formData.append('entityId', '0')
    formData.append('title', title)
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
    if (isReportRole) {
      message.warning('report角色无权删除文档')
      return
    }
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

  const formatSize = (bytes?: number) => {
    if (!bytes) return '-'
    const k = 1024
    const sizes = ['B', 'KB', 'MB', 'GB']
    const i = Math.floor(Math.log(bytes) / Math.log(k))
    return `${(bytes / Math.pow(k, i)).toFixed(2)} ${sizes[i]}`
  }

  const docColumns: ColumnsType<Doc> = useMemo(() => [
    { title: '文档名称', dataIndex: 'title', key: 'title' },
    { title: '操作', key: 'action', width: 240, render: (_, r) => (
      <Space>
        <Button size="small" onClick={() => handlePreviewDoc(r)}>预览</Button>
        <Button size="small" onClick={() => handleDownloadDoc(r)}>打开/下载</Button>
        {!isReportRole && <Button size="small" danger onClick={() => handleDeleteDoc(r.id)}>删除</Button>}
      </Space>
    ) },
  ], [isReportRole])

  const basicForm = (
    <Form
      form={form}
      layout="vertical"
      disabled={viewOnly}
    >
      <Form.Item name="ad_id" style={{ display: 'none' }}>
        <Input />
      </Form.Item>
      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
        <Form.Item label="广告ID" name="ad_id">
          <Input readOnly />
        </Form.Item>
        <Form.Item label="广告名" name="ad_name">
          <Input readOnly />
        </Form.Item>
      </div>

      <Form.Item label="媒体监测链接" name="gen_trace_url">
        <Input.TextArea rows={6} readOnly placeholder="媒体监测链接" />
      </Form.Item>
      <Form.Item label="媒体曝光链接" name="gen_expose_url">
        <Input.TextArea rows={6} readOnly placeholder="媒体曝光链接" />
      </Form.Item>
      <Form.Item label="deep link" name="deep_link">
        <Input.TextArea rows={6} readOnly placeholder="deep link" />
      </Form.Item>
    </Form>
  )

  const docsPanel = (
    <div style={{ padding: 20, height: '100%', display: 'flex', flexDirection: 'column' }}>
      <div style={{ marginBottom: 16 }}>
        <h3 style={{ margin: 0, fontSize: 16 }}>文档</h3>
      </div>
      <div style={{ flex: 1, overflow: 'auto' }}>
      {!isReportRole && (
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
      </div>
    </div>
  )

  return (
    <>
    <Card
      title="广告外投详情（查看）"
      loading={loading}
      style={{ minHeight: 'calc(100vh - 60px - 32px)' }}
      extra={
        <div style={{ display: 'flex', gap: 8 }}>
          <Button onClick={() => {
            const searchParamsStr = buildReturnSearchParams()
            navigate(`/ad-promotion-external${searchParamsStr ? '?' + searchParamsStr : ''}`)
          }}>返回列表</Button>
        </div>
      }
    >
      <div ref={containerRef} style={{ display: 'flex', gap: 0, height: 'calc(100vh - 160px)', position: 'relative', flexDirection: isSmallScreen ? 'column' as const : 'row' as const, overflow: 'hidden' }}>
        <div className="left-column" style={{ flex: isSmallScreen ? '1 1 auto' : (leftWidth ? 'none' : '2 2 66.67%'), width: leftWidth ? leftWidth : undefined, minWidth: 300, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
          <div style={{ flex: 1, overflow: 'auto', padding: 20 }}>
            {basicForm}
          </div>
        </div>
        {!isSmallScreen && (
          <div onMouseDown={onStartDrag} style={{ width: 8, background: '#e8e8e8', cursor: 'col-resize', position: 'relative', flexShrink: 0 }} />
        )}
        {!isSmallScreen && (
          <div className="right-column" style={{ flex: leftWidth ? 'none' : '1 1 33.33%', minWidth: 300, overflow: 'auto' }}>
            {docsPanel}
          </div>
        )}
        {isSmallScreen && (
          <div style={{ marginTop: 16 }}>
            {docsPanel}
          </div>
        )}
      </div>
    </Card>
    <Modal open={preview.open} onCancel={() => setPreview({ open: false })} footer={null} title={preview.doc?.title} width={900}>
      {preview.type === 'pdf' && (
        <iframe src={preview.content} style={{ width: '100%', height: 600, border: 'none' }} />
      )}
      {preview.type === 'txt' && (
        <pre style={{ whiteSpace: 'pre-wrap' }}>{preview.content}</pre>
      )}
      {!preview.type && <div>此文件类型暂不支持在线预览</div>}
    </Modal>
    </>
  )
}
