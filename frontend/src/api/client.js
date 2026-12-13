import axios from 'axios';

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/+$/, '');

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('ac_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && localStorage.getItem('ac_token')) {
      localStorage.removeItem('ac_token');
      localStorage.removeItem('ac_user');
    }
    return Promise.reject(error);
  }
);

export const extractError = (err) => {
  const data = err?.response?.data;
  if (data?.validationErrors) {
    return Object.entries(data.validationErrors)
      .map(([k, v]) => `${k}: ${v}`)
      .join(', ');
  }
  return data?.message || err?.message || 'Request failed';
};

export default api;
