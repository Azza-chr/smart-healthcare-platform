// App.jsx
import { Routes, Route, Navigate, Link } from 'react-router-dom';
import { useAuth, HOME } from './auth/AuthContext';
import ProtectedRoute from './auth/ProtectedRoute';
import Login from './pages/Login';
import AdminJournal from './pages/AdminJournal';

const Soon = ({ name }) => <p>{name} : à venir.</p>;

function Navbar() {
  const { session, logout } = useAuth();
  if (!session) return null;
  return (
      <nav>
        <span>{session.nomComplet} ({session.role})</span>
        {session.role === 'ADMIN' && <Link to="/admin">Journal</Link>}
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
          <Route path="/admin" element={<ProtectedRoute roles={['ADMIN', 'MEDECIN']}><AdminJournal /></ProtectedRoute>} />
          <Route path="/doctor" element={<ProtectedRoute roles={['MEDECIN']}><Soon name="Dashboard médecin" /></ProtectedRoute>} />
          <Route path="/patient" element={<ProtectedRoute roles={['PATIENT']}><Soon name="Portail patient" /></ProtectedRoute>} />
          <Route path="*" element={<Navigate to={session ? HOME[session.role] : '/login'} replace />} />
        </Routes>
      </>
  );
}