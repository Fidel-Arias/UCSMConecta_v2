const getApiBaseUrl = (): string => {
  if (typeof window !== 'undefined') {
    // Si estamos en el navegador y el host es el mismo o usamos proxy, usamos origen relativo
    return '';
  }
  return 'http://localhost:8080';
};

export const API_BASE_URL = getApiBaseUrl();

export interface ApiError {
  status: number;
  /** PASSWORD_CHANGE_REQUIRED: la contraseña correcta era la inicial (el DNI) y hay que cambiarla antes de entrar. */
  code?: string;
  message: string;
  data?: any;
}

class ApiClient {
  private baseUrl: string;
  private onUnauthorizedCallback?: () => void;

  constructor(baseUrl: string) {
    this.baseUrl = baseUrl;
  }

  public setOnUnauthorized(cb: () => void) {
    this.onUnauthorizedCallback = cb;
  }

  private getAuthHeaders(extraHeaders: Record<string, string> = {}): Record<string, string> {
    // La autenticación viaja en cookie HttpOnly (credentials: 'include'); no se manejan tokens en JS
    return { ...extraHeaders };
  }

  private async handleResponse<T>(res: Response): Promise<T> {
    // El backend redirige a /login?locked=true tras 5 intentos fallidos (cuenta bloqueada 1 minuto)
    // El login correcto con la contraseña inicial (el DNI) no inicia sesión: el servidor redirige a su pantalla de cambio
    if (res.url && res.url.includes('/login/change-password')) {
      throw {
        status: 428,
        code: 'PASSWORD_CHANGE_REQUIRED',
        message: 'Por seguridad debes cambiar tu contraseña inicial (tu DNI) antes de continuar. Es solo la primera vez.',
      } as ApiError;
    }

    if (res.url && res.url.includes('locked=true')) {
      throw {
        status: 429,
        message: 'Demasiados intentos fallidos. Espera 1 minuto e inténtalo de nuevo.',
      } as ApiError;
    }

    if (res.url && res.url.includes('error=true')) {
      throw {
        status: 401,
        message: 'Credenciales inválidas. Verifica tu correo o DNI y tu contraseña.',
      } as ApiError;
    }

    if (res.status === 401) {
      if (this.onUnauthorizedCallback) {
        this.onUnauthorizedCallback();
      }
      throw {
        status: 401,
        message: 'Sesión expirada o no autorizada',
      } as ApiError;
    }

    if (!res.ok) {
      let errorMessage = `Error HTTP ${res.status}`;
      let data: any = null;
      try {
        data = await res.json();
        if (data && (data.message || data.error)) {
          errorMessage = data.message || data.error;
        }
      } catch (_) {
        try {
          const text = await res.text();
          if (text) errorMessage = text;
        } catch (_) {}
      }

      throw {
        status: res.status,
        message: errorMessage,
        data,
      } as ApiError;
    }

    // Respuesta 204 No Content
    if (res.status === 204) {
      return {} as T;
    }

    const contentType = res.headers.get('content-type') || '';
    if (contentType.includes('application/json')) {
      return await res.json();
    }
    return (await res.text()) as unknown as T;
  }

  async get<T>(path: string): Promise<T> {
    const res = await fetch(`${this.baseUrl}${path}`, {
      method: 'GET',
      credentials: 'include',
      headers: this.getAuthHeaders({
        'Accept': 'application/json',
      }),
    });
    return this.handleResponse<T>(res);
  }

  async post<T>(path: string, body?: any): Promise<T> {
    const res = await fetch(`${this.baseUrl}${path}`, {
      method: 'POST',
      credentials: 'include',
      headers: this.getAuthHeaders({
        'Content-Type': 'application/json',
        'Accept': 'application/json',
      }),
      body: body ? JSON.stringify(body) : undefined,
    });
    return this.handleResponse<T>(res);
  }

  async postForm<T>(
    path: string, 
    formData: URLSearchParams | FormData, 
    extraHeaders: Record<string, string> = {}
  ): Promise<T> {
    const isUrlEncoded = formData instanceof URLSearchParams;
    const headers = this.getAuthHeaders({
      ...(isUrlEncoded ? { 'Content-Type': 'application/x-www-form-urlencoded' } : {}),
      ...extraHeaders,
    });

    const res = await fetch(`${this.baseUrl}${path}`, {
      method: 'POST',
      credentials: 'include',
      headers,
      body: formData,
    });
    return this.handleResponse<T>(res);
  }

  async getBlob(path: string): Promise<Blob> {
    const res = await fetch(`${this.baseUrl}${path}`, {
      method: 'GET',
      credentials: 'include',
      headers: this.getAuthHeaders({
        'Accept': 'image/png,image/*,*/*',
      }),
    });

    if (!res.ok) {
      throw {
        status: res.status,
        message: `Error al obtener archivo (${res.status})`,
      } as ApiError;
    }

    return await res.blob();
  }
}

export const apiClient = new ApiClient(API_BASE_URL);
