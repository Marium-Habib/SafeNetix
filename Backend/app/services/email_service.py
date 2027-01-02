
import smtplib
from email.message import EmailMessage

from app.config import (
    SMTP_HOST,
    SMTP_PORT,
    SMTP_USERNAME,
    SMTP_APP_PASSWORD,
    SMTP_FROM_EMAIL,
)


def send_email(to_email: str, subject: str, body: str) -> None:
    if not all([
        SMTP_HOST,
        SMTP_PORT,
        SMTP_USERNAME,
        SMTP_APP_PASSWORD,
        SMTP_FROM_EMAIL,
    ]):
        raise RuntimeError("Email service is not configured.")

    message = EmailMessage()
    message["Subject"] = subject
    message["From"] = SMTP_FROM_EMAIL
    message["To"] = to_email
    message.set_content(body)

    try:
        with smtplib.SMTP(
            SMTP_HOST,
            SMTP_PORT,
            timeout=20,
        ) as server:
            server.ehlo()
            server.starttls()
            server.ehlo()
            server.login(SMTP_USERNAME, SMTP_APP_PASSWORD)
            server.send_message(message)

    except (smtplib.SMTPException, OSError) as exc:
        raise RuntimeError("Unable to send email.") from exc
