/// <reference types="@testing-library/jest-dom" />
import { render, screen, waitFor } from '@testing-library/react';
import App from './App';
import { describe, it, expect, vi } from 'vitest';
import { reportApi } from './services/reportApi';

vi.mock('./services/api', () => ({
  api: {
    post: vi.fn().mockRejectedValue(new Error('Not logged in')),
    get: vi.fn(),
  },
  setAccessToken: vi.fn(),
  getAccessToken: vi.fn(),
}));

vi.mock('./services/reportApi', () => ({
  reportApi: {
    getReports: vi.fn().mockResolvedValue({ content: [], pageNumber: 0, pageSize: 3, totalElements: 0, totalPages: 0, last: true }),
  },
}));

describe('App Component', () => {
  it('renders correctly', async () => {
    render(<App />);
    expect(screen.getAllByText(/Detectify/i).length).toBeGreaterThan(0);
    await waitFor(() => {
      expect(reportApi.getReports).toHaveBeenCalled();
    });
  });
});
