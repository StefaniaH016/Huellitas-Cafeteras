import { describe, it, expect } from 'vitest';
import { FechaUtils } from './fecha.utils';

/**
 * M3.4: Tests para FechaUtils.formatearRelativo()
 */
describe('FechaUtils.formatearRelativo', () => {
  it('should format recent time in minutes', () => {
    const ahora = new Date();
    const hace5Min = new Date(ahora.getTime() - 5 * 60_000);
    const resultado = FechaUtils.formatearRelativo(hace5Min.toISOString(), false);

    expect(resultado.texto).toContain('min');
  });

  it('should format time in hours', () => {
    const ahora = new Date();
    const hace2Horas = new Date(ahora.getTime() - 2 * 60 * 60_000);
    const resultado = FechaUtils.formatearRelativo(hace2Horas.toISOString(), false);

    expect(resultado.texto).toContain('h');
  });

  it('should include tooltip when requested', () => {
    const ahora = new Date();
    const resultado = FechaUtils.formatearRelativo(ahora.toISOString(), true);

    expect(resultado.tooltip.length).toBeGreaterThan(0);
  });

  it('should return empty tooltip when not requested', () => {
    const ahora = new Date();
    const resultado = FechaUtils.formatearRelativo(ahora.toISOString(), false);

    expect(resultado.tooltip).toBe('');
  });

  it('should handle old dates correctly', () => {
    const ahora = new Date();
    const hace30Dias = new Date(ahora.getTime() - 30 * 24 * 60 * 60_000);
    const resultado = FechaUtils.formatearRelativo(hace30Dias.toISOString(), false);

    expect(resultado.texto.length).toBeGreaterThan(0);
  });
});
