"""Configuración del backend de CaféOrden mediante variables de entorno."""

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Parámetros configurables de la aplicación."""

    app_name: str = "CaféOrden API"
    app_version: str = "1.0.0"
    database_url: str = "sqlite:///./cafeorden.db"
    cors_origins: list[str] = ["*"]
    seed_on_startup: bool = True

    model_config = SettingsConfigDict(
        env_prefix="CAFEORDEN_",
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )


settings = Settings()
