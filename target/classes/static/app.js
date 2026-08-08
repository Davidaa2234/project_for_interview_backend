let currentUser = null;
let allCoursesCached = []; // 全域課程快取，用於即時前端無延遲模糊搜尋

document.addEventListener('DOMContentLoaded', () => {
    // 初始化側邊導覽列切換
    document.querySelectorAll('.nav-item[data-target]').forEach(item => {
        item.addEventListener('click', () => {
            const targetId = item.getAttribute('data-target');
            
            // 🌟【關鍵修改】：移除了 enroll-view 限制！
            // 現在不論有沒有登入，訪客都能自由進出「智慧選課」大廳看課。
            // 只有當使用者要看隱私的「個人檔案 (profile-view)」時，才需要提示登入。
            if (targetId === 'profile-view' && !currentUser) {
                showToast('請先切換至「用戶管理」登入特定用戶！', 'error');
                return;
            }

            document.querySelectorAll('.nav-item').forEach(nav => nav.classList.remove('active'));
            item.classList.add('active');

            document.querySelectorAll('.view-section').forEach(section => section.classList.remove('active'));
            document.getElementById(targetId).classList.add('active');
        });
    });

    // 綁定所有表單監聽器
    document.getElementById('userForm').addEventListener('submit', handleCreateUser);
    document.getElementById('teacherForm').addEventListener('submit', handleCreateTeacher);
    document.getElementById('courseForm').addEventListener('submit', handleCreateCourse);
    document.getElementById('profileForm').addEventListener('submit', handleUpdateProfile);
    
    // 監聽智慧選課搜尋輸入框
    const searchInput = document.getElementById('courseSearchInput');
    if (searchInput) {
        searchInput.addEventListener('input', renderSearchedCourses);
    }

    // 啟動加載基礎數據（一開機就撈取開課狀況，讓訪客一進來就看得到）
    refreshAll();
});

function switchView(viewId) {
    const targetNav = document.querySelector(`.nav-item[data-target="${viewId}"]`);
    if (targetNav) targetNav.click();
}

function refreshAll() {
    loadUsers();
    loadTeachers();
    loadCourses(); // 內部將自動重刷快取並重繪搜尋卡片
    loadStudents();
}

// 💡 輔助函式：統一獲取專案記憶體內的 JWT 護照並包裝成 Headers
function getAuthHeaders(contentType = 'application/json') {
    const token = localStorage.getItem('jwt_token');
    const headers = {};
    if (token) {
        headers['Authorization'] = `Bearer ${token}`;
    }
    if (contentType) {
        headers['Content-Type'] = contentType;
    }
    return headers;
}

// ==========================================
// 🧑‍💻 使用者帳戶與模擬登入模組
// ==========================================
function loadUsers() {
    fetch('/api/users', {
        headers: getAuthHeaders(null)
    })
    .then(res => {
        if (res.status === 403) throw new Error('權限不足：只有管理員能瀏覽用戶名單');
        return res.json();
    })
    .then(users => {
        const tbody = document.querySelector('#userTable tbody');
        const select = document.getElementById('loginSelect');
        tbody.innerHTML = '';
        select.innerHTML = '<option value="">-- 選擇模擬操作用戶 --</option>';

        users.forEach(user => {
            const nameDisplay = user.userProfile ? user.userProfile.fullName : '未填寫';
            
            const row = `<tr>
                <td>${user.id}</td>
                <td>${user.username}</td>
                <td>${user.email}</td>
                <td><span class="badge badge-purple">${nameDisplay}</span></td>
                <td>
                    <button class="btn btn-warning btn-sm" style="margin-right: 5px; background: #f9e2af; color: #11111b; border: none; padding: 4px 8px; border-radius: 4px; cursor: pointer;" onclick="openEditModal(${JSON.stringify(user).replace(/"/g, '&quot;')})">
                        <i class="fa-solid fa-user-pen"></i> 編輯
                    </button>
                    <button class="btn btn-danger btn-sm" onclick="deleteUser(${user.id})">
                        <i class="fa-solid fa-trash"></i> 刪除
                    </button>
                </td>
            </tr>`;
            tbody.innerHTML += row;

            const option = `<option value="${user.id}">${user.username} (${nameDisplay})</option>`;
            select.innerHTML += option;
        });
        
        if (currentUser) select.value = currentUser.id;
    })
    .catch(err => console.warn(err.message));
}

