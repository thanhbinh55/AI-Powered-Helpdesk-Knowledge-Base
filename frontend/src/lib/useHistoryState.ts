import { useEffect, useState } from 'react';

/**
 * Screen state kept in the browser history entry, so Back, Forward and F5 stay inside the app.
 * `root` state owns the entry: changing it drops what nested screens stored there.
 */
export function useHistoryState<T>(key: string, initial: T, root = false) {
  const read = (): T => window.history.state?.[key] ?? initial;
  const [value, setValue] = useState(read);
  useEffect(() => {
    const restore = () => setValue(read());
    window.addEventListener('popstate', restore);
    return () => window.removeEventListener('popstate', restore);
  }, []);
  const navigate = (next: T, replace = false) => {
    window.history[replace ? 'replaceState' : 'pushState']({ ...(root ? {} : window.history.state), [key]: next }, '');
    setValue(next);
  };
  return [value, navigate] as const;
}
