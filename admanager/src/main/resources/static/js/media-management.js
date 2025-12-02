// 媒体管理通用JavaScript函数
// 支持独立页面和嵌入标签页两种模式

// 全局变量 - 使用var避免重复声明错误
var currentPage = 1;
var pageSize = 10;
var currentSort = 'id';
var currentOrder = 'desc';
var selectedChannelId = null;
var isEmbedded = false; // 是否为嵌入模式

// 默认列宽配置
const DEFAULT_COLUMN_WIDTHS = {
    0: 50,    // #
    1: 60,    // ID
    2: 120,   // 媒体名
    3: 100,   // 类型
    4: 100,   // 转化字段
    5: 80,    // 激活
    6: 80,    // 注册
    7: 80,    // 次留
    8: 80,    // 付费
    9: 80,    // 唤醒
    10: 80,   // 周留
    11: 80,   // 下单
    12: 100,  // 关键行为
    13: 100,  // 创建人
    14: 120,  // 创建时间
    15: 100,  // 编辑人
    16: 120,  // 编辑时间
    17: 140   // 操作
};

const COLUMN_WIDTHS_COOKIE = 'media_table_column_widths';

// Cookie 操作函数
function setCookie(name, value, days = 365) {
    const expires = new Date();
    expires.setTime(expires.getTime() + days * 24 * 60 * 60 * 1000);
    document.cookie = `${name}=${value};expires=${expires.toUTCString()};path=/`;
}

function getCookie(name) {
    const nameEQ = name + "=";
    const ca = document.cookie.split(';');
    for (let i = 0; i < ca.length; i++) {
        let c = ca[i];
        while (c.charAt(0) === ' ') c = c.substring(1, c.length);
        if (c.indexOf(nameEQ) === 0) return c.substring(nameEQ.length, c.length);
    }
    return null;
}

// 保存列宽到 Cookie
function saveColumnWidths() {
    const table = document.querySelector('.ant-table');
    if (!table) return;
    
    const ths = table.querySelectorAll('thead th');
    const widths = {};
    
    ths.forEach((th, index) => {
        widths[index] = th.offsetWidth;
    });
    
    setCookie(COLUMN_WIDTHS_COOKIE, JSON.stringify(widths));
}

// 从 Cookie 恢复列宽
function restoreColumnWidths() {
    const savedWidths = getCookie(COLUMN_WIDTHS_COOKIE);
    if (!savedWidths) return;
    
    try {
        const widths = JSON.parse(savedWidths);
        applyColumnWidths(widths);
    } catch (e) {
        console.error('解析列宽数据失败', e);
    }
}

// 应用列宽
function applyColumnWidths(widths) {
    const table = document.querySelector('.ant-table');
    if (!table) return;
    
    const ths = table.querySelectorAll('thead th');
    const tds = table.querySelectorAll('tbody td');
    
    ths.forEach((th, index) => {
        if (widths[index]) {
            th.style.width = widths[index] + 'px';
            th.style.minWidth = widths[index] + 'px';
            th.style.maxWidth = widths[index] + 'px';
        }
    });
    
    // 同时设置对应的 td 宽度
    const columnCount = ths.length;
    tds.forEach((td, index) => {
        const colIndex = index % columnCount;
        if (widths[colIndex]) {
            td.style.width = widths[colIndex] + 'px';
            td.style.minWidth = widths[colIndex] + 'px';
            td.style.maxWidth = widths[colIndex] + 'px';
        }
    });
}

// 恢复默认列宽
function resetColumnWidths() {
    applyColumnWidths(DEFAULT_COLUMN_WIDTHS);
    setCookie(COLUMN_WIDTHS_COOKIE, JSON.stringify(DEFAULT_COLUMN_WIDTHS));
}

// 初始化媒体管理
function initMediaManagement(embedded = false) {
    // 避免重复初始化
    if (typeof window.mediaManagementInitialized !== 'undefined' && window.mediaManagementInitialized) {
        console.log('媒体管理已经初始化，跳过重复初始化');
        return;
    }
    
    isEmbedded = embedded;
    console.log('初始化媒体管理，嵌入模式:', embedded);
    
    // 标记为已初始化
    window.mediaManagementInitialized = true;
    
    if (embedded) {
        // 嵌入模式：直接加载数据
        loadChannelsData();
    } else {
        // 独立页面模式：页面加载完成后自动加载
        $(document).ready(function() {
            loadChannelsData();
        });
    }
}

