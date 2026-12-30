/**
 * M3: Utilidades para formatear fechas con hora relativa
 * Convierte timestamps a formato relativo ("Hace 5 min") para recientes
 * y fecha corta ("15 dic") para antiguas (>24h)
 * Basado en zona horaria de Colombia (UTC-5)
 */
export class FechaUtils {
  /**
   * Formatea una fecha en formato relativo (Hace X min/h) o corto (15 dic)
   * @param fecha ISO string o Date object
   * @param incluirTooltip si true, retorna también el timestamp exacto para title
   * @returns objeto con formato relativo o fecha corta
   */
  static formatearRelativo(
    fecha: string | Date,
    incluirTooltip = false,
  ): { texto: string; tooltip: string } {
    const date = typeof fecha === 'string' ? new Date(fecha) : fecha;
    const ahora = new Date();

    // Convertir a UTC-5 (Colombia)
    const offset = -5;
    const dateLocal = new Date(date.getTime() + offset * 60 * 60 * 1000);
    const ahoraLocal = new Date(ahora.getTime() + offset * 60 * 60 * 1000);

    const diffMs = ahoraLocal.getTime() - dateLocal.getTime();
    const diffMinutos = Math.floor(diffMs / (1000 * 60));
    const diffHoras = Math.floor(diffMs / (1000 * 60 * 60));
    const diffDias = Math.floor(diffMs / (1000 * 60 * 60 * 24));

    let texto: string;

    if (diffMinutos < 1) {
      texto = 'Ahora';
    } else if (diffMinutos < 60) {
      texto = `Hace ${diffMinutos} min`;
    } else if (diffHoras < 24) {
      texto = `Hace ${diffHoras} h`;
    } else if (diffDias === 1) {
      texto = 'Ayer';
    } else if (diffDias < 7) {
      texto = `Hace ${diffDias} d`;
    } else {
      // Formato corto: "15 dic"
      const meses = [
        'ene',
        'feb',
        'mar',
        'abr',
        'may',
        'jun',
        'jul',
        'ago',
        'sep',
        'oct',
        'nov',
        'dic',
      ];
      const mes = meses[dateLocal.getMonth()];
      const día = dateLocal.getDate();
      texto = `${día} ${mes}`;
    }

    let tooltip = '';
    if (incluirTooltip) {
      tooltip = dateLocal.toLocaleString('es-CO', {
        year: 'numeric',
        month: 'long',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
      });
    }

    return { texto, tooltip };
  }
}
