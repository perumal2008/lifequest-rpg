import React from 'react';
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import { AuthProvider } from '../context/AuthContext';
import { ConnectionProvider } from '../context/ConnectionContext';
import LoginPage from '../pages/LoginPage';
import { apiClient } from '../services/apiClient';

vi.mock('../context/ToastContext', () => ({
  useToast: () => ({ addToast: vi.fn() }),
}));

describe('Hunter Connection Manager & Login Reliability', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    localStorage.clear();
  });

  it('recovers from cold-start failure automatically with Hunter Connection UI', async () => {
    let calls = 0;
    vi.spyOn(apiClient, 'get').mockImplementation((url) => {
      if (url === '/health/ready') {
        calls++;
        if (calls === 1) {
          const err = new Error('Network Error');
          err.code = 'ERR_NETWORK';
          return Promise.reject(err);
        }
        return Promise.resolve({ data: { data: { status: 'READY', database: 'UP' } } });
      }
      return Promise.resolve({ data: {} });
    });

    render(
      <MemoryRouter>
        <ConnectionProvider autoCheck>
          <AuthProvider>
            <LoginPage />
          </AuthProvider>
        </ConnectionProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText(/Backend awakening detected/i)).toBeInTheDocument();
    });

    await waitFor(() => {
      expect(screen.getByText(/Hunter Gate connection established/i)).toBeInTheDocument();
    }, { timeout: 3500 });
  });

  it('preserves entered credentials on network failure and distinguishes invalid credentials', async () => {
    vi.spyOn(apiClient, 'get').mockResolvedValue({ data: { data: { status: 'READY', database: 'UP' } } });
    const postSpy = vi.spyOn(apiClient, 'post');

    // First attempt: transient network timeout
    const netErr = new Error('timeout of 45000ms exceeded');
    netErr.code = 'ECONNABORTED';
    postSpy.mockRejectedValueOnce(netErr);

    render(
      <MemoryRouter>
        <ConnectionProvider autoCheck={false}>
          <AuthProvider>
            <LoginPage />
          </AuthProvider>
        </ConnectionProvider>
      </MemoryRouter>
    );

    const emailInput = screen.getByLabelText(/^Email$/i);
    const passInput = screen.getByLabelText(/^Password$/i);

    fireEvent.change(emailInput, { target: { value: 'hunter@example.com' } });
    fireEvent.change(passInput, { target: { value: 'SecretPass123!' } });
    fireEvent.click(screen.getByRole('button', { name: /Enter LIFEQUEST/i }));

    await waitFor(() => {
      expect(screen.getByText(/Backend awakening detected/i)).toBeInTheDocument();
    });
    expect(screen.getByRole('button', { name: /Retry Sign In/i })).toBeInTheDocument();
    // Credentials preserved
    expect(emailInput.value).toBe('hunter@example.com');
    expect(passInput.value).toBe('SecretPass123!');

    // Second attempt: 401 invalid credentials
    postSpy.mockRejectedValueOnce({
      response: { status: 401, data: { message: 'Invalid email or password.' } },
    });
    fireEvent.click(screen.getByRole('button', { name: /Retry Sign In/i }));

    await waitFor(() => {
      expect(screen.getByText(/Invalid email or password\./i)).toBeInTheDocument();
    });
    expect(screen.queryByRole('button', { name: /Retry Sign In/i })).not.toBeInTheDocument();
  });

  it('handles offline and online browser recovery events', async () => {
    vi.spyOn(apiClient, 'get').mockResolvedValue({ data: { data: { status: 'READY', database: 'UP' } } });

    render(
      <MemoryRouter>
        <ConnectionProvider autoCheck>
          <AuthProvider>
            <LoginPage />
          </AuthProvider>
        </ConnectionProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText(/Hunter Gate connection established/i)).toBeInTheDocument();
    });

    act(() => {
      window.dispatchEvent(new Event('offline'));
    });
    await waitFor(() => {
      expect(screen.getByText(/Connection interrupted/i)).toBeInTheDocument();
    });

    act(() => {
      window.dispatchEvent(new Event('online'));
    });
    await waitFor(() => {
      expect(screen.getByText(/Hunter Gate connection established/i)).toBeInTheDocument();
    });
  });
});
