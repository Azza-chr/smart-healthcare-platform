import { getSession } from './client';

const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

export async function verifierDroits(patientId, typePrestation) {
    const xml =
        '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ins="http://smarthealth.tn/insurance">' +
        '<soapenv:Body><ins:verifierDroitsCNAMRequest>' +
        `<ins:patientId>${esc(patientId)}</ins:patientId>` +
        `<ins:typePrestation>${esc(typePrestation)}</ins:typePrestation>` +
        '</ins:verifierDroitsCNAMRequest></soapenv:Body></soapenv:Envelope>';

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
    return Array.from(response.children, (el) => ({ champ: el.localName, valeur: el.textContent }));
}