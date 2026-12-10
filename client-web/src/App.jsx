import { Routes, Route, Navigate, NavLink, useLocation } from 'react-router-dom';
import { useAuth, HOME } from './auth/AuthContext';
import ProtectedRoute from './auth/ProtectedRoute';
import Icon from './components/Icon';
import Logo from './components/Logo';
import Login from './pages/Login';
import AdminJournal from './pages/AdminJournal';
import DoctorDashboard from './pages/DoctorDashboard';
import PatientPortal from './pages/PatientPortal';
import InsuranceCheck from './pages/InsuranceCheck';

const TITLES = {
    '/patient': 'Mon espace santé',
    '/doctor': 'Tableau de bord',
    '/insurance': 'Droits CNAM',
    '/admin': "Journal de l'orchestrateur",
};

const ROLE_LABEL = { PATIENT: 'Patient', MEDECIN: 'Médecin', ADMIN: 'Administrateur' };

const initials = (name = '') =>
    name.split(' ').filter((w) => w && w !== 'Dr').map((w) => w[0]).slice(0, 2).join('').toUpperCase();

const today = () =>
    new Date().toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' });

function Shell({ children }) {
    const { session, logout } = useAuth();
    const { pathname } = useLocation();
    const { role, nomComplet } = session;
    const staff = ['MEDECIN', 'ADMIN'].includes(role);

    return (
        <div className="app">
            <aside className="sidebar">
                <div className="brand"><Logo size={40} /></div>
                <p className="nav-label">Menu</p>
                <nav>
                    {role === 'PATIENT' && <NavLink to="/patient"><Icon name="user" /><span>Mon espace</span></NavLink>}
                    {role === 'MEDECIN' && <NavLink to="/doctor"><Icon name="pulse" /><span>Tableau de bord</span></NavLink>}
                    {staff && <NavLink to="/insurance"><Icon name="shield" /><span>Assurance</span></NavLink>}
                    {staff && <NavLink to="/admin"><Icon name="list" /><span>Journal</span></NavLink>}
                </nav>
                <div className="side-card">
                    <div className="avatar">{initials(nomComplet)}</div>
                    <strong>{nomComplet}</strong>
                    <small>{ROLE_LABEL[role] || role}</small>
                    <button onClick={logout}><Icon name="logout" size={16} /> Déconnexion</button>
                </div>
            </aside>

            <main className="main">
                <header className="topbar">
                    <div>
                        <small>{today()}</small>
                        <h2>{TITLES[pathname] || 'Accueil'}</h2>
                    </div>
                    <div className="userchip">
                        <div className="avatar">{initials(nomComplet)}</div>
                        <div><strong>{nomComplet}</strong><small>{ROLE_LABEL[role] || role}</small></div>
                    </div>
                </header>
                {children}
            </main>
        </div>
    );
}

export default function App() {
    const { session } = useAuth();
    const { pathname } = useLocation();

    const routes = (
        <Routes>
            <Route path="/login" element={<Login />} />
            <Route path="/patient" element={<ProtectedRoute roles={['PATIENT']}><PatientPortal /></ProtectedRoute>} />
            <Route path="/doctor" element={<ProtectedRoute roles={['MEDECIN']}><DoctorDashboard /></ProtectedRoute>} />
            <Route path="/insurance" element={<ProtectedRoute roles={['MEDECIN', 'ADMIN']}><InsuranceCheck /></ProtectedRoute>} />
            <Route path="/admin" element={<ProtectedRoute roles={['ADMIN', 'MEDECIN']}><AdminJournal /></ProtectedRoute>} />
            <Route path="*" element={<Navigate to={(session && HOME[session.role]) || '/login'} replace />} />
        </Routes>
    );

    // Le login reste en plein écran, même une fois la session créée,
    // pour laisser l'animation de sortie se terminer avant la redirection
    const fullScreen = !session || pathname === '/login';
    return fullScreen ? routes : <Shell>{routes}</Shell>;
}