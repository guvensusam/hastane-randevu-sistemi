// DOKTOR PANELİ
const DAYS = [['MONDAY', 'Pazartesi'], ['TUESDAY', 'Salı'], ['WEDNESDAY', 'Çarşamba'], ['THURSDAY', 'Perşembe'],
    ['FRIDAY', 'Cuma'], ['SATURDAY', 'Cumartesi'], ['SUNDAY', 'Pazar']];

const DoctorPanel = {
    menu: [
        ['today', '🩺 Günlük Liste'],
        ['week', '📆 Haftalık Takvim'],
        ['all', '📋 Tüm Randevularım'],
        ['schedule', '🗓️ Çalışma Takvimim'],
        ['directory', '🏥 Branş & Poliklinikler'],
        ['profile', '👤 Profilim']
    ],

    async render(view, el) {
        if (view === 'today') return this.list(el, true);
        if (view === 'week') return this.week(el);
        if (view === 'all') return this.list(el, false);
        if (view === 'schedule') return ScheduleEditor.render(el, '/api/doctor/schedules');
        if (view === 'directory') return this.directory(el);
        if (view === 'profile') return App.profileView(el);
    },

    async directory(el) {
        const [deps, docs] = await Promise.all([
            Api.get('/api/public/departments'),
            Api.get('/api/public/doctors')
        ]);
        const renderDocs = list => list.map(d => `<tr>
            <td>${UI.esc(d.titledFullName)}</td>
            <td>${UI.esc(d.departmentName)}</td>
            <td>${UI.esc(d.polyclinicRoom)}</td>
            <td>${d.slotDurationMinutes} dk</td>
            <td>${(d.schedules || []).map(s =>
                `${UI.esc(s.dayTurkish)}: ${UI.hm(s.startTime)}-${UI.hm(s.endTime)}` +
                (s.breakStartTime ? ` (Mola ${UI.hm(s.breakStartTime)}-${UI.hm(s.breakEndTime)})` : '')
            ).join('<br>') || '<span class="hint">Tanımlı takvim yok</span>'}</td>
        </tr>`).join('') || '<tr><td colspan="5">Kayıt bulunamadı.</td></tr>';

        el.innerHTML = `
        <div class="card"><h2>Hastane Branşları</h2>
          <table><thead><tr><th>Branş</th><th>Açıklama</th><th>Varsayılan Süre</th></tr></thead>
          <tbody>${deps.map(d => `<tr><td>${UI.esc(d.name)}</td><td>${UI.esc(d.description)}</td><td>${d.defaultSlotMinutes} dk</td></tr>`).join('')
            || '<tr><td colspan="3">Branş bulunamadı.</td></tr>'}</tbody></table>
        </div>
        <div class="card"><h2>Poliklinikler ve Doktor Çalışma Saatleri</h2>
          <div class="inline">
            <label>Branş<select id="dirDep"><option value="">Tümü</option>
              ${deps.map(d => `<option value="${d.id}">${UI.esc(d.name)}</option>`).join('')}</select></label>
          </div>
          <table><thead><tr><th>Doktor</th><th>Branş</th><th>Poliklinik</th><th>Süre</th><th>Çalışma Saatleri</th></tr></thead>
          <tbody id="dirBody">${renderDocs(docs)}</tbody></table>
        </div>`;
        document.getElementById('dirDep').onchange = e => {
            const depId = e.target.value;
            document.getElementById('dirBody').innerHTML = renderDocs(
                depId ? docs.filter(d => String(d.departmentId) === depId) : docs
            );
        };
    },

    async week(el) {
        const base = this._week || UI.today();
        const d = new Date(base + 'T00:00:00');
        const monday = new Date(d); monday.setDate(d.getDate() - ((d.getDay() + 6) % 7));
        const days = [...Array(7)].map((_, i) => { const x = new Date(monday); x.setDate(monday.getDate() + i);
            return x.getFullYear() + '-' + String(x.getMonth() + 1).padStart(2, '0') + '-' + String(x.getDate()).padStart(2, '0'); });
        const list = await Api.get(`/api/appointments/my?startDate=${days[0]}&endDate=${days[6]}`);
        el.innerHTML = `<div class="card"><h2>Haftalık Randevu Takvimi</h2>
          <div class="inline"><label>Hafta (herhangi bir gün)<input type="date" id="wDate" value="${base}"></label></div>
          <table><thead><tr>${days.map((x, i) => `<th>${DAYS[i][1]}<br>${x}</th>`).join('')}</tr></thead>
          <tbody><tr>${days.map(x => `<td>${list.filter(a => a.appointmentDate === x).map(a =>
            `<div style="margin-bottom:6px">${UI.hm(a.startTime)} ${UI.esc(a.patientName)}<br>${UI.badge(a)}</div>`).join('') || '<span class="hint">—</span>'}</td>`).join('')}</tr></tbody></table></div>`;
        document.getElementById('wDate').onchange = e => { this._week = e.target.value; this.week(el); };
    },

    async list(el, daily) {
        const date = this._date || UI.today();
        const url = daily ? `/api/appointments/my?startDate=${date}` : '/api/appointments/my';
        const list = UI.remember(await Api.get(url));
        el.innerHTML = `<div class="card"><h2>${daily ? 'Günlük Hasta Listesi' : 'Tüm Randevularım'}</h2>
          ${daily ? `<div class="inline"><label>Tarih<input type="date" id="dDate" value="${date}"></label></div>` : ''}
          <table><thead><tr><th>Tarih</th><th>Saat</th><th>Hasta</th><th>Hasta No</th><th>Kan</th><th>Şikayet</th><th>Durum</th><th>Muayene Notu</th><th></th></tr></thead>
          <tbody>${list.map(a => `<tr>
            <td>${a.appointmentDate}</td><td>${UI.hm(a.startTime)}-${UI.hm(a.endTime)}</td>
            <td>${UI.esc(a.patientName)}</td><td>${UI.esc(a.patientNumber)}</td><td>${UI.esc(a.patientBloodType)}</td>
            <td>${UI.esc(a.complaintNote)}</td><td>${UI.badge(a)}</td><td>${UI.esc(a.doctorNote)}</td>
            <td>${UI.detailBtn(a)}${a.status === 'SCHEDULED' ? `
              <button class="btn small ok" data-act="complete" data-id="${a.id}">Tamamlandı</button>
              <button class="btn small" data-act="noshow" data-id="${a.id}">Gelmedi</button>
              <button class="btn small danger" data-act="cancel" data-id="${a.id}">İptal</button>` :
              (a.status === 'COMPLETED' ? `<button class="btn small" data-act="note" data-id="${a.id}">Not</button>` : '')}</td>
          </tr>`).join('') || '<tr><td colspan="9">Kayıt yok.</td></tr>'}</tbody></table></div>`;
        if (daily) document.getElementById('dDate').onchange = e => { this._date = e.target.value; this.list(el, true); };
        el.querySelector('tbody').onclick = e => App.appointmentAction(e, () => this.list(el, daily));
    }
};

