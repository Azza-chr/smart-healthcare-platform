import { Navigate } from 'react-router-dom';
import { useAuth } from './AuthContext';

export default function ProtectedRoute({ roles, children }) {
    const { session } = useAuth();
    if (!session) return <Navigate to="/login" replace />;
    if (roles && !roles.includes(session.role))
        return <p className="error">Accès refusé pour votre rôle.</p>;
    return children;
}