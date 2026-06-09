import { maskCep, isValidCep } from './cepUtils';

describe('cepUtils', () => {
  describe('maskCep', () => {
    it('insere o hífen após 5 dígitos', () => {
      expect(maskCep('12345678')).toBe('12345-678');
    });

    it('remove caracteres não numéricos', () => {
      expect(maskCep('abc12345def678')).toBe('12345-678');
    });

    it('limita a 8 dígitos (9 caracteres com hífen)', () => {
      expect(maskCep('123456789999')).toBe('12345-678');
    });

    it('mantém parcial sem hífen com menos de 6 dígitos', () => {
      expect(maskCep('123')).toBe('123');
    });
  });

  describe('isValidCep', () => {
    it('aceita CEP com máscara e 8 dígitos', () => {
      expect(isValidCep('12345-678')).toBe(true);
    });

    it('aceita CEP só com dígitos', () => {
      expect(isValidCep('12345678')).toBe(true);
    });

    it('rejeita CEP incompleto', () => {
      expect(isValidCep('1234567')).toBe(false);
    });

    it('rejeita vazio', () => {
      expect(isValidCep('')).toBe(false);
    });
  });
});
