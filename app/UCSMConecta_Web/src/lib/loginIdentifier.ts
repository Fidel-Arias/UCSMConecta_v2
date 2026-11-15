/**
 * Reglas del usuario de ingreso (correo o DNI). Reflejan las del servidor (LoginIdentifier.kt), que es quien manda:
 * esto solo evita un viaje de red por un error de tipeo y deja el campo listo para enviarse.
 */
export type LoginType = 'email' | 'dni';

const EMAIL = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
// DNI (8 dígitos) o carné de extranjería / pasaporte (alfanumérico, hasta 15)
const DOCUMENT = /^[A-Za-z0-9]{6,15}$/;

export const MAX_IDENTIFIER_LENGTH = 254;

/** Un "@" indica correo; si no, se trata como documento. */
export function detectLoginType(raw: string): LoginType {
  return raw.includes('@') ? 'email' : 'dni';
}

/** Sin espacios alrededor; el correo en minúsculas (el servidor lo compara sin distinguir mayúsculas). */
export function normalizeIdentifier(raw: string): { type: LoginType; value: string } {
  const trimmed = raw.trim();
  const type = detectLoginType(trimmed);
  return { type, value: type === 'email' ? trimmed.toLowerCase() : trimmed };
}

/** Mensaje de error para el usuario, o null si el formato es válido. */
export function validateIdentifier(raw: string): string | null {
  const { type, value } = normalizeIdentifier(raw);
  if (!value) return 'Ingresa tu correo o tu DNI.';
  if (value.length > MAX_IDENTIFIER_LENGTH) return 'El dato ingresado es demasiado largo.';
  if (type === 'email') {
    return EMAIL.test(value) ? null : 'Revisa tu correo: debe tener la forma usuario@ucsm.edu.pe.';
  }
  return DOCUMENT.test(value) ? null : 'Tu DNI debe tener solo números y letras, de 6 a 15 caracteres.';
}
