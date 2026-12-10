import { useEffect, useState } from 'react';
import { gql } from '../api/graphql';
import { fmtDate } from '../api/client';

const QUERY = `{
  fichesIntervention(limite: 6) {
    id alerteRef resume statut creeLe
    patient {
      id nom prenom service pathologie
      derniereConstantes(limit: 1) { frequenceCardiaque spo2 }
      traitementsEnCours { medicament posologie }
    }
  }
}`;

export default function FichesIntervention() {
    const [fiches, setFiches] = useState([]);
    const [error, setError] = useState('');

    useEffect(() => {
        const load = () =>
            gql(QUERY)
                .then((d) => { setFiches(d.fichesIntervention); setError(''); })
                .catch((e) => setError(e.message));
        load();
        const id = setInterval(load, 4000);
        return () => clearInterval(id);
    }, []);

    return (
        <section>
            <div className="section-head"><h3>Fiches d'intervention</h3></div>
            {error && <p className="error">{error}</p>}
            {!error && fiches.length === 0 && <p><small>Aucune fiche d'intervention.</small></p>}
            <div className="fiches">
                {fiches.map((f) => {
                    const p = f.patient;
                    const c = p.derniereConstantes[0];
                    const traitements = p.traitementsEnCours
                        .map((t) => `${t.medicament} (${t.posologie})`)
                        .join(', ');
                    return (
                        <article className="panel" key={f.id}>
                            <span className="pill warn">{f.statut}</span>
                            <h4>{p.prenom} {p.nom} <small>({p.id})</small></h4>
                            <small>{fmtDate(f.creeLe)} · {p.service} · {p.pathologie}</small>
                            <p className="resume">{f.resume}</p>
                            <p><b>Dernières constantes :</b> FC {c?.frequenceCardiaque ?? '—'} bpm, SpO2 {c?.spo2 ?? '—'} %</p>
                            <p><b>Traitements :</b> {traitements || 'aucun'}</p>
                            {f.alerteRef && <small>Alerte : {f.alerteRef}</small>}
                        </article>
                    );
                })}
            </div>
        </section>
    );
}