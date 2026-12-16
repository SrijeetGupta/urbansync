import io, math
from fastapi import FastAPI, UploadFile
from PIL import Image, ImageOps
from ultralytics import YOLO

app = FastAPI()
model = YOLO("best.pt")
WEIGHTS = {"small pothole": 1, "medium pothole": 2, "large pothole": 3}

@app.post("/predict")
def predict(file: UploadFile):
    img = Image.open(io.BytesIO(file.file.read()))
    img = ImageOps.exif_transpose(img).convert("RGB")
    r = model.predict(img, conf=0.25)[0]
    h, w = r.orig_shape
    load = 0
    for b in r.boxes:
        x1, y1, x2, y2 = b.xyxy[0].tolist()
        area = (x2 - x1) * (y2 - y1) / (w * h)
        load += WEIGHTS[r.names[int(b.cls)]] * float(b.conf) * area
    score = round(100 * (1 - math.exp(-3 * load)))
    level = "Low" if score < 30 else "Moderate" if score < 65 else "High"
    return {"score": score, "level": level, "count": len(r.boxes)}

# Use this in terminal ---
# cd C:\Users\satya\Downloads\pothole\ai
# .\venv\Scripts\python.exe -m uvicorn app:app --port 8000

#  To run use this link in google ------
#  http://localhost:8000/docs#/default/predict_predict_post