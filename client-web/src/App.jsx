import { Routes, Route, Navigate, Link } from 'react-router-dom';
import { useAuth, HOME } from './auth/AuthContext';
import ProtectedRoute from './auth/ProtectedRoute';
import Login from './pages/Login';
import AdminJournal from './pages/AdminJournal';
import DoctorDashboard from './pages/DoctorDashboard';
import PatientPortal from './pages/PatientPortal';
import InsuranceCheck from './pages/InsuranceCheck';

function Navbar() {
    const { session, logout } = useAuth();
    if (!session) return null;

    const { role, nomComplet } = session;

    return (
        <nav>
            <span>{nomComplet} ({role})</span>
            {role === 'PATIENT' && <Link to="/patient">Mon portail</Link>}
            {role === 'MEDECIN' && <Link to="/doctor">Dashboard</Link>}
            {['MEDECIN', 'ADMIN'].includes(role) && <Link to="/insurance">Assurance</Link>}
            {['MEDECIN', 'ADMIN'].includes(role) && <Link to="/admin">Journal</Link>}
            <button onClick={logout}>Déconnexion</button>
        </nav>
    );
}

export default function App() {
    const { session } = useAuth();

    return (
        <>
            <Navbar />
            <Routes>
                <Route path="/login" element={<Login />} />
                <Route path="/patient" element={<ProtectedRoute roles={['PATIENT']}><PatientPortal /></ProtectedRoute>} />
                <Route path="/doctor" element={<ProtectedRoute roles={['MEDECIN']}><DoctorDashboard /></ProtectedRoute>} />
                <Route path="/insurance" element={<ProtectedRoute roles={['MEDECIN', 'ADMIN']}><InsuranceCheck /></ProtectedRoute>} />
                <Route path="/admin" element={<ProtectedRoute roles={['ADMIN', 'MEDECIN']}><AdminJournal /></ProtectedRoute>} />
                <Route path="*" element={<Navigate to={(session && HOME[session.role]) || '/login'} replace />} />
            </Routes>
        </>
    );
}