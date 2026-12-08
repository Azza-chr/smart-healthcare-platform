import { useEffect, useRef, useState } from 'react';
import { gql } from '../api/graphql';
import { fmtDate } from '../api/client';
import PatientDetail from './PatientDetail';
import LiveAlerts from '../components/LiveAlerts';
const QUERY = `{
  patients {
    id nom prenom service pathologie niveauRisque
    derniereConstantes(limit: 1) { mesureLe frequenceCardiaque spo2 }
    alertesRecentes(limit: 5) { id type niveau message creeLe }
  }
}`;

const isCritical = (niveau) => /crit/i.test(niveau || '');
const keyOf = (a) => `${a.patient.id}-${a.id}`;

export default function DoctorDashboard() {
    const [patients, setPatients] = useState([]);
    const [alerts, setAlerts] = useState([]);
    const [fresh, setFresh] = useState(new Set());
    const [selected, setSelected] = useState(null);
    const [error, setError] = useState('');
    const [updated, setUpdated] = useState(null);
    const seen = useRef(null);

    useEffect(() => {
        const load = () =>
            gql(QUERY)
                .then((d) => {
                    const all = d.patients
                        .flatMap((p) => p.alertesRecentes.map((a) => ({ ...a, patient: p })))
                        .sort((x, y) => (y.creeLe || '').localeCompare(x.creeLe || ''));

                    if (seen.current) {
                        const added = all.filter((a) => !seen.current.has(keyOf(a)));
                        if (added.length) {
                            setFresh((prev) => new Set([...prev, ...added.map(keyOf)]));
                        }
                    }
                    seen.current = new Set(all.map(keyOf));

                    setPatients(d.patients);
                    setAlerts(all);
                    setUpdated(new Date());
                    setError('');
                })
                .catch((e) => setError(e.message));

        load();
        const id = setInterval(load, 4000);
        return () => clearInterval(id);
    }, []);

    const newCritical = alerts.filter((a) => fresh.has(keyOf(a)) && isCritical(a.niveau));

    return (
        <div>
            <h2>Dashboard médecin</h2>
            <LiveAlerts />
            {error && <p className="error">{error}</p>}

            {newCritical.length > 0 && (
                <div className="banner-crit">
                    <span className="badge crit">{newCritical.length}</span>{' '}
                    nouvelle(s) alerte(s) critique(s) :{' '}
                    {newCritical.map((a) => `${a.patient.prenom} ${a.patient.nom}`).join(', ')}
                    <button onClick={() => setFresh(new Set())}>Marquer comme vu</button>
                </div>
            )}

            <h3>Patients</h3>
            <table>
                <thead>
                <tr>
                    <th>Patient</th>
                    <th>Service</th>
                    <th>Risque</th>
                    <th>FC</th>
                    <th>SpO2</th>
                    <th>Alertes</th>
                </tr>
                </thead>
                <tbody>
                {patients.map((p) => {
                    const c = p.derniereConstantes?.[0];
                    return (
                        <tr key={p.id} onClick={() => setSelected(p.id)} style={{ cursor: 'pointer' }}>
                            <td>{p.id} — {p.prenom} {p.nom}</td>
                            <td>{p.service}</td>
                            <td className={p.niveauRisque === 'ELEVE' ? 'warn' : ''}>{p.niveauRisque}</td>
                            <td>{c?.frequenceCardiaque ?? '—'}</td>
                            <td>{c?.spo2 ?? '—'}</td>
                            <td>{p.alertesRecentes.length}</td>
                        </tr>
                    );
                })}
                </tbody>
            </table>

            {selected && <PatientDetail id={selected} onClose={() => setSelected(null)} />}

            <h3>Historique des alertes (patients)</h3>
            <table>
                <thead>
                <tr>
                    <th>Date</th>
                    <th>Patient</th>
                    <th>Type</th>
                    <th>Niveau</th>
                    <th>Message</th>
                </tr>
                </thead>
                <tbody>
                {alerts.length === 0 && (
                    <tr><td colSpan="5">Aucune alerte.</td></tr>
                )}
                {alerts.map((a) => (
                    <tr key={keyOf(a)} className={fresh.has(keyOf(a)) ? 'row-new' : ''}>
                        <td>{fmtDate(a.creeLe)}</td>
                        <td>{a.patient.prenom} {a.patient.nom}</td>
                        <td>{a.type}</td>
                        <td>
                            <span className={isCritical(a.niveau) ? 'badge crit' : 'badge'}>{a.niveau}</span>
                        </td>
                        <td>{a.message}</td>
                    </tr>
                ))}
                </tbody>
            </table>

            {updated && (
                <p><small>Mis à jour à {updated.toLocaleTimeString('fr-FR')} (toutes les 4 s)</small></p>
            )}
        </div>
    );
}