import { createContext, useContext } from 'react';

export const ToastContext = createContext(() => {});

/** const toast = useToast(); toast('Saved') or toast('Could not save', 'error') */
export const useToast = () => useContext(ToastContext);
