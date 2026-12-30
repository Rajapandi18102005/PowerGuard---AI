
from typing import List
from io import BytesIO
from pathlib import Path

import numpy as np
import fitz
import pytesseract

from PIL import Image, UnidentifiedImageError
from fastapi import FastAPI, UploadFile, File, HTTPException
from pydantic import BaseModel, Field
from sklearn.ensemble import IsolationForest, RandomForestRegressor


app = FastAPI(title="PowerGuard AI Service", version="1.1.0")

# --------------------------------------------------
# TIMETABLE DOCUMENT CONFIGURATION
# --------------------------------------------------

pytesseract.pytesseract.tesseract_cmd = (
    r"C:\Program Files\Tesseract-OCR\tesseract.exe"
)

MAX_FILE_SIZE = 10 * 1024 * 1024
MAX_PDF_PAGES = 15
MAX_IMAGE_PIXELS = 25_000_000

Image.MAX_IMAGE_PIXELS = MAX_IMAGE_PIXELS

ALLOWED_IMAGE_EXTENSIONS = {
    ".jpg", ".jpeg", ".png", ".webp",
    ".bmp", ".tif", ".tiff"
}

IMAGE_FORMATS = {
    ".jpg": "JPEG",
    ".jpeg": "JPEG",
    ".png": "PNG",
    ".webp": "WEBP",
    ".bmp": "BMP",
    ".tif": "TIFF",
    ".tiff": "TIFF"
}


# --------------------------------------------------
# EXISTING REQUEST MODELS
# --------------------------------------------------

class AnomalyRequest(BaseModel):
    values: List[float] = Field(min_length=1)
    currentPowerW: float = Field(ge=0)
    expectedPowerW: float = Field(gt=0)
    isWithinOperatingHours: bool = True


class ForecastRequest(BaseModel):
    values: List[float] = Field(min_length=1)
    intervalMinutes: int = Field(default=15, ge=1, le=1440)
    steps: int = Field(default=4, ge=1, le=24)


# --------------------------------------------------
# EXISTING HEALTH ENDPOINT
# --------------------------------------------------

@app.get("/health")
def health():
    return {"status": "UP", "service": "PowerGuard AI"}


# --------------------------------------------------
# EXISTING ANOMALY DETECTION
# --------------------------------------------------

@app.post("/anomaly")
def detect_anomaly(request: AnomalyRequest):
    values = np.asarray(request.values, dtype=float)
    current = float(request.currentPowerW)
    expected = float(request.expectedPowerW)

    limit_multiplier = 1.5 if request.isWithinOperatingHours else 0.25
    baseline_flag = current > expected * limit_multiplier
    isolation_flag = False
    anomaly_score = 0.0
    method = "Expected-baseline check"

    if len(values) >= 12:
        model = IsolationForest(contamination=0.08, random_state=42)
        model.fit(values.reshape(-1, 1))
        isolation_flag = model.predict(np.array([[current]]))[0] == -1
        anomaly_score = float(
            -model.score_samples(np.array([[current]]))[0]
        )
        method = "Isolation Forest + expected baseline"

    is_anomaly = bool(baseline_flag or isolation_flag)

    if baseline_flag and request.isWithinOperatingHours:
        reason = (
            f"Latest usage ({current:.0f} W) is more than 50% "
            f"above the expected in-hours baseline ({expected:.0f} W)."
        )
    elif baseline_flag:
        reason = (
            f"The lab is outside its scheduled hours, but usage "
            f"({current:.0f} W) is above the standby limit "
            f"({expected * 0.25:.0f} W)."
        )
    elif isolation_flag:
        reason = (
            "The latest reading is unusual compared with "
            "this laboratory's recent history."
        )
    else:
        reason = (
            "The latest reading is within the expected range "
            "of this prototype baseline."
        )

    return {
        "isAnomaly": is_anomaly,
        "currentPowerW": round(current, 2),
        "expectedPowerW": round(expected, 2),
        "anomalyScore": round(anomaly_score, 4),
        "method": method,
        "reason": reason,
        "recommendation": (
            "Check whether lights, computers or air-conditioning "
            "are operating unnecessarily."
            if is_anomaly else
            "Continue monitoring and compare with the laboratory timetable."
        ),
        "historyCount": int(len(values))
    }


# --------------------------------------------------
# EXISTING ENERGY FORECAST
# --------------------------------------------------

