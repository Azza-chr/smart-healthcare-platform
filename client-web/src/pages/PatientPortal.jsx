import { useEffect, useState } from 'react';
import { useAuth } from '../auth/AuthContext';
import * as rest from '../api/rest';

const show = (d) => (d ? d.replace('T', ' ').slice(0, 16) : '');

export default function PatientPortal() {
    const { session } = useAuth();
    const pid = session.patientId;
    const key = `shp_rdv_${pid}`;
    const ids = () => JSON.parse(localStorage.getItem(key) || '[]');

    const [slots, setSlots] = useState([]);
    const [rdvs, setRdvs] = useState([]);
    const [ordos, setOrdos] = useState([]);
    const [form, setForm] = useState({ email: '', telephone: '', adresse: '' });
    const [filter, setFilter] = useState({ specialite: '', date: '' });
    const [motif, setMotif] = useState('');
    const [moving, setMoving] = useState(null);
    const [msg, setMsg] = useState('');

    const fail = (e) => setMsg(e.message);
    const loadSlots = () => rest.listSlots(filter.specialite, filter.date).then(setSlots).catch(fail);
    const loadRdvs = async () => {
        const rows = await Promise.all(ids().map((id) => rest.getRdv(id).catch(() => null)));
        setRdvs(rows.filter(Boolean));
    };

    useEffect(() => { loadSlots(); }, [filter]);
    useEffect(() => {
        loadRdvs();
        rest.getOrdonnances(pid).then(setOrdos).catch(fail);
        rest.getPatient(pid)
            .then((p) => setForm({ email: p.email || '', telephone: p.telephone || '', adresse: p.adresse || '' }))
            .catch(fail);
    }, [pid]);

    const run = async (action, ok) => {
        try { await action(); setMsg(ok); }
        catch (e) { fail(e); }
        loadSlots(); loadRdvs();
    };

    const choose = (slot) => {
        if (!moving && !motif.trim()) return setMsg('Indiquez un motif.');
        run(async () => {
            if (moving) {
                await rest.moveRdv(moving, slot.id, motif);
                setMoving(null);
            } else {
                const r = await rest.bookSlot(pid, slot.id, motif.trim());
                localStorage.setItem(key, JSON.stringify([...ids(), r.id]));
            }
        }, 'Rendez-vous enregistré.');
    };

    const save = (e) => {
        e.preventDefault();
        const body = Object.fromEntries(Object.entries(form).filter(([, v]) => v));
        run(() => rest.updatePatient(pid, body), 'Profil mis à jour.');
    };

    return (
        <div>
            <h2>Portail patient</h2>
            {msg && <p><b>{msg}</b></p>}

            <h3>Mes rendez-vous (pris depuis ce portail)</h3>
            <table>
                <tbody>
                {rdvs.map((r) => (
                    <tr key={r.id}>
                        <td>{r.id}</td><td>{r.creneau?.medecinNom}</td><td>{show(r.creneau?.debut)}</td>
                        <td>{r.motif}</td><td>{r.statut}</td>
                        <td>
                            {r.statut === 'CONFIRME' && (
                                <>
                                    <button onClick={() => { setMoving(r.id); setMotif(r.motif || ''); }}>Modifier</button>
                                    <button onClick={() => run(() => rest.cancelRdv(r.id), 'Rendez-vous annulé.')}>Annuler</button>
                                </>
                            )}
                        </td>
                    </tr>
                ))}
                </tbody>
            </table>

            <h3>{moving ? `Nouveau créneau pour le n° ${moving}` : 'Prendre un rendez-vous'}</h3>
            <input placeholder="Spécialité" value={filter.specialite} onChange={(e) => setFilter({ ...filter, specialite: e.target.value })} />
            <input type="date" value={filter.date} onChange={(e) => setFilter({ ...filter, date: e.target.value })} />
            <input placeholder="Motif" value={motif} onChange={(e) => setMotif(e.target.value)} />
            <table>
                <tbody>
                {slots.map((s) => (
                    <tr key={s.id}>
                        <td>{s.medecinNom}</td><td>{s.specialite}</td><td>{show(s.debut)}</td>
                        <td><button onClick={() => choose(s)}>Choisir</button></td>
                    </tr>
                ))}
                </tbody>
            </table>

            <h3>Mes ordonnances</h3>
            <ul>
                {ordos.map((o) => (
                    <li key={o.id}>{o.dateOrdonnance} : {o.medicament}, {o.posologie} ({o.medecinNom})</li>
                ))}
            </ul>

            <h3>Mon profil</h3>
            <form className="card" onSubmit={save}>
                {Object.keys(form).map((k) => (
                    <input key={k} placeholder={k} value={form[k]} onChange={(e) => setForm({ ...form, [k]: e.target.value })} />
                ))}
                <button>Enregistrer</button>
            </form>
        </div>
    );
}