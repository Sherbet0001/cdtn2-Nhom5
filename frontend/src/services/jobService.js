import axiosClient from './axiosClient';

const jobService = {
  getJobs(params = {}) {
    return axiosClient.get('/jobs', { params });
  },

  getJobById(id) {
    return axiosClient.get(`/jobs/${id}`);
  },

  getMyJobs(params = {}) {
    return axiosClient.get('/jobs/mine', { params });
  },

  createJob(payload) {
    return axiosClient.post('/jobs', payload);
  },

  updateJob(id, payload) {
    return axiosClient.put(`/jobs/${id}`, payload);
  },

  updateJobStatus(id, status) {
    return axiosClient.patch(`/jobs/${id}/status`, { status });
  },

  applyJob(jobId, payload, cvFile) {
    const url = `/jobs/${jobId}/applications`;
    if (!cvFile) {
      return axiosClient.post(url, payload);
    }

    const formData = new FormData();
    formData.append('coverLetter', payload.coverLetter);
    formData.append('cv', cvFile);
    return axiosClient.post(url, formData, { headers: { 'Content-Type': false } });
  },

  getApplicationCv(id, signal) {
    return axiosClient.get(`/applications/${id}/cv`, { responseType: 'blob', signal });
  },

  getMyApplications(status = '') {
    const params = status ? { status } : {};
    return axiosClient.get('/applications/mine', { params });
  },

  getApplicationById(id) {
    return axiosClient.get(`/applications/${id}`);
  },

  getJobApplications(jobId) {
    return axiosClient.get(`/jobs/${jobId}/applications`);
  },

  updateApplicationStatus(applicationId, status) {
    return axiosClient.patch(`/applications/${applicationId}/status`, { status });
  },
};

export default jobService;
