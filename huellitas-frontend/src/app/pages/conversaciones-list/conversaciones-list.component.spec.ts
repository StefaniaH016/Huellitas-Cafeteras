import { describe, it, expect, beforeEach, vi } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ConversacionesListComponent } from './conversaciones-list.component';
import { ConversacionService, ConversacionDTO } from '../../core/services/conversacion.service';
import { Router } from '@angular/router';
import { of } from 'rxjs';

describe('ConversacionesListComponent', () => {
  let component: ConversacionesListComponent;
  let fixture: ComponentFixture<ConversacionesListComponent>;

  const mockConversaciones: ConversacionDTO[] = [
    {
      id: 1,
      casoId: 101,
      usuario1: { id: 1, nombre: 'U1', correo: 'u1@test.com', rol: 'CIUDADANO_VOLUNTARIO' },
      usuario2: { id: 2, nombre: 'U2', correo: 'u2@test.com', rol: 'FUNDACION_REFUGIO' },
      ultimoMensaje: 'Hola',
      fechaUltimoMensaje: '2026-12-16T16:00:00Z',
      noLeidos: 2,
    },
  ];

  beforeEach(async () => {
    const conversacionService = {
      listarConversaciones: vi.fn().mockReturnValue(of(mockConversaciones)),
    } as unknown as ConversacionService;

    const router = { navigate: vi.fn() } as unknown as Router;

    await TestBed.configureTestingModule({
      imports: [ConversacionesListComponent],
      providers: [
        { provide: ConversacionService, useValue: conversacionService },
        { provide: Router, useValue: router },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ConversacionesListComponent);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should format no-leidos badge', () => {
    expect(component.formatearNoLeidos(0)).toBe('');
    expect(component.formatearNoLeidos(5)).toBe('5');
    expect(component.formatearNoLeidos(100)).toBe('99+');
  });

  it('should show badge when noLeidos > 0', () => {
    expect(component.mostrarBadge(0)).toBe(false);
    expect(component.mostrarBadge(1)).toBe(true);
  });
});
