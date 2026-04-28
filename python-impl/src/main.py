"""FastAPI application for QR code decoder service."""

import os
import sys
import logging
from pathlib import Path
from contextlib import asynccontextmanager

# Add src to path for direct execution
sys.path.insert(0, str(Path(__file__).parent.parent))

from fastapi import FastAPI
from fastapi.staticfiles import StaticFiles
from fastapi.templating import Jinja2Templates

from src.routes import router
from src.native import load_library

# Configure logging
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s - %(name)s - %(levelname)s - %(message)s",
)
logger = logging.getLogger(__name__)

# Setup templates
BASE_DIR = Path(__file__).resolve().parent
templates = Jinja2Templates(directory=BASE_DIR / "templates")


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Load native library on startup."""
    try:
        load_library()
        logger.info("Native library loaded successfully")
    except Exception as e:
        logger.warning(f"Could not load native library: {e}")
    yield


# Create FastAPI app
app = FastAPI(
    title="一卡通二维码解码服务",
    description="基于 FastAPI + CFFI 的跨平台解码服务",
    version="1.0.0",
    lifespan=lifespan,
)

# Store templates in app state for access from routes
app.state.templates = templates

# Mount static files if needed
static_dir = BASE_DIR / "static"
if static_dir.exists():
    app.mount("/static", StaticFiles(directory=str(static_dir)), name="static")

# Include routes
app.include_router(router)


def main():
    """Run the application using uvicorn."""
    import uvicorn

    port = int(os.getenv("SERVER_PORT", "8080"))
    host = os.getenv("SERVER_HOST", "0.0.0.0")

    uvicorn.run(app, host=host, port=port)


if __name__ == "__main__":
    main()