// 加载渠道数据
function loadChannelsData() {
    console.log('加载渠道数据，嵌入模式:', isEmbedded);
    
    const tableId = isEmbedded ? 'channelTable' : 'channelTable';
    const paginationId = isEmbedded ? 'channelPagination' : 'channelPagination';
    
    // 显示加载状态
    $(`#${tableId}`).html('<div class="loading-container"><i class="fas fa-spinner fa-spin"></i> 加载中...</div>');
    
    // 构建查询参数
    const params = new URLSearchParams({
        page: currentPage,
        rows: pageSize,
        sort: currentSort,
        order: currentOrder
    });
    
    // 添加搜索条件
    const searchId = $('#searchId').val();
    const searchName = $('#searchName').val();
    const searchType = $('#searchType').val();
    
    if (searchId) params.append('channelId', searchId);
    if (searchName) params.append('channelName', searchName);
    if (searchType) params.append('channelType', searchType);
    
    // 发送请求
    $.ajax({
        url: `/channel/api/list?${params.toString()}`,
        method: 'GET',
        success: function(data) {
            console.log('渠道数据加载成功:', data);
            if (data.code === 0) {
                renderChannelTable(data.data, tableId);
                renderChannelPagination(data.total, paginationId);
                updateSearchResultCount(data.total);
            } else {
                showError('加载失败: ' + data.message);
            }
        },
        error: function(xhr, status, error) {
            console.error('渠道数据加载失败:', error);
            showError('加载失败，请重试');
        }
    });
}

// 渲染渠道表格
function renderChannelTable(channels, tableId) {
    console.log('渲染渠道表格，表格ID:', tableId);
    
    if (!channels || channels.length === 0) {
        $(`#${tableId}`).html('<div class="no-data">暂无数据</div>');
        return;
    }
    
    // 创建表格HTML
    let tableHTML = `
        <table class="ant-table">
            <thead class="ant-table-thead">
                <tr>
                    <th style="width: 40px; text-align: center;">#</th>
                    <th class="sortable resizable" data-sort="id" style="width: 50px; min-width: 50px;">ID<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="channel_name" style="width: 120px;">媒体名<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="channel_type" style="width: 100px;">类型<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="convert_key" style="width: 100px;">转化字段<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="activate_value" style="width: 80px;">激活<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="register_value" style="width: 80px;">注册<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="day1_value" style="width: 80px;">次留<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="pay_value" style="width: 80px;">付费<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="wake_value" style="width: 80px;">唤醒<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="day7_value" style="width: 80px;">周留<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="order_value" style="width: 80px;">下单<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="diy_value" style="width: 100px;">关键行为<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="creator" style="width: 100px;">创建人<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="create_time" style="width: 120px;">创建时间<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="editor" style="width: 100px;">编辑人<span class="sort-arrow"></span></th>
                    <th class="sortable resizable" data-sort="edit_time" style="width: 120px;">编辑时间<span class="sort-arrow"></span></th>
                           <th style="width: 120px;">操作</th>
                </tr>
            </thead>
            <tbody class="ant-table-tbody">
    `;
    
    channels.forEach((channel, index) => {
        // 计算行号
        const rowNumber = (currentPage - 1) * pageSize + index + 1;
        
        // 格式化渠道类型
        let channelTypeDisplay = '-';
        if (channel.channel_type) {
            switch (channel.channel_type) {
                case 1:
                    channelTypeDisplay = '社交媒体';
                    break;
                case 2:
                    channelTypeDisplay = '视频平台';
                    break;
                case 3:
                    channelTypeDisplay = '搜索引擎';
                    break;
                default:
                    channelTypeDisplay = '其他';
            }
        }
        
        // 格式化状态
        const statusDisplay = channel.status === 1 ? '活跃' : '非活跃';
        const statusClass = channel.status === 1 ? 'status-active' : 'status-inactive';
        
        // 格式化时间
        const createTime = formatChannelDateTime(channel.create_time);
        const updateTime = formatChannelDateTime(channel.edit_time);
        
        tableHTML += `
            <tr class="ant-table-row" data-channel-id="${channel.id}" onclick="selectRow(this, ${channel.id})">
                <td style="text-align: center; color: #666;">${rowNumber}</td>
                <td>${channel.id || '-'}</td>
                <td class="ellipsis" title="${channel.channel_name || '-'}">${channel.channel_name || '-'}</td>
                <td>${channelTypeDisplay}</td>
                <td>${channel.convert_key || '-'}</td>
                <td>${channel.activate_value || '-'}</td>
                <td>${channel.register_value || '-'}</td>
                <td>${channel.day1_value || '-'}</td>
                <td>${channel.pay_value || '-'}</td>
                <td>${channel.wake_value || '-'}</td>
                <td>${channel.day7_value || '-'}</td>
                <td>${channel.order_value || '-'}</td>
                <td>${channel.diy_value || '-'}</td>
                <td>${channel.creator || '-'}</td>
                <td>${createTime}</td>
                <td>${channel.editor || '-'}</td>
                <td>${updateTime}</td>
                <td>
                    <button class="btn btn-sm btn-danger" onclick="deleteChannel(${channel.id})" title="删除">删除</button>
                    <button class="btn btn-sm btn-info" onclick="copyChannel(${channel.id})" title="复制">复制</button>
                </td>
            </tr>
        `;
    });
    
    tableHTML += `
            </tbody>
        </table>
    `;
    
    // 包装在表格容器中
    const containerHTML = `<div class="table-container">${tableHTML}</div>`;
    $(`#${tableId}`).html(containerHTML);
    
    // 初始化排序和列宽调整
    if (!isEmbedded) {
        initChannelSorting();
        // 延迟初始化列宽调整，确保表格完全渲染
        setTimeout(() => {
            initChannelColumnResize();
        }, 100);
    }
}

