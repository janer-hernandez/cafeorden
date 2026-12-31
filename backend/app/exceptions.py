"""Excepciones de dominio y manejadores HTTP uniformes (RNF-02)."""

from fastapi import FastAPI, Request, status
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse

from app.schemas import ErrorDetail, ErrorResponse


class CafeOrdenError(Exception):
    """Excepción base del dominio CaféOrden."""

    def __init__(
        self,
        code: str,
        message: str,
        status_code: int = status.HTTP_400_BAD_REQUEST,
        details: list[ErrorDetail] | None = None,
    ) -> None:
        super().__init__(message)
        self.code = code
        self.message = message
        self.status_code = status_code
        self.details = details or []


class DomainError(CafeOrdenError):
    """Error de regla de negocio (HTTP 400 Bad Request)."""

    def __init__(
        self,
        code: str,
        message: str,
        details: list[ErrorDetail] | None = None,
    ) -> None:
        super().__init__(
            code=code,
            message=message,
            status_code=status.HTTP_400_BAD_REQUEST,
            details=details,
        )


class NotFoundError(CafeOrdenError):
    """Recurso no encontrado (HTTP 404 Not Found)."""

    def __init__(
        self,
        code: str = "RECURSO_NO_ENCONTRADO",
        message: str = "El recurso solicitado no fue encontrado.",
        details: list[ErrorDetail] | None = None,
    ) -> None:
        super().__init__(
            code=code,
            message=message,
            status_code=status.HTTP_404_NOT_FOUND,
            details=details,
        )


def register_exception_handlers(app: FastAPI) -> None:
    """Registra manejadores globales para garantizar respuestas ErrorResponse uniformes."""

    @app.exception_handler(CafeOrdenError)
    async def handle_cafeorden_error(_request: Request, exc: CafeOrdenError) -> JSONResponse:
        payload = ErrorResponse(
            code=exc.code,
            message=exc.message,
            details=exc.details,
        )
        return JSONResponse(status_code=exc.status_code, content=payload.model_dump())

    @app.exception_handler(Exception)
    async def handle_unexpected_error(_request: Request, _exc: Exception) -> JSONResponse:
        """Oculta el detalle interno al cliente; Starlette lo deja en el registro del servidor."""
        payload = ErrorResponse(
            code="ERROR_INTERNO", message="Ocurrió un error en el servidor. Inténtalo de nuevo."
        )
        return JSONResponse(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR, content=payload.model_dump()
        )

    @app.exception_handler(RequestValidationError)
    async def handle_validation_error(
        _request: Request,
        exc: RequestValidationError,
    ) -> JSONResponse:
        details = [
            ErrorDetail(
                field=".".join(str(part) for part in err.get("loc", []) if part != "body")
                or "body",
                reason=str(err.get("msg", "Valor inválido")),
            )
            for err in exc.errors()
        ]
        payload = ErrorResponse(
            code="VALIDACION_ENTRADA",
            message="Los datos enviados no cumplen con el contrato de la API.",
            details=details,
        )
        return JSONResponse(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT,
            content=payload.model_dump(),
        )
