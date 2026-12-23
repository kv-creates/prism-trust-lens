from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    factcheck_api_key: str | None = None
    factcheck_timeout_seconds: float = 4.0
    max_text_characters: int = 5000

    model_config = SettingsConfigDict(env_file=".env", env_prefix="PRISM_", extra="ignore")


settings = Settings()
