import { render, screen, fireEvent, cleanup } from '../../test-utils';
import BaseModal from './BaseModal';

/**
 * DDT Scenarios for BaseModal component.
 * Covers: conditional rendering, close triggers (ESC, overlay, button),
 * non-rendering when closed, and XSS sanitization of children.
 */
const BASE_MODAL_SCENARIOS = [
  {
    id: 'CF01',
    description: 'Renderiza modal quando isOpen=true',
    isOpen: true,
    action: 'NONE' as const,
    childContent: 'Conteudo do Modal',
    expectedVisible: true,
    expectOnClose: false,
  },
  {
    id: 'CF02',
    description: 'Fecha com tecla ESC',
    isOpen: true,
    action: 'ESC' as const,
    childContent: 'Conteudo do Modal',
    expectedVisible: true,
    expectOnClose: true,
  },
  {
    id: 'CF03',
    description: 'Fecha com clique no overlay',
    isOpen: true,
    action: 'OVERLAY_CLICK' as const,
    childContent: 'Conteudo do Modal',
    expectedVisible: true,
    expectOnClose: true,
  },
  {
    id: 'CF04',
    description: 'Fecha com botao X',
    isOpen: true,
    action: 'CLOSE_BUTTON' as const,
    childContent: 'Conteudo do Modal',
    expectedVisible: true,
    expectOnClose: true,
  },
  {
    id: 'BC01',
    description: 'Nao renderiza quando isOpen=false',
    isOpen: false,
    action: 'NONE' as const,
    childContent: 'Conteudo do Modal',
    expectedVisible: false,
    expectOnClose: false,
  },
  {
    id: 'BC02',
    description: 'Nao fecha com ESC quando isOpen=false',
    isOpen: false,
    action: 'ESC' as const,
    childContent: 'Conteudo do Modal',
    expectedVisible: false,
    expectOnClose: false,
  },
  {
    id: 'SEC01',
    description: 'Sanitiza children contra XSS',
    isOpen: true,
    action: 'NONE' as const,
    childContent: '<script>alert("xss")</script>',
    expectedVisible: true,
    expectOnClose: false,
  },
] as const;

type ModalAction = 'NONE' | 'ESC' | 'OVERLAY_CLICK' | 'CLOSE_BUTTON';

interface BaseModalScenario {
  readonly id: string;
  readonly description: string;
  readonly isOpen: boolean;
  readonly action: ModalAction;
  readonly childContent: string;
  readonly expectedVisible: boolean;
  readonly expectOnClose: boolean;
}

/**
 * Executes the specified action on the rendered modal and validates onClose calls.
 * @param action - The action type to perform (ESC, OVERLAY_CLICK, CLOSE_BUTTON, or NONE).
 * @param onClose - The mock onClose callback to verify calls.
 * @param expectOnClose - Whether onClose is expected to be called after the action.
 * @param isModalVisible - Whether the modal DOM is currently rendered (needed for overlay/button actions).
 */
const executeModalAction = (action: ModalAction, onClose: jest.Mock, expectOnClose: boolean, isModalVisible: boolean): void => {
  switch (action) {
    case 'ESC':
      fireEvent.keyDown(window, { key: 'Escape' });
      break;
    case 'OVERLAY_CLICK': {
      if (isModalVisible) {
        const overlay = screen.getByRole('dialog').querySelector('.fixed.inset-0.bg-black\\/50');
        if (overlay) fireEvent.click(overlay);
      }
      break;
    }
    case 'CLOSE_BUTTON': {
      if (isModalVisible) {
        const closeButton = screen.getByTestId('close-modal');
        fireEvent.click(closeButton);
      }
      break;
    }
    case 'NONE':
    default:
      break;
  }

  if (expectOnClose) {
    expect(onClose).toHaveBeenCalledTimes(1);
  } else {
    expect(onClose).not.toHaveBeenCalled();
  }
};

describe('DDT: BaseModal Component', () => {
  afterEach(() => {
    cleanup();
  });

  it.each(BASE_MODAL_SCENARIOS)('$id - $description', ({ isOpen, action, childContent, expectedVisible, expectOnClose }: BaseModalScenario) => {
    const onClose = jest.fn();

    const { unmount } = render(
      <BaseModal isOpen={isOpen} onClose={onClose} title="Modal de Teste">
        {childContent}
      </BaseModal>
    );

    if (expectedVisible) {
      const modal = screen.getByTestId('modal');
      expect(modal).toBeInTheDocument();
      expect(screen.getByText('Modal de Teste')).toBeInTheDocument();
      expect(screen.getByText(childContent)).toBeInTheDocument();
    } else {
      expect(screen.queryByTestId('modal')).not.toBeInTheDocument();
    }

    executeModalAction(action, onClose, expectOnClose, expectedVisible);

    unmount();
  });

  it('should remove ESC keydown listener on unmount', () => {
    const onClose = jest.fn();
    const addEventListenerSpy = jest.spyOn(window, 'addEventListener');
    const removeEventListenerSpy = jest.spyOn(window, 'removeEventListener');

    const { unmount } = render(
      <BaseModal isOpen={true} onClose={onClose} title="Modal de Teste">
        Conteudo do Modal
      </BaseModal>
    );

    expect(addEventListenerSpy).toHaveBeenCalledWith('keydown', expect.any(Function));

    unmount();

    expect(removeEventListenerSpy).toHaveBeenCalledWith('keydown', expect.any(Function));

    fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).not.toHaveBeenCalled();

    addEventListenerSpy.mockRestore();
    removeEventListenerSpy.mockRestore();
  });
});
