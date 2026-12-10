import { useEffect, useState } from 'react';
import { useAuth } from '../auth/AuthContext';
import * as rest from '../api/rest';

const show = (d) => (d ? d.replace('T', ' ').slice(0, 16) : '');

export default function PatientPortal() {
    const { session } = useAuth();
    const pid = session.patientId;
    const key = `shp_rdv_${pid}`;
    const ids = () => {
        try { return JSON.parse(localStorage.getItem(key) || '[]'); } catch { return []; }
    };

    const [slots, setSlots] = useState([]);
    const [rdvs, setRdvs] = useState([]);
    const [ordos, setOrdos] = useState([]);
    const [form, setForm] = useState({ email: '', telephone: '', adresse: '' });
    const [filter, setFilter] = useState({ specialite: '', date: '' });
    const [motif, setMotif] = useState('');
    const [moving, setMoving] = useState(null);
    const [msg, setMsg] = useState({ type: '', text: '' });

    const fail = (e) => setMsg({ type: 'error', text: e.message });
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
        try { await action(); setMsg({ type: 'ok', text: ok }); }
        catch (e) { fail(e); }
        loadSlots(); loadRdvs();
    };

    const choose = (slot) => {
        if (!moving && !motif.trim()) return setMsg({ type: 'error', text: 'Indiquez un motif.' });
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
            {msg.text && <p className={msg.type === 'ok' ? 'ok' : 'error'}>{msg.text}</p>}

            <h3>Mes rendez-vous (pris depuis ce portail)</h3>
            <table>
                <thead>
                <tr><th>N°</th><th>Médecin</th><th>Date</th><th>Motif</th><th>Statut</th><th></th></tr>
                </thead>
                <tbody>
                {rdvs.length === 0 && <tr><td colSpan="6">Aucun rendez-vous.</td></tr>}
                {rdvs.map((r) => (
                    <tr key={r.id}>
                        <td>{r.id}</td><td>{r.creneau?.medecinNom}</td><td>{show(r.creneau?.debut)}</td>
                        <td>{r.motif}</td>
                        <td className={r.statut === 'CONFIRME' ? 'ok' : 'warn'}>{r.statut}</td>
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
            <div className="row">
                <input placeholder="Spécialité" value={filter.specialite} onChange={(e) => setFilter({ ...filter, specialite: e.target.value })} />
                <input type="date" value={filter.date} onChange={(e) => setFilter({ ...filter, date: e.target.value })} />
                <input placeholder="Motif" value={motif} onChange={(e) => setMotif(e.target.value)} />
                {moving && <button type="button" onClick={() => setMoving(null)}>Annuler la modification</button>}
            </div>
            <table>
                <thead>
                <tr><th>Médecin</th><th>Spécialité</th><th>Début</th><th></th></tr>
                </thead>
                <tbody>
                {slots.length === 0 && <tr><td colSpan="4">Aucun créneau libre.</td></tr>}
                {slots.map((s) => (
                    <tr key={s.id}>
                        <td>{s.medecinNom}</td><td>{s.specialite}</td><td>{show(s.debut)}</td>
                        <td><button onClick={() => choose(s)}>{moving ? 'Choisir' : 'Réserver'}</button></td>
                    </tr>
                ))}
                </tbody>
            </table>

            <h3>Mes ordonnances</h3>
            <table>
                <thead>
                <tr><th>Date</th><th>Médicament</th><th>Posologie</th><th>Médecin</th></tr>
                </thead>
                <tbody>
                {ordos.length === 0 && <tr><td colSpan="4">Aucune ordonnance.</td></tr>}
                {ordos.map((o) => (
                    <tr key={o.id}>
                        <td>{o.dateOrdonnance}</td><td>{o.medicament}</td><td>{o.posologie}</td><td>{o.medecinNom}</td>
                    </tr>
                ))}
                </tbody>
            </table>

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