import axios from 'axios';
import { tokenStorage } from '@/infrastructure/storage/tokenStorage';

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

let isRedirectingToLogin = false;

axiosClient.interceptors.request.use(
  (config) => {
    const token = tokenStorage.getToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const url = error.config?.url || '';
    const isAuthRequest = url.includes('/auth/login') || url.includes('/auth/register');
    const isLoginPage = window.location.pathname.includes('login');
    if (error.response?.status === 401 && !isAuthRequest && !isLoginPage && !isRedirectingToLogin) {
      isRedirectingToLogin = true;
      tokenStorage.clearSession();
      window.location.replace('/login');
    }
    return Promise.reject(error);
  }
);

export default axiosClient;