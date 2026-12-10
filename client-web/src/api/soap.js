import { getSession } from './client';

const NS = 'http://smarthealth.tn/insurance';
const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

// fields : liste [nom, valeur] dans l'ordre du XSD ; les valeurs vides (champs optionnels) sont omises
async function call(op, fields) {
    const body = fields
        .filter(([, v]) => v !== undefined && v !== null && String(v).trim() !== '')
        .map(([k, v]) => `<ins:${k}>${esc(String(v).trim())}</ins:${k}>`)
        .join('');
    const xml =
        '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ins="' + NS + '">' +
        `<soapenv:Body><ins:${op}Request>${body}</ins:${op}Request></soapenv:Body></soapenv:Envelope>`;

    const res = await fetch('/api/soap/ws', {
        method: 'POST',
        headers: {
            'Content-Type': 'text/xml; charset=utf-8',
            Authorization: `Bearer ${getSession()?.token}`,
        },
        body: xml,
    });
    if (res.status === 401) throw new Error('Session expirée');
    if (res.status === 403) throw new Error('Accès refusé pour votre rôle');

    const doc = new DOMParser().parseFromString(await res.text(), 'text/xml');
    const fault = doc.getElementsByTagNameNS('*', 'Fault')[0];
    if (fault) throw new Error(fault.getElementsByTagName('faultstring')[0]?.textContent || 'Erreur SOAP');
    const response = doc.getElementsByTagNameNS('*', 'Body')[0]?.firstElementChild;
    if (!res.ok || !response) throw new Error(`Erreur SOAP (HTTP ${res.status})`);
    return response;
}

const toObject = (el) => Object.fromEntries(Array.from(el.children, (c) => [c.localName, c.textContent]));
const childrenNamed = (el, name) => Array.from(el.children).filter((c) => c.localName === name);

export async function verifierDroits(patientId, typePrestation) {
    const r = await call('verifierDroitsCNAM', [['patientId', patientId], ['typePrestation', typePrestation]]);
    return toObject(r);
}

export async function emettreFeuille({ patientId, acteCode, medecin, dateSoin }) {
    const r = await call('emettreFeuilleDeSoins', [
        ['patientId', patientId], ['acteCode', acteCode], ['medecin', medecin], ['dateSoin', dateSoin],
    ]);
    const feuille = childrenNamed(r, 'feuille')[0];
    if (!feuille) throw new Error('Réponse sans feuille de soins');
    return toObject(feuille);
}

export async function consulterHistorique(patientId, dateDebut, dateFin) {
    const r = await call('consulterHistorique', [['patientId', patientId], ['dateDebut', dateDebut], ['dateFin', dateFin]]);
    return childrenNamed(r, 'feuille').map(toObject);
}

export async function comparerGaranties(patientIdA, patientIdB) {
    const r = await call('comparerGaranties', [['patientIdA', patientIdA], ['patientIdB', patientIdB]]);
    return childrenNamed(r, 'comparaison').map(toObject);
}