import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface ConversacionDTO {
  id: number;
  casoId: number;
  usuario1: {
    id: number;
    nombre: string;
    correo: string;
    rol: string;
  };
  usuario2: {
    id: number;
    nombre: string;
    correo: string;
    rol: string;
  };
  ultimoMensaje: string;
  fechaUltimoMensaje: string;
}

export interface IniciarConversacionDTO {
  casoId: number;
}

@Injectable({
  providedIn: 'root',
})
export class ConversacionService {
  private http = inject(HttpClient);
  private apiUrl = '/v1/conversaciones';

  /**
   * Inicia una conversación sobre un caso.
   * Si ya existe una conversación entre estos dos usuarios para este caso, la reutiliza.
   *
   * @param casoId ID del caso
   * @returns Observable con la conversación creada o existente
   */
  iniciarConversacion(casoId: number): Observable<ConversacionDTO> {
    return this.http.post<ConversacionDTO>(this.apiUrl, { casoId });
  }
}