function handleCreateUser(e) {
    e.preventDefault();
    const username = document.getElementById('username').value.trim();
    const email = document.getElementById('userEmail').value.trim();
    const password = document.getElementById('userPassword').value;
    const role = document.getElementById('userRole').value;

    const userPayload = {
        username: username,
        password: password,
        email: email,
        role: role,
        enabled: true,
        isPaid: role === 'ROLE_STUDENT' ? true : false 
    };

    // 🌟【權限分流核心邏輯】：
    // 如果想要註冊的不是普通學生（例如選了老師或管理員），但當前卻沒有登入 admin
    if (role !== 'ROLE_STUDENT' && (!currentUser || (currentUser.role !== 'ROLE_ADMIN' && currentUser.role !== 'ADMIN'))) {
        showToast('❌ 安全拒絕：只有最高管理員(admin)才能新增老師或管理員帳戶！', 'error');
        return;
    }

    // 🚀 根據目前有沒有登入 admin，決定呼叫不同的後端 API 端點
    let apiUrl = '/api/auth/register'; // 預設訪客通道（只能註冊學生）
    let requestHeaders = { 'Content-Type': 'application/json' };

    if (currentUser && (currentUser.role === 'ROLE_ADMIN' || currentUser.role === 'ADMIN')) {
        // 👑 如果是 admin 登入狀態，改打「後台特權端點」，並帶上管理員的 JWT 護照！
        apiUrl = '/api/users';
        requestHeaders = getAuthHeaders('application/json'); 
    }

    fetch(apiUrl, {
        method: 'POST',
        headers: requestHeaders,
        body: JSON.stringify(userPayload)
    })
    .then(res => {
        if (res.status === 403) {
            throw new Error('❌ 權限不足：後端安全性攔截，您不是管理員，無法建立此權限之帳戶！');
        }
        if (!res.ok) throw new Error('建立帳戶失敗，帳號可能重複或輸入有誤');
        return res.json();
    })
    .then(() => {
        showToast(`🎉 帳戶 [${username}] 建立成功！`);
        document.getElementById('userForm').reset();
        refreshAll();
    })
    .catch(err => showToast(err.message, 'error'));
}

function deleteUser(id) {
    if (!confirm('將同步刪除對應的個人 Profile 與學生選課歷史，確認刪除？')) return;
    
    fetch(`/api/users/${id}`, { 
        method: 'DELETE',
        headers: getAuthHeaders(null)
    })
    .then(res => {
        if (!res.ok) throw new Error();
        showToast('使用者刪除成功');
        if (currentUser && currentUser.id === id) handleLogout();
        refreshAll();
    })
    .catch(() => showToast('刪除失敗，權限不足', 'error'));
}

// ==========================================
// 🔐 JWT 身份驗證與模擬登入模組
// ==========================================
function handleLoginChange() {
    const selectElement = document.getElementById('loginSelect');
    const userId = selectElement.value;
    if (!userId) {
        handleLogout();
        return;
    }

    // 🌟【終極自動化】：直接拿選單上的第一個英文單字作為 username！
    // 學生選單 "bob_lee (Bob Lee)" -> 切出 "bob_lee"
    // 管理員選單 "admin (未填寫)" -> 切出 "admin"
    // 老師選單 "vincent_tuan (未填寫)" -> 切出 "vincent_tuan"
    const selectedText = selectElement.options[selectElement.selectedIndex].text;
    const username = selectedText.split(' ')[0].trim(); 

    // 🌟 自動帶入資料庫密碼：只要包含 admin 就是 admin123，包含 teacher 或是老師帳號就是 teacher123，其餘學生就是 123456
    let password = "123456";
    if (username === "admin") {
        password = "admin123";
    } else if (username.includes("vincent") || username.includes("eric") || username.includes("alice")) {
        password = "teacher123";
    }

    // 🚀 直接發送登入，完全動態適應！
    fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password })
    })
    .then(res => {
        if (!res.ok) throw new Error(`找不到用戶 [${username}] 或密碼錯誤！`);
        return res.json();
    })
    .then(authData => {
        localStorage.setItem('jwt_token', authData.token);
        currentUser = authData.user;
        const nameDisplay = currentUser.userProfile ? currentUser.userProfile.fullName : currentUser.username;
        
        const userPanel = document.getElementById('navUserPanel');
        const greeting = document.getElementById('navGreeting');
        const statusBadge = document.getElementById('navStatusBadge');
        const logoutBtn = document.getElementById('navLogoutBtn');
        const avatarIcon = document.getElementById('navAvatarIcon');

        if(userPanel) userPanel.classList.add('logged-in');
        if(greeting) {
            greeting.innerText = `Hi, ${nameDisplay}`;
            greeting.title = `Hi, ${nameDisplay} [${currentUser.role}]`; 
        }
        if(statusBadge) {
            statusBadge.innerText = `● ${currentUser.role.replace('ROLE_', '')}`;
            statusBadge.className = 'nav-status-badge is-online';
        }
        
        if(logoutBtn) {
            logoutBtn.disabled = false;
            logoutBtn.classList.remove('disabled-btn');
        }
        if(avatarIcon) avatarIcon.className = 'fa-solid fa-user-check';

        // 自動同步該帳戶的學生 ID 
        fetch('/api/students', { headers: getAuthHeaders(null) })
            .then(res => res.json())
            .then(students => {
                const matchedStudent = students.find(s => s.name === nameDisplay || s.name === currentUser.username);
                const trueStudentId = matchedStudent ? matchedStudent.id : currentUser.id;
                
                currentUser.studentId = trueStudentId;
                if(document.getElementById('currentStudentNameDisplay')) {
                    document.getElementById('currentStudentNameDisplay').value = `${nameDisplay} (學生實體ID: ${trueStudentId})`;
                }
            })
            .catch(() => {
                if(document.getElementById('currentStudentNameDisplay')) {
                    document.getElementById('currentStudentNameDisplay').value = `${nameDisplay} (ID: ${currentUser.id})`;
                }
            });
        
        // 填入個人檔案輸入框中
        if(document.getElementById('profileEmail')) document.getElementById('profileEmail').value = currentUser.email;
        if (currentUser.userProfile) {
            if(document.getElementById('profileFullName')) document.getElementById('profileFullName').value = currentUser.userProfile.fullName || '';
            if(document.getElementById('profilePhone')) document.getElementById('profilePhone').value = currentUser.userProfile.phoneNumber || '';
            if(document.getElementById('profileBio')) document.getElementById('profileBio').value = currentUser.userProfile.bio || '';
        } else {
            if(document.getElementById('profileForm')) document.getElementById('profileForm').reset();
            if(document.getElementById('profileEmail')) document.getElementById('profileEmail').value = currentUser.email;
        }

        showToast(`成功登入並取得 JWT 護照: ${nameDisplay}！`);
        refreshAll();
    })
    .catch(err => {
        showToast(err.message || '登入失敗', 'error');
        handleLogout();
    });
}



