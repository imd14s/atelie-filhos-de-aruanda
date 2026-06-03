import { render, screen } from '@testing-library/react';
import { MemoryRouter, Routes, Route, useLocation } from 'react-router-dom';
import LegacyStoreRedirect from './LegacyStoreRedirect';

/** Marcador do destino que ecoa a query string da rota (via React Router). */
function LandingProbe() {
  const location = useLocation();
  return <div data-testid="loja">{location.search}</div>;
}

/**
 * Roteador mínimo: a rota legada /store usa o redirect e o novo slug renderiza
 * o marcador, provando o destino e a preservação da query.
 */
function renderAt(initialEntry: string) {
  return render(
    <MemoryRouter initialEntries={[initialEntry]}>
      <Routes>
        <Route path="/store" element={<LegacyStoreRedirect />} />
        <Route path="/loja-de-artigos-religiosos" element={<LandingProbe />} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('LegacyStoreRedirect', () => {
  it('redireciona /store para o novo slug', () => {
    renderAt('/store');
    expect(screen.getByTestId('loja')).toBeInTheDocument();
  });

  it('preserva a query string (ex.: ?categoria=) no redirect', () => {
    renderAt('/store?categoria=velas');
    expect(screen.getByTestId('loja')).toHaveTextContent('?categoria=velas');
  });
});
