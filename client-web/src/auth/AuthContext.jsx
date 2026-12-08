import { createContext, useContext, useState } from 'react';
import { api, getSession, setSession, clearSession } from '../api/client';

const Ctx = createContext(null);
export const HOME = { PATIENT: '/patient', MEDECIN: '/doctor', ADMIN: '/admin' };

export function AuthProvider({ children }) {
    const [session, setS] = useState(getSession());

    const login = async (username, password) => {
        const r = await api('/auth/login', { method: 'POST', body: { username, password } });
        const s = {
            token: r.token, username: r.username, nomComplet: r.nomComplet,
            role: r.role, patientId: r.patientId,
        };
        setSession(s); setS(s);
        return s;
    };
    const logout = () => { clearSession(); setS(null); };

    return <Ctx.Provider value={{ session, login, logout }}>{children}</Ctx.Provider>;
}
export const useAuth = () => useContext(Ctx);