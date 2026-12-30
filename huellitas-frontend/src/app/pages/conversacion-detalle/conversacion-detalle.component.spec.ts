import { ComponentFixture, TestBed } from '@angular/core/testing';
import { describe, it, expect, beforeEach, vi } from 'vitest';
import { ConversacionDetalleComponent } from './conversacion-detalle.component';
import { ConversacionService, MensajeDTO } from '../../core/services/conversacion.service';
import { ActivatedRoute, Params } from '@angular/router';
import { Location } from '@angular/common';
import { Observable, of } from 'rxjs';

interface MockServices {
  conversacionService: Partial<ConversacionService>;
  location: Partial<Location>;
  activatedRoute: { params: Observable<Params> };
}

function createMockServices(): MockServices {
  return {
    conversacionService: {
      enviarMensaje: vi.fn(),
      listarMensajes: vi.fn(),
      obtenerMensajesNuevos: vi.fn(),
    } as Partial<ConversacionService>,
    location: {
      back: vi.fn(),
    } as Partial<Location>,
    activatedRoute: {
      params: of({ id: '1' }),
    },
  };
}

describe('ConversacionDetalleComponent', () => {
  let component: ConversacionDetalleComponent;
  let fixture: ComponentFixture<ConversacionDetalleComponent>;
  let mockLocation: Partial<Location>;

  beforeEach(async () => {
    const mocks = createMockServices();
    mockLocation = mocks.location;
    await TestBed.configureTestingModule({
      imports: [ConversacionDetalleComponent],
      providers: [
        { provide: ConversacionService, useValue: mocks.conversacionService },
        { provide: Location, useValue: mockLocation },
        { provide: ActivatedRoute, useValue: mocks.activatedRoute },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(ConversacionDetalleComponent);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should validate message', () => {
    expect(component.conteoCaracteres()).toBe(0);
    component.nuevoMensaje.set('Test');
    expect(component.canEnviar()).toBe(true);
  });

  it('should identify own message', () => {
    const msg: MensajeDTO = {
      id: 1,
      conversacionId: 1,
      usuario: { id: 1, nombre: 'Me', correo: 'me@test.com', rol: 'CIUDADANO' },
      contenido: 'My',
      fecha: new Date().toISOString(),
    };
    component.usuarioIdActual.set(1);
    expect(component.esPropio(msg)).toBe(true);
  });

  it('should format date', () => {
    const result = component.formatearFecha(new Date().toISOString());
    expect(result.length).toBeGreaterThan(0);
  });

  it('should navigate back', () => {
    component.goBack();
    expect(mockLocation.back).toHaveBeenCalled();
  });
});
