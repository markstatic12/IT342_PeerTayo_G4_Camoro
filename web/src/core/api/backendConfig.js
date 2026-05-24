const requiredEnv = (key) => {
  const value = import.meta.env[key];
  if (!value) {
    throw new Error(`${key} is required. Set it to the deployed backend origin.`);
  }
  return value.replace(/\/+$/, '');
};

export const BACKEND_URL = requiredEnv('VITE_API_BASE_URL');
export const API_BASE_URL = `${BACKEND_URL}/api/v1`;
