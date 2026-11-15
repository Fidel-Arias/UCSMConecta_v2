import { describe, expect, test } from 'bun:test';
import { detectLoginType, normalizeIdentifier, validateIdentifier } from './loginIdentifier';

describe('detectLoginType', () => {
  test('un @ indica correo; si no, documento', () => {
    expect(detectLoginType('ana@ucsm.edu.pe')).toBe('email');
    expect(detectLoginType('72345678')).toBe('dni');
    expect(detectLoginType('')).toBe('dni');
  });
});

describe('normalizeIdentifier', () => {
  test('el correo va en minúsculas y sin espacios', () => {
    expect(normalizeIdentifier('  Ana@UCSM.edu.pe ')).toEqual({ type: 'email', value: 'ana@ucsm.edu.pe' });
  });
  test('el documento solo pierde los espacios y conserva mayúsculas', () => {
    expect(normalizeIdentifier(' ce12345A ')).toEqual({ type: 'dni', value: 'ce12345A' });
  });
});

describe('validateIdentifier', () => {
  test('acepta correo y DNI válidos', () => {
    expect(validateIdentifier('ana@ucsm.edu.pe')).toBeNull();
    expect(validateIdentifier('72345678')).toBeNull();
    expect(validateIdentifier('CE123456')).toBeNull();
  });
  test('rechaza vacío, correo mal formado y DNI fuera de rango', () => {
    expect(validateIdentifier('   ')).toBe('Ingresa tu correo o tu DNI.');
    expect(validateIdentifier('ana@')).toContain('correo');
    expect(validateIdentifier('123')).toContain('DNI');
    expect(validateIdentifier('1234567890123456')).toContain('DNI');
    expect(validateIdentifier('12 345 678')).toContain('DNI');
  });
  test('rechaza valores demasiado largos', () => {
    expect(validateIdentifier('a'.repeat(250) + '@ucsm.pe')).toBe('El dato ingresado es demasiado largo.');
  });
});
