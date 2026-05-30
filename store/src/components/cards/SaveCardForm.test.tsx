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
  CardNumber: (props: { style?: unknown; onFocus?: () => void; onBlur?: () => void }) => {
    cardNumberStyles.push(props.style);
    return <input data-testid="mp-card-number" readOnly onFocus={props.onFocus} onBlur={props.onBlur} />;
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

  /**
   * Regressão: a borda dourada de foco precisa funcionar nos campos PCI. Como
   * `:focus-within` do CSS NÃO atravessa o iframe cross-origin do MP, o foco é
   * dirigido pelos eventos onFocus/onBlur do SecureField. A caixa deve ter borda
   * discreta (azul/10) em repouso e dourada quando focada.
   */
  it('aplica borda dourada ao focar o campo (via onFocus/onBlur, não focus-within)', () => {
    const { container } = render(<SaveCardForm onTokenize={jest.fn().mockResolvedValue(undefined)} saving={false} />);
    const numberBox = container.querySelector('#saveCardNumber') as HTMLElement;
    const numberField = screen.getByTestId('mp-card-number');

    // Repouso: borda discreta azul/10, sem dourado.
    expect(numberBox.className).toContain('border-[var(--azul-profundo)]/10');
    expect(numberBox.className).not.toContain('border-[var(--dourado-suave)]');

    // Foco: vira dourada (com anel), sai o azul/10.
    fireEvent.focus(numberField);
    expect(numberBox.className).toContain('border-[var(--dourado-suave)]');
    expect(numberBox.className).toContain('ring-[var(--dourado-suave)]/20');
    expect(numberBox.className).not.toContain('border-[var(--azul-profundo)]/10');

    // Blur: volta ao discreto.
    fireEvent.blur(numberField);
    expect(numberBox.className).toContain('border-[var(--azul-profundo)]/10');
    expect(numberBox.className).not.toContain('border-[var(--dourado-suave)]');
  });
});