function handleLogout() {
    currentUser = null;
    localStorage.removeItem('jwt_token');
    
    const userPanel = document.getElementById('navUserPanel');
    const greeting = document.getElementById('navGreeting');
    const statusBadge = document.getElementById('navStatusBadge');
    const logoutBtn = document.getElementById('navLogoutBtn');
    const avatarIcon = document.getElementById('navAvatarIcon');
    const loginSelect = document.getElementById('loginSelect');

    if (userPanel) userPanel.classList.remove('logged-in');
    if (greeting) greeting.innerText = 'Hi, 訪客';
    if (statusBadge) {
        statusBadge.innerText = '未登入';
        statusBadge.className = 'nav-status-badge is-offline';
    }
    if (avatarIcon) avatarIcon.className = 'fa-solid fa-user-shield';
    
    if (logoutBtn) {
        logoutBtn.disabled = true;
        logoutBtn.classList.add('disabled-btn');
    }
    if (loginSelect) loginSelect.value = '';

    if (document.getElementById('currentStudentNameDisplay')) {
        document.getElementById('currentStudentNameDisplay').value = '請先登入用戶';
    }
    if (document.getElementById('profileForm')) document.getElementById('profileForm').reset();
    
    showToast('已安全銷毀護照並登出', 'info');
    
    switchView('user-view');
    refreshAll();
}

function handleUpdateProfile(e) {
    e.preventDefault();
    if (!currentUser) return;
    
    const email = document.getElementById('profileEmail').value;
    const fullName = document.getElementById('profileFullName').value;
    const phoneNumber = document.getElementById('profilePhone').value;
    const bio = document.getElementById('profileBio').value;
    
    const updatedData = {
        username: currentUser.username,
        email: email,
        userProfile: { fullName, phoneNumber, bio }
    };
    
    fetch(`/api/users/${currentUser.id}`, {
        method: 'PUT',
        headers: getAuthHeaders(),
        body: JSON.stringify(updatedData)
    })
    .then(res => {
        if (res.ok) return res.json();
        throw new Error('更新失敗，權限不足');
    })
    .then(user => {
        currentUser = user;
        showToast('個人檔案更新成功！');
        const displayId = currentUser.studentId || user.id;
        document.getElementById('currentStudentNameDisplay').value = `${user.userProfile.fullName} (ID: ${displayId})`;
        refreshAll();
    })
    .catch(err => showToast(err.message, 'error'));
}

