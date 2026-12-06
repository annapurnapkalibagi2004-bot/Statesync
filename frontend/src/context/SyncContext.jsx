import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { useAuth } from './AuthContext';
import { flushOfflineQueue, syncStateOrQueue } from '../offline/syncManager';
import { getQueuedCount } from '../offline/offlineQueue';
import { syncService } from '../services/syncService';

const SyncContext = createContext(null);

export function SyncProvider({ children }) {
  const { user, isAuthenticated } = useAuth();
  const [isOnline, setIsOnline] = useState(navigator.onLine);
  const [syncStatus, setSyncStatus] = useState(navigator.onLine ? 'SYNCED' : 'OFFLINE'); // OFFLINE | SYNCING | SYNCED | CONFLICT
  const [queuedCount, setQueuedCount] = useState(0);
  const [pendingConflicts, setPendingConflicts] = useState(0);
  const [lastSyncedAt, setLastSyncedAt] = useState(null);
  const [toastMessage, setToastMessage] = useState(null);
  const [lastWsEvent, setLastWsEvent] = useState(null);
  const stompRef = useRef(null);

  const showBanner = useCallback((text, variant = 'info') => {
    setToastMessage({ text, variant, id: Date.now() });
  }, []);

  const refreshQueueAndStatus = useCallback(async () => {
    const count = await getQueuedCount();
    setQueuedCount(count);
    if (!navigator.onLine) {
      setSyncStatus('OFFLINE');
      return;
    }
    if (isAuthenticated) {
      try {
        const status = await syncService.getSyncStatus();
        setPendingConflicts(status.pendingConflicts || 0);
        setLastSyncedAt(status.lastSyncedAt || null);
        if (status.pendingConflicts > 0) {
          setSyncStatus('CONFLICT');
        } else if (count > 0) {
          setSyncStatus('SYNCING');
        } else {
          setSyncStatus('SYNCED');
        }
      } catch {
        // Ignore transient status fetch failure
      }
    }
  }, [isAuthenticated]);

  const triggerQueueFlush = useCallback(async () => {
    if (!navigator.onLine || !isAuthenticated) return null;
    const count = await getQueuedCount();
    if (count === 0) {
      setSyncStatus('SYNCED');
      return { syncedCount: 0, conflictCount: 0 };
    }

    setSyncStatus('SYNCING');
    try {
      const result = await flushOfflineQueue();
      const remaining = await getQueuedCount();
      setQueuedCount(remaining);
      if (result.conflictCount > 0) {
        setSyncStatus('CONFLICT');
        setPendingConflicts((prev) => prev + result.conflictCount);
        showBanner(
          `Synced ${result.syncedCount} offline changes. ${result.conflictCount} conflict(s) detected and require your review.`,
          'warning'
        );
      } else {
        setSyncStatus('SYNCED');
        setLastSyncedAt(new Date().toISOString());
        if (result.syncedCount > 0) {
          showBanner(`Automatically synchronized ${result.syncedCount} offline change(s) to the cloud.`, 'success');
        }
      }
      return result;
    } catch {
      setSyncStatus(navigator.onLine ? 'SYNCED' : 'OFFLINE');
      return null;
    }
  }, [isAuthenticated, showBanner]);

  const syncNow = useCallback(async (workspaceId, payload) => {
    setSyncStatus(navigator.onLine ? 'SYNCING' : 'OFFLINE');
    const result = await syncStateOrQueue(workspaceId, payload);
    const count = await getQueuedCount();
    setQueuedCount(count);

    if (result.status === 'SYNCED') {
      setSyncStatus('SYNCED');
      setLastSyncedAt(new Date().toISOString());
    } else if (result.status === 'OFFLINE_QUEUED') {
      setSyncStatus('OFFLINE');
    } else if (result.status === 'CONFLICT') {
      setSyncStatus('CONFLICT');
      setPendingConflicts((prev) => prev + 1);
      showBanner('Concurrent edit conflict detected! Open Conflict Resolution to review differences.', 'warning');
    }
    return result;
  }, [showBanner]);

  useEffect(() => {
    const handleOnline = async () => {
      setIsOnline(true);
      showBanner('Internet connection restored. Synchronizing offline changes...', 'info');
      await triggerQueueFlush();
      await refreshQueueAndStatus();
    };

    const handleOffline = () => {
      setIsOnline(false);
      setSyncStatus('OFFLINE');
      showBanner('You are offline. Changes are safely captured in IndexedDB and will auto-sync on reconnect.', 'warning');
    };

    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    refreshQueueAndStatus();

    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
    };
  }, [refreshQueueAndStatus, showBanner, triggerQueueFlush]);

  // WebSocket STOMP connection for real-time cross-device notifications
  useEffect(() => {
    if (!isAuthenticated || !user?.id || !isOnline) {
      if (stompRef.current) {
        stompRef.current.deactivate();
        stompRef.current = null;
      }
      return;
    }

    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe(`/topic/sync/${user.id}`, (msg) => {
          try {
            const event = JSON.parse(msg.body);
            setLastWsEvent(event);
            if (event.eventType === 'CONFLICT_DETECTED') {
              setSyncStatus('CONFLICT');
              setPendingConflicts((p) => p + 1);
            } else if (event.eventType === 'CONFLICT_RESOLVED') {
              refreshQueueAndStatus();
            } else if (event.eventType === 'STATE_SYNCED') {
              setLastSyncedAt(event.timestamp || new Date().toISOString());
            }
          } catch {
            // Ignore malformed WS messages
          }
        });
      },
    });

    client.activate();
    stompRef.current = client;

    return () => {
      client.deactivate();
      stompRef.current = null;
    };
  }, [isAuthenticated, user?.id, isOnline, refreshQueueAndStatus]);

  return (
    <SyncContext.Provider
      value={{
        isOnline,
        syncStatus,
        queuedCount,
        pendingConflicts,
        lastSyncedAt,
        toastMessage,
        lastWsEvent,
        clearToast: () => setToastMessage(null),
        showBanner,
        syncNow,
        triggerQueueFlush,
        refreshQueueAndStatus,
      }}
    >
      {children}
    </SyncContext.Provider>
  );
}

export function useSync() {
  return useContext(SyncContext);
}
