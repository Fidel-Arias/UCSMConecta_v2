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
    const headers: Record<string, string> = { ...extraHeaders };
    if (typeof window !== 'undefined') {
      const token = localStorage.getItem('ucsm_access_token') || sessionStorage.getItem('ucsm_access_token');
      if (token) {
        headers['Authorization'] = `Bearer ${token}`;
      }
    }
    return headers;
  }

  private async handleResponse<T>(res: Response): Promise<T> {
    if (res.url && res.url.includes('error=true')) {
      throw {
        status: 401,
        message: 'Credenciales inválidas. Por favor, verifica tu número de documento y contraseña.',
      } as ApiError;
    }

    if (res.status === 401) {
      if (typeof window !== 'undefined') {
        localStorage.removeItem('ucsm_access_token');
        sessionStorage.removeItem('ucsm_access_token');
      }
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
