import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ConversacionService, ConversacionDTO } from '../../core/services/conversacion.service';
import { FechaUtils } from '../../core/utils/fecha.utils';
import { CasoService } from '../../core/services/caso.service';

/**
 * M3: Página de Mensajería - Lista de conversaciones (Bandeja)
 * - CA1: Muestra caso, último mensaje, hora relativa, conteo de no leídos
 * - CA2: Estado vacío si no hay conversaciones
 * - Responsive mobile-first
 * - Ordenadas por actividad (fecha último mensaje DESC)
 */
@Component({
  selector: 'app-conversaciones-list',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './conversaciones-list.component.html',
  styleUrls: ['./conversaciones-list.component.css'],
})
export class ConversacionesListComponent implements OnInit {
  private router = inject(Router);
  private conversacionService = inject(ConversacionService);
  private casoService = inject(CasoService);

  conversaciones = signal<(ConversacionDTO & { horaRelativa?: string; horaTooltip?: string })[]>(
    [],
  );
  cargando = signal<boolean>(true);
  error = signal<string>('');

  ngOnInit(): void {
    void this.cargarConversaciones();
  }

  /**
   * M3.1: Cargar todas las conversaciones del usuario
   * Incluye conteo de no leídos y ordenadas por actividad
   */
  private cargarConversaciones(): void {
    this.cargando.set(true);
    this.error.set('');

    this.conversacionService.listarConversaciones().subscribe({
      next: (conversaciones) => {
        // Ordenar por fecha de último mensaje descendente (más reciente primero)
        const conversacionesOrdenadas = conversaciones.sort((a, b) => {
          const fechaA = new Date(a.fechaUltimoMensaje).getTime();
          const fechaB = new Date(b.fechaUltimoMensaje).getTime();
          return fechaB - fechaA;
        });

        // Enriquecer con hora formateada (mantiene todos los campos de DTO)
        const conversacionesEnriquecidas = conversacionesOrdenadas.map((conv) => {
          const { texto, tooltip } = FechaUtils.formatearRelativo(conv.fechaUltimoMensaje, true);
          return {
            ...conv,
            horaRelativa: texto,
            horaTooltip: tooltip,
          };
        });

        this.conversaciones.set(conversacionesEnriquecidas);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error cargando conversaciones:', err);
        this.error.set('Error al cargar las conversaciones');
        this.cargando.set(false);
      },
    });
  }

  /**
   * M3: Navegar a una conversación específica
   */
  abrirConversacion(conversacionId: number): void {
    void this.router.navigate(['/conversacion', conversacionId]);
  }

  /**
   * M3: Formatear número de no leídos para badge
   * - Oculta si es 0
   * - Muestra "99+" si > 99
   */
  formatearNoLeidos(noLeidos: number): string {
    if (noLeidos === 0) {
      return '';
    }
    if (noLeidos > 99) {
      return '99+';
    }
    return noLeidos.toString();
  }

  /**
   * M3: Verificar si debe mostrar badge
   */
  mostrarBadge(noLeidos: number): boolean {
    return noLeidos > 0;
  }
}
