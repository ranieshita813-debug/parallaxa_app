from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    port: int = 8001
    host: str = "0.0.0.0"
    environment: str = "development"
    cors_origins: str = "*"

    openai_api_key: str = ""
    openai_base_url: str = "https://api.openai.com/v1"
    default_llm_model: str = "gpt-4o-mini"

    api_auth_key: str = ""
    rate_limit_per_minute: int = 60


settings = Settings()
