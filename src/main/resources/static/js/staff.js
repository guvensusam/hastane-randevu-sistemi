// PERSONEL PANELİ
const StaffPanel = {
    menu: [
        ['dashboard', '📊 Genel Bakış'],
        ['appointments', '📋 Randevular'],
        ['newAppt', '➕ Hastaya Randevu'],
        ['patients', '🧑‍🤝‍🧑 Hastalar'],
        ['doctors', '👨‍⚕️ Doktorlar'],
        ['departments', '🏷️ Branşlar'],
        ['config', '⚙️ Sistem Ayarları'],
        ['audit', '🧾 Denetim Kayıtları']
    ],

    async render(view, el) {
        const map = {
            dashboard: this.dashboard, appointments: this.appointments, newAppt: this.newAppt,
            patients: this.patients, doctors: this.doctors, departments: this.departments,
            config: this.config, audit: this.audit
        };
        return map[view].call(this, el);
    },

    async dashboard(el) {
        const a = await Api.get('/api/staff/analytics');
        const m = a.observerEventMetrics;
        el.innerHTML = `
        <div class="stats">
          <div class="stat"><b>${a.totalPatients}</b><span>Hasta</span></div>
          <div class="stat"><b>${a.totalDoctors}</b><span>Doktor</span></div>
          <div class="stat"><b>${a.totalDepartments}</b><span>Branş</span></div>
          <div class="stat"><b>${a.totalAppointments}</b><span>Toplam Randevu</span></div>
          <div class="stat"><b>${a.activeScheduledAppointments}</b><span>Aktif Randevu</span></div>
        </div>
        <div class="card"><h2>Doktor İş Yükü</h2>
          <table><thead><tr><th>Doktor</th><th>Branş</th><th>Gün/Hafta</th><th>Saat/Hafta</th><th>Toplam</th><th>Planlı</th><th>Tamamlanan</th><th>Gelmedi</th><th>İptal</th></tr></thead>
          <tbody>${a.doctorWorkloads.map(w => `<tr><td>${UI.esc(w.doctorName)}</td><td>${UI.esc(w.departmentName)}</td>
            <td>${w.weeklyWorkingDays}</td><td>${w.weeklyWorkingHours}</td><td>${w.totalAppointments}</td><td>${w.scheduledCount}</td>
            <td>${w.completedCount}</td><td>${w.noShowCount}</td><td>${w.cancelledCount}</td></tr>`).join('')}</tbody></table></div>
        <div class="card"><h2>Observer Olay Sayaçları (bu oturum)</h2>
          <p class="hint">ScheduleMetricsObserver tarafından uygulama çalıştığı sürece tutulur.</p>
          <div class="stats">${Object.entries(m).map(([k, v]) => `<div class="stat"><b>${v}</b><span>${k}</span></div>`).join('')}</div></div>`;
    },

    async appointments(el) {
        const [docs, patients] = await Promise.all([Api.get('/api/staff/doctors'), Api.get('/api/staff/patients')]);
        el.innerHTML = `<div class="card"><h2>Tüm Randevular</h2>
          <div class="inline">
            <label>Doktor<select id="fDoc"><option value="">Tümü</option>${docs.map(d => `<option value="${d.id}">${UI.esc(d.titledFullName)}</option>`).join('')}</select></label>
            <label>Hasta<select id="fPat"><option value="">Tümü</option>${patients.map(p => `<option value="${p.id}">${UI.esc(p.fullName)} (${UI.esc(p.patientNumber)})</option>`).join('')}</select></label>
            <label>Durum<select id="fSt"><option value="">Tümü</option><option value="SCHEDULED">Planlandı</option>
              <option value="COMPLETED">Tamamlandı</option><option value="NO_SHOW">Gelmedi</option><option value="CANCELLED">İptal</option></select></label>
            <label>Başlangıç<input type="date" id="fS"></label><label>Bitiş<input type="date" id="fE"></label>
            <button class="btn" id="fGo">Filtrele</button>
          </div>
          <table><thead><tr><th>Kod</th><th>Tarih</th><th>Saat</th><th>Hasta</th><th>Doktor</th><th>Branş</th><th>Durum</th><th></th></tr></thead>
          <tbody id="fBody"></tbody></table></div>`;
        const load = () => UI.run(async () => {
            const p = new URLSearchParams();
            const v = id => document.getElementById(id).value;
            if (v('fDoc')) p.set('doctorId', v('fDoc'));
            if (v('fPat')) p.set('patientId', v('fPat'));
            if (v('fSt')) p.set('status', v('fSt'));
            if (v('fS')) p.set('startDate', v('fS'));
            if (v('fE')) p.set('endDate', v('fE'));
            const list = UI.remember(await Api.get('/api/staff/appointments?' + p));
            document.getElementById('fBody').innerHTML = list.map(a => `<tr>
              <td>${a.appointmentCode}</td><td>${a.appointmentDate}</td><td>${UI.hm(a.startTime)}-${UI.hm(a.endTime)}</td>
              <td>${UI.esc(a.patientName)}</td><td>${UI.esc(a.doctorName)}</td><td>${UI.esc(a.departmentName)}</td><td>${UI.badge(a)}</td>
              <td>${UI.detailBtn(a)}${a.status === 'SCHEDULED' ? `
                <button class="btn small" data-act="res" data-id="${a.id}" data-doc="${a.doctorId}" data-name="${UI.esc(a.doctorName)}">Güncelle</button>
                <button class="btn small danger" data-act="cancel" data-id="${a.id}">İptal</button>` : ''}</td></tr>`).join('')
                || '<tr><td colspan="8">Kayıt yok.</td></tr>';
        });
        document.getElementById('fGo').onclick = load;
        document.getElementById('fBody').onclick = e => App.appointmentAction(e, load);
        load();
    },

    async newAppt(el) {
        const [patients, docs] = await Promise.all([Api.get('/api/staff/patients'), Api.get('/api/public/doctors')]);
        el.innerHTML = `<div class="card"><h2>Hasta Adına Randevu Oluştur</h2>
          <div class="inline">
            <label>Hasta<select id="nP">${patients.filter(p => p.active).map(p => `<option value="${p.id}">${UI.esc(p.fullName)} (${p.patientNumber})</option>`).join('')}</select></label>
            <label>Doktor<select id="nD">${docs.map(d => `<option value="${d.id}">${UI.esc(d.titledFullName)} - ${UI.esc(d.departmentName)}</option>`).join('')}</select></label>
            <button class="btn primary" id="nGo">Saatleri Göster</button>
          </div></div><div class="card hidden" id="bSlotCard"></div>`;
        document.getElementById('nGo').onclick = () => {
            const d = document.getElementById('nD');
            PatientPanel.slotPicker(d.value, d.options[d.selectedIndex].text, document.getElementById('nP').value, null);
        };
    },

    async patients(el) {
        el.innerHTML = `<div class="card"><h2>Hastalar</h2>
          <div class="inline"><label>Ara<input id="pQ" placeholder="Ad, hasta no, T.C."></label>
          <button class="btn" id="pGo">Ara</button><button class="btn primary" id="pNew">+ Yeni Hasta</button></div>
          <table><thead><tr><th>Hasta No</th><th>Ad Soyad</th><th>T.C.</th><th>E-posta</th><th>Telefon</th><th>Kan</th><th>Durum</th><th></th></tr></thead>
          <tbody id="pBody"></tbody></table></div>`;
        let cache = [];
        const load = () => UI.run(async () => {
            cache = await Api.get('/api/staff/patients?q=' + encodeURIComponent(document.getElementById('pQ').value));
            document.getElementById('pBody').innerHTML = cache.map(p => `<tr>
              <td>${p.patientNumber}</td><td>${UI.esc(p.fullName)}</td><td>${p.tcNo}</td><td>${UI.esc(p.email)}</td>
              <td>${UI.esc(p.phone)}</td><td>${UI.esc(p.bloodType)}</td><td>${p.active ? 'Aktif' : 'Pasif'}</td>
              <td><button class="btn small" data-edit="${p.id}">Düzenle</button>
              ${p.active ? `<button class="btn small danger" data-del="${p.id}">Pasifleştir</button>` : ''}</td></tr>`).join('');
        });
        document.getElementById('pGo').onclick = load;
        document.getElementById('pNew').onclick = () => {
            UI.modal(`<h2>Yeni Hasta</h2><form id="mF" class="form"><div class="grid2">
              <label>Ad<input name="firstName" required></label><label>Soyad<input name="lastName" required></label>
              <label>T.C.<input name="tcNo" maxlength="11" required></label><label>Doğum<input type="date" name="birthDate"></label>
              <label>E-posta<input name="email" type="email" required></label><label>Telefon<input name="phone"></label>
              <label>Kullanıcı adı<input name="username" required></label><label>Şifre<input name="password" required></label>
              <label>Kan grubu<input name="bloodType"></label><label>Adres<input name="address"></label></div>
              <button class="btn primary">Kaydet</button></form>`);
            document.getElementById('mF').onsubmit = e => { e.preventDefault(); UI.run(async () => {
                await Api.post('/api/staff/patients', UI.formData(e.target)); UI.closeModal(); UI.toast('Hasta eklendi.'); load(); }); };
        };
        document.getElementById('pBody').onclick = e => {
            const del = e.target.dataset.del, edit = e.target.dataset.edit;
            if (del && confirm('Hasta pasif duruma alınsın mı? İleri tarihli aktif randevuları da iptal edilecek.')) UI.run(async () => {
                const r = await Api.del('/api/staff/patients/' + del); UI.toast(r.message); load(); });
            if (edit) {
                const p = cache.find(x => x.id == edit);
                UI.modal(`<h2>Hasta Düzenle</h2><form id="mF" class="form"><div class="grid2">
                  <label>Ad<input name="firstName" value="${UI.esc(p.firstName)}"></label><label>Soyad<input name="lastName" value="${UI.esc(p.lastName)}"></label>
                  <label>E-posta<input name="email" value="${UI.esc(p.email)}"></label><label>Telefon<input name="phone" value="${UI.esc(p.phone)}"></label>
                  <label>Doğum<input type="date" name="birthDate" value="${p.birthDate || ''}"></label><label>Kan<input name="bloodType" value="${UI.esc(p.bloodType)}"></label>
                  <label>Adres<input name="address" value="${UI.esc(p.address)}"></label>
                  <label>Durum<select name="active"><option value="true" ${p.active ? 'selected' : ''}>Aktif</option><option value="false" ${!p.active ? 'selected' : ''}>Pasif</option></select></label>
                  </div><button class="btn primary">Kaydet</button></form>`);
                document.getElementById('mF').onsubmit = ev => { ev.preventDefault(); UI.run(async () => {
                    await Api.put('/api/staff/patients/' + edit, UI.formData(ev.target)); UI.closeModal(); UI.toast('Güncellendi.'); load(); }); };
            }
        };
        load();
    },

    async doctors(el) {
        const deps = await Api.get('/api/staff/departments');
        const depOpts = sel => deps.filter(d => d.active).map(d => `<option value="${d.id}" ${d.id == sel ? 'selected' : ''}>${UI.esc(d.name)}</option>`).join('');
        el.innerHTML = `<div class="card"><h2>Doktorlar</h2>
          <div class="inline">
            <label>Ara<input id="dQ" placeholder="Ad, soyad, unvan"></label>
            <label>Branş<select id="dDep"><option value="">Tümü</option>${deps.map(d => `<option value="${d.id}">${UI.esc(d.name)}</option>`).join('')}</select></label>
            <button class="btn" id="dGo">Ara</button>
            <button class="btn primary" id="dNew">+ Yeni Doktor</button></div>
          <table><thead><tr><th>Doktor</th><th>Sicil</th><th>Branş</th><th>Poliklinik</th><th>Süre</th><th>Durum</th><th></th></tr></thead>
          <tbody id="dBody"></tbody></table></div><div id="dSch"></div>`;
        let cache = [];
        const load = () => UI.run(async () => {
            const p = new URLSearchParams();
            const q = document.getElementById('dQ').value.trim();
            const dep = document.getElementById('dDep').value;
            if (q) p.set('q', q);
            if (dep) p.set('departmentId', dep);
            cache = await Api.get('/api/staff/doctors?' + p);
            document.getElementById('dBody').innerHTML = cache.map(d => `<tr>
              <td>${UI.esc(d.titledFullName)}</td><td>${d.licenseNumber}</td><td>${UI.esc(d.departmentName)}</td>
              <td>${UI.esc(d.polyclinicRoom)}</td><td>${d.slotDurationMinutes} dk</td><td>${d.active ? 'Aktif' : 'Pasif'}</td>
              <td><button class="btn small" data-edit="${d.id}">Düzenle</button>
              <button class="btn small" data-sch="${d.id}">Takvim</button>
              ${d.active ? `<button class="btn small danger" data-del="${d.id}">Pasifleştir</button>` : ''}</td></tr>`).join('')
              || '<tr><td colspan="7">Doktor bulunamadı.</td></tr>';
        });
        document.getElementById('dGo').onclick = load;
        document.getElementById('dDep').onchange = load;
        document.getElementById('dNew').onclick = () => {
            UI.modal(`<h2>Yeni Doktor</h2><form id="mF" class="form"><div class="grid2">
              <label>Unvan<input name="title" value="Uzm. Dr."></label><label>Branş<select name="departmentId">${depOpts()}</select></label>
              <label>Ad<input name="firstName" required></label><label>Soyad<input name="lastName" required></label>
              <label>E-posta<input name="email" type="email" required></label><label>Telefon<input name="phone"></label>
              <label>Kullanıcı adı<input name="username" required></label><label>Şifre<input name="password" required></label>
              <label>Sicil No<input name="licenseNumber"></label><label>Poliklinik<input name="polyclinicRoom"></label>
              <label>Muayene süresi (dk)<input type="number" name="slotDurationMinutes" value="30" min="10"></label></div>
              <button class="btn primary">Kaydet</button></form>`);
            document.getElementById('mF').onsubmit = e => { e.preventDefault(); UI.run(async () => {
                await Api.post('/api/staff/doctors', UI.formData(e.target)); UI.closeModal(); UI.toast('Doktor eklendi.'); load(); }); };
        };
        document.getElementById('dBody').onclick = e => {
            const { del, edit, sch } = e.target.dataset;
            if (del && confirm('Doktor pasif duruma alınsın mı? İleri tarihli aktif randevuları iptal edilip hastalara bildirim gönderilecek.')) UI.run(async () => {
                const r = await Api.del('/api/staff/doctors/' + del); UI.toast(r.message); load(); });
            if (sch) {
                const d = cache.find(x => x.id == sch);
                UI.run(() => ScheduleEditor.render(document.getElementById('dSch'), `/api/staff/doctors/${sch}/schedules`, d.titledFullName + ' — Çalışma Takvimi'));
            }
            if (edit) {
                const d = cache.find(x => x.id == edit);
                UI.modal(`<h2>Doktor Düzenle</h2><form id="mF" class="form"><div class="grid2">
                  <label>Unvan<input name="title" value="${UI.esc(d.title)}"></label><label>Branş<select name="departmentId">${depOpts(d.departmentId)}</select></label>
                  <label>Ad<input name="firstName" value="${UI.esc(d.firstName)}"></label><label>Soyad<input name="lastName" value="${UI.esc(d.lastName)}"></label>
                  <label>E-posta<input name="email" value="${UI.esc(d.email)}"></label><label>Telefon<input name="phone" value="${UI.esc(d.phone)}"></label>
                  <label>Poliklinik<input name="polyclinicRoom" value="${UI.esc(d.polyclinicRoom)}"></label>
                  <label>Süre (dk)<input type="number" name="slotDurationMinutes" value="${d.slotDurationMinutes}" min="10"></label>
                  <label>Durum<select name="active"><option value="true" ${d.active ? 'selected' : ''}>Aktif</option><option value="false" ${!d.active ? 'selected' : ''}>Pasif</option></select></label>
                  </div><button class="btn primary">Kaydet</button></form>`);
                document.getElementById('mF').onsubmit = ev => { ev.preventDefault(); UI.run(async () => {
                    await Api.put('/api/staff/doctors/' + edit, UI.formData(ev.target)); UI.closeModal(); UI.toast('Güncellendi.'); load(); }); };
            }
        };
        load();
    },

    async departments(el) {
        const list = await Api.get('/api/staff/departments');
        el.innerHTML = `<div class="card"><h2>Branşlar</h2>
          <table><thead><tr><th>Ad</th><th>Açıklama</th><th>Varsayılan Süre</th><th>Durum</th><th></th></tr></thead>
          <tbody>${list.map(d => `<tr><td>${UI.esc(d.name)}</td><td>${UI.esc(d.description)}</td><td>${d.defaultSlotMinutes} dk</td>
            <td>${d.active ? 'Aktif' : 'Pasif'}</td><td>
            <button class="btn small" data-edit="${d.id}">Düzenle</button>
            <button class="btn small" data-tog="${d.id}" data-act="${!d.active}">${d.active ? 'Pasifleştir' : 'Aktifleştir'}</button></td></tr>`).join('')}</tbody></table></div>
          <div class="card"><h2>Yeni Branş</h2><form id="depF" class="inline">
            <label>Ad<input name="name" required></label><label>Açıklama<input name="description"></label>
            <label>Süre (dk)<input type="number" name="defaultSlotMinutes" value="30" min="10"></label>
            <button class="btn primary">Ekle</button></form></div>`;
        el.querySelector('tbody').onclick = e => {
            const edit = e.target.dataset.edit;
            const id = e.target.dataset.tog;
            if (edit) {
                const d = list.find(x => x.id == edit);
                UI.modal(`<h2>Branş Düzenle</h2><form id="mF" class="form"><div class="grid2">
                  <label>Branş Adı<input name="name" value="${UI.esc(d.name)}" required></label>
                  <label>Varsayılan Süre (dk)<input type="number" name="defaultSlotMinutes" value="${d.defaultSlotMinutes}" min="10" required></label>
                  <label>Açıklama<input name="description" value="${UI.esc(d.description)}"></label>
                  <label>Durum<select name="active"><option value="true" ${d.active ? 'selected' : ''}>Aktif</option><option value="false" ${!d.active ? 'selected' : ''}>Pasif</option></select></label>
                  </div><button class="btn primary">Kaydet</button></form>`);
                document.getElementById('mF').onsubmit = ev => {
                    ev.preventDefault();
                    UI.run(async () => {
                        await Api.put('/api/staff/departments/' + edit, UI.formData(ev.target));
                        UI.closeModal();
                        UI.toast('Branş güncellendi.');
                        this.departments(el);
                    });
                };
            }
            if (id) UI.run(async () => { await Api.put('/api/staff/departments/' + id, { active: e.target.dataset.act === 'true' }); this.departments(el); });
        };
        document.getElementById('depF').onsubmit = e => { e.preventDefault(); UI.run(async () => {
            await Api.post('/api/staff/departments', UI.formData(e.target)); UI.toast('Branş eklendi.'); this.departments(el); }); };
    },

    async config(el) {
        const c = await Api.get('/api/staff/config');
        el.innerHTML = `<div class="card"><h2>Sistem Ayarları (Singleton)</h2>
          <p class="hint">Bu değerler HospitalSystemConfig tekil (Singleton) nesnesinde tutulur ve tüm sistemde ortak kullanılır.</p>
          <form id="cfgF" class="form"><div class="grid2">
            <label>Hastane adı<input name="hospitalName" value="${UI.esc(c.hospitalName)}"></label>
            <label>Varsayılan randevu süresi (dk)<input type="number" name="defaultSlotDurationMinutes" value="${c.defaultSlotDurationMinutes}"></label>
            <label>Hasta için min. iptal süresi (saat)<input type="number" name="minCancelNoticeHours" value="${c.minCancelNoticeHours}"></label>
            <label>Hasta başına maks. aktif randevu<input type="number" name="maxActiveAppointmentsPerPatient" value="${c.maxActiveAppointmentsPerPatient}"></label>
            <label>Aktif slot stratejisi (Strategy)<select name="activeSlotStrategyKey">
              ${c.availableStrategies.map(s => `<option value="${s.key}" ${s.key === c.activeSlotStrategyKey ? 'selected' : ''}>${UI.esc(s.description)}</option>`).join('')}</select></label>
          </div><button class="btn primary">Kaydet</button></form></div>`;
        document.getElementById('cfgF').onsubmit = e => { e.preventDefault(); UI.run(async () => {
            const r = await Api.put('/api/staff/config', UI.formData(e.target));
            document.getElementById('hospitalName').textContent = r.hospitalName;
            UI.toast('Ayarlar kaydedildi.'); }); };
    },

    async audit(el) {
        const list = await Api.get('/api/staff/audit-logs');
        el.innerHTML = `<div class="card"><h2>Denetim Kayıtları (AuditLogObserver)</h2>
          <table><thead><tr><th>Zaman</th><th>Olay</th><th>Kullanıcı</th><th>Rol</th><th>Detay</th></tr></thead>
          <tbody>${list.map(a => `<tr><td>${String(a.createdAt).replace('T', ' ').slice(0, 19)}</td><td>${a.eventType}</td>
            <td>${UI.esc(a.actorUsername)}</td><td>${a.actorRole}</td><td>${UI.esc(a.details)}</td></tr>`).join('')
            || '<tr><td colspan="5">Kayıt yok.</td></tr>'}</tbody></table></div>`;
    }
};
