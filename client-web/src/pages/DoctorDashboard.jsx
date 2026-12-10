import { useEffect, useState } from 'react';
import { gql } from '../api/graphql';
import { fmtDate } from '../api/client';
import PatientDetail from './PatientDetail';
import LiveAlerts from '../components/LiveAlerts';
import FichesIntervention from '../components/FichesIntervention';
import Donut from '../components/Donut';
import Icon from '../components/Icon';

const FIELDS = `
    id nom prenom service pathologie niveauRisque
    derniereConstantes(limit: 1) { mesureLe frequenceCardiaque spo2 }
    alertesRecentes(limit: 5) { id type niveau message creeLe }`;

// Tous les patients (stats, anneau, listes) + les identifiants filtrés côté serveur
const buildQuery = ({ service, pathologie, risque }) => {
    const args = [];
    if (service) args.push(`service: ${JSON.stringify(service)}`);
    if (pathologie) args.push(`pathologie: ${JSON.stringify(pathologie)}`);
    if (risque) args.push(`risque: ${risque}`);
    const filtered = args.length ? `filtered: patients(${args.join(', ')}) { id }` : '';
    return `{ all: patients { ${FIELDS} } ${filtered} }`;
};

const isCritical = (niveau) => /crit/i.test(niveau || '');
const keyOf = (a) => `${a.patient.id}-${a.id}`;

const RISK = {
    ELEVE: ['crit', 'Élevé'],
    MOYEN: ['warn', 'Moyen'],
    FAIBLE: ['ok', 'Faible'],
};
const NO_FILTER = { service: '', pathologie: '', risque: '' };

function Kpi({ icon, label, value, tone, sub }) {
    return (
        <div className={`kpi ${tone}`}>
            <div className="kpi-icon"><Icon name={icon} size={22} /></div>
            <div>
                <span>{label}</span>
                <strong>{value}</strong>
                {sub && <small>{sub}</small>}
            </div>
        </div>
    );
}

