import { describe, it, expect } from 'vitest';
import { FechaUtils } from './fecha.utils';

/**
 * M3.4: Tests para FechaUtils.formatearRelativo()
 * Verifica el formato correcto de tiempo relativo (< 24h) y fecha corta (≥ 24h)
 * Timezone: Colombia UTC-5
 */
describe('FechaUtils.formatearRelativo', () => {
  describe('Formato relativo (< 24 horas)', () => {
    it('debería formatear tiempo relativo en minutos', () => {
      const ahora = new Date();
      const hace5Min = new Date(ahora.getTime() - 5 * 60_000);
      const resultado = FechaUtils.formatearRelativo(hace5Min.toISOString(), false);
      
      expect(resultado).toBeDefined();
      expect(resultado.texto).toBeDefined();
      expect(resultado.texto.length).toBeGreaterThan(0);
      expect(resultado.texto.toLowerCase()).toContain('min');
    });

    it('debería formatear tiempo relativo en horas', () => {
      const ahora = new Date();
      const hace2Horas = new Date(ahora.getTime() - 2 * 60 * 60_000);
      const resultado = FechaUtils.formatearRelativo(hace2Horas.toISOString(), false);
      
      expect(resultado).toBeDefined();
      expect(resultado.texto).toBeDefined();
      expect(resultado.texto.toLowerCase()).toContain('h');
    });

    it('debería retornar estructura con propiedades texto y tooltip', () => {
      const ahora = new Date();
      const hace1Min = new Date(ahora.getTime() - 60_000);
      const resultado = FechaUtils.formatearRelativo(hace1Min.toISOString(), true);
      
      expect(resultado).toHaveProperty('texto');
      expect(resultado).toHaveProperty('tooltip');
      expect(typeof resultado.texto).toBe('string');
      expect(typeof resultado.tooltip).toBe('string');
    });
  });

  describe('Tooltip', () => {
    it('debería incluir tooltip cuando se solicita', () => {
      const ahora = new Date();
      const resultado = FechaUtils.formatearRelativo(ahora.toISOString(), true);
      
      expect(resultado.tooltip).toBeDefined();
      expect(resultado.tooltip.length).toBeGreaterThan(0);
    });

    it('debería retornar tooltip vacío cuando no se solicita', () => {
      const ahora = new Date();
      const resultado = FechaUtils.formatearRelativo(ahora.toISOString(), false);
      
      expect(resultado.tooltip).toBe('');
    });
  });

  describe('Casos especiales', () => {
    it('debería manejar ISO strings válidos sin lanzar error', () => {
      const isoString = new Date().toISOString();
      expect(() => FechaUtils.formatearRelativo(isoString, false)).not.toThrow();
    });

    it('debería manejar fechas antiguas (> 24h)', () => {
      const ahora = new Date();
      const hace2Dias = new Date(ahora.getTime() - 2 * 24 * 60 * 60_000);
      const resultado = FechaUtils.formatearRelativo(hace2Dias.toISOString(), false);
      
      expect(resultado).toBeDefined();
      expect(resultado.texto).toBeDefined();
      expect(resultado.texto.length).toBeGreaterThan(0);
    });
  });
});
