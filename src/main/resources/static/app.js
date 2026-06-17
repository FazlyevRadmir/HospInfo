const app = document.getElementById('app');
const state = {
    token: localStorage.getItem('token'),
    user: JSON.parse(localStorage.getItem('user') || 'null'),
    view: 'dashboard',
    selectedPatientId: null,
    selectedCard: null,
    editingRecord: null,
    editingPrescription: null
};

function escapeHtml(value) {
    return String(value ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#039;');
}

function formatDate(value) {
    if (!value) return '—';
    return String(value).slice(0, 10);
}

function roleName(role) {
    return { ADMIN: 'Администратор', DOCTOR: 'Врач', PATIENT: 'Пациент' }[role] || role;
}

function statusBadge(status) {
    const map = {
        ACTIVE: ['Активно', 'green'],
        CANCELED: ['Отменено', 'red'],
        COMPLETED: ['Выполнено', 'yellow']
    };
    const [text, color] = map[status] || [status, ''];
    return `<span class="badge ${color}">${text}</span>`;
}

async function api(path, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (state.token) headers.Authorization = `Bearer ${state.token}`;
    const response = await fetch(path, { ...options, headers });
    if (!response.ok) {
        let message = 'Ошибка запроса';
        try { message = (await response.json()).message || message; } catch (_) {}
        throw new Error(message);
    }
    if (response.status === 204) return null;
    return response.json();
}

function saveSession(auth) {
    state.token = auth.token;
    state.user = { id: auth.id, fullName: auth.fullName, contact: auth.contact, role: auth.role };
    localStorage.setItem('token', state.token);
    localStorage.setItem('user', JSON.stringify(state.user));
}

function clearSession() {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    state.token = null;
    state.user = null;
    state.view = 'dashboard';
    state.selectedPatientId = null;
    state.selectedCard = null;
}

function setMessage(text, type = 'success') {
    const box = document.getElementById('message');
    if (!box) return;
    box.className = type === 'error' ? 'error' : type === 'warning' ? 'warning' : 'success-msg';
    box.textContent = text;
}

function authPage() {
    app.innerHTML = `
    <main class="auth-page">
      <section class="auth-hero">
        <div>
          <div class="logo"><span class="logo-mark">✚</span> HospInfo</div>
          <h1>Электронная медицинская карта пациента</h1>
          <p>
            HospInfo — веб-система для безопасного ведения электронной медицинской карты пациента.
            Сервис помогает медицинским специалистам хранить историю болезни, оформлять назначения,
            контролировать доступ к данным и отслеживать ключевые действия пользователей.
          </p>

          <div class="hero-grid">
            <div class="hero-card">
              <b>Защищённый доступ</b>
              Доступ к медицинским данным предоставляется только авторизованным пользователям в соответствии с их ролью.
            </div>

            <div class="hero-card">
              <b>История болезни</b>
              Врач фиксирует жалобы пациента, результаты осмотра, диагноз по МКБ-10 и план дальнейшего лечения.
            </div>

            <div class="hero-card">
              <b>Врачебные назначения</b>
              Система позволяет создавать, изменять и отменять назначения с указанием препарата, дозировки и периода приёма.
            </div>

            <div class="hero-card">
              <b>Контроль и аудит</b>
              Все значимые действия сохраняются в журнале, что повышает прозрачность работы с медицинскими данными.
            </div>
          </div>
        </div>

        <div class="footer-note">
          Единое цифровое пространство для пациента, врача и администратора медицинской организации.
        </div>
      </section>

      <section class="auth-panel">
        <div class="auth-card">
          <div class="tabs">
            <button class="tab active" id="loginTab">Вход</button>
            <button class="tab" id="registerTab">Регистрация пациента</button>
          </div>
          <div id="message"></div>
          <div id="authForm"></div>
        </div>
      </section>
    </main>
  `;

    document.getElementById('loginTab').onclick = () => renderLoginForm();
    document.getElementById('registerTab').onclick = () => renderRegisterForm();
    renderLoginForm();
}

function renderLoginForm() {
    document.getElementById('loginTab').classList.add('active');
    document.getElementById('registerTab').classList.remove('active');
    document.getElementById('authForm').innerHTML = `
    <form class="form" id="loginForm">
      <div class="field"><label>Логин / email / телефон</label><input name="contact" placeholder="admin@hospinfo.local" required></div>
      <div class="field"><label>Пароль</label><input name="password" type="password" placeholder="••••••" required></div>
      <button class="btn" type="submit">Войти</button>
    </form>
  `;
    document.getElementById('loginForm').onsubmit = async (e) => {
        e.preventDefault();
        const data = Object.fromEntries(new FormData(e.target));
        try {
            const auth = await api('/api/auth/login', { method: 'POST', body: JSON.stringify(data) });
            saveSession(auth);
            await renderApp();
        } catch (err) { setMessage(err.message, 'error'); }
    };
}

function renderRegisterForm() {
    document.getElementById('registerTab').classList.add('active');
    document.getElementById('loginTab').classList.remove('active');
    document.getElementById('authForm').innerHTML = `
    <form class="form" id="registerForm">
      <div class="field"><label>ФИО</label><input name="fullName" placeholder="Иванов Иван Иванович" required></div>
      <div class="field"><label>Дата рождения</label><input name="birthDate" type="date" required></div>
      <div class="field"><label>Email / телефон</label><input name="contact" placeholder="patient@example.com" required></div>
      <div class="field"><label>Аллергии</label><input name="allergies" placeholder="Например: пенициллин, аспирин"></div>
      <div class="field"><label>Пароль</label><input name="password" type="password" minlength="6" required></div>
      <button class="btn" type="submit">Зарегистрироваться как пациент</button>
    </form>
  `;
    document.getElementById('registerForm').onsubmit = async (e) => {
        e.preventDefault();
        const data = Object.fromEntries(new FormData(e.target));
        try {
            const auth = await api('/api/auth/register-patient', { method: 'POST', body: JSON.stringify(data) });
            saveSession(auth);
            await renderApp();
        } catch (err) { setMessage(err.message, 'error'); }
    };
}

async function renderApp() {
    if (!state.token || !state.user) return authPage();
    app.innerHTML = `
    <div class="layout">
      <aside class="sidebar">
        <div class="logo"><span class="logo-mark">✚</span> HospInfo</div>
        <div class="user-box">
          <b>${escapeHtml(state.user.fullName)}</b>
          <small>${escapeHtml(roleName(state.user.role))} · ${escapeHtml(state.user.contact)}</small>
        </div>
        <nav class="nav" id="nav"></nav>
        <button class="logout" id="logoutBtn">Выйти</button>
      </aside>
      <main class="main" id="main"></main>
    </div>
  `;
    document.getElementById('logoutBtn').onclick = async () => {
        try { await api('/api/auth/logout', { method: 'POST' }); } catch (_) {}
        clearSession();
        authPage();
    };
    renderNav();
    await renderCurrentView();
}

function navItem(view, title) {
    const active = state.view === view ? 'active' : '';
    return `<button type="button" class="${active}" data-view="${view}">${title}</button>`;
}

function renderNav() {
    const nav = document.getElementById('nav');

    if (!nav) {
        console.error('Навигация не найдена');
        return;
    }

    if (state.user.role === 'ADMIN') {
        nav.innerHTML =
            navItem('dashboard', 'Обзор') +
            navItem('users', 'Пользователи') +
            navItem('audit', 'Журнал действий') +
            navItem('observability', 'Наблюдаемость');
    } else if (state.user.role === 'DOCTOR') {
        nav.innerHTML =
            navItem('dashboard', 'Мои пациенты') +
            navItem('attach', 'Прикрепить пациента') +
            navItem('observability', 'Health / метрики');
    } else {
        nav.innerHTML =
            navItem('dashboard', 'Моя карта') +
            navItem('observability', 'О системе');
    }

    nav.querySelectorAll('button[data-view]').forEach(btn => {
        btn.addEventListener('click', async () => {
            console.log('Открываю раздел:', btn.dataset.view);

            state.view = btn.dataset.view;

            renderNav();
            await renderCurrentView();
        });
    });
}

async function renderCurrentView() {
    try {
        console.log('Текущий раздел:', state.view, 'Роль:', state.user.role);

        if (state.user.role === 'ADMIN') {
            if (state.view === 'users') {
                return await renderAdminUsers();
            }

            if (state.view === 'audit') {
                return await renderAudit();
            }

            if (state.view === 'observability') {
                return renderObservability();
            }

            return await renderAdminDashboard();
        }

        if (state.user.role === 'DOCTOR') {
            if (state.view === 'attach') {
                return await renderAttachPatient();
            }

            if (state.view === 'observability') {
                return renderObservability();
            }

            return await renderDoctorDashboard();
        }

        if (state.view === 'observability') {
            return renderObservability();
        }

        return await renderPatientDashboard();
    } catch (err) {
        console.error(err);
        document.getElementById('main').innerHTML = `
      <div class="error">
        ${escapeHtml(err.message)}
      </div>
    `;
    }
}

function topbar(title, subtitle) {
    return `<div class="topbar"><div><h2>${escapeHtml(title)}</h2><p>${escapeHtml(subtitle)}</p></div></div>`;
}

async function renderAdminDashboard() {
    const users = await api('/api/admin/users');
    const audit = await api('/api/audit');
    const main = document.getElementById('main');
    const doctors = users.filter(u => u.role === 'DOCTOR').length;
    const patients = users.filter(u => u.role === 'PATIENT').length;
    main.innerHTML = `
    ${topbar('Панель администратора', 'Создание врачей, контроль доступа и журнал действий')}
    <div class="grid three">
      <div class="stat"><b>${users.length}</b><span>учётных записей</span></div>
      <div class="stat"><b>${doctors}</b><span>врачей</span></div>
      <div class="stat"><b>${patients}</b><span>пациентов</span></div>
    </div>
    <div class="grid two" style="margin-top:18px">
      <div class="card">
        <h3>Быстро создать врача</h3>
        <div id="message"></div>
        ${doctorCreateForm()}
      </div>
      <div class="card">
        <h3>Последние действия</h3>
        ${audit.slice(0, 6).map(auditItem).join('') || '<div class="empty">Пока нет действий</div>'}
      </div>
    </div>
  `;
    bindCreateDoctorForm();
}

function doctorCreateForm() {
    return `
    <form class="form" id="createDoctorForm">
      <div class="field"><label>ФИО врача</label><input name="fullName" placeholder="Петров Пётр Петрович" required></div>
      <div class="field"><label>Email / логин</label><input name="contact" placeholder="doctor2@hospinfo.local" required></div>
      <div class="field"><label>Пароль</label><input name="password" type="password" minlength="6" value="doctor123" required></div>
      <button class="btn" type="submit">Создать врача</button>
    </form>`;
}

function bindCreateDoctorForm() {
    const form = document.getElementById('createDoctorForm');
    if (!form) return;
    form.onsubmit = async (e) => {
        e.preventDefault();
        const data = Object.fromEntries(new FormData(e.target));
        try {
            await api('/api/admin/doctors', { method: 'POST', body: JSON.stringify(data) });
            setMessage('Врач создан. Теперь он может войти в систему.', 'success');
            e.target.reset();
        } catch (err) { setMessage(err.message, 'error'); }
    };
}

async function renderAdminUsers() {
    const users = await api('/api/admin/users');
    document.getElementById('main').innerHTML = `
    ${topbar('Пользователи', 'Администратор заводит врачей и может блокировать доступ')}
    <div class="grid two">
      <div class="card">
        <h3>Создать врача</h3>
        <div id="message"></div>
        ${doctorCreateForm()}
      </div>
      <div class="card">
        <h3>Правило безопасности</h3>
        <div class="notice">Самостоятельная регистрация всегда выдаёт только роль <b>Пациент</b>. Роль врача выдаёт только администратор.</div>
      </div>
    </div>
    <div class="card" style="margin-top:18px">
      <h3>Список учётных записей</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>ID</th><th>ФИО</th><th>Логин</th><th>Роль</th><th>Статус</th><th></th></tr></thead>
          <tbody>${users.map(userRow).join('')}</tbody>
        </table>
      </div>
    </div>`;
    bindCreateDoctorForm();
    document.querySelectorAll('[data-toggle-user]').forEach(btn => {
        btn.onclick = async () => {
            try {
                await api(`/api/admin/users/${btn.dataset.toggleUser}/enabled?value=${btn.dataset.enabled}`, { method: 'PATCH' });
                await renderAdminUsers();
            } catch (err) { setMessage(err.message, 'error'); }
        };
    });
}

function userRow(u) {
    const status = u.enabled ? '<span class="badge green">активен</span>' : '<span class="badge red">заблокирован</span>';
    const action = u.role === 'ADMIN' ? '' : `<button class="btn small secondary" data-toggle-user="${u.id}" data-enabled="${!u.enabled}">${u.enabled ? 'Заблокировать' : 'Разблокировать'}</button>`;
    return `<tr><td>${u.id}</td><td>${escapeHtml(u.fullName)}</td><td>${escapeHtml(u.contact)}</td><td><span class="badge">${roleName(u.role)}</span></td><td>${status}</td><td>${action}</td></tr>`;
}

async function renderAudit() {
    const audit = await api('/api/audit');
    document.getElementById('main').innerHTML = `
    ${topbar('Журнал действий', 'Кто, когда и что менял в медицинских данных')}
    <div class="card">
      <div class="table-wrap">
        <table>
          <thead><tr><th>Время</th><th>Пользователь</th><th>Действие</th><th>Объект</th><th>Описание</th></tr></thead>
          <tbody>${audit.map(a => `<tr><td>${escapeHtml(formatDate(a.createdAt))}<br><span class="muted">${escapeHtml(String(a.createdAt).slice(11,19))}</span></td><td>${escapeHtml(a.actorName)}<br><span class="muted">${escapeHtml(a.actorRole)}</span></td><td><span class="badge">${escapeHtml(a.action)}</span></td><td>${escapeHtml(a.objectType)} #${a.objectId ?? '—'}</td><td>${escapeHtml(a.details)}</td></tr>`).join('')}</tbody>
        </table>
      </div>
    </div>`;
}

function auditItem(a) {
    return `<div class="item"><div class="item-head"><div><div class="item-title">${escapeHtml(a.action)}</div><span class="muted">${escapeHtml(a.actorName)} · ${escapeHtml(formatDate(a.createdAt))}</span></div><span class="badge">${escapeHtml(a.objectType)}</span></div><p>${escapeHtml(a.details)}</p></div>`;
}

async function renderDoctorDashboard() {
    const patients = await api('/api/doctor/patients');
    if (!state.selectedPatientId && patients.length) state.selectedPatientId = patients[0].id;
    let card = null;
    if (state.selectedPatientId) card = await api(`/api/doctor/patients/${state.selectedPatientId}/card`);
    state.selectedCard = card;
    document.getElementById('main').innerHTML = `
    ${topbar('Мои пациенты', 'Врач видит только тех пациентов, которых прикрепил к себе')}
    <div class="grid two">
      <div class="card">
        <h3>Список пациентов</h3>
        ${patients.length ? patients.map(patientListItem).join('') : '<div class="empty">Пациенты ещё не прикреплены. Откройте раздел «Прикрепить пациента».</div>'}
      </div>
      <div class="card">
        <h3>Карта пациента</h3>
        ${card ? patientCardHtml(card, true) : '<div class="empty">Выберите пациента</div>'}
      </div>
    </div>`;
    bindPatientSelection();
    bindClinicalForms();
}

function patientListItem(p) {
    const active = state.selectedPatientId === p.id ? 'style="border-color: var(--accent); background:#eff6ff"' : '';
    return `<div class="item" ${active}><div class="item-head"><div><div class="item-title">${escapeHtml(p.fullName)}</div><span class="muted">${escapeHtml(p.contact)} · ${formatDate(p.birthDate)}</span></div><button class="btn small" data-patient-select="${p.id}">Открыть</button></div></div>`;
}

function bindPatientSelection() {
    document.querySelectorAll('[data-patient-select]').forEach(btn => {
        btn.onclick = async () => {
            state.selectedPatientId = Number(btn.dataset.patientSelect);
            state.editingRecord = null;
            state.editingPrescription = null;
            await renderDoctorDashboard();
        };
    });
}

async function renderAttachPatient() {
    document.getElementById('main').innerHTML = `
    ${topbar('Прикрепить пациента', 'Найдите зарегистрированного пациента и добавьте его в свой список')}
    <div class="card">
      <div id="message"></div>
      <form class="row" id="searchPatientForm">
        <input name="q" placeholder="Введите ФИО пациента" style="max-width:420px">
        <button class="btn" type="submit">Найти</button>
      </form>
      <div id="patientSearchResults" style="margin-top:16px"></div>
    </div>`;
    document.getElementById('searchPatientForm').onsubmit = async (e) => {
        e.preventDefault();
        const q = new FormData(e.target).get('q') || '';
        const patients = await api(`/api/doctor/patients/search?q=${encodeURIComponent(q)}`);
        document.getElementById('patientSearchResults').innerHTML = patients.length ? patients.map(p => `
      <div class="item"><div class="item-head"><div><div class="item-title">${escapeHtml(p.fullName)}</div><span class="muted">${escapeHtml(p.contact)} · ${formatDate(p.birthDate)} · врач: ${escapeHtml(p.doctorName || 'не назначен')}</span></div><button class="btn small" data-attach="${p.id}">Прикрепить</button></div></div>`).join('') : '<div class="empty">Пациенты не найдены</div>';
        document.querySelectorAll('[data-attach]').forEach(btn => {
            btn.onclick = async () => {
                try {
                    const p = await api(`/api/doctor/patients/${btn.dataset.attach}/attach`, { method: 'POST' });
                    state.selectedPatientId = p.id;
                    setMessage('Пациент прикреплён к вам.', 'success');
                } catch (err) { setMessage(err.message, 'error'); }
            };
        });
    };
}

function patientCardHtml(card, editable) {
    const p = card.patient;
    return `
    <div class="notice"><b>${escapeHtml(p.fullName)}</b><br>Дата рождения: ${formatDate(p.birthDate)} · Контакт: ${escapeHtml(p.contact)}<br>Аллергии: ${escapeHtml(p.allergies || 'не указаны')}</div>
    ${editable ? clinicalFormsHtml(card) : ''}
    <h4>История болезни</h4>
    ${card.records.length ? card.records.map(r => recordItem(r, editable)).join('') : '<div class="empty">Записей истории болезни пока нет</div>'}
    <h4>Назначения</h4>
    ${card.prescriptions.length ? card.prescriptions.map(p => prescriptionItem(p, editable)).join('') : '<div class="empty">Назначений пока нет</div>'}
  `;
}

function clinicalFormsHtml(card) {
    const r = state.editingRecord;
    const pr = state.editingPrescription;
    return `
    <div id="message"></div>
    <div class="grid two">
      <div>
        <h4>${r ? 'Редактировать запись' : 'Добавить запись'}</h4>
        <form class="form" id="recordForm">
          <input type="hidden" name="id" value="${r?.id || ''}">
          <div class="field"><label>Дата приёма</label><input name="appointmentDate" type="date" value="${r?.appointmentDate || new Date().toISOString().slice(0,10)}" required></div>
          <div class="field"><label>Жалобы</label><textarea name="complaints" required>${escapeHtml(r?.complaints || '')}</textarea></div>
          <div class="field"><label>Осмотр</label><textarea name="examination" required>${escapeHtml(r?.examination || '')}</textarea></div>
          <div class="field"><label>Диагноз МКБ-10</label><input name="diagnosisCode" value="${escapeHtml(r?.diagnosisCode || '')}" placeholder="J06.9" required></div>
          <div class="field"><label>План лечения</label><textarea name="treatmentPlan" required>${escapeHtml(r?.treatmentPlan || '')}</textarea></div>
          <div class="row"><button class="btn" type="submit">${r ? 'Сохранить изменения' : 'Добавить запись'}</button>${r ? '<button class="btn secondary" type="button" id="cancelRecordEdit">Отмена</button>' : ''}</div>
        </form>
      </div>
      <div>
        <h4>${pr ? 'Редактировать назначение' : 'Создать назначение'}</h4>
        <form class="form" id="prescriptionForm">
          <input type="hidden" name="id" value="${pr?.id || ''}">
          <div class="field"><label>Препарат / процедура</label><input name="medicineOrProcedure" value="${escapeHtml(pr?.medicineOrProcedure || '')}" placeholder="Амоксициллин" required></div>
          <div class="field"><label>Дозировка</label><input name="dosage" value="${escapeHtml(pr?.dosage || '')}" placeholder="500 мг 2 раза в день" required></div>
          <div class="grid two">
            <div class="field"><label>Начало</label><input name="periodStart" type="date" value="${pr?.periodStart || new Date().toISOString().slice(0,10)}" required></div>
            <div class="field"><label>Окончание</label><input name="periodEnd" type="date" value="${pr?.periodEnd || new Date().toISOString().slice(0,10)}" required></div>
          </div>
          ${pr ? `<div class="field"><label>Статус</label><select name="status"><option value="ACTIVE" ${pr.status==='ACTIVE'?'selected':''}>Активно</option><option value="CANCELED" ${pr.status==='CANCELED'?'selected':''}>Отменено</option><option value="COMPLETED" ${pr.status==='COMPLETED'?'selected':''}>Выполнено</option></select></div>` : ''}
          <div class="row"><button class="btn" type="submit">${pr ? 'Сохранить назначение' : 'Создать назначение'}</button>${pr ? '<button class="btn secondary" type="button" id="cancelPrescriptionEdit">Отмена</button>' : ''}</div>
        </form>
      </div>
    </div>`;
}

function recordItem(r, editable) {
    return `<div class="item">
    <div class="item-head"><div><div class="item-title">Приём от ${formatDate(r.appointmentDate)}</div><span class="muted">${escapeHtml(r.doctorName)} · диагноз <span class="code">${escapeHtml(r.diagnosisCode)}</span></span></div>${editable ? `<button class="btn small secondary" data-edit-record="${r.id}">Редактировать</button>` : ''}</div>
    <p><b>Жалобы:</b> ${escapeHtml(r.complaints)}</p>
    <p><b>Осмотр:</b> ${escapeHtml(r.examination)}</p>
    <p><b>План:</b> ${escapeHtml(r.treatmentPlan)}</p>
  </div>`;
}

function prescriptionItem(p, editable) {
    return `<div class="item">
    <div class="item-head"><div><div class="item-title">${escapeHtml(p.medicineOrProcedure)}</div><span class="muted">${escapeHtml(p.dosage)} · ${formatDate(p.periodStart)} — ${formatDate(p.periodEnd)}</span></div><div class="row">${statusBadge(p.status)} ${editable ? `<button class="btn small secondary" data-edit-prescription="${p.id}">Изменить</button><button class="btn small danger" data-cancel-prescription="${p.id}">Отменить</button>` : ''}</div></div>
    ${p.warning ? `<p class="warning">${escapeHtml(p.warning)}</p>` : ''}
  </div>`;
}

function bindClinicalForms() {
    document.querySelectorAll('[data-edit-record]').forEach(btn => {
        btn.onclick = async () => {
            state.editingRecord = state.selectedCard.records.find(r => r.id === Number(btn.dataset.editRecord));
            await renderDoctorDashboard();
        };
    });
    document.querySelectorAll('[data-edit-prescription]').forEach(btn => {
        btn.onclick = async () => {
            state.editingPrescription = state.selectedCard.prescriptions.find(p => p.id === Number(btn.dataset.editPrescription));
            await renderDoctorDashboard();
        };
    });
    document.querySelectorAll('[data-cancel-prescription]').forEach(btn => {
        btn.onclick = async () => {
            try {
                await api(`/api/doctor/prescriptions/${btn.dataset.cancelPrescription}/cancel`, { method: 'PATCH' });
                state.editingPrescription = null;
                await renderDoctorDashboard();
            } catch (err) { setMessage(err.message, 'error'); }
        };
    });
    const cancelRecord = document.getElementById('cancelRecordEdit');
    if (cancelRecord) cancelRecord.onclick = async () => { state.editingRecord = null; await renderDoctorDashboard(); };
    const cancelPrescription = document.getElementById('cancelPrescriptionEdit');
    if (cancelPrescription) cancelPrescription.onclick = async () => { state.editingPrescription = null; await renderDoctorDashboard(); };

    const recordForm = document.getElementById('recordForm');
    if (recordForm) {
        recordForm.onsubmit = async (e) => {
            e.preventDefault();
            const data = Object.fromEntries(new FormData(e.target));
            const id = data.id; delete data.id;
            try {
                if (id) await api(`/api/doctor/records/${id}`, { method: 'PUT', body: JSON.stringify(data) });
                else await api(`/api/doctor/patients/${state.selectedPatientId}/records`, { method: 'POST', body: JSON.stringify(data) });
                state.editingRecord = null;
                await renderDoctorDashboard();
            } catch (err) { setMessage(err.message, 'error'); }
        };
    }

    const prescriptionForm = document.getElementById('prescriptionForm');
    if (prescriptionForm) {
        prescriptionForm.onsubmit = async (e) => {
            e.preventDefault();
            const data = Object.fromEntries(new FormData(e.target));
            const id = data.id; delete data.id;
            const allergies = state.selectedCard?.patient?.allergies || '';
            if (allergies && data.medicineOrProcedure) {
                const hit = allergies.toLowerCase().split(/[,;\n]/).map(x => x.trim()).filter(Boolean).find(x => data.medicineOrProcedure.toLowerCase().includes(x));
                if (hit && !confirm(`У пациента указана аллергия: ${hit}. Всё равно сохранить назначение?`)) return;
            }
            try {
                if (id) await api(`/api/doctor/prescriptions/${id}`, { method: 'PUT', body: JSON.stringify(data) });
                else await api(`/api/doctor/patients/${state.selectedPatientId}/prescriptions`, { method: 'POST', body: JSON.stringify(data) });
                state.editingPrescription = null;
                await renderDoctorDashboard();
            } catch (err) { setMessage(err.message, 'error'); }
        };
    }
}

async function renderPatientDashboard() {
    const card = await api('/api/patient/card');
    document.getElementById('main').innerHTML = `
    ${topbar('Моя медицинская карта', 'Пациент видит свои записи и назначения без права редактирования')}
    <div class="card">${patientCardHtml(card, false)}</div>`;
}

async function renderObservability() {
    let health = null;
    try { health = await fetch('/actuator/health').then(r => r.json()); } catch (_) {}
    document.getElementById('main').innerHTML = `
    ${topbar('Наблюдаемость', 'Что показать на скринах: healthcheck, метрики, логи и Grafana')}
    <div class="grid two">
      <div class="card">
        <h3>Healthcheck</h3>
        <div class="notice">Эндпоинт: <span class="code">/actuator/health</span></div>
        <pre class="code" style="display:block; white-space:pre-wrap">${escapeHtml(JSON.stringify(health || { status: 'UNKNOWN' }, null, 2))}</pre>
      </div>
      <div class="card">
        <h3>Метрики</h3>
        <p class="muted">Prometheus забирает метрики с <span class="code">/actuator/prometheus</span>, Grafana открывается на порту <span class="code">3000</span>.</p>
        <div class="row">
          <a class="btn" href="/actuator/prometheus" target="_blank">Открыть Prometheus-метрики</a>
          <a class="btn secondary" href="http://localhost:3000" target="_blank">Открыть Grafana</a>
        </div>
      </div>
    </div>
    <div class="card" style="margin-top:18px">
    </div>`;
}

renderApp();