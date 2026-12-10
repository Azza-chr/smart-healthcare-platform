const KEY = 'shp_session';
export const getSession = () => JSON.parse(sessionStorage.getItem(KEY) || 'null');
export const setSession = (s) => sessionStorage.setItem(KEY, JSON.stringify(s));
export const clearSession = () => sessionStorage.removeItem(KEY);

export const fmtDate = (s) =>
    s ? new Date(s.endsWith('Z') ? s : s + 'Z').toLocaleString('fr-FR') : '';

export async function api(path, { method = 'GET', body, headers = {} } = {}) {
    const s = getSession();
    const res = await fetch(path, {
        method,
        headers: {
            ...(body ? { 'Content-Type': 'application/json' } : {}),
            ...(s ? { Authorization: `Bearer ${s.token}` } : {}),
            ...headers,
        },
        body: body ? JSON.stringify(body) : undefined,
    });
    if (res.status === 401) {
        if (s) { clearSession(); window.location.assign('/login'); throw new Error('Session expirée'); }
        throw new Error('Identifiants invalides');
    }
    if (res.status === 403) throw new Error('Accès refusé pour votre rôle');
    if (!res.ok) throw new Error(`Erreur ${res.status}`);
    const ct = res.headers.get('content-type') || '';
    return ct.includes('json') ? res.json() : res.text();
}