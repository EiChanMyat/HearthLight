/* Small helper shared by the landing page, the sign-in page and the dashboard. */
const Auth = {
  get token() { try { return localStorage.getItem('relief_token'); } catch (e) { return null; } },
  get user() { try { return JSON.parse(localStorage.getItem('relief_user') || 'null'); } catch (e) { return null; } },
  save(r) {
    try {
      localStorage.setItem('relief_token', r.token);
      localStorage.setItem('relief_user', JSON.stringify({ id: r.id, name: r.name, email: r.email, role: r.role }));
    } catch (e) { /* storage blocked: the person will simply be asked to sign in again */ }
  },
  clear() { try { localStorage.removeItem('relief_token'); localStorage.removeItem('relief_user'); } catch (e) { } },
  require() {
    if (this.token && this.user) return true;
    location.replace('login.html');
    return false;
  },
  logout() { this.clear(); location.replace('index.html'); }
};