// 渲染分页
function renderChannelPagination(total, paginationId) {
    console.log('渲染分页，总数:', total, '分页ID:', paginationId);
    
    const totalPages = Math.ceil(total / pageSize);
    const startItem = (currentPage - 1) * pageSize + 1;
    const endItem = Math.min(currentPage * pageSize, total);
    
    let paginationHTML = `
        <div class="pagination-info">
            显示 ${startItem}-${endItem} 条，共 ${total} 条记录
        </div>
        <div class="pagination-controls">
            <select onchange="changePageSize(this.value)" class="page-size-select">
                <option value="10" ${pageSize === 10 ? 'selected' : ''}>10条/页</option>
                <option value="20" ${pageSize === 20 ? 'selected' : ''}>20条/页</option>
                <option value="50" ${pageSize === 50 ? 'selected' : ''}>50条/页</option>
                <option value="100" ${pageSize === 100 ? 'selected' : ''}>100条/页</option>
            </select>
            <button class="btn btn-sm" onclick="changePage(1)" ${currentPage === 1 ? 'disabled' : ''}>首页</button>
            <button class="btn btn-sm" onclick="changePage(${currentPage - 1})" ${currentPage === 1 ? 'disabled' : ''}>上一页</button>
            <span class="page-info">第 ${currentPage} 页，共 ${totalPages} 页</span>
            <button class="btn btn-sm" onclick="changePage(${currentPage + 1})" ${currentPage === totalPages ? 'disabled' : ''}>下一页</button>
            <button class="btn btn-sm" onclick="changePage(${totalPages})" ${currentPage === totalPages ? 'disabled' : ''}>末页</button>
        </div>
    `;
    
    $(`#${paginationId}`).html(paginationHTML);
}

// 格式化时间
function formatChannelDateTime(dateTime) {
    if (!dateTime) return '-';
    const date = new Date(dateTime);
    return date.toLocaleString('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
    });
}

// 分页相关函数
function changePage(page) {
    if (page < 1) return;
    currentPage = page;
    loadChannelsData();
}

function changePageSize(newPageSize) {
    pageSize = parseInt(newPageSize);
    currentPage = 1;
    loadChannelsData();
}

// 搜索相关函数
function searchChannels() {
    currentPage = 1;
    loadChannelsData();
}

function resetSearch() {
    $('#searchId').val('');
    $('#searchName').val('');
    $('#searchType').val('');
    currentPage = 1;
    currentSort = 'id';
    currentOrder = 'desc';
    loadChannelsData();
}

function updateSearchResultCount(total) {
    if (!isEmbedded) {
        $('#searchResultCount').text(`找到 ${total} 条记录`);
    }
}

