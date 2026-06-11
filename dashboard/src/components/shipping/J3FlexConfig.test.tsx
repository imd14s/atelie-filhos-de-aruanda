import { render, screen, fireEvent } from '../../test-utils';
import { J3FlexConfig } from './J3FlexConfig';

/**
 * Cobre o campo de frete grátis por valor mínimo do J3Flex:
 * - hidrata o valor inicial vindo do config;
 * - propaga free_shipping_min via onChange ao digitar.
 */
describe('J3FlexConfig - Frete grátis por valor mínimo', () => {
    it('hidrata o campo com free_shipping_min do config', () => {
        render(<J3FlexConfig config={{ cost: 15, free_shipping_min: 200 }} onChange={() => {}} />);
        expect(screen.getByTestId('j3flex-free-shipping-min')).toHaveValue(200);
    });

    it('propaga free_shipping_min numérico no onChange ao digitar', () => {
        const handleChange = jest.fn();
        render(<J3FlexConfig config={{ cost: 15 }} onChange={handleChange} />);

        fireEvent.change(screen.getByTestId('j3flex-free-shipping-min'), { target: { value: '150' } });

        expect(handleChange).toHaveBeenLastCalledWith(
            expect.objectContaining({ free_shipping_min: 150 }),
        );
    });

    it('envia free_shipping_min = 0 quando o campo está vazio (desativado)', () => {
        const handleChange = jest.fn();
        render(<J3FlexConfig config={{ cost: 15 }} onChange={handleChange} />);

        expect(handleChange).toHaveBeenLastCalledWith(
            expect.objectContaining({ free_shipping_min: 0 }),
        );
    });
});
