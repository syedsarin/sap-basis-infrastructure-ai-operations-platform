import { useCallback, useEffect, useState } from "react";

export function useApiResource(fetcher, deps = [], options = {}) {
  const { fallbackData = null, immediate = true } = options;
  const [data, setData] = useState(fallbackData);
  const [loading, setLoading] = useState(immediate);
  const [error, setError] = useState(null);
  const [isFallback, setIsFallback] = useState(false);

  const load = useCallback(async () => {
    const controller = new AbortController();
    setLoading(true);
    setError(null);
    try {
      const result = await fetcher(controller.signal);
      setData(result);
      setIsFallback(false);
    } catch (err) {
      if (err?.name === "AbortError") return;
      setError(err);
      if (fallbackData !== null) {
        setData(fallbackData);
        setIsFallback(true);
      }
    } finally {
      setLoading(false);
    }
    return () => controller.abort();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);

  useEffect(() => {
    if (!immediate) return undefined;
    load();
    return undefined;
  }, [load, immediate]);

  return { data, setData, loading, error, isFallback, retry: load };
}
