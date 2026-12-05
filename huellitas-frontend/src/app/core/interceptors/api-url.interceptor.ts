import { HttpInterceptorFn } from '@angular/common/http';

/**
 * Interceptor que configura la URL base del backend para todas las peticiones a /v1
 * En desarrollo: http://localhost:8080
 * En producción: obtiene la URL del protocolo actual
 */
export const apiUrlInterceptor: HttpInterceptorFn = (req, next) => {
  // Solo interceptar peticiones que comiencen con /v1 (no URLs absolutas)
  if (req.url.startsWith('/v1')) {
    // En desarrollo: usar localhost:8080
    // En producción: usar la misma URL base que el frontend
    const isProduction = !location.hostname.includes('localhost');
    
    const apiUrl = isProduction
      ? `${location.protocol}//${location.host}:8080`
      : 'http://localhost:8080';

    const clonedReq = req.clone({
      url: `${apiUrl}${req.url}`,
    });

    return next(clonedReq);
  }

  return next(req);
};
