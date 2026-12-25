import React from 'react';
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, act } from '@testing-library/react';
import { ConnectionProvider } from '../context/ConnectionContext';
import GlobalLoadingScreen from '../components/loading/GlobalLoadingScreen';
import BackendConnectingPill from '../components/BackendConnectingPill';
import ConnectionStatus from '../components/loading/ConnectionStatus';
import ConnectionError from '../components/loading/ConnectionError';
import PageLoading from '../components/loading/PageLoading';
import LoadingProgress from '../components/loading/LoadingProgress';
import {
  apiClient,
  checkBackendHealth,
  getStoredSession,
  setStoredSession,
} from '../services/apiClient';

describe('LIFEQUEST Interactive Loading & Slow Backend System', () => {
  const originalAdapter = apiClient.defaults.adapter;

  beforeEach(() => {
    vi.useFakeTimers();
    localStorage.clear();
  });

  afterEach(() => {
    vi.useRealTimers();
    apiClient.defaults.adapter = originalAdapter;
    vi.restoreAllMocks();
  });

  it('does not flash GlobalLoadingScreen when backend health responds under 300ms', async () => {
    apiClient.defaults.adapter = vi.fn(async (config) => ({
      data: { success: true, data: { status: 'UP' } },
      status: 200,
      statusText: 'OK',
      headers: {},
      config,
    }));

    render(
      <ConnectionProvider autoCheck>
        <GlobalLoadingScreen />
      </ConnectionProvider>
    );

    expect(screen.queryByTestId('global-loading-screen')).not.toBeInTheDocument();

    await act(async () => {
      vi.advanceTimersByTime(150);
      await Promise.resolve();
      await Promise.resolve();
    });

    expect(screen.queryByTestId('global-loading-screen')).not.toBeInTheDocument();
  });

  it('shows GlobalLoadingScreen after 300ms and progresses to 5s/10s slow states with actions', async () => {
    let resolveHealth;
    apiClient.defaults.adapter = vi.fn(
      (config) =>
        new Promise((resolve) => {
          resolveHealth = () =>
            resolve({
              data: { success: true, data: { status: 'UP' } },
              status: 200,
              statusText: 'OK',
              headers: {},
              config,
            });
        })
    );

    render(
      <ConnectionProvider autoCheck>
        <GlobalLoadingScreen />
      </ConnectionProvider>
    );

    await act(async () => {
      vi.advanceTimersByTime(450);
      await Promise.resolve();
    });
    expect(screen.getByTestId('global-loading-screen')).toBeInTheDocument();

    await act(async () => {
      vi.advanceTimersByTime(5200);
      await Promise.resolve();
    });
    expect(screen.getByText(/The server is taking longer than usual/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Retry Connection/i })).toBeInTheDocument();

    await act(async () => {
      vi.advanceTimersByTime(5200);
      await Promise.resolve();
    });
    expect(screen.getByRole('button', { name: /Continue Waiting/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Enter App/i })).toBeInTheDocument();

    await act(async () => {
      resolveHealth();
      await Promise.resolve();
      await Promise.resolve();
      vi.advanceTimersByTime(300);
    });
    expect(screen.queryByTestId('global-loading-screen')).not.toBeInTheDocument();
  });

  it('shows ConnectionError on failed health check while preserving existing user session', async () => {
    setStoredSession({
      userId: 'u-1',
      email: 'perumal192008@gmail.com',
      accessToken: 'jwt-keep-alive',
    });

    apiClient.defaults.adapter = vi.fn(async () => {
      const err = new Error('Network Error');
      err.isAxiosError = true;
      err.code = 'ERR_NETWORK';
      throw err;
    });

    render(
      <ConnectionProvider autoCheck>
        <GlobalLoadingScreen />
      </ConnectionProvider>
    );

    await act(async () => {
      vi.advanceTimersByTime(50);
      for (let i = 0; i < 8; i += 1) {
        await Promise.resolve();
      }
    });

    expect(screen.getAllByText('Unable to connect to LIFEQUEST server.').length).toBeGreaterThan(0);
    // Session must NOT be cleared on network error
    expect(getStoredSession()?.accessToken).toBe('jwt-keep-alive');

    fireEvent.click(screen.getByRole('button', { name: /Enter App/i }));
    await act(async () => {
      vi.advanceTimersByTime(300);
    });
    expect(screen.queryByTestId('global-loading-screen')).not.toBeInTheDocument();
  });

  it('renders ConnectionStatus states, ConnectionError retry, and honest ProgressBar', () => {
    const onRetry = vi.fn();
    render(
      <ConnectionProvider autoCheck={false}>
        <ConnectionStatus statusOverride="connected" />
        <ConnectionStatus statusOverride="slow" />
        <ConnectionStatus statusOverride="failed" />
        <ConnectionStatus statusOverride="offline" />
        <LoadingProgress label="Indeterminate bar" />
        <LoadingProgress value={64} label="Determinate bar" />
        <ConnectionError onRetry={onRetry} />
        <PageLoading compact cards={2} />
      </ConnectionProvider>
    );

    expect(screen.getByText('Connected')).toBeInTheDocument();
    expect(screen.getByText('Slow Connection')).toBeInTheDocument();
    expect(screen.getByText('Server Unreachable')).toBeInTheDocument();
    expect(screen.getByText('Offline')).toBeInTheDocument();

    const indet = screen.getByRole('progressbar', { name: 'Indeterminate bar' });
    expect(indet).not.toHaveAttribute('aria-valuenow');
    const det = screen.getByRole('progressbar', { name: 'Determinate bar' });
    expect(det).toHaveAttribute('aria-valuenow', '64');

    fireEvent.click(screen.getByRole('button', { name: /^Retry$/i }));
    expect(onRetry).toHaveBeenCalledTimes(1);
    expect(screen.getByTestId('page-loading-skeleton')).toBeInTheDocument();
  });

  it('deduplicates concurrent GET requests and blocks duplicate POST double-submissions', async () => {
    let adapterCalls = 0;
    let resolveGet;
    let resolvePost;

    apiClient.defaults.adapter = vi.fn((config) => {
      adapterCalls += 1;
      if (config.method === 'get') {
        return new Promise((resolve) => {
          resolveGet = () =>
            resolve({
              data: { success: true, data: { ok: true } },
              status: 200,
              statusText: 'OK',
              headers: {},
              config,
            });
        });
      }
      return new Promise((resolve) => {
        resolvePost = () =>
          resolve({
            data: { success: true, data: { saved: true } },
            status: 200,
            statusText: 'OK',
            headers: {},
            config,
          });
      });
    });

    const p1 = apiClient.get('/missions/summary');
    const p2 = apiClient.get('/missions/summary');
    for (let i = 0; i < 6; i += 1) {
      await Promise.resolve();
    }
    expect(adapterCalls).toBe(1);

    resolveGet();
    const [r1, r2] = await Promise.all([p1, p2]);
    expect(r1.data.data.ok).toBe(true);
    expect(r2.data.data.ok).toBe(true);

    const post1 = apiClient.post('/missions/1/complete', { note: 'done' });
    await expect(apiClient.post('/missions/1/complete', { note: 'done' })).rejects.toThrow(
      /already in progress/i
    );
    for (let i = 0; i < 6; i += 1) {
      await Promise.resolve();
    }
    resolvePost();
    await post1;

    apiClient.defaults.adapter = vi.fn(async (config) => ({
      data: { success: true, data: { status: 'UP' } },
      status: 200,
      statusText: 'OK',
      headers: {},
      config,
    }));
    const h = await Promise.all([checkBackendHealth(true), checkBackendHealth(false)]);
    expect(h[0].data.success).toBe(true);
    expect(h[1].data.success).toBe(true);
  });

  it('displays slow banner for long-running requests with Continue Waiting dismissal', async () => {
    let resolveSlow;
    apiClient.defaults.adapter = vi.fn(
      (config) =>
        new Promise((resolve) => {
          resolveSlow = () =>
            resolve({
              data: { success: true, data: {} },
              status: 200,
              statusText: 'OK',
              headers: {},
              config,
            });
        })
    );

    render(
      <ConnectionProvider autoCheck={false}>
        <BackendConnectingPill />
      </ConnectionProvider>
    );

    const pendingReq = apiClient.get('/dashboard/overview');

    await act(async () => {
      vi.advanceTimersByTime(10400);
      await Promise.resolve();
    });

    expect(screen.getByTestId('backend-slow-banner')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /^Continue Waiting$/i }));
    await act(async () => {
      vi.advanceTimersByTime(300);
    });
    expect(screen.queryByTestId('backend-slow-banner')).not.toBeInTheDocument();

    await act(async () => {
      resolveSlow();
      await pendingReq;
    });
  });
});