export default function DoctorDashboard() {
    const [patients, setPatients] = useState([]);
    const [visibleIds, setVisibleIds] = useState(null); // null = pas de filtre
    const [alerts, setAlerts] = useState([]);
    const [selected, setSelected] = useState(null);
    const [filters, setFilters] = useState(NO_FILTER);
    const [query, setQuery] = useState('');
    const [error, setError] = useState('');
    const [updated, setUpdated] = useState(null);

    useEffect(() => {
        const load = () =>
            gql(buildQuery(filters))
                .then((d) => {
                    const all = d.all
                        .flatMap((p) => p.alertesRecentes.map((a) => ({ ...a, patient: p })))
                        .sort((x, y) => (y.creeLe || '').localeCompare(x.creeLe || ''));
                    setPatients(d.all);
                    setVisibleIds(d.filtered ? new Set(d.filtered.map((p) => p.id)) : null);
                    setAlerts(all);
                    setUpdated(new Date());
                    setError('');
                })
                .catch((e) => setError(e.message));

        load();
        const id = setInterval(load, 4000);
        return () => clearInterval(id);
    }, [filters]);

    const count = (niveau) => patients.filter((p) => p.niveauRisque === niveau).length;
    const risqueEleve = count('ELEVE');
    const critiques = alerts.filter((a) => isCritical(a.niveau)).length;

    const options = (key) => [...new Set(patients.map((p) => p[key]))].filter(Boolean).sort();
    const setFilter = (key) => (e) => setFilters({ ...filters, [key]: e.target.value });
    const hasFilter = Object.values(filters).some(Boolean);

    const q = query.trim().toLowerCase();
    const shown = patients.filter((p) =>
        (!visibleIds || visibleIds.has(p.id)) &&
        (!q || `${p.id} ${p.prenom} ${p.nom} ${p.service}`.toLowerCase().includes(q)));

    return (
        <div>
            {error && <p className="error">{error}</p>}

            <div className="dash-grid">
                <div className="panel">
                    <h3>Répartition du risque</h3>
                    <Donut
                        data={[
                            { label: 'Élevé', value: risqueEleve, color: '#ff6f91' },
                            { label: 'Moyen', value: count('MOYEN'), color: '#1b1747' },
                            { label: 'Faible', value: count('FAIBLE'), color: '#c9c5e6' },
                        ]}
                    />
                </div>
                <div className="kpis">
                    <Kpi tone="navy" icon="users" label="Patients suivis" value={patients.length} />
                    <Kpi tone="coral" icon="alert" label="Risque élevé" value={risqueEleve} />
                    <Kpi tone="coral" icon="pulse" label="Alertes critiques" value={critiques} sub="historique" />
                </div>
            </div>

            <LiveAlerts />
            <FichesIntervention />

            <div className="section-head">
                <h3>Patients</h3>
                <div className="search">
                    <Icon name="search" size={16} />
                    <input placeholder="Rechercher un patient…" value={query}
                           onChange={(e) => setQuery(e.target.value)} />
                </div>
            </div>

            <div className="filters">
                <select value={filters.service} onChange={setFilter('service')}>
                    <option value="">Tous les services</option>
                    {options('service').map((v) => <option key={v} value={v}>{v}</option>)}
                </select>
                <select value={filters.pathologie} onChange={setFilter('pathologie')}>
                    <option value="">Toutes les pathologies</option>
                    {options('pathologie').map((v) => <option key={v} value={v}>{v}</option>)}
                </select>
                <select value={filters.risque} onChange={setFilter('risque')}>
                    <option value="">Tous les niveaux de risque</option>
                    <option value="ELEVE">Élevé</option>
                    <option value="MOYEN">Moyen</option>
                    <option value="FAIBLE">Faible</option>
                </select>
                {hasFilter && <button type="button" onClick={() => setFilters(NO_FILTER)}>Réinitialiser</button>}
            </div>

            <table>
                <thead>
                <tr>
                    <th>Patient</th>
                    <th>Service</th>
                    <th>Risque</th>
                    <th>FC (bpm)</th>
                    <th>SpO2 (%)</th>
                    <th>Alertes</th>
                </tr>
                </thead>
                <tbody>
                {shown.length === 0 && <tr><td colSpan="6">Aucun patient ne correspond.</td></tr>}
                {shown.map((p) => {
                    const c = p.derniereConstantes?.[0];
                    const [tone, label] = RISK[p.niveauRisque] || ['', p.niveauRisque];
                    return (
                        <tr key={p.id} onClick={() => setSelected(p.id)} style={{ cursor: 'pointer' }}>
                            <td>
                                <span className="mini-avatar">{(p.prenom?.[0] || '') + (p.nom?.[0] || '')}</span>
                                {p.prenom} {p.nom} <small>({p.id})</small>
                            </td>
                            <td>{p.service}</td>
                            <td><span className={`pill ${tone}`}>{label}</span></td>
                            <td className={c?.frequenceCardiaque > 100 ? 'num-crit' : ''}>{c?.frequenceCardiaque ?? '—'}</td>
                            <td className={c?.spo2 < 94 ? 'num-warn' : ''}>{c?.spo2 ?? '—'}</td>
                            <td>{p.alertesRecentes.length}</td>
                        </tr>
                    );
                })}
                </tbody>
            </table>

            {selected && <PatientDetail id={selected} onClose={() => setSelected(null)} />}

            <div className="section-head"><h3>Historique des alertes</h3></div>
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
                {alerts.length === 0 && <tr><td colSpan="5">Aucune alerte.</td></tr>}
                {alerts.map((a) => (
                    <tr key={keyOf(a)}>
                        <td>{fmtDate(a.creeLe)}</td>
                        <td>{a.patient.prenom} {a.patient.nom}</td>
                        <td>{a.type}</td>
                        <td><span className={isCritical(a.niveau) ? 'pill crit' : 'pill'}>{a.niveau}</span></td>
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