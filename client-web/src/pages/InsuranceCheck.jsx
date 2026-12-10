import { useState } from 'react';
import { useAuth } from '../auth/AuthContext';
import { verifierDroits, emettreFeuille, consulterHistorique, comparerGaranties } from '../api/soap';

const TABS = [
    ['droits', 'Droits CNAM'],
    ['feuille', 'Feuille de soins'],
    ['historique', 'Historique'],
    ['comparer', 'Comparaison'],
];
const PRESTATIONS = ['CONSULTATION', 'ANALYSES', 'HOSPITALISATION', 'TRANSPORT'];

// Nomenclature des actes (lettres-clés) définie dans la base du service d'assurance
const ACTES = [
    ['C', 'Consultation généraliste'],
    ['CS', 'Consultation spécialiste'],
    ['CSC', 'Consultation cardiologue'],
    ['URG', "Consultation d'urgence"],
    ['ECG', 'Électrocardiogramme'],
    ['SPIRO', 'Spirométrie'],
    ['B100', 'Bilan biologique standard'],
    ['HOSP1', 'Hospitalisation (par jour)'],
    ['AMB', 'Transport sanitaire (ambulance)'],
];

const LABELS = {
    droitsOuverts: 'Droits ouverts', statutDroits: 'Statut', tauxRemboursement: 'Taux de remboursement (%)',
    plafondAnnuel: 'Plafond annuel', dateFinDroits: 'Fin des droits', motif: 'Motif',
    numero: 'N° de feuille', patientId: 'Patient', acteCode: 'Acte', dateSoin: 'Date du soin',
    medecin: 'Médecin', montant: 'Montant', tauxApplique: 'Taux appliqué (%)',
    montantRembourse: 'Montant remboursé', statut: 'Statut', signature: 'Signature',
};

function Field({ label, children }) {
    return <label className="field"><span>{label}</span>{children}</label>;
}

function KeyValues({ data }) {
    return (
        <table>
            <tbody>
            {Object.entries(data).map(([k, v]) => (
                <tr key={k}>
                    <th>{LABELS[k] || k}</th>
                    <td>
                        {v === 'true' ? <span className="pill ok">Oui</span>
                            : v === 'false' ? <span className="pill crit">Non</span>
                                : v}
                    </td>
                </tr>
            ))}
            </tbody>
        </table>
    );
}

function Rows({ cols, rows, empty }) {
    return (
        <table>
            <thead><tr>{cols.map(([, label]) => <th key={label}>{label}</th>)}</tr></thead>
            <tbody>
            {rows.length === 0 && <tr><td colSpan={cols.length}>{empty}</td></tr>}
            {rows.map((r, i) => (
                <tr key={i}>{cols.map(([k]) => <td key={k}>{r[k]}</td>)}</tr>
            ))}
            </tbody>
        </table>
    );
}

