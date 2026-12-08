import { api } from './client';

export async function gql(query, variables = {}) {
    const r = await api('/api/graphql', { method: 'POST', body: { query, variables } });
    if (r.errors) throw new Error(r.errors[0].message);
    return r.data;
}