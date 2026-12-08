import { useState } from 'react';
import { verifierDroits } from '../api/soap';

export default function InsuranceCheck() {
    const [patientId, setPatientId] = useState('P002');
    const [type, setType] = useState('CONSULTATION');
    const [rows, setRows] = useState(null);
    const [error, setError] = useState('');

    const submit = async (e) => {
        e.preventDefault();
        setError(''); setRows(null);
        try { setRows(await verifierDroits(patientId.trim(), type.trim())); }
        catch (err) { setError(err.message); }
    };

    return (
        <div>
            <h2>Vérification des droits CNAM (SOAP)</h2>
            <form onSubmit={submit}>
                <input value={patientId} onChange={(e) => setPatientId(e.target.value)} />
                <input value={type} onChange={(e) => setType(e.target.value)} />
                <button>Vérifier</button>
            </form>
            {error && <p className="error">{error}</p>}
            {rows && (
                <table>
                    <tbody>{rows.map((r, i) => <tr key={i}><th>{r.champ}</th><td>{r.valeur}</td></tr>)}</tbody>
                </table>
            )}
        </div>
    );
}