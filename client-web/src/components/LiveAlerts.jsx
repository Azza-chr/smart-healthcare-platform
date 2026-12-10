import { useEffect, useRef, useState } from 'react';
import { api, fmtDate } from '../api/client';

export default function LiveAlerts() {
    const [list, setList] = useState([]);
    const [freshIds, setFreshIds] = useState(new Set());
    const [error, setError] = useState('');
    const seen = useRef(null);

    useEffect(() => {
        const load = () =>
            api('/api/orchestrator/workflows')
                .then((rows) => {
                    const sorted = [...rows].sort((a, b) => (b.demarreLe || '').localeCompare(a.demarreLe || ''));
                    if (seen.current) {
                        const added = sorted.filter((w) => !seen.current.has(w.id)).map((w) => w.id);
                        if (added.length) setFreshIds((prev) => new Set([...prev, ...added]));
                    }
                    seen.current = new Set(sorted.map((w) => w.id));
                    setList(sorted);
                    setError('');
                })
                .catch((e) => setError(e.message));
        load();
        const id = setInterval(load, 4000);
        return () => clearInterval(id);
    }, []);

    // Calculé à partir de la liste actuelle : le statut est toujours à jour
    const fresh = list.filter((w) => freshIds.has(w.id));

    return (
        <div>
            {error && <p className="error">{error}</p>}
            {fresh.length > 0 && (
                <div className="banner-crit">
                    <span className="badge crit">{fresh.length}</span> nouvelle(s) alerte(s) :{' '}
                    {fresh
                        .map((w) => `${w.alerteId} (${w.patientId}, ${w.typeAlerte}, ${w.statut}${w.modeDegrade ? ', mode dégradé' : ''})`)
                        .join(' — ')}
                    <button onClick={() => setFreshIds(new Set())}>Marquer comme vu</button>
                </div>
            )}
            <h3>Alertes en direct (orchestrateur)</h3>
            <table>
                <thead>
                <tr><th>Alerte</th><th>Patient</th><th>Type</th><th>Statut</th><th>Début</th></tr>
                </thead>
                <tbody>
                {list.length === 0 && <tr><td colSpan="5">Aucune alerte pour le moment.</td></tr>}
                {list.slice(0, 5).map((w) => (
                    <tr key={w.id} className={freshIds.has(w.id) ? 'row-new' : ''}>
                        <td>{w.alerteId}</td>
                        <td>{w.patientId}</td>
                        <td>{w.typeAlerte}</td>
                        <td className={w.statut === 'TERMINE' ? 'ok' : 'warn'}>
                            {w.statut}{w.modeDegrade ? ' (mode dégradé)' : ''}
                        </td>
                        <td>{fmtDate(w.demarreLe)}</td>
                    </tr>
                ))}
                </tbody>
            </table>
        </div>
    );
}