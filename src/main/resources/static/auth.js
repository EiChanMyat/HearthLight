/* Small helper shared by the landing page, the sign-in page and the working pages. */
const HOME = { COORDINATOR: 'admin.html', REQUESTER: 'request.html', DONOR: 'donate.html' };
const HOME_LABEL = { COORDINATOR: 'Open the dashboard', REQUESTER: 'My requests', DONOR: 'My donations' };
const Auth = {
  get token() { try { return localStorage.getItem('hearthlight_token'); } catch (e) { return null; } },
  get user() { try { return JSON.parse(localStorage.getItem('hearthlight_user') || 'null'); } catch (e) { return null; } },
  save(r) {
    try {
      localStorage.setItem('hearthlight_token', r.token);
      localStorage.setItem('hearthlight_user', JSON.stringify({ id: r.id, name: r.name, email: r.email, role: r.role }));
    } catch (e) { /* storage blocked: the person will simply be asked to sign in again */ }
  },
  clear() { try { localStorage.removeItem('hearthlight_token'); localStorage.removeItem('hearthlight_user'); } catch (e) { } },
  /** The page that belongs to a role, or null for a role this site does not know. */
  home(role) { return HOME[role] || null; },
  /** True when someone is signed in with a role that has a page. */
  get signedIn() { return !!(this.token && this.user && HOME[this.user.role]); },
  /** Call at the top of a working page. Sends people to sign in, or to their own page if this one is not theirs. */
  require(role) {
    if (!this.signedIn) { this.clear(); location.replace('login.html'); return false; }
    if (role && this.user.role !== role) { location.replace(HOME[this.user.role]); return false; }
    return true;
  },
  logout() { this.clear(); location.replace('index.html'); }
};
