import { useEffect, useRef } from 'react';

/**
 * Triggers an immediate local IndexedDB snapshot on every state change
 * and debounces remote synchronization using fresh callback refs to avoid stale closures.
 */
export function useAutoSave({ enabled = true, delayMs = 1800, deps = [], onLocalSave, onRemoteSync }) {
  const isFirstRender = useRef(true);
  const timerRef = useRef(null);
  const onLocalSaveRef = useRef(onLocalSave);
  const onRemoteSyncRef = useRef(onRemoteSync);

  onLocalSaveRef.current = onLocalSave;
  onRemoteSyncRef.current = onRemoteSync;

  useEffect(() => {
    if (!enabled) return;

    if (isFirstRender.current) {
      isFirstRender.current = false;
      return;
    }

    if (onLocalSaveRef.current) {
      onLocalSaveRef.current();
    }

    if (timerRef.current) {
      clearTimeout(timerRef.current);
    }

    timerRef.current = setTimeout(() => {
      if (onRemoteSyncRef.current) {
        onRemoteSyncRef.current();
      }
    }, delayMs);

    return () => {
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);
}
