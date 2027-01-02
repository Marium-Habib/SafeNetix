
import os

from dotenv import load_dotenv

load_dotenv()

JWT_SECRET_KEY = os.getenv("JWT_SECRET_KEY")

if not JWT_SECRET_KEY:
    raise RuntimeError("JWT_SECRET_KEY is missing from the .env file")

PAIRING_SECRET_KEY = os.getenv("PAIRING_SECRET_KEY")

if not PAIRING_SECRET_KEY:
    raise RuntimeError("PAIRING_SECRET_KEY is missing from the .env file")
LOGIN_RATE_LIMIT_SECRET_KEY = os.getenv(
    "LOGIN_RATE_LIMIT_SECRET_KEY"
)

if not LOGIN_RATE_LIMIT_SECRET_KEY:
    raise RuntimeError(
        "LOGIN_RATE_LIMIT_SECRET_KEY is missing from the .env file"
    )
# Minimum security validation for application secrets
MIN_SECRET_LENGTH = 32

for secret_name, secret_value in [
    ("JWT_SECRET_KEY", JWT_SECRET_KEY),
    ("PAIRING_SECRET_KEY", PAIRING_SECRET_KEY),
    ("LOGIN_RATE_LIMIT_SECRET_KEY", LOGIN_RATE_LIMIT_SECRET_KEY)
]:
    if len(secret_value) < MIN_SECRET_LENGTH:
        raise RuntimeError(
            f"{secret_name} must be at least "
            f"{MIN_SECRET_LENGTH} characters long"
        )

JWT_ALGORITHM = "HS256"
ACCESS_TOKEN_EXPIRE_MINUTES = 30
PAIRING_CODE_EXPIRE_MINUTES = 10

# Email / SMTP Configuration
SMTP_HOST = os.getenv("SMTP_HOST", "smtp.gmail.com")
SMTP_PORT = int(os.getenv("SMTP_PORT", "587"))

SMTP_USERNAME = os.getenv("SMTP_USERNAME")
SMTP_APP_PASSWORD = os.getenv("SMTP_APP_PASSWORD")
SMTP_FROM_EMAIL = os.getenv("SMTP_FROM_EMAIL")

PASSWORD_RESET_BASE_URL = os.getenv("PASSWORD_RESET_BASE_URL")

# Gemini AI Configuration
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY")
GEMINI_MODEL = "gemini-3.5-flash-lite"