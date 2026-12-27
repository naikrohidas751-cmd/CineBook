(() => {
  const TOKEN_KEY = 'cinebook_session_token';
  const USER_KEY = 'cinebook_session_user';
  const originalFetch = window.fetch.bind(window);
  window.fetch = (input, init = {}) => {
    const headers = new Headers(init.headers || {});
    const token = sessionStorage.getItem(TOKEN_KEY);
    if (token) headers.set('Authorization', `Bearer ${token}`);
    return originalFetch(input, { ...init, headers });
  };

  const $ = (selector) => document.querySelector(selector);
  const escapeHtml = (value) => String(value ?? '').replace(/[&<>"']/g, (ch) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[ch]));
  let mode = 'login';
  let afterLogin = null;

  function user() {
    try { return JSON.parse(sessionStorage.getItem(USER_KEY) || 'null'); }
    catch { sessionStorage.removeItem(USER_KEY); return null; }
  }
  function updateHeader() {
    const current = user();
    const button = $('#my-bookings');
    if (button) button.textContent = current ? 'My bookings' : 'Sign in';
    const navLabel = $('#bottom-profile span');
    if (navLabel) navLabel.textContent = current ? 'Profile' : 'Sign in';
  }
  function setMode(next) {
    mode = next;
    const nameWrap = $('#account-name-wrap');
    nameWrap.hidden = mode !== 'register';
    $('#account-name').required = mode === 'register';
    $('#account-password').autocomplete = mode === 'register' ? 'new-password' : 'current-password';
    $('#account-title').textContent = mode === 'register' ? 'Create your account' : 'Welcome to CineBook';
    $('.account-intro').textContent = mode === 'register'
      ? 'Your account keeps your bookings together.'
      : 'Sign in to hold seats and see your bookings.';
    $('.account-submit').textContent = mode === 'register' ? 'Create account' : 'Sign in';
    $('#account-switch').textContent = mode === 'register' ? 'Already have an account? Sign in' : 'Create a customer account';
    $('#account-message').textContent = mode === 'register' ? 'Use a password with at least 10 characters.' : '';
    $('#account-message').className = 'account-message';
  }
  function openAccount(onSuccess) {
    afterLogin = typeof onSuccess === 'function' ? onSuccess : null;
    const current = user();
    $('#account-message').textContent = '';
    $('#account-session').hidden = !current;
    $('#account-form').hidden = Boolean(current);
    if (current) {
      $('#account-user-name').textContent = current.name || 'CineBook customer';
      $('#account-user-email').textContent = current.email || '';
    } else {
      setMode('login');
    }
    window.openOverlay?.('#account-overlay');
  }
  async function requestJson(url, options) {
    const response = await window.fetch(url, options);
    const body = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(body.message || 'Could not complete the request.');
    return body;
  }
  async function loadHistory() {
    const panel = $('#booking-history');
    panel.innerHTML = '<p>Loading your bookings...</p>';
    window.openOverlay?.('#history-overlay');
    try {
      const bookings = await requestJson('/api/bookings/my');
      panel.innerHTML = bookings.length ? bookings.map((item) => { const booking = item.booking || {}; const cancelled = item.bookingStatus === 'CANCELLED'; return `
        <article class="history-card">
          <div class="history-card-top"><strong>${escapeHtml(booking.movieTitle)}</strong><span>${escapeHtml(booking.confirmationCode)}</span></div>
          <p>${escapeHtml(booking.cinema)} · ${escapeHtml(booking.city)}</p>
          <p>${escapeHtml(booking.showDate)} · ${escapeHtml(booking.showTime)} · Seats ${escapeHtml((booking.seats || []).join(', '))}</p>
          <p>Status: ${escapeHtml(item.bookingStatus || 'CONFIRMED')} · Payment: ${escapeHtml(item.paymentStatus || 'DEMO_NOT_CHARGED')}</p>
          <strong>${new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(Number(booking.total || 0))}</strong>
          ${cancelled ? '' : `<button class="history-cancel" type="button" data-cancel-code="${escapeHtml(booking.confirmationCode)}">Cancel preview booking</button>`}
        </article>`; }).join('') : '<div class="history-empty">No bookings are linked to this account yet. Choose a movie and book your first seats.</div>';
    } catch (error) {
      panel.innerHTML = `<div class="history-empty">${escapeHtml(error.message)}</div>`;
      if (/sign in/i.test(error.message)) {
        sessionStorage.removeItem(TOKEN_KEY); sessionStorage.removeItem(USER_KEY); updateHeader();
      }
    }
  }
  async function signOut() {
    try { await requestJson('/api/auth/logout', { method: 'POST' }); } catch { /* clear this browser session even if the API is offline */ }
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
    updateHeader();
    window.closeOverlay?.('#account-overlay');
    window.closeOverlay?.('#history-overlay');
  }

  window.cinebookAuth = { user, open: openAccount, history: () => user() ? loadHistory() : openAccount(loadHistory) };
  $('#account-switch').addEventListener('click', () => setMode(mode === 'login' ? 'register' : 'login'));
  $('#account-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const message = $('#account-message');
    const submit = $('.account-submit');
    submit.disabled = true;
    message.className = 'account-message';
    message.textContent = mode === 'register' ? 'Creating your account...' : 'Signing in...';
    const form = Object.fromEntries(new FormData(event.currentTarget));
    try {
      const session = await requestJson(`/api/auth/${mode === 'register' ? 'register' : 'login'}`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name: form.name, email: form.email, password: form.password })
      });
      sessionStorage.setItem(TOKEN_KEY, session.token);
      sessionStorage.setItem(USER_KEY, JSON.stringify(session.user));
      updateHeader();
      $('#account-form').reset();
      const callback = afterLogin;
      afterLogin = null;
      window.closeOverlay?.('#account-overlay');
      if (callback) await callback();
      else if (window.toast) window.toast(`Welcome, ${session.user.name}.`);
    } catch (error) {
      message.className = 'account-message error';
      message.textContent = error.message;
    } finally { submit.disabled = false; }
  });
  $('#account-history').addEventListener('click', loadHistory);
  $('#account-logout').addEventListener('click', signOut);
  $('#booking-history').addEventListener('click', async (event) => {
    const button = event.target.closest('[data-cancel-code]');
    if (!button || !window.confirm('Cancel this preview booking? Demo payments are not refunded.')) return;
    button.disabled = true;
    try {
      await requestJson(`/api/bookings/${encodeURIComponent(button.dataset.cancelCode)}/cancel`, { method: 'POST' });
      await loadHistory();
    } catch (error) { window.alert(error.message); button.disabled = false; }
  });
  $('#my-bookings').addEventListener('click', () => window.cinebookAuth.history());
  updateHeader();

  const style = document.createElement('style');
  style.textContent = `
    .account-modal{padding:22px}.account-modal .modal-head{align-items:flex-start}.account-modal .modal-head h2{margin:0;font-size:21px}.account-intro{color:#747b87;font-size:13px;margin:6px 0 0}.account-form{display:grid;gap:13px;margin-top:18px}.account-form .field{display:grid;gap:7px;color:#515866;font-size:12px;font-weight:700}.account-form input{height:44px;border:1px solid #d9dde4;border-radius:8px;padding:0 12px;font:inherit;font-size:14px}.account-form input:focus{outline:3px solid #ef4d6322;border-color:#e94b62}.account-submit{width:100%;margin-top:2px}.account-switch{color:#c92e48}.account-message{min-height:18px;margin:0;color:#6c7280;font-size:12px}.account-message.error{color:#bb2e44}.account-session{display:grid;gap:9px;margin-top:18px}.account-session span{color:#717987;font-size:13px;margin-bottom:10px}.booking-history{display:grid;gap:10px;margin-top:16px;max-height:55vh;overflow:auto}.history-card{border:1px solid #e6e8ed;border-radius:10px;padding:13px}.history-card p{margin:6px 0;color:#6e7582;font-size:12px}.history-card-top{display:flex;align-items:center;justify-content:space-between;gap:10px}.history-card-top span{font-size:11px;color:#ce3d53;font-weight:800;letter-spacing:.5px}.history-empty{padding:24px 10px;text-align:center;color:#737b88;font-size:13px;line-height:1.5}`;
  document.head.append(style);
  const cancelStyle = document.createElement('style');
  cancelStyle.textContent = '.history-cancel{margin-top:10px;border:1px solid #e6a0aa;border-radius:7px;background:#fff;color:#b52f43;padding:7px 10px;font:inherit;font-size:11px;font-weight:700;cursor:pointer}.history-cancel:disabled{opacity:.6;cursor:wait}';
  document.head.append(cancelStyle);
})();
