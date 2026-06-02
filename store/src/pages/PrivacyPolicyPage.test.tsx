import { render, screen } from '../test-utils';
import PrivacyPolicyPage from './PrivacyPolicyPage';

describe('PrivacyPolicyPage', () => {
  it('identifica o controlador (nome e CNPJ)', () => {
    render(<PrivacyPolicyPage />);
    expect(screen.getByText(/Ateliê Filhos de Aruanda/i)).toBeInTheDocument();
    expect(screen.getByText(/36\.720\.385\/0001-09/)).toBeInTheDocument();
  });

  it('apresenta as bases legais por finalidade', () => {
    render(<PrivacyPolicyPage />);
    expect(screen.getAllByText(/execução de contrato/i).length).toBeGreaterThan(0);
    expect(screen.getByText(/obrigação legal\/fiscal/i)).toBeInTheDocument();
    expect(screen.getAllByText(/consentimento/i).length).toBeGreaterThan(0);
  });

  it('lista os direitos do titular (Art. 18)', () => {
    render(<PrivacyPolicyPage />);
    expect(screen.getByText(/Portabilidade dos dados/i)).toBeInTheDocument();
    expect(screen.getByText(/Revogação do consentimento/i)).toBeInTheDocument();
  });

  it('informa os prazos de retenção', () => {
    render(<PrivacyPolicyPage />);
    expect(screen.getByText(/5 anos/i)).toBeInTheDocument();
    expect(screen.getByText(/6 meses/i)).toBeInTheDocument();
  });

  it('publica o contato do Encarregado (DPO) em seção âncora', () => {
    const { container } = render(<PrivacyPolicyPage />);
    const section = container.querySelector('#encarregado');
    expect(section).toBeInTheDocument();
    const dpoLinks = screen.getAllByText('mundodearuanda@gmail.com');
    expect(dpoLinks.length).toBeGreaterThan(0);
  });

  it('declara transferência internacional de dados', () => {
    render(<PrivacyPolicyPage />);
    expect(screen.getByText(/Transferência internacional/i)).toBeInTheDocument();
  });
});