// 排序相关函数
function initChannelSorting() {
    $('.sortable').click(function() {
        const sort = $(this).data('sort');
        if (currentSort === sort) {
            currentOrder = currentOrder === 'asc' ? 'desc' : 'asc';
        } else {
            currentSort = sort;
            currentOrder = 'asc';
        }
        updateChannelSortArrows();
        loadChannelsData();
    });
}

function updateChannelSortArrows() {
    $('.sort-arrow').text('');
    $(`.sortable[data-sort="${currentSort}"] .sort-arrow`).text(currentOrder === 'asc' ? '↑' : '↓');
}

// 列宽调整
function initChannelColumnResize() {
    const table = document.querySelector('.ant-table');
    if (!table) return;
    
    const ths = table.querySelectorAll('thead th');
    
    // 为每个表头添加调整手柄
    ths.forEach((th, index) => {
        // 移除旧的手柄（如果存在）
        const oldHandle = th.querySelector('.resize-handle');
        if (oldHandle) oldHandle.remove();
        
        // 创建新手柄
        const handle = document.createElement('div');
        handle.className = 'resize-handle';
        handle.style.cssText = `
            position: absolute;
            right: 0;
            top: 0;
            width: 4px;
            height: 100%;
            cursor: col-resize;
            background: transparent;
            z-index: 10;
        `;
        th.style.position = 'relative';
        th.appendChild(handle);
        
        let startX, startWidth;
        
        handle.addEventListener('mousedown', (e) => {
            e.preventDefault();
            e.stopPropagation();
            
            startX = e.pageX;
            startWidth = th.offsetWidth;
            th.classList.add('resizing');
            th.style.backgroundColor = '#e6f7ff';
            
            const mousemove = (e) => {
                const width = startWidth + (e.pageX - startX);
                if (width >= 50) { // 最小宽度 50px
                    th.style.width = width + 'px';
                    th.style.minWidth = width + 'px';
                    th.style.maxWidth = width + 'px';
                    
                    // 同时设置对应列的所有 td
                    const rows = table.querySelectorAll('tbody tr');
                    rows.forEach(row => {
                        const td = row.cells[index];
                        if (td) {
                            td.style.width = width + 'px';
                            td.style.minWidth = width + 'px';
                            td.style.maxWidth = width + 'px';
                        }
                    });
                }
            };
            
            const mouseup = () => {
                th.classList.remove('resizing');
                th.style.backgroundColor = '';
                document.removeEventListener('mousemove', mousemove);
                document.removeEventListener('mouseup', mouseup);
                saveColumnWidths();
            };
            
            document.addEventListener('mousemove', mousemove);
            document.addEventListener('mouseup', mouseup);
        });
        
        // 添加悬停效果
        handle.addEventListener('mouseenter', () => {
            handle.style.backgroundColor = '#1890ff';
        });
        
        handle.addEventListener('mouseleave', () => {
            handle.style.backgroundColor = 'transparent';
        });
    });
    
    // 恢复保存的列宽或应用默认列宽
    const savedWidths = getCookie(COLUMN_WIDTHS_COOKIE);
    if (savedWidths) {
        restoreColumnWidths();
    } else {
        applyColumnWidths(DEFAULT_COLUMN_WIDTHS);
    }
}

// 行选择相关函数（仅独立页面模式）
function selectRow(row, channelId) {
    if (isEmbedded) return;
    
    $('.ant-table-row').removeClass('selected');
    $(row).addClass('selected');
    selectedChannelId = channelId;
    updateButtonStates();
}

function updateButtonStates() {
    if (isEmbedded) return;
    
    const hasSelection = selectedChannelId !== null;
    $('#editBtn, #viewBtn').prop('disabled', !hasSelection);
}

// CRUD操作函数（仅独立页面模式）
function addChannel() {
    showChannelModal('add');
}

function editSelectedChannel() {
    if (!selectedChannelId) return;
    showChannelModal('edit', selectedChannelId);
}

function viewSelectedChannel() {
    if (!selectedChannelId) return;
    showChannelModal('view', selectedChannelId);
}

