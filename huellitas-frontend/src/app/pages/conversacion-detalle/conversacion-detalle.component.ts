import { Component, OnInit, OnDestroy, inject, signal, computed, effect } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { CommonModule, Location } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ConversacionService, MensajeDTO, PageMensajeDTO } from '../../core/services/conversacion.service';
import { Subject, interval } from 'rxjs';
import { takeUntil, switchMap } from 'rxjs/operators';

/**
 * M2.3: Componente para visualizar y participar en una conversación.
 * 
 * Features:
 * - CA1: Mensajes aparecen inmediatamente al enviar
 * - CA3: Polling cada ~10s para obtener mensajes nuevos sin recargar
 * - CA4: Historial paginado, más reciente al final
 * - M2.4: Pantalla responsive con burbujas de mensaje (reutiliza CSS de MOCKUPS2)
 * - Entrada de texto con validación CA2 (1-1000 caracteres)
 * - Scroll automático al último mensaje
 */
@Component({
  selector: 'app-conversacion-detalle',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './conversacion-detalle.component.html',
  styleUrls: ['./conversacion-detalle.component.css']
})
export class ConversacionDetalleComponent implements OnInit, OnDestroy {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private location = inject(Location);
  private conversacionService = inject(ConversacionService);

  // Signals
  conversacionId = signal<number | null>(null);
  mensajes = signal<MensajeDTO[]>([]);
  nuevoMensaje = signal<string>('');
  cargando = signal<boolean>(false);
  enviando = signal<boolean>(false);
  usuarioIdActual = signal<number | null>(null);
  ultimoTimestamp = signal<string>(new Date().toISOString());
  paginaActual = signal<number>(0);
  totalPaginas = signal<number>(1);

  // Computed
  canEnviar = computed(() => {
    const contenido = this.nuevoMensaje().trim();
    return contenido.length > 0 && contenido.length <= 1000 && !this.enviando();
  });

  conteoCaracteres = computed(() => this.nuevoMensaje().length);

  private destroy$ = new Subject<void>();
  private scrollContainer: HTMLElement | null = null;

  constructor() {
    // Auto-scroll al último mensaje cuando se agregan nuevos
    effect(() => {
      if (this.mensajes().length > 0) {
        setTimeout(() => this.scrollAlUltimo(), 100);
      }
    });
  }

  ngOnInit(): void {
    // Obtener ID de conversación del routing
    this.route.params.subscribe(params => {
      const id = parseInt(params['id'], 10);
      if (id) {
        this.conversacionId.set(id);
        this.cargarMensajes();
        this.iniciarPolling();
      }
    });

    // Mock: obtener ID del usuario actual (en producción vendría del token)
    this.usuarioIdActual.set(2); // Para demo
  }

  /**
   * M2.2: Cargar historial de mensajes paginado (primera página)
   */
  private cargarMensajes(): void {
    const id = this.conversacionId();
    if (!id) {
      return;
    }

    this.cargando.set(true);
    this.conversacionService.listarMensajes(id, this.paginaActual(), 50)
      .subscribe({
        next: (page: PageMensajeDTO) => {
          this.mensajes.set(page.content);
          this.totalPaginas.set(page.totalPages);
          this.cargando.set(false);

          // Actualizar último timestamp visto
          if (page.content.length > 0) {
            this.ultimoTimestamp.set(page.content[page.content.length - 1].fecha);
          }
        },
        error: (err) => {
          console.error('Error cargando mensajes:', err);
          alert('Error al cargar los mensajes');
          this.cargando.set(false);
        }
      });
  }

  /**
   * M2.4: Polling inteligente cada ~10 segundos
   * Solo solicita mensajes posteriores al último timestamp visto
   * CA3: Sin recargar la página, mensajes nuevos aparecen en ~10s
   */
  private iniciarPolling(): void {
    interval(10000) // 10 segundos
      .pipe(
        switchMap(() => {
          const id = this.conversacionId();
          if (!id) {
            return [];
          }
          return this.conversacionService.obtenerMensajesNuevos(id, this.ultimoTimestamp());
        }),
        takeUntil(this.destroy$)
      )
      .subscribe({
        next: (nuevosMensajes: MensajeDTO[]) => {
          if (nuevosMensajes && nuevosMensajes.length > 0) {
            // Agregar solo nuevos mensajes
            const actuales = this.mensajes();
            const idsActuales = new Set(actuales.map(m => m.id));
            const aAgregar = nuevosMensajes.filter(m => !idsActuales.has(m.id));

            if (aAgregar.length > 0) {
              this.mensajes.set([...actuales, ...aAgregar]);
              // Actualizar último timestamp
              const ultimo = aAgregar[aAgregar.length - 1];
              this.ultimoTimestamp.set(ultimo.fecha);
            }
          }
        },
        error: (err) => {
          console.error('Error en polling:', err);
          // No mostrar error al usuario, solo continuar con el polling
        }
      });
  }

  /**
   * M2.1: Enviar nuevo mensaje
   * CA1: Aparece inmediatamente en la conversación
   * CA2: Validado en canEnviar (1-1000 caracteres)
   */
  enviarMensaje(): void {
    if (!this.canEnviar()) {
      return;
    }

    const id = this.conversacionId();
    const contenido = this.nuevoMensaje().trim();

    if (!id) {
      alert('Error: ID de conversación no válido');
      return;
    }

    this.enviando.set(true);
    this.conversacionService.enviarMensaje(id, contenido)
      .subscribe({
        next: (mensajeEnviado: MensajeDTO) => {
          // CA1: Agregar mensaje inmediatamente a la lista
          this.mensajes.set([...this.mensajes(), mensajeEnviado]);
          this.ultimoTimestamp.set(mensajeEnviado.fecha);

          // Limpiar input
          this.nuevoMensaje.set('');
          this.enviando.set(false);
        },
        error: (err) => {
          console.error('Error enviando mensaje:', err);
          alert('Error al enviar el mensaje');
          this.enviando.set(false);
        }
      });
  }

  /**
   * Scroll automático al último mensaje
   */
  private scrollAlUltimo(): void {
    this.scrollContainer = document.querySelector('.chat-messages');
    if (this.scrollContainer) {
      this.scrollContainer.scrollTop = this.scrollContainer.scrollHeight;
    }
  }

  /**
   * Cargar más mensajes (paginación hacia atrás)
   */
  cargarMasMensajes(): void {
    if (this.paginaActual() < this.totalPaginas() - 1) {
      this.paginaActual.set(this.paginaActual() + 1);
      this.cargarMensajes();
    }
  }

  /**
   * Verificar si un mensaje es del usuario actual
   */
  esPropio(mensaje: MensajeDTO): boolean {
    return mensaje.usuario.id === this.usuarioIdActual();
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
      return 'Ayer ' + date.toLocaleTimeString('es-CO', { hour: '2-digit', minute: '2-digit' });
    } else {
      return date.toLocaleDateString('es-CO', { month: 'short', day: 'numeric' });
    }
  }

  /**
   * Ir atrás
   */
  goBack(): void {
    this.location.back();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }
}
