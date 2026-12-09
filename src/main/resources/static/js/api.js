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
    today() { return new Date().toISOString().slice(0, 10); },
    hm(t) { return t ? String(t).slice(0, 5) : ''; },
    async run(fn) {
        try { await fn(); } catch (e) { UI.toast(e.message, true); }
    }
};

document.addEventListener('click', e => { if (e.target.id === 'modal') UI.closeModal(); });