export default function InsuranceCheck() {
    const { session } = useAuth();
    const [tab, setTab] = useState('droits');
    const [f, setF] = useState({
        patientId: 'P002', type: 'CONSULTATION',
        acte: 'CS', medecin: session?.nomComplet || '', dateSoin: '',
        debut: '', fin: '', a: 'P001', b: 'P003',
    });
    const [result, setResult] = useState(null);
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);

    const set = (key) => (e) => setF({ ...f, [key]: e.target.value });
    const switchTab = (t) => { setTab(t); setResult(null); setError(''); };

    const run = (fn) => async (e) => {
        e.preventDefault();
        setError(''); setResult(null); setLoading(true);
        try { setResult(await fn()); }
        catch (err) { setError(err.message); }
        finally { setLoading(false); }
    };

    const submit = {
        droits: run(() => verifierDroits(f.patientId.trim(), f.type)),
        feuille: run(() => emettreFeuille({
            patientId: f.patientId.trim(), acteCode: f.acte, medecin: f.medecin, dateSoin: f.dateSoin,
        })),
        historique: run(() => consulterHistorique(f.patientId.trim(), f.debut, f.fin)),
        comparer: run(() => comparerGaranties(f.a.trim(), f.b.trim())),
    }[tab];

    const button = (text) => <button disabled={loading}>{loading ? 'Veuillez patienter…' : text}</button>;

    return (
        <div>
            <p><small>Service SOAP d'assurance maladie : les quatre opérations du contrat WSDL.</small></p>

            <div className="tabs">
                {TABS.map(([id, label]) => (
                    <button type="button" key={id} className={`tab ${tab === id ? 'active' : ''}`} onClick={() => switchTab(id)}>
                        {label}
                    </button>
                ))}
            </div>

            <form className="row form-row" onSubmit={submit}>
                {tab === 'droits' && (
                    <>
                        <Field label="Patient"><input required value={f.patientId} onChange={set('patientId')} /></Field>
                        <Field label="Prestation">
                            <select value={f.type} onChange={set('type')}>
                                {PRESTATIONS.map((p) => <option key={p}>{p}</option>)}
                            </select>
                        </Field>
                        {button('Vérifier')}
                        {['P002', 'P004', 'P999'].map((id) => (
                            <button type="button" key={id} onClick={() => setF({ ...f, patientId: id })}>{id}</button>
                        ))}
                    </>
                )}

                {tab === 'feuille' && (
                    <>
                        <Field label="Patient"><input required value={f.patientId} onChange={set('patientId')} /></Field>
                        <Field label="Acte">
                            <select value={f.acte} onChange={set('acte')}>
                                {ACTES.map(([code, libelle]) => <option key={code} value={code}>{code} : {libelle}</option>)}
                            </select>
                        </Field>
                        <Field label="Médecin"><input required value={f.medecin} onChange={set('medecin')} /></Field>
                        <Field label="Date du soin (facultatif)"><input type="date" value={f.dateSoin} onChange={set('dateSoin')} /></Field>
                        {button('Émettre la feuille')}
                    </>
                )}

                {tab === 'historique' && (
                    <>
                        <Field label="Patient"><input required value={f.patientId} onChange={set('patientId')} /></Field>
                        <Field label="Du (facultatif)"><input type="date" value={f.debut} onChange={set('debut')} /></Field>
                        <Field label="Au (facultatif)"><input type="date" value={f.fin} onChange={set('fin')} /></Field>
                        {button('Consulter')}
                    </>
                )}

                {tab === 'comparer' && (
                    <>
                        <Field label="Patient A"><input required value={f.a} onChange={set('a')} /></Field>
                        <Field label="Patient B"><input required value={f.b} onChange={set('b')} /></Field>
                        {button('Comparer')}
                    </>
                )}
            </form>

            {error && <p className="error">{error}</p>}

            {result && tab === 'droits' && <KeyValues data={result} />}
            {result && tab === 'feuille' && (
                <>
                    <p className="ok">Feuille de soins émise.</p>
                    <KeyValues data={result} />
                </>
            )}
            {result && tab === 'historique' && (
                <Rows empty="Aucune feuille de soins sur cette période."
                      rows={result}
                      cols={[['numero', 'N°'], ['dateSoin', 'Date'], ['acteCode', 'Acte'], ['medecin', 'Médecin'],
                          ['montant', 'Montant'], ['tauxApplique', 'Taux %'], ['montantRembourse', 'Remboursé'], ['statut', 'Statut']]} />
            )}
            {result && tab === 'comparer' && (
                <Rows empty="Aucune garantie à comparer."
                      rows={result}
                      cols={[['typePrestation', 'Prestation'], ['tauxA', `Taux ${f.a}`], ['plafondA', `Plafond ${f.a}`],
                          ['tauxB', `Taux ${f.b}`], ['plafondB', `Plafond ${f.b}`], ['ecartTaux', 'Écart taux'], ['ecartPlafond', 'Écart plafond']]} />
            )}
        </div>
    );
}