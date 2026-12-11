// Uygulama ana kontrolcüsü: oturum, menü, ortak işlemler
const App = {
    user: null,
    role: null,
    current: null,

    panel() {
        return { PATIENT: PatientPanel, DOCTOR: DoctorPanel, STAFF: StaffPanel }[this.role];
    },

    async init() {
        document.querySelectorAll('.tab').forEach(t => t.onclick = () => {
            document.querySelectorAll('.tab').forEach(x => x.classList.remove('active'));
            t.classList.add('active');
            document.getElementById('loginForm').classList.toggle('hidden', t.dataset.tab !== 'loginForm');
            document.getElementById('registerForm').classList.toggle('hidden', t.dataset.tab !== 'registerForm');
        });
        document.getElementById('loginForm').onsubmit = e => {
            e.preventDefault();
            UI.run(async () => this.onAuth(await Api.post('/api/auth/login', UI.formData(e.target))));
        };
        document.getElementById('registerForm').onsubmit = e => {
            e.preventDefault();
            UI.run(async () => this.onAuth(await Api.post('/api/auth/register', UI.formData(e.target))));
        };
        document.getElementById('logoutBtn').onclick = () => UI.run(async () => {
            await Api.post('/api/auth/logout');
            this.forceLogout();
        });
        document.getElementById('notifBtn').onclick = () => this.showNotifications();

        Api.get('/api/public/info')
            .then(info => {
                if (info && info.hospitalName) {
                    document.getElementById('hospitalName').textContent = info.hospitalName;
                }
            })
            .catch(() => { /* yoksay */ });

        if (Api.token) {
            try {
                const me = await Api.get('/api/auth/me');
                this.enter(me);
            } catch { this.forceLogout(); }
        }
    },

    onAuth(res) {
        Api.token = res.token;
        localStorage.setItem('token', res.token);
        this.enter(res.user);
        UI.toast('Hoş geldiniz, ' + res.user.fullName);
    },

    enter(user) {
        this.user = user;
        this.role = user.role;
        document.getElementById('authView').classList.add('hidden');
        document.getElementById('dashView').classList.remove('hidden');
        document.getElementById('userArea').classList.remove('hidden');
        document.getElementById('userBadge').textContent = `${user.fullName} (${user.roleDisplayName})`;
        const nav = document.getElementById('sideNav');
        nav.innerHTML = this.panel().menu.map(m => `<button data-view="${m[0]}">${m[1]}</button>`).join('');
        nav.onclick = e => { const v = e.target.dataset.view; if (v) this.navigate(v); };
        this.navigate(this.panel().menu[0][0]);
        this.refreshNotifCount();
    },

    forceLogout() {
        Api.token = null;
        localStorage.removeItem('token');
        this.user = null;
        document.getElementById('authView').classList.remove('hidden');
        document.getElementById('dashView').classList.add('hidden');
        document.getElementById('userArea').classList.add('hidden');
    },

    navigate(view) {
        this.current = view;
        document.querySelectorAll('#sideNav button').forEach(b => b.classList.toggle('active', b.dataset.view === view));
        const el = document.getElementById('content');
        el.innerHTML = '<div class="card">Yükleniyor...</div>';
        UI.run(() => this.panel().render(view, el));
    },

    async refreshNotifCount() {
        try {
            const r = await Api.get('/api/notifications/unread-count');
            document.getElementById('notifCount').textContent = r.count;
        } catch { /* yoksay */ }
    },

    async showNotifications() {
        await UI.run(async () => {
            const list = await Api.get('/api/notifications');
            UI.modal(`<h2>Bildirimler</h2>
              <button class="btn small" id="readAll">Tümünü okundu yap</button>
              ${list.map(n => `<div class="notif ${n.read ? '' : 'unread'}"><b>${UI.esc(n.title)}</b><br>${UI.esc(n.message)}<br>
              <small>${String(n.createdAt).replace('T', ' ').slice(0, 16)} • ${n.channel}</small></div>`).join('') || '<p>Bildirim yok.</p>'}`);
            document.getElementById('readAll').onclick = () => UI.run(async () => {
                await Api.put('/api/notifications/read-all');
                UI.closeModal();
                this.refreshNotifCount();
            });
        });
    },

    // Randevu tablolarındaki ortak buton işlemleri (iptal, güncelle, tamamla, gelmedi, not)
    appointmentAction(e, reload) {
        const b = e.target.closest('button[data-act]');
        if (!b) return;
        const id = b.dataset.id;
        const act = b.dataset.act;
        if (act === 'detail') {
            UI.appointmentDetail(UI.apptCache[id]);
        } else if (act === 'cancel') {
            const reason = prompt('İptal nedeni:');
            if (reason === null) return;
            UI.run(async () => { await Api.put(`/api/appointments/${id}/cancel`, { reason }); UI.toast('Randevu iptal edildi.'); reload(); this.refreshNotifCount(); });
        } else if (act === 'res') {
            UI.modal('<div id="resCard"></div><button class="btn" onclick="UI.closeModal()">Kapat</button>');
            PatientPanel.slotPicker(b.dataset.doc, b.dataset.name, null, id, 'resCard');
        } else if (act === 'complete' || act === 'noshow' || act === 'note') {
            const note = prompt('Muayene notu (isteğe bağlı):') ;
            if (note === null) return;
            const path = { complete: 'complete', noshow: 'no-show', note: 'note' }[act];
            UI.run(async () => { await Api.put(`/api/appointments/${id}/${path}`, { doctorNote: note }); UI.toast('İşlem kaydedildi.'); reload(); this.refreshNotifCount(); });
        }
    },

    async profileView(el) {
        const u = await Api.get('/api/auth/me');
        const isPatient = u.role === 'PATIENT';
        el.innerHTML = `<div class="card"><h2>Profilim</h2>
          <p class="hint">${u.roleDisplayName} • ${UI.esc(u.username)}
            ${u.patientNumber ? ' • Hasta No: ' + u.patientNumber : ''}
            ${u.licenseNumber ? ' • Sicil: ' + u.licenseNumber + ' • Branş: ' + UI.esc(u.departmentName)
                + (u.polyclinicRoom ? ' • Poliklinik: ' + UI.esc(u.polyclinicRoom) : '')
                + (u.slotDurationMinutes ? ' • Muayene süresi: ' + u.slotDurationMinutes + ' dk' : '') : ''}
            ${u.employeeNumber ? ' • Personel No: ' + u.employeeNumber : ''}</p>
          <form id="profF" class="form"><div class="grid2">
            <label>Ad<input name="firstName" value="${UI.esc(u.firstName)}"></label>
            <label>Soyad<input name="lastName" value="${UI.esc(u.lastName)}"></label>
            <label>E-posta<input name="email" value="${UI.esc(u.email)}"></label>
            <label>Telefon<input name="phone" value="${UI.esc(u.phone)}"></label>
            ${isPatient ? `
            <label>Doğum Tarihi<input type="date" name="birthDate" value="${u.birthDate || ''}"></label>
            <label>Kan Grubu<input name="bloodType" value="${UI.esc(u.bloodType)}"></label>
            <label>Adres<input name="address" value="${UI.esc(u.address)}"></label>` : ''}
            <label>Yeni Şifre (boş bırakılabilir)<input type="password" name="newPassword"></label>
          </div><button class="btn primary">Kaydet</button></form>
          <h3>Yetkileriniz (RBAC)</h3><p class="hint">${u.permissions.join(' • ')}</p></div>`;
        document.getElementById('profF').onsubmit = e => {
            e.preventDefault();
            UI.run(async () => {
                const r = await Api.put('/api/auth/me', UI.formData(e.target));
                document.getElementById('userBadge').textContent = `${r.fullName} (${r.roleDisplayName})`;
                UI.toast('Profil güncellendi.');
            });
        };
    }
};

App.init();