// Doktor ve personelin ortak kullandığı çalışma takvimi düzenleyici
const ScheduleEditor = {
    async render(el, baseUrl, title = 'Çalışma Takvimi') {
        const list = await Api.get(baseUrl);
        el.innerHTML = `<div class="card"><h2>${UI.esc(title)}</h2>
          <table><thead><tr><th>Gün</th><th>Başlangıç</th><th>Bitiş</th><th>Mola</th><th></th></tr></thead>
          <tbody>${list.map(s => `<tr><td>${s.dayTurkish}</td><td>${UI.hm(s.startTime)}</td><td>${UI.hm(s.endTime)}</td>
            <td>${s.breakStartTime ? UI.hm(s.breakStartTime) + '-' + UI.hm(s.breakEndTime) : '-'}</td>
            <td><button class="btn small danger" data-del="${s.id}">Sil</button></td></tr>`).join('')
            || '<tr><td colspan="5">Tanımlı çalışma günü yok.</td></tr>'}</tbody></table></div>
        <div class="card"><h2>Gün Ekle / Güncelle</h2>
          <form id="schForm" class="inline">
            <label>Gün<select name="dayOfWeek">${DAYS.map(d => `<option value="${d[0]}">${d[1]}</option>`).join('')}</select></label>
            <label>Başlangıç<input type="time" name="startTime" value="09:00" required></label>
            <label>Bitiş<input type="time" name="endTime" value="17:00" required></label>
            <label>Mola başl.<input type="time" name="breakStartTime" value="12:00"></label>
            <label>Mola bitiş<input type="time" name="breakEndTime" value="13:00"></label>
            <button class="btn primary">Kaydet</button>
          </form></div>`;
        el.querySelector('tbody').onclick = e => {
            const id = e.target.dataset.del;
            if (id && confirm('Bu çalışma günü silinsin mi?')) UI.run(async () => {
                await Api.del(`${baseUrl}/${id}`);
                UI.toast('Silindi.');
                this.render(el, baseUrl, title);
            });
        };
        document.getElementById('schForm').onsubmit = e => {
            e.preventDefault();
            UI.run(async () => {
                await Api.post(baseUrl, UI.formData(e.target));
                UI.toast('Çalışma günü kaydedildi.');
                this.render(el, baseUrl, title);
            });
        };
    }
};