@app.post("/forecast")
def forecast(request: ForecastRequest):
    values = np.asarray(request.values, dtype=float)
    values = np.maximum(values, 0)

    window = 3
    method = "Random Forest regression"

    if len(values) >= 8:
        features, targets = [], []

        for index in range(window, len(values)):
            features.append(values[index-window:index])
            targets.append(values[index])

        model = RandomForestRegressor(
            n_estimators=100,
            random_state=42,
            min_samples_leaf=1
        )

        model.fit(np.asarray(features), np.asarray(targets))

        sequence = list(values[-window:])
        predictions = []

        for _ in range(request.steps):
            next_value = float(
                max(
                    0,
                    model.predict(
                        np.asarray([sequence[-window:]])
                    )[0]
                )
            )
            predictions.append(next_value)
            sequence.append(next_value)

    else:
        method = (
            "Historical-average fallback "
            "(collect at least 8 readings for Random Forest)"
        )
        average = float(np.mean(values))
        predictions = [average] * request.steps

    interval_hours = request.intervalMinutes / 60.0

    forecast_rows = [
        {
            "step": index + 1,
            "predictedPowerW": round(float(power), 2),
            "predictedEnergyKwh": round(
                float(power) / 1000.0 * interval_hours, 4
            )
        }
        for index, power in enumerate(predictions)
    ]

    total_kwh = sum(
        row["predictedEnergyKwh"] for row in forecast_rows
    )

    return {
        "method": method,
        "intervalMinutes": request.intervalMinutes,
        "steps": forecast_rows,
        "nextHourEnergyKwh": round(total_kwh, 4),
        "note": (
            "Prototype estimate based on recent simulated or "
            "manually entered readings; validate with real meter "
            "data before operational use."
        )
    }


# --------------------------------------------------
# NEW: PDF AND IMAGE TEXT EXTRACTION
# --------------------------------------------------

@app.post("/timetable/extract")
async def extract_timetable(file: UploadFile = File(...)):

    filename = Path(file.filename or "").name
    extension = Path(filename).suffix.lower()

    if not filename:
        raise HTTPException(
            status_code=400,
            detail="A valid filename is required."
        )

    if extension != ".pdf" and extension not in ALLOWED_IMAGE_EXTENSIONS:
        raise HTTPException(
            status_code=415,
            detail="Unsupported file. Upload a PDF or supported image."
        )

    file_bytes = await file.read(MAX_FILE_SIZE + 1)

    if not file_bytes:
        raise HTTPException(
            status_code=400,
            detail="The uploaded file is empty."
        )

    if len(file_bytes) > MAX_FILE_SIZE:
        raise HTTPException(
            status_code=413,
            detail="File size exceeds the 10 MB limit."
        )

    extracted_text = ""
    extraction_method = ""
    page_count = 1

    # ----------------------------------------------
    # PDF EXTRACTION
    # ----------------------------------------------

    if extension == ".pdf":

        if not file_bytes.startswith(b"%PDF-"):
            raise HTTPException(
                status_code=415,
                detail="The uploaded file is not a valid PDF."
            )

        try:
            document = fitz.open(
                stream=file_bytes,
                filetype="pdf"
            )

            if document.is_encrypted:
                document.close()
                raise HTTPException(
                    status_code=422,
                    detail="Password-protected PDFs are not supported."
                )

            page_count = len(document)

            if page_count == 0 or page_count > MAX_PDF_PAGES:
                document.close()
                raise HTTPException(
                    status_code=422,
                    detail="PDF must contain between 1 and 15 pages."
                )

            extracted_pages = []
            used_ocr = False

            for page in document:

                page_text = page.get_text("text").strip()

                # Use OCR for scanned pages or pages with
                # very little embedded text.
                if len(page_text) < 30:
                    pixmap = page.get_pixmap(
                        matrix=fitz.Matrix(2, 2),
                        alpha=False
                    )

                    image = Image.open(
                        BytesIO(pixmap.tobytes("png"))
                    )

                    ocr_text = pytesseract.image_to_string(
                        image,
                        lang="eng",
                        timeout=30
                    ).strip()

                    if ocr_text:
                        page_text = ocr_text

                    used_ocr = True

                extracted_pages.append(page_text)

            document.close()

            extracted_text = "\n\n".join(extracted_pages)

            extraction_method = (
                "PDF text extraction + OCR"
                if used_ocr else
                "PDF text extraction"
            )

        except HTTPException:
            raise

        except Exception as error:
            raise HTTPException(
                status_code=422,
                detail=f"Unable to process PDF: {str(error)[:200]}"
            )

    # ----------------------------------------------
    # IMAGE EXTRACTION
    # ----------------------------------------------

    else:

        try:
            image = Image.open(BytesIO(file_bytes))

            expected_format = IMAGE_FORMATS[extension]

            if image.format != expected_format:
                raise HTTPException(
                    status_code=415,
                    detail="File extension does not match image format."
                )

            image.verify()

            image = Image.open(BytesIO(file_bytes))

            if image.width * image.height > MAX_IMAGE_PIXELS:
                raise HTTPException(
                    status_code=413,
                    detail="Image dimensions exceed the allowed limit."
                )

            image.load()

            image = image.convert("RGB")

            extracted_text = pytesseract.image_to_string(
                image,
                lang="eng",
                timeout=30
            ).strip()

            extraction_method = "Tesseract OCR"

        except HTTPException:
            raise

        except Exception as error:
            raise HTTPException(
                status_code=422,
                detail=f"Unable to process image: {str(error)[:200]}"
            )

    if not extracted_text.strip():
        raise HTTPException(
            status_code=422,
            detail=(
                "No readable text was found. "
                "Try uploading a clearer timetable."
            )
        )

    return {
        "success": True,
        "filename": filename,
        "fileType": extension,
        "pageCount": page_count,
        "extractionMethod": extraction_method,
        "characterCount": len(extracted_text),
        "extractedText": extracted_text,
        "message": (
            "Document text extracted successfully. "
            "Review the extracted content before saving timetable entries."
        )
    }
