import axiosClient from './axiosClient';

const AI_REQUEST_TIMEOUT_MS = 30000;

export default {
  async chat(message, signal) {
    const response = await axiosClient.post('/ai/chat', { message }, {
      signal,
      timeout: AI_REQUEST_TIMEOUT_MS,
    });
    return response.data;
  },

  async extractCv(file, signal) {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('consent', 'true');

    const response = await axiosClient.post('/ai/cv/extract', formData, {
      headers: { 'Content-Type': false },
      signal,
      timeout: AI_REQUEST_TIMEOUT_MS,
    });
    return response.data;
  },
};
