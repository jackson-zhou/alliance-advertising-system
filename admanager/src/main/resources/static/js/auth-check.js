/**
 * 统一的登录状态检查工具
 * 当用户未登录时，强制刷新整个页面到登录页面
 */

// 检查用户登录状态
function checkLoginStatus() {
    return fetch('/api/user/checkLogin', {
        method: 'GET',
        credentials: 'same-origin' // 确保发送cookies
    })
    .then(response => {
        if (response.status === 401 || response.status === 403) {
            // 服务器返回未授权状态
            redirectToLogin();
            return false;
        }
        return response.json();
    })
    .then(data => {
        if (data && data.success === false) {
            // 用户未登录
            redirectToLogin();
            return false;
        }
        return true;
    })
    .catch(error => {
        console.error('登录状态检查失败:', error);
        // 网络错误时也重定向到登录页面
        redirectToLogin();
        return false;
    });
}

// 重定向到登录页面
function redirectToLogin() {
    // 强制刷新整个页面到登录页面
    window.location.href = '/loginController.do?normalMode';
}

// 页面加载时自动检查登录状态
function initAuthCheck() {
    // 检查当前页面是否已经是登录页面
    if (window.location.pathname.includes('loginController.do') || 
        window.location.pathname === '/login.html') {
        return; // 登录页面不需要检查
    }
    
    // 检查登录状态
    checkLoginStatus().then(isLoggedIn => {
        if (!isLoggedIn) {
            console.log('用户未登录，重定向到登录页面');
        }
    });
}

// 在页面加载完成后自动执行登录检查
document.addEventListener('DOMContentLoaded', function() {
    // 延迟一点时间确保页面完全加载
    setTimeout(initAuthCheck, 100);
});

// 导出函数供其他脚本使用
window.checkLoginStatus = checkLoginStatus;
window.redirectToLogin = redirectToLogin;
window.initAuthCheck = initAuthCheck;
