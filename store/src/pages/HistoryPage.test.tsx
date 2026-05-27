import React from 'react';
import { render, screen } from '../test-utils';
import HistoryPage from './HistoryPage';
import { orderService } from '../services/orderService';
import { useOutletContext } from 'react-router-dom';
import { Product, User } from '../types';

import api from '../services/api';

// Mock dependências
jest.mock('../services/api');
jest.mock('../services/orderService', () => ({
  orderService: {
    ...jest.requireActual('../services/orderService').orderService,
    history: {
      ...jest.requireActual('../services/orderService').orderService.history,
      clear: jest.fn(),
    }
  }
}));

jest.mock('react-router-dom', () => ({
  ...jest.requireActual('react-router-dom'),
  useOutletContext: jest.fn(),
  Link: ({ children, to }: { children: React.ReactNode; to: string }) => <a href={to}>{children}</a>,
}));

// Mock ProductCard para simplificar asserções
jest.mock('../components/ProductCard', () => ({
  __esModule: true,
  default: ({ product }: { product: Product }) => (
    <div data-testid="product-card">
      <span data-testid="product-name">{product.name}</span>
      <span data-testid="product-id">{product.id}</span>
    </div>
  ),
}));

// Interface para o cenário de teste DDT
interface TestCase {
  description: string;
  user: User | null;
  apiResponse: { productId: string; product?: Partial<Product> }[]; // Formato REAL da API agora
  expectedCount: number;
  expectedNames: string[];
  shouldShowEmptyState: boolean;
}

const testMatrix: TestCase[] = [
  {
    description: "Usuário logado com histórico válido (Formato Real com .product)",
    user: { id: 'u1', name: 'User 1', email: 'u1@test.com', role: 'CUSTOMER' } as User,
    apiResponse: [
      { productId: 'p1', product: { id: 'p1', name: 'Produto 1' } },
      { productId: 'p2', product: { id: 'p2', name: 'Produto 2' } }
    ],
    expectedCount: 2,
    expectedNames: ['Produto 1', 'Produto 2'],
    shouldShowEmptyState: false,
  },
  {
    description: "Usuário logado com histórico legado (Sem .product - Deve ser filtrado pelo frontend)",
    user: { id: 'u1', name: 'User 1', email: 'u1@test.com', role: 'CUSTOMER' } as User,
    apiResponse: [
      { productId: 'p1', product: { id: 'p1', name: 'Produto 1' } },
      { productId: 'p2' }, // Formato antigo que causava erro
      { productId: 'p3', product: { id: 'p3', name: 'Produto 3' } }
    ],
    expectedCount: 2,
    expectedNames: ['Produto 1', 'Produto 3'],
    shouldShowEmptyState: false,
  },
  {
    description: "Usuário logado com histórico vazio",
    user: { id: 'u1', name: 'User 1', email: 'u1@test.com', role: 'CUSTOMER' } as User,
    apiResponse: [],
    expectedCount: 0,
    expectedNames: [],
    shouldShowEmptyState: true,
  }
];

describe('HistoryPage - High Fidelity DDT', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  test.each(testMatrix)('$description', async (testCase) => {
    // Arranjo
    (useOutletContext as jest.Mock).mockReturnValue({ user: testCase.user });
    (api.get as jest.Mock).mockResolvedValue({ data: { content: testCase.apiResponse } });

    // Execução
    render(<HistoryPage />);

    // Asserção
    if (testCase.user === null) {
      expect(screen.queryByText(/Histórico/i)).not.toBeInTheDocument();
      return;
    }

    if (testCase.shouldShowEmptyState) {
      expect(await screen.findByText(/Sem histórico por enquanto/i)).toBeInTheDocument();
    } else {
      const cards = await screen.findAllByTestId('product-card');
      expect(cards).toHaveLength(testCase.expectedCount);
      testCase.expectedNames.forEach(name => {
        expect(screen.getByText(name)).toBeInTheDocument();
      });
    }
  });

  it('deve limpar o histórico ao clicar no botão de limpar', async () => {
    const user = { id: 'u1', name: 'User 1' } as unknown as User;
    const apiResponse = [{ productId: 'p1', product: { id: 'p1', name: 'P1' } }];
    
    (useOutletContext as jest.Mock).mockReturnValue({ user });
    (api.get as jest.Mock).mockResolvedValue({ data: { content: apiResponse } });
    window.confirm = jest.fn(() => true);

    render(<HistoryPage />);
    
    const clearButton = await screen.findByText(/Limpar histórico/i);
    clearButton.click();

    expect(orderService.history.clear).toHaveBeenCalled();
  });
});
