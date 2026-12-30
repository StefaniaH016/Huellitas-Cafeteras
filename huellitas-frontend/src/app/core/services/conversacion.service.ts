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
  noLeidos: number; // M3.1: Conteo de mensajes no leídos de la otra persona
}

export interface IniciarConversacionDTO {
  casoId: number;
}

/**
 * M2.1: DTO para enviar un mensaje en una conversación
 */
export interface EnviarMensajeDTO {
  contenido: string;
}

/**
 * M2.2: DTO para obtener un mensaje de la conversación
 */
export interface MensajeDTO {
  id: number;
  conversacionId: number;
  usuario: {
    id: number;
    nombre: string;
    correo: string;
    rol: string;
  };
  contenido: string;
  fecha: string; // ISO 8601 timestamp
}

/**
 * M2.2: DTO para listado paginado de mensajes
 */
export interface PageMensajeDTO {
  content: MensajeDTO[];
  pageable: {
    pageNumber: number;
    pageSize: number;
    sort: {
      empty: boolean;
      sorted: boolean;
      unsorted: boolean;
    };
    offset: number;
    paged: boolean;
    unpaged: boolean;
  };
  last: boolean;
  totalPages: number;
  totalElements: number;
  size: number;
  number: number;
  sort: {
    empty: boolean;
    sorted: boolean;
    unsorted: boolean;
  };
  numberOfElements: number;
  first: boolean;
  empty: boolean;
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

  /**
   * Obtiene todas las conversaciones del usuario autenticado
   * Ordenadas por fecha del último mensaje (más reciente primero)
   * 
   * @returns Observable con lista de ConversacionDTO
   */
  listarConversaciones(): Observable<ConversacionDTO[]> {
    return this.http.get<ConversacionDTO[]>(this.apiUrl);
  }

  /**
   * M2.1: Envía un nuevo mensaje en una conversación.
   * CA1: El mensaje aparece inmediatamente.
   * CA2: El contenido se valida (no vacío, máx 1000 caracteres).
   *
   * @param conversacionId ID de la conversación
   * @param contenido texto del mensaje
   * @returns Observable con el mensaje enviado
   */
  enviarMensaje(conversacionId: number, contenido: string): Observable<MensajeDTO> {
    const dto: EnviarMensajeDTO = { contenido };
    return this.http.post<MensajeDTO>(
      `${this.apiUrl}/${conversacionId}/mensajes`,
      dto
    );
  }

  /**
   * M2.2: Obtiene los mensajes de una conversación paginados.
   * Retorna el historial ordenado por fecha (más reciente al final).
   *
   * @param conversacionId ID de la conversación
   * @param pagina número de página (0-indexed)
   * @param tamaño cantidad de mensajes por página
   * @returns Observable con la página de mensajes
   */
  listarMensajes(conversacionId: number, pagina = 0, tamaño = 20): Observable<PageMensajeDTO> {
    return this.http.get<PageMensajeDTO>(
      `${this.apiUrl}/${conversacionId}/mensajes`,
      {
        params: {
          page: pagina.toString(),
          size: tamaño.toString(),
        }
      }
    );
  }

  /**
   * M3.3: Obtiene el conteo total de mensajes no leídos de todas las conversaciones
   * Usado para mostrar badge en el menú de mensajería
   * 
   * @returns Observable con objeto {total: number}
   */
  obtenerTotalNoLeidos(): Observable<{ total: number }> {
    return this.http.get<{ total: number }>(`${this.apiUrl}/no-leidos`);
  }

  /**
   * M2.4: Obtiene mensajes nuevos desde un timestamp específico (polling inteligente).
   * Usado por CA3: obtener mensajes nuevos cada ~10 segundos sin recargar.
   * El frontend guarda el timestamp del último mensaje visto y solo solicita posteriores.
   *
   * @param conversacionId ID de la conversación
   * @param desdeTimestamp ISO 8601 timestamp o unix milliseconds del último mensaje visto
   * @returns Observable con lista de mensajes nuevos
   */
  obtenerMensajesNuevos(conversacionId: number, desdeTimestamp: string): Observable<MensajeDTO[]> {
    return this.http.get<MensajeDTO[]>(
      `${this.apiUrl}/${conversacionId}/mensajes/nuevos`,
      {
        params: {
          desde: desdeTimestamp
        }
      }
    );
  }
}
