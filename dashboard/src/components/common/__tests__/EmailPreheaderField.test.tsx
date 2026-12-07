/**
 * DDT — EmailPreheaderField: texto de prévia (preheader) editável nos e-mails.
 * Scenario id legend: T## happy path · BV## boundary.
 */
import { useState } from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import { EmailPreheaderField } from '../EmailPreheaderField';
import { PREHEADER_MAX_LENGTH, toPreheaderPayload } from '../../../utils/emailPreheader';

/**
 * Controlled wrapper so typing updates the field like in the real editors.
 * @param props initial value
 * @returns field bound to local state
 */
function ControlledField({ initialValue }: { initialValue: string }) {
    const [value, setValue] = useState(initialValue);
    return <EmailPreheaderField id="test-preheader" value={value} onChange={setValue} />;
}

describe('EmailPreheaderField', () => {
    it('T01: mostra rótulo, dica e contador de caracteres', () => {
        render(<ControlledField initialValue="Seu código chegou" />);

        expect(screen.getByLabelText('Texto de prévia (opcional)')).toHaveValue('Seu código chegou');
        expect(screen.getByText(/aparece ao lado do assunto/i)).toBeInTheDocument();
        expect(screen.getByText(`17/${PREHEADER_MAX_LENGTH}`)).toBeInTheDocument();
    });

    it('T02: digitar atualiza o valor e o contador', () => {
        render(<ControlledField initialValue="" />);

        fireEvent.change(screen.getByLabelText('Texto de prévia (opcional)'), { target: { value: 'Frete grátis hoje' } });

        expect(screen.getByLabelText('Texto de prévia (opcional)')).toHaveValue('Frete grátis hoje');
        expect(screen.getByText(`17/${PREHEADER_MAX_LENGTH}`)).toBeInTheDocument();
    });

    it('BV01: campo limita a 150 caracteres', () => {
        render(<ControlledField initialValue="" />);

        expect(screen.getByLabelText('Texto de prévia (opcional)')).toHaveAttribute('maxLength', String(PREHEADER_MAX_LENGTH));
        expect(PREHEADER_MAX_LENGTH).toBe(150);
    });

    it.each([
        ['BV02: vazio vira nulo (texto automático)', '', null],
        ['BV03: só espaços vira nulo', '   ', null],
        ['BV04: nulo continua nulo', null, null],
        ['T03: texto é enviado sem espaços nas pontas', '  Oferta de hoje  ', 'Oferta de hoje'],
    ])('%s', (_description, input, expected) => {
        expect(toPreheaderPayload(input)).toBe(expected);
    });
});