// ==========================================
// 👩‍🏫 師資庫模組
// ==========================================
function loadTeachers() {
    fetch('/api/teachers', { headers: getAuthHeaders(null) })
        .then(res => res.json())
        .then(teachers => {
            const tbody = document.querySelector('#teacherTable tbody');
            const select = document.getElementById('courseTeacherSelect');
            if(!tbody) return;
            tbody.innerHTML = '';
            if(select) select.innerHTML = '<option value="">-- 選擇授課講師 --</option>';

            teachers.forEach(t => {
                const row = `<tr>
                    <td>${t.id}</td>
                    <td><strong>${t.name}</strong></td>
                    <td>${t.expertise}</td>
                    <td>
                        <button class="btn btn-danger btn-sm" onclick="deleteTeacher(${t.id})">刪除</button>
                    </td>
                </tr>`;
                tbody.innerHTML += row;

                if(select) {
                    const option = `<option value="${t.id}">${t.name} (${t.expertise})</option>`;
                    select.innerHTML += option;
                }
            });
        })
        .catch(err => console.warn("加載講師庫受阻:", err.message));
}

function handleCreateTeacher(e) {
    e.preventDefault();
    const name = document.getElementById('teacherName').value;
    const expertise = document.getElementById('teacherExpertise').value;

    fetch('/api/teachers', {
        method: 'POST',
        headers: getAuthHeaders(),
        body: JSON.stringify({ name, expertise })
    })
    .then(res => {
        if (!res.ok) throw new Error();
        return res.json();
    })
    .then(() => {
        showToast('講師新增成功！');
        document.getElementById('teacherForm').reset();
        refreshAll();
    })
    .catch(() => showToast('新增講師失敗，權限不足', 'error'));
}

function deleteTeacher(id) {
    if (!confirm('警告：刪除講師將同步註銷其名下開設的所有線上課程！是否繼續？')) return;
    
    fetch(`/api/teachers/${id}`, { 
        method: 'DELETE',
        headers: getAuthHeaders(null)
    })
    .then(res => {
        if (!res.ok) throw new Error();
        showToast('講師及其開授課程已一併註銷');
        refreshAll();
    })
    .catch(() => showToast('刪除講師失敗，權限不足', 'error'));
}

// ==========================================
// 📚 課程發布模組
// ==========================================
function loadCourses() {
    // 🌟 訪客放行端點，此時 getAuthHeaders 會返回無 Authorization 的 Headers
	fetch('/api/courses', { headers: getAuthHeaders(null) })
	        .then(res => res.json())
	        .then(courses => {
	            allCoursesCached = courses; 
	            
	            const tbody = document.querySelector('#courseTable tbody');
	            if(tbody) {
	                tbody.innerHTML = '';
	                courses.forEach(c => {
	                    const teacherName = c.teacher ? c.teacher.name : '未指派';
	                    const row = `<tr>
	                        <td>${c.id}</td>
	                        <td>${c.title}</td>
	                        <td>$${c.price}</td>
	                        <td><span class="badge badge-purple">${teacherName}</span></td>
	                        <td>
	                            <button class="btn btn-warning btn-sm" style="margin-right: 5px; background: #f9e2af; color: #11111b; border: none; padding: 4px 8px; border-radius: 4px; cursor: pointer;" onclick="openCourseEditModal(${JSON.stringify(c).replace(/"/g, '&quot;')})">
	                                <i class="fa-solid fa-pen-to-square"></i> 編輯
	                            </button>
	                            <button class="btn btn-danger btn-sm" onclick="deleteCourse(${c.id})">
	                                <i class="fa-solid fa-trash"></i> 刪除
	                            </button>
	                        </td>
	                    </tr>`;
	                    tbody.innerHTML += row;
	                });
	            }

	            // 🌟 撈到資料後，立刻觸發繪製「智能大廳選課卡片」
	            renderSearchedCourses();
	        })
	        .catch(err => console.error("獲取課程列表失敗:", err));
	}

function handleCreateCourse(e) {
    e.preventDefault();
    
    const teacherId = document.getElementById('courseTeacherSelect').value;
    const title = document.getElementById('courseTitle').value;
    const price = document.getElementById('coursePrice').value;

    if (!teacherId) {
        showToast('請務必先選定授課講師！', 'error');
        return;
    }

    fetch(`/api/courses?teacherId=${teacherId}`, {
        method: 'POST',
        headers: getAuthHeaders(),
        body: JSON.stringify({ title, price: parseFloat(price) })
    })
    .then(res => {
        if (!res.ok) {
            if (res.status === 403) throw new Error('發布課程失敗：您無權為其他講師開設課程！');
            throw new Error('發布課程失敗，請檢查輸入參數');
        }
        return res.json();
    })
    .then(() => {
        showToast('線上課程發布成功！');
        document.getElementById('courseForm').reset();
        refreshAll();
    })
    .catch((err) => showToast(err.message || '發布課程失敗', 'error'));
}

