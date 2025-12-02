import React, { useEffect, useState } from 'react'
import ReactDOM from 'react-dom/client'
import { ConfigProvider, Spin, App as AntdApp } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import Login from './pages/Login'
import Home from './pages/Home'
import ClickRecord from './pages/ClickRecord'
import ChannelList from './pages/ChannelList'
import CompanyList from './pages/CompanyList'
import AdPromotionList from './pages/AdPromotionList'
import ConvertRecordList from './pages/ConvertRecordList'
import ClickStat from './pages/ClickStat'
import ConvertStat from './pages/ConvertStat'
import AdReport from './pages/AdReport'
import AdReportOpen from './pages/AdReportOpen'
import AdDeclineAnalysis from './pages/AdDeclineAnalysis'
import About from './pages/About'
import Dashboard from './pages/Dashboard'
import Health from './pages/Health'
import RtaStat from './pages/RtaStat'
import OriginalTest from './pages/OriginalTest'
import AppLayout from './layout/AppLayout'
import CompanyDetail from './pages/CompanyDetail'
import ChannelDetail from './pages/ChannelDetail'
import AdPromotionDetail from './pages/AdPromotionDetail'
import AdPromotionExternalList from './pages/AdPromotionExternalList'
import AdPromotionExternalDetail from './pages/AdPromotionExternalDetail'
import AdReportExternal from './pages/AdReportExternal'
import AdReportOpenExternal from './pages/AdReportOpenExternal'
import AuthUserList from './pages/AuthUserList'
import AuthUserDetail from './pages/AuthUserDetail'

function RequireAuth({ children }: { children: JSX.Element }) {
  const [state, setState] = useState<'checking' | 'authed' | 'unauthed'>('checking')

  useEffect(() => {
    (async () => {
      try {
        const resp = await fetch('/myUser.do', { credentials: 'include' as RequestCredentials })
        if (resp.status === 401) {
          setState('unauthed')
          return
        }
        if (resp.ok) {
          const data = await resp.json().catch(() => ({}))
          if (data && Object.keys(data || {}).length > 0) {
            setState('authed')
            return
          }
        }
      } catch (e) {
        // 网络异常按未登录处理
        console.error('Auth check failed:', e)
      }
      setState('unauthed')
    })()
  }, [])

  if (state === 'checking') {
    return (
      <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>
        <Spin size="large" tip="检查登录状态..." />
      </div>
    )
  }
  if (state === 'unauthed') {
    return <Navigate to="/login" replace />
  }
  return children
}

function RequireReportRole({ children }: { children: JSX.Element }) {
  const [state, setState] = useState<'checking' | 'authorized' | 'unauthorized'>('checking')

  useEffect(() => {
    (async () => {
      try {
        const resp = await fetch('/myUser.do', { credentials: 'include' as RequestCredentials })
        if (resp.status === 401) {
          setState('unauthorized')
          return
        }
        if (resp.ok) {
          const data = await resp.json().catch(() => ({}))
          const roles = Array.isArray(data?.roles) ? data.roles : []
          if (roles.includes('report')) {
            setState('authorized')
            return
          }
        }
      } catch (e) {
        console.error('Role check failed:', e)
      }
      setState('unauthorized')
    })()
  }, [])

  if (state === 'checking') {
    return (
      <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>
        <Spin size="large" tip="检查权限..." />
      </div>
    )
  }
  if (state === 'unauthorized') {
    return <Navigate to="/" replace />
  }
  return children
}

ReactDOM.createRoot(document.getElementById('root') as HTMLElement).render(
  <ConfigProvider locale={zhCN} theme={{ token: { colorPrimary: '#667eea', colorInfo: '#667eea', borderRadius: 8 } }}>
    <AntdApp>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/" element={<RequireAuth><AppLayout /></RequireAuth>}>
            <Route index element={<Home />} />
            <Route path="click-record" element={<ClickRecord />} />
            <Route path="channel" element={<ChannelList />} />
            <Route path="company" element={<CompanyList />} />
            <Route path="media" element={<MediaList />} />
            <Route path="ad-promotion" element={<AdPromotionList />} />
            <Route path="convert-record" element={<ConvertRecordList />} />
            <Route path="company_detail" element={<CompanyDetail />} />
            <Route path="channel_detail" element={<ChannelDetail />} />
            <Route path="ad-promotion-detail" element={<AdPromotionDetail />} />
            <Route path="ad-promotion-external" element={<AdPromotionExternalList />} />
            <Route path="ad-promotion-external-detail" element={<AdPromotionExternalDetail />} />
            <Route path="admin/clickStat" element={<ClickStat />} />
            <Route path="admin/convertStat" element={<ConvertStat />} />
            <Route path="admin/adReport" element={<AdReport />} />
            <Route path="admin/adReportOpen" element={<AdReportOpen />} />
            <Route path="admin/adReportExternal" element={<AdReportExternal />} />
            <Route path="admin/adReportOpenExternal" element={<AdReportOpenExternal />} />
            <Route path="admin/adDeclineAnalysis" element={<AdDeclineAnalysis />} />
            <Route path="auth-user" element={<AuthUserList />} />
            <Route path="auth-user-detail" element={<AuthUserDetail />} />
            <Route path="about" element={<About />} />
            <Route path="dashboard" element={<Dashboard />} />
            <Route path="health" element={<Health />} />
            <Route path="rtaStat" element={<RtaStat />} />
            <Route path="original-test" element={<OriginalTest />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AntdApp>
  </ConfigProvider>
)
