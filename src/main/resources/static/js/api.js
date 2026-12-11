// Ortak API yardımcıları
const Api = {
    token: localStorage.getItem('token'),

    async request(method, url, body) {
        const opts = { method, headers: { 'Content-Type': 'application/json' } };
        if (this.token) opts.headers['X-Auth-Token'] = this.token;
        if (body !== undefined) opts.body = JSON.stringify(body);
        const res = await fetch(url, opts);
        let data = null;
        const text = await res.text();
        if (text) { try { data = JSON.parse(text); } catch { data = text; } }
        if (!res.ok) {
            const msg = (data && data.error) ? data.error : ('İstek başarısız (' + res.status + ')');
            if (res.status === 401 && url !== '/api/auth/login') { App.forceLogout(); }
            throw new Error(msg);
        }
        return data;
    },
    get(url) { return this.request('GET', url); },
    post(url, body) { return this.request('POST', url, body ?? {}); },
    put(url, body) { return this.request('PUT', url, body ?? {}); },
    del(url) { return this.request('DELETE', url); }
};

const UI = {
    toast(msg, isError = false) {
        const t = document.getElementById('toast');
        t.textContent = msg;
        t.className = 'toast' + (isError ? ' error' : '');
        clearTimeout(this._t);
        this._t = setTimeout(() => t.classList.add('hidden'), 3500);
    },
    modal(html) {
        document.getElementById('modalBody').innerHTML = html;
        document.getElementById('modal').classList.remove('hidden');
    },
    closeModal() { document.getElementById('modal').classList.add('hidden'); },
    esc(v) {
        if (v === null || v === undefined) return '';
        return String(v).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
    },
    badge(a) { return `<span class="badge ${a.status}">${UI.esc(a.statusLabel)}</span>`; },
    formData(form) {
        const o = {};
        new FormData(form).forEach((v, k) => { o[k] = v === '' ? null : v; });
        return o;
    },
    // Yerel saate göre bugünün tarihi (toISOString UTC verdiği için gece 00:00-03:00 arası bir önceki günü gösteriyordu)
    today() {
        const d = new Date();
        d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
        return d.toISOString().slice(0, 10);
    },
    hm(t) { return t ? String(t).slice(0, 5) : ''; },
    // Listelenen randevuları id ile saklar; "Detay" butonu buradan okur
    apptCache: {},
    remember(list) { list.forEach(a => { UI.apptCache[a.id] = a; }); return list; },
    detailBtn(a) { return `<button class="btn small" data-act="detail" data-id="${a.id}">Detay</button>`; },
    appointmentDetail(a) {
        if (!a) return;
        const row = (k, v) => v ? `<tr><th>${k}</th><td>${UI.esc(v)}</td></tr>` : '';
        UI.modal(`<h2>Randevu Detayı</h2>
          <table>
            ${row('Randevu Kodu', a.appointmentCode)}
            <tr><th>Durum</th><td>${UI.badge(a)}</td></tr>
            ${row('Tarih', a.appointmentDate)}
            ${row('Saat', UI.hm(a.startTime) + ' - ' + UI.hm(a.endTime))}
            ${row('Doktor', a.doctorName)}
            ${row('Branş', a.departmentName)}
            ${row('Poliklinik', a.polyclinicRoom)}
            ${row('Hasta', a.patientName)}
            ${row('Hasta No', a.patientNumber)}
            ${row('Hasta Telefon', a.patientPhone)}
            ${row('Kan Grubu', a.patientBloodType)}
            ${row('Şikayet / Not', a.complaintNote)}
            ${row('Muayene Notu', a.doctorNote)}
            ${row('İptal Nedeni', a.cancellationReason)}
            ${row('Oluşturulma', a.createdAt ? String(a.createdAt).replace('T', ' ').slice(0, 16) : '')}
          </table>
          <p><button class="btn" onclick="UI.closeModal()">Kapat</button></p>`);
    },
    async run(fn) {
        try { await fn(); } catch (e) { UI.toast(e.message, true); }
    }
};

document.addEventListener('click', e => { if (e.target.id === 'modal') UI.closeModal(); });