function deleteCourse(id) {
    if (!confirm('您確定要永久下架並刪除這門線上課程嗎？')) return;

    fetch(`/api/courses/${id}`, {
        method: 'DELETE',
        headers: getAuthHeaders() 
    })
    .then(res => {
        if (res.status === 403) {
            throw new Error('安全拒絕：您無權刪除其他講師的課程！');
        }
        if (!res.ok) {
            throw new Error('刪除課程失敗，請檢查系統權限');
        }
        return res.text().then(text => text ? JSON.parse(text) : {});
    })
    .then(() => {
        showToast('該線上課程已成功從平台下架移除！');
        refreshAll(); 
    })
    .catch(err => {
        showToast(err.message, 'error');
    });
}

// ==========================================
// 🚀 智能大廳即時卡片渲染（已加入安全防禦）
// ==========================================
function renderSearchedCourses() {
    const searchInput = document.getElementById('courseSearchInput');
    const keyword = searchInput ? searchInput.value.trim().toLowerCase() : '';
    const gridContainer = document.getElementById('searchResultGrid');
    if(!gridContainer) return;
    gridContainer.innerHTML = '';

    const filteredCourses = allCoursesCached.filter(c => {
        const titleMatch = c.title ? c.title.toLowerCase().includes(keyword) : false;
        const teacherMatch = (c.teacher && c.teacher.name) ? c.teacher.name.toLowerCase().includes(keyword) : false;
        return titleMatch || teacherMatch;
    });

    if (filteredCourses.length === 0) {
        gridContainer.innerHTML = `
            <div style="grid-column: 1/-1; text-align: center; padding: 2.5rem; color: var(--text-secondary); background: rgba(255,255,255,0.01); border-radius:16px; border: 1px dashed var(--card-border);">
                <i class="fa-solid fa-box-open" style="font-size: 1.75rem; margin-bottom: 0.5rem; display:block; color: var(--text-secondary);"></i>
                找不到符合「${keyword}」的課程，請換個關鍵字試試！
            </div>`;
        return;
    }

    filteredCourses.forEach(c => {
        const teacherName = c.teacher ? c.teacher.name : '未知講師';
        const teacherExpertise = (c.teacher && c.teacher.expertise) ? c.teacher.expertise : '核心教授';
        
        // 🌟【重要防禦】：只有在登入狀態下才計算「已選修」，訪客狀態直接設為 false，不再噴錯卡死
        let isAlreadyEnrolled = false;
        if (currentUser && c.students) {
            const currentTargetId = currentUser.studentId || currentUser.id;
            isAlreadyEnrolled = c.students.some(s => s.id === currentTargetId);
        }

        const cardHtml = `
            <div class="course-search-card">
                <div>
                    <div class="card-meta">⚡ 課堂序號 #${c.id}</div>
                    <h4 class="card-title">${c.title}</h4>
                    <div class="card-teacher-info">
                        <i class="fa-solid fa-user-tie"></i> 講師：<strong>${teacherName}</strong> 
                        <span style="font-size:0.75rem; color:var(--text-secondary);">(${teacherExpertise})</span>
                    </div>
                </div>
                <div class="card-footer-flex">
                    <div class="card-price">$${c.price} <span style="font-size:0.7rem; color:var(--text-secondary); font-weight:normal;">TWD</span></div>
                    <button class="btn btn-primary btn-sm ${isAlreadyEnrolled ? 'disabled-btn' : ''}" 
                            onclick="directEnrollCourse(${c.id})" 
                            ${isAlreadyEnrolled ? 'disabled' : ''}>
                        ${isAlreadyEnrolled ? '<i class="fa-solid fa-circle-check"></i> 已選修' : '<i class="fa-solid fa-cart-plus"></i> 立即選課'}
                    </button>
                </div>
            </div>`;
        gridContainer.innerHTML += cardHtml;
    });
}

function loadStudents() {
    fetch('/api/students', { headers: getAuthHeaders(null) })
        .then(res => {
            if (!res.ok) throw new Error('未登入或權限不足，無法讀取學生選課總表');
            return res.json();
        })
        .then(students => {
            const tbody = document.querySelector('#studentCourseTable tbody');
            if(!tbody) return;
            tbody.innerHTML = '';

			students.forEach(s => {
			    // 針對每門課，產生一個帶有「刪除」功能的按鈕標籤
			    const courseTitles = s.courses && s.courses.length > 0 
			        ? s.courses.map(c => `
			            <span class="badge badge-purple" style="margin-right:8px; display: inline-flex; align-items: center; gap: 4px;">
			                ${c.title}
			                <i class="fa-solid fa-circle-xmark" 
			                   style="cursor:pointer; color: #f38ba8; font-size: 0.85rem;" 
			                   title="退選此課程" 
			                   onclick="dropCourseDirectly(${s.id}, ${c.id})">
			                </i>
			            </span>
			          `).join('')
			        : '<span style="color:var(--text-secondary); font-size:0.85rem;">暫無選課紀錄</span>';

			    const row = `<tr>
			        <td>${s.id}</td>
			        <td><strong>${s.name}</strong></td>
			        <td>${courseTitles}</td>
			    </tr>`;
			    tbody.innerHTML += row;
			});
        })
        .catch(err => {
            // 🌟【優雅降級處理】：訪客看這個表格時，不會爆出紅字錯誤，而是提示需要登入管理員
            const tbody = document.querySelector('#studentCourseTable tbody');
            if (tbody) {
                tbody.innerHTML = `<tr><td colspan="3" style="text-align:center; color:var(--text-secondary); padding: 15px;">🔒 請登入管理員帳戶(ADMIN)以查看全體選課紀錄總表</td></tr>`;
            }
            console.log("學生表格加載受限（未登入）:", err.message);
        });
}

