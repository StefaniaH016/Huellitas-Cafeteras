import { Component, DestroyRef, OnInit, inject, computed, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { filter, fromEvent, interval } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthService } from '../../../core/services/auth.service';
import { NotificacionService } from '../../../core/services/notificacion.service';
import { ConversacionService } from '../../../core/services/conversacion.service';
import { TokenService } from '../../../core/services/token.service';
import { normalizeRole } from '../../../core/utils/role.utils';

@Component({
  selector: 'app-header',
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './header.component.html',
  styleUrl: './header.component.css',
})
export class HeaderComponent implements OnInit {
  private authService = inject(AuthService);
  private tokenService = inject(TokenService);
  private notificacionService = inject(NotificacionService);
  private conversacionService = inject(ConversacionService);
  private router = inject(Router);
  private destroyRef = inject(DestroyRef);

  // Decode token once and cache the payload
  private payload = signal(this.tokenService.decodePayload());
  private rawRol = signal(this.authService.getRol());
  readonly sinLeer = this.notificacionService.sinLeer;
  readonly noLeidosConversaciones = signal<number>(0); // M3.3: Conteo de mensajes no leídos

  // Normalize role for role checks
  private rol = computed(() => normalizeRole(this.rawRol()));

  private fullName = computed(() => {
    const p = this.payload();
    const name = this.authService.getNombre() ?? p?.['name'] ?? p?.['sub'];
    return typeof name === 'string' && name.trim() ? name.trim() : 'Usuario';
  });

  userName = computed(() => this.fullName().split(/\s+/)[0]);

  initials = computed(() => {
    const name = this.fullName();
    return name
      .split(/\s+/)
      .map((n) => n[0])
      .slice(0, 2)
      .join('')
      .toUpperCase();
  });

  isFundacion = computed(() => this.rol() === 'FUNDACION_REFUGIO');
  isVeterinaria = computed(() => this.rol() === 'VETERINARIA');
  isAdmin = computed(() => this.rol() === 'ADMINISTRADOR');
  isCiudadano = computed(() => {
    const r = this.rol();
    return !r || r === 'CIUDADANO_VOLUNTARIO';
  });

  ngOnInit(): void {
    this.notificacionService.actualizarContador();
    this.actualizarNoLeidosConversaciones(); // M3.3: Cargar badge inicial
    
    interval(this.isAdmin() ? 10_000 : 60_000)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.notificacionService.actualizarContador();
        this.actualizarNoLeidosConversaciones(); // M3.3: Actualizar badge periódicamente
      });
      
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe(() => {
        this.notificacionService.actualizarContador();
        this.actualizarNoLeidosConversaciones(); // M3.3: Actualizar badge al navegar
      });
      
    fromEvent(window, 'focus')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.notificacionService.actualizarContador();
        this.actualizarNoLeidosConversaciones(); // M3.3: Actualizar badge al ganar foco
      });
  }

  /**
   * M3.3: Actualizar conteo de mensajes no leídos para el badge
   */
  private actualizarNoLeidosConversaciones(): void {
    this.conversacionService.obtenerTotalNoLeidos().subscribe({
      next: (data) => this.noLeidosConversaciones.set(data.total),
      error: (err) => console.warn('Error actualizando no-leídos de conversaciones:', err)
    });
  }

  logout(): void {
    this.authService.logout();
  }
}
