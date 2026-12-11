import api from './apiConfig';

export async function listContributionCampaigns(signal) {
  const { data } = await api.get('/admin/contributions/campaigns', { signal });
  return data;
}

export async function listContributions(feeId, signal) {
  const { data } = await api.get('/admin/contributions', { params: { feeId }, signal });
  return data;
}

export async function recordContribution(contribution) {
  const { data } = await api.post('/admin/contributions', contribution);
  return data;
}
