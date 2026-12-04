/**
 * Cliente REST tolerante a fallos para CaféOrden (RNF-02).
 * Consume exclusivamente el contrato congelado en /docs/openapi.yaml.
 */

const IS_LOCAL_HOST =
  window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1";
const DEFAULT_API_BASE_URL = IS_LOCAL_HOST ? "http://localhost:8000" : "";
const REQUEST_TIMEOUT_MS = 8000;

export const API_BASE_URL =
  window.CAFEORDEN_API_URL !== undefined ? window.CAFEORDEN_API_URL : DEFAULT_API_BASE_URL;

export class ApiError extends Error {
  constructor(message, { status = 0, code = "ERROR_RED", details = [] } = {}) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.code = code;
    this.details = details;
  }
}

async function request(path, options = {}) {
  const controller = new AbortController();
  const timeoutId = window.setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

  try {
    const response = await fetch(`${API_BASE_URL}${path}`, {
      headers: {
        "Content-Type": "application/json",
        ...(options.headers || {}),
      },
      ...options,
      signal: controller.signal,
    });

    const contentType = response.headers.get("content-type") || "";
    const payload = contentType.includes("application/json")
      ? await response.json().catch(() => null)
      : null;

    if (!response.ok) {
      const details = Array.isArray(payload?.details) ? payload.details : [];
      const detailText = details.length > 0 ? ` (${details.map((d) => d.reason).join("; ")})` : "";
      const fallbackMsg =
        response.status >= 500
          ? "El servidor de CaféOrden presentó un error interno. Intenta nuevamente."
          : `Error HTTP ${response.status} al procesar la solicitud.`;
      const message = (payload?.message || fallbackMsg) + detailText;

      throw new ApiError(message, {
        status: response.status,
        code: payload?.code || `HTTP_${response.status}`,
        details,
      });
    }

    return payload;
  } catch (error) {
    if (error instanceof ApiError) {
      throw error;
    }
    if (error?.name === "AbortError") {
      throw new ApiError(
        "Tiempo de espera agotado al conectar con el servidor. Verifica que el backend esté activo.",
        { status: 0, code: "TIMEOUT" },
      );
    }
    throw new ApiError(
      `No se pudo conectar con la API (${API_BASE_URL}). Verifica que el backend esté ejecutándose.`,
      { status: 0, code: "NETWORK_ERROR" },
    );
  } finally {
    window.clearTimeout(timeoutId);
  }
}

/** RF-01: Listar productos del catálogo con filtros opcionales. */
export async function fetchProductos({ categoria = "", disponible = null } = {}) {
  const params = new URLSearchParams();
  if (categoria) {
    params.set("categoria", categoria);
  }
  if (typeof disponible === "boolean") {
    params.set("disponible", String(disponible));
  }
  const query = params.toString();
  return request(`/api/v1/productos${query ? `?${query}` : ""}`);
}

/** RF-03: Crear un nuevo pedido. */
export async function crearPedido(payload) {
  return request("/api/v1/pedidos", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

/** RF-05: Consultar pedidos por estado, código o id. */
export async function fetchPedidos({ estado = "", codigo = "", id = null } = {}) {
  const params = new URLSearchParams();
  if (estado) {
    params.set("estado", estado);
  }
  if (codigo) {
    params.set("codigo", codigo.trim());
  }
  if (id !== null && id !== undefined) {
    params.set("id", String(id));
  }
  const query = params.toString();
  return request(`/api/v1/pedidos${query ? `?${query}` : ""}`);
}
