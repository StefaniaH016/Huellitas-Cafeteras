import { describe, it, expect, beforeEach, vi } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ConversacionesListComponent } from './conversaciones-list.component';
import { ConversacionService, ConversacionDTO } from '../../core/services/conversacion.service';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';

/**
 * M3.4: Tests para ConversacionesListComponent
 * Verifica:
 * - Carga y ordenamiento de conversaciones por fecha DESC
 * - Enriquecimiento con hora relativa
 * - Conteo de no-leídos y formato de badge
 * - Navegación a conversación
 */
describe('ConversacionesListComponent', () => {
  let component: ConversacionesListComponent;
  let fixture: ComponentFixture<ConversacionesListComponent>;
  let conversacionService: ConversacionService;
  let router: Router;

  const mockConversaciones: ConversacionDTO[] = [
    {
      id: 1,
      casoId: 101,
      usuario1: { id: 1, nombre: 'Usuario1', correo: 'u1@example.com', rol: 'CIUDADANO_VOLUNTARIO' },
      usuario2: { id: 2, nombre: 'Usuario2', correo: 'u2@example.com', rol: 'FUNDACION_REFUGIO' },
      ultimoMensaje: 'Hola, ¿cómo estás?',
      fechaUltimoMensaje: '2026-12-16T16:00:00Z',
      noLeidos: 2
    },
    {
      id: 2,
      casoId: 102,
      usuario1: { id: 1, nombre: 'Usuario1', correo: 'u1@example.com', rol: 'CIUDADANO_VOLUNTARIO' },
      usuario2: { id: 3, nombre: 'Usuario3', correo: 'u3@example.com', rol: 'VETERINARIA' },
      ultimoMensaje: 'Reporte actualizado',
      fechaUltimoMensaje: '2026-12-16T12:00:00Z',
      noLeidos: 0
    },
    {
      id: 3,
      casoId: 103,
      usuario1: { id: 1, nombre: 'Usuario1', correo: 'u1@example.com', rol: 'CIUDADANO_VOLUNTARIO' },
      usuario2: { id: 4, nombre: 'Usuario4', correo: 'u4@example.com', rol: 'ADMINISTRADOR' },
      ultimoMensaje: 'Mensaje antiguo',
      fechaUltimoMensaje: '2026-12-15T10:00:00Z',
      noLeidos: 5
    }
  ];

  beforeEach(async () => {
    // Crear mocks simples con vi.fn()
    conversacionService = {
      listarConversaciones: vi.fn().mockReturnValue(of(mockConversaciones))
    } as unknown as ConversacionService;
    
    router = {
      navigate: vi.fn()
    } as unknown as Router;

    await TestBed.configureTestingModule({
      imports: [ConversacionesListComponent],
      providers: [
        { provide: ConversacionService, useValue: conversacionService },
        { provide: Router, useValue: router }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ConversacionesListComponent);
    component = fixture.componentInstance;
  });
