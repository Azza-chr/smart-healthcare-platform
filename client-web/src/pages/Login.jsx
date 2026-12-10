import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth, HOME } from '../auth/AuthContext';
import Logo, { APP_NAME } from '../components/Logo';

const DEMO = [
    { u: 'ahmed', label: 'Patient', sub: 'ahmed' },
    { u: 'dr.khelifi', label: 'Médecin', sub: 'dr.khelifi' },
    { u: 'admin', label: 'Admin', sub: 'admin' },
];

const FEATURES = [
    'Alertes cardiaques en temps réel',
    'Urgences orchestrées en quelques secondes',
    'Accès sécurisé selon votre rôle',
];

export default function Login() {
    const { login } = useAuth();
    const nav = useNavigate();
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [show, setShow] = useState(false);
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);
    const [leaving, setLeaving] = useState(false);

    const submit = async (e) => {
        e?.preventDefault();
        setLoading(true);
        setError('');
        try {
            const s = await login(username, password);
            setLeaving(true); // les deux parties échangent leurs places
            setTimeout(() => nav(HOME[s.role] || '/login', { replace: true }), 750);
        } catch (err) {
            setError(err.message);
            setLoading(false);
        }
    };

    return (
        <div className="auth">
            <div className={`auth-box ${leaving ? 'leaving' : ''}`}>
                <section className="auth-panel">
                    <Logo size={46} light />
                    <p className="tagline">Soins connectés,<br />urgences orchestrées.</p>

                    <svg className="ecg" viewBox="0 0 300 90" aria-hidden="true">
                        <polyline points="0,45 60,45 78,45 90,12 108,78 122,45 170,45 188,45 200,24 214,62 226,45 300,45" />
                    </svg>

                    <ul className="features">
                        {FEATURES.map((f) => <li key={f}>{f}</li>)}
                    </ul>
                    <span className="bubble b1" /><span className="bubble b2" /><span className="bubble b3" />
                </section>

                <section className="auth-form">
                    <h1>Bienvenue</h1>
                    <p className="muted">Connectez-vous à votre espace {APP_NAME}.</p>

                    <form onSubmit={submit}>
                        <label>Utilisateur
                            <input
                                value={username}
                                onChange={(e) => setUsername(e.target.value)}
                                placeholder="ex. dr.khelifi"
                                autoFocus
                            />
                        </label>
                        <label>Mot de passe
                            <span className="pwd">
                                <input
                                    type={show ? 'text' : 'password'}
                                    value={password}
                                    onChange={(e) => setPassword(e.target.value)}
                                    placeholder="••••••••"
                                />
                                <button type="button" className="eye" onClick={() => setShow(!show)}>
                                    {show ? 'Masquer' : 'Voir'}
                                </button>
                            </span>
                        </label>
                        <button className="primary" disabled={loading}>
                            {loading ? 'Connexion…' : 'Se connecter'}
                        </button>
                        {error && <p className="error">{error}</p>}
                    </form>

                    <p className="or">Comptes démo · mot de passe <b>demo1234</b></p>
                    <div className="chips">
                        {DEMO.map((d) => (
                            <button
                                type="button"
                                key={d.u}
                                className="chip"
                                onClick={() => { setUsername(d.u); setPassword('demo1234'); setError(''); }}
                            >
                                <strong>{d.label}</strong><small>{d.sub}</small>
                            </button>
                        ))}
                    </div>
                </section>
            </div>
        </div>
    );
}