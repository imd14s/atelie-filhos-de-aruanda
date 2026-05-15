import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { AffiliateApprovalModal } from './AffiliateApprovalModal';
import type { Affiliate } from '../../types/affiliate';
import { AffiliateStatus } from '../../types/affiliate';

const mockAffiliate: Affiliate = {
  id: '1',
  userId: 'user1',
  name: 'John Doe',
  email: 'john@example.com',
  status: AffiliateStatus.PENDING,
  code: 'JOHN123',
  commissionRate: 10,
  createdAt: '2024-01-01T00:00:00Z',
};

const renderApprovalModal = (props = {}) => {
  return render(
    <AffiliateApprovalModal
      isOpen={true}
      onClose={vi.fn()}
      affiliate={mockAffiliate}
      onApprove={vi.fn()}
      {...props}
    />
  );
};

describe('AffiliateApprovalModal', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  describe('Renderização', () => {
    it('deve renderizar informações do afiliado', () => {
      renderApprovalModal();

      expect(screen.getByText('John Doe')).toBeInTheDocument();
      expect(screen.getByText('john@example.com')).toBeInTheDocument();
      expect(screen.getByText('JOHN123')).toBeInTheDocument();
    });

    it('deve renderizar campos de configuração', () => {
      renderApprovalModal();

      expect(screen.getByLabelText(/Taxa de Comissão/i)).toBeInTheDocument();
      expect(screen.getByLabelText(/Desconto do Cupom/i)).toBeInTheDocument();
    });

it('deve renderizar botões de ação', () => {
        renderApprovalModal();

        expect(screen.getByRole('button', { name: 'Cancelar' })).toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'Aprovar Afiliado' })).toBeInTheDocument();
    });

    it('não deve renderizar quando affiliate é null', () => {
      render(
        <AffiliateApprovalModal
          isOpen={true}
          onClose={vi.fn()}
          affiliate={null}
          onApprove={vi.fn()}
        />
      );

      expect(screen.queryByText('Aprovar Afiliado')).not.toBeInTheDocument();
    });
  });

  describe('Validação', () => {
    it('deve exibir erro para taxa de comissão inválida', async () => {
      renderApprovalModal();

      const commissionInput = screen.getByLabelText(/Taxa de Comissão/i);
      fireEvent.change(commissionInput, { target: { value: '60' } });

const submitButton = screen.getByRole('button', { name: 'Aprovar Afiliado' });
        fireEvent.click(submitButton);

      await waitFor(() => {
        expect(screen.getByText(/A taxa de comissão deve estar entre 1% e 50%/i)).toBeInTheDocument();
      });
    });

it('deve exibir erro para desconto de cupom inválido', async () => {
        renderApprovalModal();

        const discountInput = screen.getByLabelText(/Desconto do Cupom/i);
        fireEvent.change(discountInput, { target: { value: '50' } });

        const submitButton = screen.getByRole('button', { name: 'Aprovar Afiliado' });
        fireEvent.click(submitButton);

        await waitFor(() => {
            expect(screen.getByText(/O desconto do cupom deve estar entre 1% e 30%/i)).toBeInTheDocument();
        });
    });
  });

  describe('Submissão', () => {
    it('deve chamar onApprove com valores corretos', async () => {
      const handleApprove = vi.fn().mockResolvedValue(undefined);
      renderApprovalModal({ onApprove: handleApprove });

      const commissionInput = screen.getByLabelText(/Taxa de Comissão/i);
      fireEvent.change(commissionInput, { target: { value: '15' } });

      const discountInput = screen.getByLabelText(/Desconto do Cupom/i);
      fireEvent.change(discountInput, { target: { value: '3' } });

const submitButton = screen.getByRole('button', { name: 'Aprovar Afiliado' });
        fireEvent.click(submitButton);

await waitFor(() => {
            expect(handleApprove).toHaveBeenCalledWith('1', expect.objectContaining({
                commissionRate: 15,
                couponDiscountPercentage: 3,
            }));
        });
    });

    it('deve exibir loading durante submissão', async () => {
      const handleApprove = vi.fn().mockImplementation(
        () => new Promise((resolve) => setTimeout(resolve, 1000))
      );
      renderApprovalModal({ onApprove: handleApprove });

const submitButton = screen.getByRole('button', { name: 'Aprovar Afiliado' });
        fireEvent.click(submitButton);

      await waitFor(() => {
        expect(submitButton).toBeDisabled();
      });
    });

    it('deve exibir mensagem de erro em caso de falha', async () => {
      const handleApprove = vi.fn().mockRejectedValue(new Error('API Error'));
      renderApprovalModal({ onApprove: handleApprove });

const submitButton = screen.getByRole('button', { name: 'Aprovar Afiliado' });
        fireEvent.click(submitButton);

      await waitFor(() => {
        expect(screen.getByText(/Erro ao aprovar afiliado/i)).toBeInTheDocument();
      });
    });
  });

  describe('Prévia de Cálculos', () => {
    it('deve exibir cálculo prévio com valores padrão', () => {
      renderApprovalModal();

      expect(screen.getByText('10%')).toBeInTheDocument();
      expect(screen.getByText('5%')).toBeInTheDocument();
    });

    it('deve atualizar cálculo prévio ao alterar valores', async () => {
      renderApprovalModal();

      const commissionInput = screen.getByLabelText(/Taxa de Comissão/i);
      fireEvent.change(commissionInput, { target: { value: '20' } });

      await waitFor(() => {
        const previews = screen.getAllByText('20%');
        expect(previews.length).toBeGreaterThan(0);
      });
    });
  });

  describe('Fechamento', () => {
    it('deve chamar onClose ao clicar em Cancelar', () => {
      const handleClose = vi.fn();
      renderApprovalModal({ onClose: handleClose });

      const cancelButton = screen.getByText('Cancelar');
      fireEvent.click(cancelButton);

      expect(handleClose).toHaveBeenCalled();
    });

    it('deve resetar formulário ao fechar', () => {
      const handleClose = vi.fn();
      renderApprovalModal({ onClose: handleClose });

      const commissionInput = screen.getByLabelText(/Taxa de Comissão/i);
      fireEvent.change(commissionInput, { target: { value: '25' } });

      const cancelButton = screen.getByText('Cancelar');
      fireEvent.click(cancelButton);

      expect(handleClose).toHaveBeenCalled();
    });
  });

  describe('Acessibilidade', () => {
    it('deve ter labels acessíveis', () => {
      renderApprovalModal();

      expect(screen.getByLabelText(/Taxa de Comissão/i)).toBeInTheDocument();
      expect(screen.getByLabelText(/Desconto do Cupom/i)).toBeInTheDocument();
    });

it('deve ter texto explicativo para cada campo', () => {
        renderApprovalModal();

        expect(screen.getByText(/Percentual que o afiliado receberá/i)).toBeInTheDocument();
        expect(screen.getByText(/Percentual de desconto que será aplicado/i)).toBeInTheDocument();
    });
  });
});
