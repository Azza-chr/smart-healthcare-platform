import { useEffect, useState } from 'react';
import { gql } from '../api/graphql';
import { fmtDate } from '../api/client';

const QUERY = `query($id: ID!, $jours: Int) {
  patient(id: $id) {
    id nom prenom dateNaissance service pathologie niveauRisque medecinReferent
    derniereConstantes(limit: 5) { mesureLe frequenceCardiaque spo2 temperature tensionSys tensionDia }
    traitementsEnCours { medicament posologie debut fin }
  }
  historiqueSoins(patientId: $id, jours: $jours) {
    total
    parType { type nombre }
    soins { date type description praticien }
  }
}`;

export default function PatientDetail({ id, onClose }) {
    const [data, setData] = useState(null);
    const [error, setError] = useState('');

    useEffect(() => {
        setData(null); setError('');
        gql(QUERY, { id, jours: 30 }).then(setData).catch((e) => setError(e.message));
    }, [id]);

    if (error) return <p className="error">{error}</p>;
    if (!data) return <p>Chargement…</p>;
    const p = data.patient;
    if (!p) return <p>Patient inconnu.</p>;
    const h = data.historiqueSoins;

    return (
        <div className="card" style={{ maxWidth: 'none' }}>
            <h3>{p.prenom} {p.nom} ({p.id})</h3>
            <button onClick={onClose}>Fermer</button>
            <p>
                Né(e) le {p.dateNaissance} — {p.service} — {p.pathologie} — risque {p.niveauRisque} — référent : {p.medecinReferent}
            </p>

            <h4>Dernières constantes</h4>
            <table>
                <thead><tr><th>Date</th><th>FC</th><th>SpO2</th><th>Temp.</th><th>Tension</th></tr></thead>
                <tbody>
                {p.derniereConstantes.map((c, i) => (
                    <tr key={i}>
                        <td>{fmtDate(c.mesureLe)}</td>
                        <td>{c.frequenceCardiaque ?? '—'}</td>
                        <td>{c.spo2 ?? '—'}</td>
                        <td>{c.temperature ?? '—'}</td>
                        <td>{c.tensionSys ?? '—'}/{c.tensionDia ?? '—'}</td>
                    </tr>
                ))}
                </tbody>
            </table>

            <h4>Traitements en cours</h4>
            {p.traitementsEnCours.length === 0 ? <p>Aucun.</p> : (
                <ul>
                    {p.traitementsEnCours.map((t, i) => (
                        <li key={i}>{t.medicament} — {t.posologie} (depuis {t.debut}{t.fin ? `, jusqu'au ${t.fin}` : ''})</li>
                    ))}
                </ul>
            )}

            <h4>Soins des 30 derniers jours ({h.total})</h4>
            <p>{h.parType.map((c) => `${c.type} : ${c.nombre}`).join(' • ') || 'Aucun soin.'}</p>
            <ul>
                {h.soins.map((s, i) => (
                    <li key={i}>{s.date} — {s.type} : {s.description} ({s.praticien})</li>
                ))}
            </ul>
        </div>
    );
}