function deleteChannel(channelId) {
    
    showCustomConfirm('确定要删除这个渠道吗？', function() {
        const formData = new FormData();
        formData.append('channelId', channelId);
        
        fetch('/channel/api/delete', {
            method: 'POST',
            body: formData
        })
        .then(response => response.json())
        .then(function(response) {
            if (response.code === 0) {
                showCustomAlert('删除成功');
                loadChannelsData();
            } else {
                showCustomAlert('删除失败: ' + response.message);
            }
        })
        .catch(function() {
            showCustomAlert('删除失败，请重试');
        });
    });
}

function copyChannel(channelId) {
    
    showCustomConfirm('确定要复制这个渠道吗？', function() {
        const formData = new FormData();
        formData.append('channelId', channelId);
        
        fetch('/channel/api/copy', {
            method: 'POST',
            body: formData
        })
        .then(response => response.json())
        .then(function(response) {
            if (response.code === 0) {
                showCustomAlert('复制成功');
                currentSort = 'id';
                currentOrder = 'desc';
                loadChannelsData();
            } else {
                showCustomAlert('复制失败: ' + response.message);
            }
        })
        .catch(function() {
            showCustomAlert('复制失败，请重试');
        });
    });
}

// 模态框相关函数（仅独立页面模式）
function showChannelModal(action, channelId = null) {
    
    const modal = $('#channelModal');
    const title = action === 'add' ? '新增媒体' : action === 'edit' ? '修改媒体' : '查看媒体';
    
    modal.find('.modal-title').text(title);
    modal.find('form')[0].reset();
    
    if (action === 'add') {
        modal.find('#channelId').val('');
        modal.find('#channelId').attr('placeholder', '新增时自动生成');
    } else if (channelId) {
        loadChannelData(channelId);
    }
    
    // 设置字段状态
    const isReadonly = action === 'view';
    modal.find('input, textarea, select').prop('readonly', isReadonly);
    
    modal.show();
}

function closeChannelModal() {
    $('#channelModal').hide();
}

function loadChannelData(channelId) {
    
    $.ajax({
        url: `/channel/api/list?page=1&rows=1000`,
        method: 'GET',
        success: function(data) {
            if (data.code === 0) {
                const channel = data.data.find(c => c.id == channelId);
                if (channel) {
                    $('#channelId').val(channel.id);
                    $('#channelName').val(channel.channel_name);
                    $('#channelType').val(channel.channel_type);
                    $('#convertKey').val(channel.convert_key);
                    $('#activateValue').val(channel.activate_value);
                    $('#registerValue').val(channel.register_value);
                    $('#day1Value').val(channel.day1_value);
                    $('#payValue').val(channel.pay_value);
                    $('#wakeValue').val(channel.wake_value);
                    $('#day7Value').val(channel.day7_value);
                    $('#orderValue').val(channel.order_value);
                    $('#diyValue').val(channel.diy_value);
                }
            }
        }
    });
}

function saveChannel() {
    
    const formData = new FormData($('#channelForm')[0]);
    const action = $('#channelId').val() ? 'update' : 'add';
    const url = action === 'add' ? '/channel/api/add' : '/channel/api/update';
    
    fetch(url, {
        method: 'POST',
        body: formData
    })
    .then(response => response.json())
    .then(function(response) {
        if (response.code === 0) {
            showCustomAlert('保存成功');
            closeChannelModal();
            currentSort = 'id';
            currentOrder = 'desc';
            loadChannelsData();
        } else {
            showCustomAlert('保存失败: ' + response.message);
        }
    })
    .catch(function() {
        showCustomAlert('保存失败，请重试');
    });
}

// 工具函数
function showError(message) {
    if (isEmbedded) {
        console.error(message);
    } else {
        showCustomAlert(message);
    }
}

// 嵌入模式专用函数
function loadMediaContentEmbedded() {
    console.log('loadMediaContentEmbedded 函数被调用');
    $('#contentArea').html('<div class="loading-container"><i class="fas fa-spinner fa-spin"></i> 加载中...</div>');
    
    $.ajax({
        url: '/channel/api/list',
        method: 'GET',
        success: function(response) {
            console.log('AJAX请求成功，响应长度:', response.length);
            $('#contentArea').html(response);
            // 直接加载数据，不重复初始化
            setTimeout(function() {
                console.log('开始加载媒体数据');
                loadChannelsData();
            }, 200);
        },
        error: function(xhr, status, error) {
            console.error('AJAX请求失败:', status, error);
            $('#contentArea').html('<div class="error-container">加载失败，请重试<br>错误: ' + error + '</div>');
        }
    });
}
