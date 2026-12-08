import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth, HOME } from '../auth/AuthContext';

const DEMO = [
    { u: 'ahmed', label: 'Patient (ahmed)' },
    { u: 'dr.khelifi', label: 'Médecin (dr.khelifi)' },
    { u: 'admin', label: 'Admin (admin)' },
];

export default function Login() {
    const { login } = useAuth();
    const nav = useNavigate();
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);

    const submit = async (e) => {
        e?.preventDefault();
        setLoading(true); setError('');
        try {
            const s = await login(username, password);
            nav(HOME[s.role] || '/login', { replace: true });
        } catch (err) { setError(err.message); }
        finally { setLoading(false); }
    };

    return (
        <form className="card" onSubmit={submit}>
            <h1>Smart Healthcare Platform</h1>
            <input placeholder="Utilisateur" value={username} onChange={(e) => setUsername(e.target.value)} />
            <input type="password" placeholder="Mot de passe" value={password} onChange={(e) => setPassword(e.target.value)} />
            <button disabled={loading}>{loading ? 'Connexion…' : 'Se connecter'}</button>
            {error && <p className="error">{error}</p>}
            <p>Comptes démo (mot de passe : demo1234) :</p>
            {DEMO.map((d) => (
                <button type="button" key={d.u} onClick={() => { setUsername(d.u); setPassword('demo1234'); }}>
                    {d.label}
                </button>
            ))}
        </form>
    );
}