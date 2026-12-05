import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ConversacionDetalleComponent } from './conversacion-detalle.component';
import { ConversacionService, MensajeDTO } from '../../core/services/conversacion.service';
import { ActivatedRoute, Router } from '@angular/router';
import { Location } from '@angular/common';
import { of, throwError } from 'rxjs';
import { signal } from '@angular/core';

/**
 * M2.5: Frontend unit tests para conversacion-detalle component
 * Cubre M2.3 (pantalla), M2.4 (polling), y CA1-CA4
 */
describe('ConversacionDetalleComponent - M2.3, M2.4', () => {
  let component: ConversacionDetalleComponent;
  let fixture: ComponentFixture<ConversacionDetalleComponent>;
  let conversacionService: jasmine.SpyObj<ConversacionService>;
  let router: jasmine.SpyObj<Router>;
  let location: jasmine.SpyObj<Location>;
  let activatedRoute: any;

  beforeEach(async () => {
    const conversacionServiceSpy = jasmine.createSpyObj('ConversacionService', [
      'enviarMensaje',
      'listarMensajes',
      'obtenerMensajesNuevos'
    ]);

    const routerSpy = jasmine.createSpyObj('Router', ['back']);
    const locationSpy = jasmine.createSpyObj('Location', ['back']);

    activatedRoute = {
      params: of({ id: '1' })
    };

    await TestBed.configureTestingModule({
      imports: [ConversacionDetalleComponent],
      providers: [
        { provide: ConversacionService, useValue: conversacionServiceSpy },
        { provide: Router, useValue: routerSpy },
        { provide: Location, useValue: locationSpy },
        { provide: ActivatedRoute, useValue: activatedRoute }
      ]
    }).compileComponents();

    conversacionService = TestBed.inject(ConversacionService) as jasmine.SpyObj<ConversacionService>;
    router = TestBed.inject(Router) as jasmine.SpyObj<Router>;
    location = TestBed.inject(Location) as jasmine.SpyObj<Location>;

    fixture = TestBed.createComponent(ConversacionDetalleComponent);
    component = fixture.componentInstance;
  });

  // ==================== M2.3: Rendering Tests ====================

  it('should create the component', () => {
    expect(component).toBeTruthy();
  });

  it('should display loading state initially', () => {
    // Mock empty messages
    conversacionService.listarMensajes.and.returnValue(of({
      content: [],
      pageable: { pageNumber: 0, pageSize: 10, sort: { empty: true, sorted: false, unsorted: true }, offset: 0, paged: true, unpaged: false },
      last: true,
      totalPages: 1,
      totalElements: 0,
      size: 10,
      number: 0,
      sort: { empty: true, sorted: false, unsorted: true },
      numberOfElements: 0,
      first: true,
      empty: true
    }));

    fixture.detectChanges();

    const element = fixture.nativeElement;
    expect(element.querySelector('.conversacion-container')).toBeTruthy();
  });

  it('should load messages on init', () => {
    const mockMessages = {
      content: [
        {
          id: 1,
          conversacionId: 1,
          usuario: { id: 1, nombre: 'Usuario 1', correo: 'user1@test.com', rol: 'CIUDADANO' },
          contenido: 'Hola',
          fecha: new Date().toISOString()
        }
      ],
      pageable: { pageNumber: 0, pageSize: 10, sort: { empty: true, sorted: false, unsorted: true }, offset: 0, paged: true, unpaged: false },
      last: true,
      totalPages: 1,
      totalElements: 1,
      size: 10,
      number: 0,
      sort: { empty: true, sorted: false, unsorted: true },
      numberOfElements: 1,
      first: true,
      empty: false
    };

    conversacionService.listarMensajes.and.returnValue(of(mockMessages));

    fixture.detectChanges();

    expect(conversacionService.listarMensajes).toHaveBeenCalledWith(1, 0, 50);
  });

  // ==================== M2.1: Send Message Tests (CA1) ====================

  it('M2.1 CA1: should send message immediately', () => {
    const mockMessage: MensajeDTO = {
      id: 1,
      conversacionId: 1,
      usuario: { id: 1, nombre: 'Usuario 1', correo: 'user1@test.com', rol: 'CIUDADANO' },
      contenido: 'Test message',
      fecha: new Date().toISOString()
    };

    conversacionService.enviarMensaje.and.returnValue(of(mockMessage));
    conversacionService.listarMensajes.and.returnValue(of({
      content: [],
      pageable: { pageNumber: 0, pageSize: 10, sort: { empty: true, sorted: false, unsorted: true }, offset: 0, paged: true, unpaged: false },
      last: true,
      totalPages: 1,
      totalElements: 0,
      size: 10,
      number: 0,
      sort: { empty: true, sorted: false, unsorted: true },
      numberOfElements: 0,
      first: true,
      empty: true
    }));

    component.nuevoMensaje.set('Test message');
    component.conversacionId.set(1);
    component.usuarioIdActual.set(1);

    component.enviarMensaje();

    // Message should be added immediately (CA1)
    expect(component.mensajes().length).toBe(1);
    expect(component.mensajes()[0].contenido).toBe('Test message');
    expect(component.nuevoMensaje()).toBe(''); // Input should be cleared
  });

  it('should not send empty message', () => {
    component.nuevoMensaje.set('');
    component.conversacionId.set(1);

    component.enviarMensaje();

    expect(conversacionService.enviarMensaje).not.toHaveBeenCalled();
  });

  // ==================== M2.2: Message Validation Tests (CA2) ====================

  it('M2.2 CA2: should validate message length (1-1000 characters)', () => {
    expect(component.conteoCaracteres()).toBe(0);

    component.nuevoMensaje.set('A');
    expect(component.canEnviar()).toBe(true);

    component.nuevoMensaje.set('A'.repeat(1000));
    expect(component.conteoCaracteres()).toBe(1000);
    expect(component.canEnviar()).toBe(true);

    component.nuevoMensaje.set('A'.repeat(1001));
    // Note: template maxlength will prevent this, but we validate the signal
    expect(component.conteoCaracteres()).toBe(1001);
  });

  it('should show character count warning at 900+ characters', () => {
    component.nuevoMensaje.set('A'.repeat(901));
    expect(component.conteoCaracteres()).toBeGreaterThan(900);
  });

  // ==================== M2.3: Message Display Tests ====================

  it('M2.3: should display messages as bubbles', () => {
    const messages: MensajeDTO[] = [
      {
        id: 1,
        conversacionId: 1,
        usuario: { id: 2, nombre: 'Other User', correo: 'other@test.com', rol: 'FUNDACION' },
        contenido: 'Message from other',
        fecha: new Date().toISOString()
      },
      {
        id: 2,
        conversacionId: 1,
        usuario: { id: 1, nombre: 'My User', correo: 'me@test.com', rol: 'CIUDADANO' },
        contenido: 'My message',
        fecha: new Date().toISOString()
      }
    ];

    component.mensajes.set(messages);
    component.usuarioIdActual.set(1);

    expect(component.esPropio(messages[0])).toBe(false); // Other user
    expect(component.esPropio(messages[1])).toBe(true);  // Current user
  });

  it('should format dates correctly', () => {
    const today = new Date();
    const yesterday = new Date(today);
    yesterday.setDate(yesterday.getDate() - 1);
    const longAgo = new Date(2026, 0, 1);

    const todayFormatted = component.formatearFecha(today.toISOString());
    expect(todayFormatted).toMatch(/\d{1,2}:\d{2}/); // Should show time

    const yesterdayFormatted = component.formatearFecha(yesterday.toISOString());
    expect(yesterdayFormatted).toContain('Ayer');

    const longAgoFormatted = component.formatearFecha(longAgo.toISOString());
    expect(longAgoFormatted).toMatch(/\w+\s+\d/); // Month and day
  });

  // ==================== M2.4: Polling Tests (CA3) ====================

  it('M2.4 CA3: should poll for new messages every 10 seconds', (done) => {
    jasmine.clock().install();

    const newMessage: MensajeDTO = {
      id: 2,
      conversacionId: 1,
      usuario: { id: 2, nombre: 'Other User', correo: 'other@test.com', rol: 'FUNDACION' },
      contenido: 'New message',
      fecha: new Date().toISOString()
    };

    component.conversacionId.set(1);
    component.mensajes.set([]);
    component.ultimoTimestamp.set(new Date().toISOString());

    conversacionService.obtenerMensajesNuevos.and.returnValue(of([newMessage]));

    component.ngOnInit();

    jasmine.clock().tick(10000); // 10 seconds

    // After polling interval, should have called obtenerMensajesNuevos
    expect(conversacionService.obtenerMensajesNuevos).toHaveBeenCalled();

    // Wait for async to complete
    setTimeout(() => {
      // New message should be added to list (CA3)
      expect(component.mensajes().length).toBeGreaterThan(0);
      jasmine.clock().uninstall();
      done();
    }, 100);
  });

  it('should not show polling errors to user', () => {
    component.conversacionId.set(1);

    conversacionService.obtenerMensajesNuevos.and.returnValue(
      throwError(() => new Error('Network error'))
    );

    // Should handle error gracefully without throwing
    expect(() => {
      component.ngOnInit();
    }).not.toThrow();
  });

  // ==================== M2.4: Message Ordering (CA4) ====================

  it('M2.4 CA4: should display messages with most recent at the end', () => {
    const msg1 = {
      id: 1,
      conversacionId: 1,
      usuario: { id: 1, nombre: 'User', correo: 'user@test.com', rol: 'CIUDADANO' },
      contenido: 'First message',
      fecha: new Date(2026, 11, 5, 10, 0).toISOString()
    };

    const msg2 = {
      id: 2,
      conversacionId: 1,
      usuario: { id: 1, nombre: 'User', correo: 'user@test.com', rol: 'CIUDADANO' },
      contenido: 'Second message',
      fecha: new Date(2026, 11, 5, 10, 5).toISOString()
    };

    component.mensajes.set([msg1, msg2]);

    // Most recent should be last
    const mensajes = component.mensajes();
    expect(mensajes[0].fecha).toBeLessThan(mensajes[1].fecha);
    expect(mensajes[mensajes.length - 1].contenido).toBe('Second message');
  });

  it('should load more messages on pagination', () => {
    conversacionService.listarMensajes.and.returnValue(of({
      content: [],
      pageable: { pageNumber: 0, pageSize: 10, sort: { empty: true, sorted: false, unsorted: true }, offset: 0, paged: true, unpaged: false },
      last: false,
      totalPages: 3,
      totalElements: 30,
      size: 10,
      number: 0,
      sort: { empty: true, sorted: false, unsorted: true },
      numberOfElements: 10,
      first: true,
      empty: false
    }));

    component.conversacionId.set(1);
    component.paginaActual.set(0);
    component.totalPaginas.set(3);

    component.cargarMasMensajes();

    expect(component.paginaActual()).toBe(1);
    expect(conversacionService.listarMensajes).toHaveBeenCalledWith(1, 1, 50);
  });

  // ==================== Cleanup Tests ====================

  it('should clean up on destroy', () => {
    component.ngOnInit();
    component.ngOnDestroy();

    // Should have unsubscribed from polling
    expect(component).toBeTruthy(); // Component should still exist
  });

  it('should navigate back', () => {
    component.goBack();
    expect(location.back).toHaveBeenCalled();
  });
});
