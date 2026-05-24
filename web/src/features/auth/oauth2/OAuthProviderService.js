import { BACKEND_URL } from '../../../core/api/backendConfig';

const providerStrategies = {
  google: {
    key: 'google',
    getLoginUrl: () => `${BACKEND_URL}/oauth2/authorization/google`,
  },
};

export function createOAuthProvider(providerName) {
  const strategy = providerStrategies[providerName];
  if (!strategy) {
    throw new Error(`Unsupported OAuth provider: ${providerName}`);
  }
  return {
    key: strategy.key,
    loginUrl: strategy.getLoginUrl(),
  };
}
