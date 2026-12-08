import { api } from './client';

const BASE = '/api/rest';

export const listSlots = (specialite, date) => {
    const p = new URLSearchParams();
    if (specialite) p.set('specialite', specialite);
    if (date) p.set('date', date);
    return api(`${BASE}/creneaux?${p}`);
};
export const bookSlot = (patientId, creneauId, motif) =>
    api(`${BASE}/rendez-vous`, { method: 'POST', body: { patientId, creneauId, motif } });
export const getRdv = (id) => api(`${BASE}/rendez-vous/${id}`);
export const moveRdv = (id, creneauId, motif) =>
    api(`${BASE}/rendez-vous/${id}`, { method: 'PUT', body: { creneauId, ...(motif ? { motif } : {}) } });
export const cancelRdv = (id) => api(`${BASE}/rendez-vous/${id}`, { method: 'DELETE' });
export const getPatient = (id) => api(`${BASE}/patients/${id}`);
export const updatePatient = (id, body) => api(`${BASE}/patients/${id}`, { method: 'PUT', body });
export const getOrdonnances = (id) => api(`${BASE}/patients/${id}/ordonnances`);