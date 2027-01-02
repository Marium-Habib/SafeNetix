
import os

from dotenv import load_dotenv
from sqlalchemy import create_engine
from sqlalchemy.orm import declarative_base, sessionmaker
from sqlalchemy.engine import URL

# Project ki root directory mein mojood .env file load karna
load_dotenv()

# Database credentials environment variables se lena
DATABASE_URL = URL.create(
    drivername="mysql+pymysql",
    username=os.getenv("DB_USER"),
    password=os.getenv("DB_PASSWORD"),
    host=os.getenv("DB_HOST"),
    port=int(os.getenv("DB_PORT", "3307")),
    database=os.getenv("DB_NAME"),
)

# MySQL database ke sath connection establish karna
engine = create_engine(
    DATABASE_URL,
    pool_pre_ping=True,
    pool_recycle=1800,
)

# Database sessions manage karna
SessionLocal = sessionmaker(
    autocommit=False,
    autoflush=False,
    bind=engine,
)

# Database tables ke models ki base class
Base = declarative_base()


# Har API request ke liye database session provide karna
def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
