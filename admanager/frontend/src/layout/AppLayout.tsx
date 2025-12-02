import React, { useState, useEffect } from 'react'
import { Layout, Menu, Button, App, Dropdown, Grid } from 'antd'
import { 
  MenuFoldOutlined, MenuUnfoldOutlined, HomeOutlined, DollarOutlined, 
  UserOutlined, VideoCameraOutlined, FundProjectionScreenOutlined, AimOutlined, 
  SwapOutlined, PieChartOutlined, BarChartOutlined, LineChartOutlined, 
  AccountBookOutlined, LogoutOutlined
} from '@ant-design/icons'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'

const { Header, Sider, Content } = Layout

export default function AppLayout() {
  // 从 localStorage 读取保存的导航栏状态
  const [collapsed, setCollapsed] = useState(() => {
    const saved = localStorage.getItem('siderCollapsed')
    return saved ? JSON.parse(saved) : false
  })
  const location = useLocation()
  const navigate = useNavigate()
  const { message } = App.useApp()
  const screens = Grid.useBreakpoint()
  const isMobile = !screens.md // 小于 md 视为移动端
  
  // 用户角色状态
  const [userRoles, setUserRoles] = useState<string[]>([])
  const [rolesLoading, setRolesLoading] = useState(true)
  // 用户信息状态
  const [userInfo, setUserInfo] = useState<{ userName?: string; realName?: string }>({})
  
  // 获取用户角色信息
  useEffect(() => {
    const fetchUserRoles = async () => {
      try {
        const resp = await fetch('/myUser.do', { credentials: 'include' as RequestCredentials })
        if (resp.ok) {
          const data = await resp.json()
          const roles = Array.isArray(data.roles) ? data.roles : []
          setUserRoles(roles)
          // 同时保存用户信息
          setUserInfo({
            userName: data.userName || '',
            realName: data.realName || ''
          })
        }
      } catch (e) {
        console.error('获取用户角色失败:', e)
      } finally {
        setRolesLoading(false)
      }
    }
    fetchUserRoles()
  }, [])
  
  // 判断是否为 report 角色
  const isReportRole = userRoles.includes('report')

  // 当导航栏状态改变时，保存到 localStorage
  useEffect(() => {
    localStorage.setItem('siderCollapsed', JSON.stringify(collapsed))
  }, [collapsed])

  const path = location.pathname
  
  // 从 localStorage 读取保存的展开菜单状态
  const [openKeys, setOpenKeys] = useState<string[]>(() => {
    const saved = localStorage.getItem('menuOpenKeys')
    const savedKeys = saved ? JSON.parse(saved) : []
    
    // 根据当前路径自动展开对应的父菜单
    const autoOpenKeys: string[] = []
    if (
      path.startsWith('/company') || 
      path.startsWith('/channel') || 
      path.startsWith('/ad-promotion') ||
      path.startsWith('/ad-promotion-external') ||
      path.startsWith('/click-record') ||
      path.startsWith('/convert-record') ||
      path.startsWith('/admin/clickStat') ||
      path.startsWith('/admin/adReportOpen') ||
      path.startsWith('/admin/adReport') ||
      path.startsWith('/admin/adReportExternal') ||
      path.startsWith('/admin/adReportOpenExternal') ||
      path.startsWith('/rtaStat')
    ) {
      autoOpenKeys.push('ad-section')
    }
    if (path.startsWith('/account') || path.startsWith('/auth-user')) {
      autoOpenKeys.push('account-section')
    }
    
    // 如果保存的展开菜单不为空，优先使用；否则根据当前路径自动展开
    return savedKeys.length > 0 ? savedKeys : autoOpenKeys
  })

  // 当页面路径变化时，自动展开对应的父菜单
  useEffect(() => {
    const autoOpenKeys: string[] = []
    if (
      path.startsWith('/company') || 
      path.startsWith('/channel') || 
      path.startsWith('/ad-promotion') ||
      path.startsWith('/ad-promotion-external') ||
      path.startsWith('/click-record') ||
      path.startsWith('/convert-record') ||
      path.startsWith('/admin/clickStat') ||
      path.startsWith('/admin/adReportOpen') ||
      path.startsWith('/admin/adReport') ||
      path.startsWith('/admin/adReportExternal') ||
      path.startsWith('/admin/adReportOpenExternal') ||
      path.startsWith('/rtaStat')
    ) {
      autoOpenKeys.push('ad-section')
    }
    if (path.startsWith('/account') || path.startsWith('/auth-user')) {
      autoOpenKeys.push('account-section')
    }
    if (autoOpenKeys.length > 0) {
      setOpenKeys(autoOpenKeys)
    }
  }, [path])

  // 当展开菜单改变时，保存到 localStorage
  useEffect(() => {
    if (openKeys.length > 0) {
      localStorage.setItem('menuOpenKeys', JSON.stringify(openKeys))
    }
  }, [openKeys])

  const selectedKeys = [
    path === '/' ? 'home' :
    path.startsWith('/auth-user') ? 'auth-user' :
    path.startsWith('/company') ? 'company' :
    path.startsWith('/channel') ? 'channel' :
    path.startsWith('/ad-promotion-external') ? 'ad-external' :
    path.startsWith('/ad-promotion') ? 'ad' :
    path.startsWith('/click-record') ? 'click' :
    path.startsWith('/convert-record') ? 'convert' :
    path.startsWith('/admin/clickStat') ? 'r1' :
    path.startsWith('/admin/adReportOpenExternal') ? 'r4-external' :
    path.startsWith('/admin/adReportOpen') ? 'r4' :
    path.startsWith('/admin/adReportExternal') ? 'r3-external' :
    path.startsWith('/admin/adReport') ? 'r3' :
    path.startsWith('/rtaStat') ? 'r5' : 'home'
  ]

  const handleLogout = async () => {
    if (!confirm('确定退出登录？')) return
    try {
      await fetch('/logout.do', { method: 'POST', credentials: 'include' as RequestCredentials })
    } catch {}
    message.success('已退出')
    navigate('/login', { replace: true })
  }

  // 用户下拉菜单
  const userMenuItems = [
    {
      key: 'logout',
      label: '退出',
      icon: <LogoutOutlined />
    }
  ]

  const handleUserMenuClick = ({ key }: { key: string }) => {
    if (key === 'logout') {
      handleLogout()
    }
  }

  return (
    <Layout style={{ minHeight: '100vh' }}>
      {/* 全局样式：隐藏 Sider 自动创建的 Drawer，避免出现浮动导航栏 */}
      <style>{`
        /* 只隐藏由 Layout Sider 创建的 Drawer，不影响其他 Drawer 组件 */
        .ant-layout-has-sider .ant-drawer-left {
          display: none !important;
        }
        .ant-layout-has-sider .ant-drawer-left .ant-drawer-mask {
          display: none !important;
        }
        .ant-layout-has-sider .ant-drawer-left .ant-drawer-content-wrapper {
          display: none !important;
        }
      `}</style>

      {/* 固定在页面左上角的折叠按钮 */}
      <Button
        type="primary"
        aria-label={collapsed ? '展开侧边栏' : '收起侧边栏'}
        style={{
          position: 'fixed',
          top: 12,
          left: 12,
          zIndex: 1001,
          border: 'none',
        }}
        icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
        onClick={() => setCollapsed(!collapsed)}
      />

      {/* 移动端展开时的遮罩层 */}
      {isMobile && !collapsed && (
        <div
          style={{
            position: 'fixed',
            top: 0,
            left: 0,
            right: 0,
            bottom: 0,
            backgroundColor: 'rgba(0, 0, 0, 0.45)',
            zIndex: 999,
          }}
          onClick={() => setCollapsed(true)}
        />
      )}

      <Header style={{ background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)', color: '#fff', display: 'flex', justifyContent: 'space-between', alignItems: 'center', height: 60, padding: '10px 12px 10px 56px', boxShadow: '0 2px 10px rgba(0,0,0,0.1)' }}>
        <div style={{ display: 'flex', alignItems: 'baseline' }}>
          <span style={{ fontWeight: 800, fontSize: 24, letterSpacing: 1 }}>Alliance Ads</span>
          <span style={{ marginLeft: 12, fontWeight: 600 }}>管理后台</span>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Button type="text" style={{ color: '#fff' }} onClick={() => window.location.reload()}>刷新</Button>
          <Dropdown menu={{ items: userMenuItems, onClick: handleUserMenuClick }} placement="bottomRight">
            <Button type="text" style={{ color: '#fff', display: 'flex', alignItems: 'center', gap: 4 }}>
              <UserOutlined />
              <span>{userInfo.realName || userInfo.userName || '用户'}</span>
            </Button>
          </Dropdown>
        </div>
      </Header>
      <Layout>
        <Sider
          collapsed={collapsed}
          theme="dark"
          width={200}
          style={{ 
            background: '#2f4050', 
            zIndex: isMobile && !collapsed ? 1000 : undefined,
            // 强制在移动端也使用嵌入模式，而不是浮动 Drawer
            position: isMobile && !collapsed ? 'fixed' : 'relative',
            height: isMobile && !collapsed ? '100vh' : undefined,
            top: isMobile && !collapsed ? 0 : undefined,
            left: isMobile && !collapsed ? 0 : undefined,
          }}
          // 完全禁用 breakpoint，避免自动转换为 Drawer
          breakpoint={undefined}
          collapsedWidth={0}
          trigger={null}
          zeroWidthTriggerStyle={{ display: 'none' }}
        >
            {!rolesLoading && !collapsed && (
              <Menu
                theme="dark"
                mode="inline"
                selectedKeys={selectedKeys}
                openKeys={openKeys}
                onOpenChange={setOpenKeys}
                style={{ background: '#2f4050' }}
                items={(() => {
                  // report 角色只显示外投相关菜单，不显示首页
                  if (isReportRole) {
                    return [
                      {
                        key: 'ad-section',
                        label: '广告推广',
                        icon: <DollarOutlined />,
                        children: [
                          { key: 'ad-external', label: '广告外投', icon: <FundProjectionScreenOutlined />, onClick: () => navigate('/ad-promotion-external') },
                          { key: 'r3-external', label: '广告外投报表', icon: <LineChartOutlined />, onClick: () => navigate('/admin/adReportExternal') },
                          { key: 'r4-external', label: '媒体外投报表', icon: <LineChartOutlined />, onClick: () => navigate('/admin/adReportOpenExternal') },
                        ]
                      }
                    ]
                  }
                  
                  // 其他角色显示完整菜单
                  return [
                    { key: 'home', label: '首页', icon: <HomeOutlined />, onClick: () => navigate('/') },
                    {
                      key: 'ad-section',
                      label: '广告推广',
                      icon: <DollarOutlined />,
                      children: [
                        { key: 'company', label: '广告主', icon: <UserOutlined />, onClick: () => navigate('/company') },
                        { key: 'channel', label: '媒体', icon: <VideoCameraOutlined />, onClick: () => navigate('/channel') },
                        { key: 'ad', label: '广告投放', icon: <FundProjectionScreenOutlined />, onClick: () => navigate('/ad-promotion') },
                        { key: 'ad-external', label: '广告外投', icon: <FundProjectionScreenOutlined />, onClick: () => navigate('/ad-promotion-external') },
                        { key: 'click', label: '点击记录', icon: <AimOutlined />, onClick: () => navigate('/click-record') },
                        { key: 'convert', label: '转化记录', icon: <SwapOutlined />, onClick: () => navigate('/convert-record') },
                        { key: 'r1', label: '点击监控', icon: <BarChartOutlined />, onClick: () => navigate('/admin/clickStat') },
                        { key: 'r3', label: '广告报表', icon: <LineChartOutlined />, onClick: () => navigate('/admin/adReport') },
                        { key: 'r3-external', label: '广告外投报表', icon: <LineChartOutlined />, onClick: () => navigate('/admin/adReportExternal') },
                        { key: 'r4', label: '媒体报表', icon: <LineChartOutlined />, onClick: () => navigate('/admin/adReportOpen') },
                        { key: 'r4-external', label: '媒体外投报表', icon: <LineChartOutlined />, onClick: () => navigate('/admin/adReportOpenExternal') },
                        { key: 'r5', label: 'RTA监控', icon: <LineChartOutlined />, onClick: () => navigate('/rtaStat') },
                      ]
                    },
                    {
                      key: 'account-section',
                      label: '账户管理',
                      icon: <AccountBookOutlined />,
                      children: [
                        { key: 'auth-user', label: '授权用户管理', icon: <UserOutlined />, onClick: () => navigate('/auth-user') },
                      ]
                    }
                  ]
                })()}
              />
            )}
          </Sider>
        <Content style={{ padding: 16, minHeight: 'calc(100vh - 60px)' }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  )
}