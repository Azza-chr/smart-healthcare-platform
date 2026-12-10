import { useEffect, useState } from 'react';
import { api, fmtDate } from '../api/client';

export default function AdminJournal() {
    const [list, setList] = useState([]);
    const [detail, setDetail] = useState(null);
    const [error, setError] = useState('');

    useEffect(() => {
        const load = () =>
            api('/api/orchestrator/workflows')
                .then((rows) => {
                    setList([...rows].sort((a, b) => (b.demarreLe || '').localeCompare(a.demarreLe || '')));
                    setError('');
                })
                .catch((e) => setError(e.message));
        load();
        const id = setInterval(load, 4000);
        return () => clearInterval(id);
    }, []);

    const open = (id) =>
        api(`/api/orchestrator/workflows/${id}`).then(setDetail).catch((e) => setError(e.message));

    return (
        <div>
            {error && <p className="error">{error}</p>}
            <table>
                <thead>
                <tr><th>Alerte</th><th>Patient</th><th>Type</th><th>Statut</th><th>Début</th><th>Durée</th></tr>
                </thead>
                <tbody>
                {list.length === 0 && <tr><td colSpan="6">Aucun workflow pour le moment.</td></tr>}
                {list.map((w) => (
                    <tr key={w.id} onClick={() => open(w.id)} style={{ cursor: 'pointer' }}>
                        <td>{w.alerteId}</td><td>{w.patientId}</td><td>{w.typeAlerte}</td>
                        <td className={w.statut === 'TERMINE' ? 'ok' : 'warn'}>
                            {w.statut}{w.modeDegrade ? ' (mode dégradé)' : ''}
                        </td>
                        <td>{fmtDate(w.demarreLe)}</td><td>{w.dureeMs} ms</td>
                    </tr>
                ))}
                </tbody>
            </table>

            {detail && (
                <div className="card">
                    <h3>{detail.workflow.alerteId}{detail.ambulance && ` — ambulance ${detail.ambulance}`}</h3>
                    <ol>
                        {detail.etapes.map((e) => (
                            <li key={e.ordre}>
                                <b>{e.etape}</b> ({e.protocole}) :{' '}
                                <span className={e.statut === 'OK' ? 'ok' : 'warn'}>{e.statut}</span>
                                {' '}— {e.detail} <i>[{e.dureeMs} ms]</i>
                            </li>
                        ))}
                    </ol>
                </div>
            )}
        </div>
    );
}