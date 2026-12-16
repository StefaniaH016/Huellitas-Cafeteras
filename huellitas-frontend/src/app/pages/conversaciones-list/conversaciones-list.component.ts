import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ConversacionService, ConversacionDTO } from '../../core/services/conversacion.service';

/**
 * Página de Mensajería - Lista de conversaciones
 * Permite acceder a todas las conversaciones del usuario autenticado
 * y navegar a cada una para ver/enviar mensajes
 */
@Component({
  selector: 'app-conversaciones-list',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './conversaciones-list.component.html',
  styleUrls: ['./conversaciones-list.component.css']
})
export class ConversacionesListComponent implements OnInit {
  private router = inject(Router);
  private conversacionService = inject(ConversacionService);

  conversaciones = signal<ConversacionDTO[]>([]);
  cargando = signal<boolean>(true);
  error = signal<string>('');

  ngOnInit(): void {
    this.cargarConversaciones();
  }

  /**
   * Cargar todas las conversaciones del usuario
   */
  private cargarConversaciones(): void {
    this.cargando.set(true);
    this.error.set('');

    this.conversacionService.listarConversaciones().subscribe({
      next: (conversaciones) => {
        this.conversaciones.set(conversaciones);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error cargando conversaciones:', err);
        this.error.set('Error al cargar las conversaciones');
        this.cargando.set(false);
      }
    });
  }

  /**
   * Navegar a una conversación específica
   */
  abrirConversacion(conversacionId: number): void {
    this.router.navigate(['/conversacion', conversacionId]);
  }

  /**
   * Formatear fecha para mostrar
   */
  formatearFecha(fecha: string): string {
    const date = new Date(fecha);
    const hoy = new Date();
    const ayer = new Date(hoy);
    ayer.setDate(ayer.getDate() - 1);

    if (date.toDateString() === hoy.toDateString()) {
      return date.toLocaleTimeString('es-CO', { hour: '2-digit', minute: '2-digit' });
    } else if (date.toDateString() === ayer.toDateString()) {
      return 'Ayer';
    } else if (date.getFullYear() === hoy.getFullYear()) {
      return date.toLocaleDateString('es-CO', { month: 'short', day: 'numeric' });
    } else {
      return date.toLocaleDateString('es-CO', { year: 'numeric', month: 'short', day: 'numeric' });
    }
  }
}