// ==========================================
// 💳 學生選課登記
// ==========================================
function directEnrollCourse(courseId) {
    if (!currentUser) {
        showToast('請先切換至「用戶管理」登入特定用戶！', 'error');
        return;
    }

    const token = localStorage.getItem('jwt_token');
    const targetStudentId = currentUser.studentId || currentUser.id;

    fetch(`/api/students/${targetStudentId}/enroll/${courseId}`, {
        method: 'POST',
        headers: {
            'Authorization': `Bearer ${token}`,
            'Content-Type': 'application/json'
        }
    })
    .then(res => {
        if (!res.ok) {
            return res.text().then(text => { throw new Error(text) });
        }
        return res.json();
    })
    .then(() => {
        showToast('選課成功！已同步匯入您的個人課表中。');
        refreshAll();
    })
    .catch((error) => {
        showToast(error.message || '選課失敗，權限不足', 'error');
    });
}

// ==========================================
// 🔔 通知模組
// ==========================================
function showToast(message, type = 'success') {
    const container = document.getElementById('toastContainer');
    if(!container) return;
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    
    const icon = type === 'success' ? 'fa-circle-check' : 'fa-circle-exclamation';
    toast.innerHTML = `
        <i class="fa-solid ${icon}"></i>
        <span>${message}</span>
    `;
    
    container.appendChild(toast);
    
    setTimeout(() => {
        toast.style.animation = 'fadeIn 0.3s ease reverse forwards';
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}

// ==========================================
// 👑 超級管理員功能
// ==========================================
function openEditModal(user) {
    if (!currentUser) {
        showToast('❌ 請先登入系統！', 'error');
        return;
    }

    // 👑 檢查當前操作網頁的人是否為管理員
    const isAdmin = currentUser.role === 'ROLE_ADMIN' || currentUser.role === 'ADMIN';
    // 👤 檢查目前被點開編輯的 user.id，是不是當前登入者本人 (🌟 強制轉成字串做絕對比對)
    const isSelf = String(currentUser.id) === String(user.id);

    // 🚨【終極防禦】：路人嘗試偷改別人的資料（不是 admin，且被點擊的人不是自己）
    if (!isAdmin && !isSelf) {
        showToast(`🔒 安全拒絕：您是 [${currentUser.username}]，無權修改其他使用者的帳號資料！`, 'error');
        
        // ❌ 鋼鐵防禦：強行關閉並隱藏 Modal，絕對不給打開！
        if(document.getElementById('editUserModal')) {
            document.getElementById('editUserModal').style.display = 'none';
        }
        return; // 斬斷程式碼，後面填資料的動作全部不執行
    }

    // --- 🎉 通過身分驗證（是本人或是管理員），才開始填入資料 ---
    if(document.getElementById('editUserId')) document.getElementById('editUserId').value = user.id;
    if(document.getElementById('editUsername')) document.getElementById('editUsername').value = user.username;
    if(document.getElementById('editUserEmail')) document.getElementById('editUserEmail').value = user.email;
    if(document.getElementById('editUserRole')) document.getElementById('editUserRole').value = user.role || 'ROLE_STUDENT';
    if(document.getElementById('editUserIsPaid')) document.getElementById('editUserIsPaid').checked = user.isPaid || false;
    
    const isUserEnabled = user.enabled !== false && user.isEnabled !== false;
    if(document.getElementById('editUserEnabled')) document.getElementById('editUserEnabled').checked = isUserEnabled;
    if(document.getElementById('editUserPassword')) document.getElementById('editUserPassword').value = ''; 

    // 取得 HTML 控制元件
    const emailInput = document.getElementById('editUserEmail');
    const passwordInput = document.getElementById('editUserPassword');
    const roleSelect = document.getElementById('editUserRole');
    const isPaidCheckbox = document.getElementById('editUserIsPaid');
    const enabledCheckbox = document.getElementById('editUserEnabled');

    if (isAdmin) {
        // 👑 管理員：全面解鎖，移除 disabled，外觀恢復正常
        if(emailInput) { emailInput.disabled = false; emailInput.style.backgroundColor = ""; }
        if(passwordInput) { passwordInput.disabled = false; passwordInput.style.backgroundColor = ""; }
        if(roleSelect) { roleSelect.disabled = false; roleSelect.style.backgroundColor = ""; }
        if(isPaidCheckbox) { isPaidCheckbox.disabled = false; isPaidCheckbox.parentElement.style.opacity = "1"; }
        if(enabledCheckbox) { enabledCheckbox.disabled = false; enabledCheckbox.parentElement.style.opacity = "1"; }
    } else if (isSelf) {
        // 👤 本人：僅允許修改密碼與信箱
        if(emailInput) { emailInput.disabled = false; emailInput.style.backgroundColor = ""; }
        if(passwordInput) { passwordInput.disabled = false; passwordInput.style.backgroundColor = ""; }
        
        // 🔒【強力鎖死＋外觀變灰】
        // 下拉選單鎖死變灰
        if(roleSelect) { 
            roleSelect.disabled = true; 
            roleSelect.style.backgroundColor = "#242535"; // 暗色調區塊的灰底
            roleSelect.style.color = "#7c7f93";           // 文字變暗
            roleSelect.style.cursor = "not-allowed";     // 滑鼠變禁止符號
        }
        // Checkbox 鎖死並降低透明度看起來像灰掉
        if(isPaidCheckbox) { 
            isPaidCheckbox.disabled = true; 
            isPaidCheckbox.style.cursor = "not-allowed";
            isPaidCheckbox.parentElement.style.opacity = "0.4"; // 讓外觀看起來完全淡化鎖死
        }
        if(enabledCheckbox) { 
            enabledCheckbox.disabled = true; 
            enabledCheckbox.style.cursor = "not-allowed";
            enabledCheckbox.parentElement.style.opacity = "0.4"; // 讓外觀看起來完全淡化鎖死
        }
    }

    // 確認無誤，正式拉開 Modal 視窗
    if(document.getElementById('editUserModal')) {
        document.getElementById('editUserModal').style.display = 'flex';
    }
}

function closeEditModal() {
    if(document.getElementById('editUserModal')) {
        document.getElementById('editUserModal').style.display = 'none';
    }
}

document.addEventListener('DOMContentLoaded', () => {
    const editForm = document.getElementById('editUserForm');
    if (editForm) {
        editForm.addEventListener('submit', handleUpdateUserByAdmin);
    }
});

function handleUpdateUserByAdmin(e) {
    e.preventDefault();
    if (!currentUser) return;
    
    const id = document.getElementById('editUserId').value;
    const username = document.getElementById('editUsername').value;
    const email = document.getElementById('editUserEmail').value;
    const newPassword = document.getElementById('editUserPassword').value;

    // 👑 檢查目前操作者是不是管理員
    const isAdmin = currentUser.role === 'ROLE_ADMIN' || currentUser.role === 'ADMIN';

    let updatedPayload = {};

    if (isAdmin) {
        // 管理員：完全獲取畫面上調整後的所有最新狀態
        const role = document.getElementById('editUserRole').value;
        const isPaid = document.getElementById('editUserIsPaid').checked;
        const enabled = document.getElementById('editUserEnabled').checked;

        updatedPayload = {
            username: username,
            email: email,
            role: role,
            enabled: enabled,
            isPaid: isPaid, 
            paid: isPaid    
        };
    } else {
        // 👤 普通用戶本人：只傳送 email，不傳送 role, enabled, isPaid（讓後端保持原樣不變）
        updatedPayload = {
            username: username,
            email: email
        };
    }

    // 如果使用者有在密碼框內輸入新密碼，才塞入 payload 發送更新
    if (newPassword.trim() !== '') {
        updatedPayload.password = newPassword;
    }

    fetch(`/api/users/${id}`, {
        method: 'PUT',
        headers: getAuthHeaders(), 
        body: JSON.stringify(updatedPayload)
    })
    .then(res => {
        if (res.status === 403) throw new Error('❌ 安全拒絕：後端安全審查失敗，您無權此項修改！');
        if (!res.ok) throw new Error('修改失敗，請檢查網路或輸入欄位');
        return res.json();
    })
    .then(() => {
        showToast(`🎉 帳號資料更新更新成功！`);
        closeEditModal();
        refreshAll(); 
    })
    .catch(err => showToast(err.message, 'error'));
}

// ==========================================
// 👑 課程資料編輯控制模組
// ==========================================
let currentEditingCourseId = null; 

function openCourseEditModal(course) {
    currentEditingCourseId = course.id;
    
    const mainTeacherSelect = document.getElementById('courseTeacherSelect');
    const editTeacherSelect = document.getElementById('courseEditTeacherSelect');
    if (mainTeacherSelect && editTeacherSelect) {
        editTeacherSelect.innerHTML = mainTeacherSelect.innerHTML;
    }

    if(document.getElementById('courseEditTitle')) document.getElementById('courseEditTitle').value = course.title;
    if(document.getElementById('courseEditPrice')) document.getElementById('courseEditPrice').value = course.price;
    
    if (editTeacherSelect) {
        editTeacherSelect.value = course.teacher ? course.teacher.id : '';
        
        const hintText = document.getElementById('teacherLockHint');
        if (currentUser && (currentUser.role === 'ROLE_ADMIN' || currentUser.role === 'ADMIN')) {
            editTeacherSelect.disabled = false;
            editTeacherSelect.style.backgroundColor = "#11111b"; 
            if(hintText) hintText.innerHTML = "✨ 管理員特權：您可以任意調度此課程的授課導師。";
        } else {
            editTeacherSelect.disabled = true;
            editTeacherSelect.style.backgroundColor = "#313244"; 
            if(hintText) hintText.innerHTML = "🔒 講師限制：您僅能修改自己的課程，無權更換授課講師。";
        }
    }

    if(document.getElementById('editCourseModal')) {
        document.getElementById('editCourseModal').style.display = 'flex';
    }
}

function closeCourseEditModal() {
    if(document.getElementById('editCourseModal')) {
        document.getElementById('editCourseModal').style.display = 'none';
    }
}

document.addEventListener('DOMContentLoaded', () => {
    const editCourseForm = document.getElementById('editCourseForm');
    if (editCourseForm) {
        editCourseForm.addEventListener('submit', handleUpdateCourse);
    }
});

function handleUpdateCourse(e) {
    e.preventDefault();
    if (!currentEditingCourseId) return;

    const title = document.getElementById('courseEditTitle').value.trim();
    const price = document.getElementById('courseEditPrice').value;
    const teacherId = document.getElementById('courseEditTeacherSelect').value;

    const updatedPayload = {
        title: title,
        price: parseFloat(price)
    };

    if (currentUser && (currentUser.role === 'ROLE_ADMIN' || currentUser.role === 'ADMIN')) {
        if (teacherId) {
            updatedPayload.teacher = { id: parseInt(teacherId) };
        }
    }

    fetch(`/api/courses/${currentEditingCourseId}`, {
        method: 'PUT',
        headers: getAuthHeaders(),
        body: JSON.stringify(updatedPayload)
    })
    .then(res => {
        if (res.status === 403) throw new Error('安全拒絕：您無權修改此課程或越權操作！');
        if (!res.ok) throw new Error('更新課程資料失敗');
        return res.json();
    })
    .then(() => {
        showToast(`課程 [${title}] 欄位資料更新成功！`);
        closeCourseEditModal();
        refreshAll(); 
    })
    .catch(err => showToast(err.message, 'error'));
}

function dropCourseDirectly(studentId, courseId) {
    // 1. 訪客攔截
    if (!currentUser) {
        showToast('❌ 請先切換至「用戶管理」登入帳戶！', 'error');
        return;
    }

    // 2. 👑 前端權限守衛校驗：
    const isAdmin = currentUser.role === 'ROLE_ADMIN' || currentUser.role === 'ADMIN';
    const currentStudentId = currentUser.studentId || currentUser.id;
    const isSelf = String(currentStudentId) === String(studentId);

    // 🔒【你的核心需求】：如果不是管理員，且點擊的不是自己那一列的刪除按鈕，直接彈出警告攔截！
    if (!isAdmin && !isSelf) {
        showToast('🔒 安全拒絕：普通學生僅能退選「自己」的課程！', 'error');
        return;
    }

    // 3. 確認視窗
    if (!confirm('⚠️ 確定要退選/刪除這門課程的選修紀錄嗎？')) return;

    // 4. 發送 DELETE 請求
    const token = localStorage.getItem('jwt_token');
    fetch(`/api/students/${studentId}/drop/${courseId}`, {
        method: 'DELETE',
        headers: {
            'Authorization': `Bearer ${token}`,
            'Content-Type': 'application/json'
        }
    })
    .then(res => {
        if (!res.ok) {
            return res.text().then(text => { throw new Error(text) });
        }
        return res.json();
    })
    .then(() => {
        showToast('✨ 該選修項目已成功移除/退選！');
        refreshAll(); // 刷新大廳與總表
    })
    .catch((error) => {
        showToast(error.message || '退選失敗，權限不符', 'error');
    });
}