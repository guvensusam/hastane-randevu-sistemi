// HASTA PANELİ
const PatientPanel = {
    menu: [
        ['overview', '🏠 Özet'],
        ['book', '📅 Randevu Al'],
        ['mine', '📋 Randevularım'],
        ['profile', '👤 Profilim']
    ],
    selectedSlot: null,

    async render(view, el) {
        if (view === 'overview') return this.overview(el);
        if (view === 'book') return this.book(el);
        if (view === 'mine') return this.mine(el);
        if (view === 'profile') return App.profileView(el);
    },

    async book(el) {
        const deps = await Api.get('/api/public/departments');
        el.innerHTML = `
        <div class="card"><h2>Randevu Al</h2>
          <div class="inline">
            <label>Branş<select id="bDep"><option value="">Tümü</option>
              ${deps.map(d => `<option value="${d.id}">${UI.esc(d.name)}</option>`).join('')}</select></label>
            <label>Doktor ara<input id="bQ" placeholder="Ad, soyad, unvan"></label>
            <button class="btn" id="bSearch">Ara</button>
          </div>
          <table><thead><tr><th>Doktor</th><th>Branş</th><th>Poliklinik</th><th>Süre</th><th></th></tr></thead>
          <tbody id="bDocs"></tbody></table>
        </div>
        <div class="card hidden" id="bSlotCard"></div>`;
        const load = () => UI.run(async () => {
            const q = encodeURIComponent(document.getElementById('bQ').value);
            const dep = document.getElementById('bDep').value;
            const docs = await Api.get(`/api/public/doctors?q=${q}${dep ? '&departmentId=' + dep : ''}`);
            document.getElementById('bDocs').innerHTML = docs.map(d => `
              <tr><td>${UI.esc(d.titledFullName)}</td><td>${UI.esc(d.departmentName)}</td>
              <td>${UI.esc(d.polyclinicRoom)}</td><td>${d.slotDurationMinutes} dk</td>
              <td><button class="btn small primary" data-doc="${d.id}" data-name="${UI.esc(d.titledFullName)}">Seç</button></td></tr>`).join('')
              || '<tr><td colspan="5">Doktor bulunamadı.</td></tr>';
        });
        document.getElementById('bSearch').onclick = load;
        document.getElementById('bDep').onchange = load;
        document.getElementById('bDocs').onclick = e => {
            const b = e.target.closest('button[data-doc]');
            if (b) this.slotPicker(b.dataset.doc, b.dataset.name, null, null);
        };
        load();
    },

    // Hem yeni randevu hem güncelleme için ortak saat seçici
    slotPicker(doctorId, doctorName, patientId, rescheduleId, containerId = 'bSlotCard') {
        const card = document.getElementById(containerId);
        card.classList.remove('hidden');
        card.innerHTML = `<h2>${UI.esc(doctorName)} — Uygun Saatler</h2>
          <div class="inline">
            <label>Tarih<input type="date" id="sDate" min="${UI.today()}" value="${UI.today()}"></label>
            <button class="btn" id="sLoad">Saatleri Göster</button>
          </div>
          <p class="hint" id="sInfo"></p>
          <div class="slots" id="sSlots"></div>
          ${rescheduleId ? '' : '<label class="form">Şikayet / Not<textarea id="sNote"></textarea></label>'}
          <button class="btn primary" id="sConfirm" disabled>${rescheduleId ? 'Yeni Saati Onayla' : 'Randevuyu Onayla'}</button>`;
        this.selectedSlot = null;
        const load = () => UI.run(async () => {
            const date = document.getElementById('sDate').value;
            const r = await Api.get(`/api/public/doctors/${doctorId}/slots?date=${date}`);
            document.getElementById('sInfo').textContent =
                `${r.scheduleSummary} • Strateji: ${r.strategyUsed} • ${r.slotDurationMinutes} dk`;
            document.getElementById('sSlots').innerHTML = r.availableSlots.map(s =>
                `<button class="slot" data-start="${s.startTime}">${s.label}</button>`).join('')
                || '<span class="hint">Bu tarihte uygun saat yok.</span>';
            this.selectedSlot = null;
            document.getElementById('sConfirm').disabled = true;
        });
        document.getElementById('sLoad').onclick = load;
        document.getElementById('sDate').onchange = load;
        document.getElementById('sSlots').onclick = e => {
            const b = e.target.closest('.slot');
            if (!b) return;
            document.querySelectorAll('.slot').forEach(x => x.classList.remove('selected'));
            b.classList.add('selected');
            this.selectedSlot = b.dataset.start;
            document.getElementById('sConfirm').disabled = false;
        };
        document.getElementById('sConfirm').onclick = () => UI.run(async () => {
            const date = document.getElementById('sDate').value;
            if (rescheduleId) {
                await Api.put(`/api/appointments/${rescheduleId}/reschedule`, { newDate: date, newStartTime: this.selectedSlot });
                UI.toast('Randevu güncellendi.');
                UI.closeModal();
            } else {
                const note = document.getElementById('sNote').value;
                const a = await Api.post('/api/appointments', {
                    doctorId: Number(doctorId), patientId: patientId ? Number(patientId) : null,
                    appointmentDate: date, startTime: this.selectedSlot, complaintNote: note
                });
                UI.toast('Randevu oluşturuldu: ' + a.appointmentCode);
            }
            App.refreshNotifCount();
            App.navigate(App.role === 'STAFF' ? 'appointments' : 'mine');
        });
        load();
    },

    // Facade: /api/patient/overview tek istekte randevu + bildirim verisini getirir
    async overview(el) {
        const o = await Api.get('/api/patient/overview');
        UI.remember(o.upcomingAppointments);
        UI.remember(o.pastAppointments);
        const rows = (list, withActions) => list.map(a => `<tr>
            <td>${a.appointmentDate}</td><td>${UI.hm(a.startTime)}</td><td>${UI.esc(a.doctorName)}</td>
            <td>${UI.esc(a.departmentName)}</td><td>${UI.badge(a)}</td>
            <td>${UI.detailBtn(a)}${withActions ? `
              <button class="btn small" data-act="res" data-id="${a.id}" data-doc="${a.doctorId}" data-name="${UI.esc(a.doctorName)}">Güncelle</button>
              <button class="btn small danger" data-act="cancel" data-id="${a.id}">İptal</button>` : ''}</td></tr>`).join('');
        const head = '<thead><tr><th>Tarih</th><th>Saat</th><th>Doktor</th><th>Branş</th><th>Durum</th><th></th></tr></thead>';
        el.innerHTML = `
        <div class="stats">
          <div class="stat"><b>${o.upcomingAppointments.length}</b><span>Yaklaşan randevu</span></div>
          <div class="stat"><b>${o.pastAppointments.length}</b><span>Geçmiş randevu</span></div>
          <div class="stat"><b>${o.unreadNotificationCount}</b><span>Okunmamış bildirim</span></div>
        </div>
        <div class="card"><h2>Yaklaşan Randevularım</h2>
          <table>${head}<tbody id="ovUp">${rows(o.upcomingAppointments, true)
            || '<tr><td colspan="6">Yaklaşan randevunuz yok. "Randevu Al" menüsünden oluşturabilirsiniz.</td></tr>'}</tbody></table></div>
        <div class="card"><h2>Geçmiş Randevularım</h2>
          <table>${head}<tbody id="ovPast">${rows(o.pastAppointments, false)
            || '<tr><td colspan="6">Geçmiş randevu kaydı yok.</td></tr>'}</tbody></table></div>
        <div class="card"><h2>Son Bildirimler</h2>
          ${o.recentNotifications.map(n => `<div class="notif ${n.read ? '' : 'unread'}"><b>${UI.esc(n.title)}</b><br>${UI.esc(n.message)}</div>`).join('')
            || '<p class="hint">Bildirim yok.</p>'}</div>`;
        const reload = () => this.overview(el);
        document.getElementById('ovUp').onclick = e => App.appointmentAction(e, reload);
        document.getElementById('ovPast').onclick = e => App.appointmentAction(e, reload);
    },

    async mine(el) {
        const list = UI.remember(await Api.get('/api/appointments/my'));
        el.innerHTML = `<div class="card"><h2>Randevularım</h2>
          <table><thead><tr><th>Kod</th><th>Tarih</th><th>Saat</th><th>Doktor</th><th>Branş</th><th>Durum</th><th>Not</th><th></th></tr></thead>
          <tbody>${list.map(a => `<tr>
            <td>${a.appointmentCode}</td><td>${a.appointmentDate}</td><td>${UI.hm(a.startTime)}-${UI.hm(a.endTime)}</td>
            <td>${UI.esc(a.doctorName)}</td><td>${UI.esc(a.departmentName)}</td><td>${UI.badge(a)}</td>
            <td>${UI.esc(a.doctorNote || a.cancellationReason || a.complaintNote)}</td>
            <td>${UI.detailBtn(a)}${a.status === 'SCHEDULED' ? `
              <button class="btn small" data-act="res" data-id="${a.id}" data-doc="${a.doctorId}" data-name="${UI.esc(a.doctorName)}">Güncelle</button>
              <button class="btn small danger" data-act="cancel" data-id="${a.id}">İptal</button>` : ''}</td>
          </tr>`).join('') || '<tr><td colspan="8">Henüz randevunuz yok.</td></tr>'}</tbody></table></div>`;
        el.querySelector('tbody').onclick = e => App.appointmentAction(e, () => this.mine(el));
    }
};
