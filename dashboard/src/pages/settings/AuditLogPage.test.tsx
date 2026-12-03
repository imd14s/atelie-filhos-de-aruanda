import { render, screen, waitFor } from '@testing-library/react';
import { AuditLogPage } from './AuditLogPage';

jest.mock('../../services/AuditService', () => ({
  AuditService: {
    getAll: jest.fn().mockResolvedValue([]),
  },
}));

describe('AuditLogPage', () => {
  it('renderiza título e filtros', async () => {
    render(<AuditLogPage />);
    expect(screen.getByTestId('audit-title')).toBeInTheDocument();
    await waitFor(() => expect(screen.getByTestId('audit-action')).toBeInTheDocument());
  });

  it('exibe opção de Erro do Sistema no filtro', async () => {
    render(<AuditLogPage />);
    const select = screen.getByTestId('audit-action') as HTMLSelectElement;
    const options = Array.from(select.options).map((option) => option.value);
    expect(options).toContain('ERROR');
    expect(options).toContain('WARN');
  });
});
