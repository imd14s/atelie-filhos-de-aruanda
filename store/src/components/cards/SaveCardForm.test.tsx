import { render, screen, fireEvent } from '@testing-library/react';
import SaveCardForm from './SaveCardForm';

/**
 * Regressão: os SecureFields do @mercadopago/sdk-react (CardNumber,
 * ExpirationDate, SecurityCode) incluem `style` no array de dependências do
 * useEffect interno que monta o iframe PCI. Se o pai passar um objeto `style`
 * recriado a cada render, o iframe desmonta/remonta a cada tecla — perdendo
 * foco/conteúdo e quebrando a formatação. O `fieldStyle` precisa ter referência
 * estável (useMemo). Este teste captura o `style` recebido em cada render e
 * exige que a referência NÃO mude entre renders.
 */
const cardNumberStyles: unknown[] = [];

jest.mock('@mercadopago/sdk-react', () => ({
  createCardToken: jest.fn().mockResolvedValue({ id: 'tok_123' }),
  CardNumber: (props: { style?: unknown }) => {
    cardNumberStyles.push(props.style);
    return <div data-testid="mp-card-number" />;
  },
  ExpirationDate: (props: { style?: unknown }) => <div data-testid="mp-expiration" data-style={JSON.stringify(props.style)} />,
  SecurityCode: () => <div data-testid="mp-security" />,
}));

describe('SaveCardForm — estabilidade do style dos SecureFields', () => {
  beforeEach(() => {
    cardNumberStyles.length = 0;
  });

  it('mantém a MESMA referência de style entre renders disparados por digitação no Titular', () => {
    render(<SaveCardForm onTokenize={jest.fn().mockResolvedValue(undefined)} saving={false} />);

    const holderInput = screen.getByPlaceholderText('COMO IMPRESSO NO CARTÃO');
    // Cada keystroke muda o state do pai e força re-render dos SecureFields.
    fireEvent.change(holderInput, { target: { value: 'J' } });
    fireEvent.change(holderInput, { target: { value: 'JO' } });
    fireEvent.change(holderInput, { target: { value: 'JOAO' } });

    // Precisa ter re-renderizado mais de uma vez para o teste ser significativo.
    expect(cardNumberStyles.length).toBeGreaterThan(1);

    const first = cardNumberStyles[0];
    for (const style of cardNumberStyles) {
      expect(style).toBe(first); // mesma referência (useMemo), não apenas igual
    }
  });

  it('não passa a chave inválida text-transform e mantém placeholderColor', () => {
    render(<SaveCardForm onTokenize={jest.fn().mockResolvedValue(undefined)} saving={false} />);
    const style = cardNumberStyles[0] as Record<string, unknown>;
    expect(style).not.toHaveProperty('text-transform');
    expect(style).toHaveProperty('placeholderColor', '#9ca3af');
  });

  /**
   * Regressão: o nome do titular deve ser exibido em MAIÚSCULAS mesmo que o
   * usuário digite minúsculo (nome como impresso no cartão). O CSS global
   * .mp-cardform-uppercase só cobre o Brick do checkout, então o input deste
   * form precisa carregar a classe `uppercase` diretamente.
   */
  it('força uppercase no campo Titular', () => {
    render(<SaveCardForm onTokenize={jest.fn().mockResolvedValue(undefined)} saving={false} />);
    const holderInput = screen.getByPlaceholderText('COMO IMPRESSO NO CARTÃO');
    expect(holderInput).toHaveClass('uppercase');
  });
});
