
import logging
import os

import firebase_admin
from firebase_admin import credentials

logger = logging.getLogger(__name__)


def initialize_firebase():
    """Initialize Firebase Admin SDK once and reuse the existing app."""

    if firebase_admin._apps:
        return firebase_admin.get_app()

    firebase_credentials_path = os.getenv("GOOGLE_APPLICATION_CREDENTIALS")

    if not firebase_credentials_path:
        raise RuntimeError(
            "GOOGLE_APPLICATION_CREDENTIALS is not configured."
        )

    if not os.path.isfile(firebase_credentials_path):
        raise FileNotFoundError(
            "Firebase service account credentials file was not found."
        )

    firebase_credential = credentials.Certificate(firebase_credentials_path)

    firebase_app = firebase_admin.initialize_app(firebase_credential)

    logger.info("Firebase Admin SDK initialized successfully.")

    return firebase_app
