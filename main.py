from fastapi import FastAPI, UploadFile, File, Request
from fastapi.responses import HTMLResponse, JSONResponse
from fastapi.staticfiles import StaticFiles
from fastapi.templating import Jinja2Templates
import os
import io
import numpy as np
from PIL import Image

# Initialize App
app = FastAPI(title="Waste Classification API")

# Ensure templates directory exists
os.makedirs("templates", exist_ok=True)
templates = Jinja2Templates(directory="templates")

# Try to load the model. It might not exist yet if the user hasn't trained it.
MODEL_PATH = "model.h5"
try:
    import tensorflow as tf
    from tensorflow.keras.applications import VGG16
    from tensorflow.keras.models import Sequential
    from tensorflow.keras.layers import Dense, Flatten, Dropout, BatchNormalization, Activation

    # Reconstruct the VGG16-based architecture to avoid Keras 3 'Flatten' bug and architecture mismatch
    vgg = VGG16(input_shape=(224, 224, 3), weights=None, include_top=False)
    model = Sequential()
    model.add(vgg)
    model.add(Dropout(0.2))
    model.add(Flatten())
    model.add(BatchNormalization())
    model.add(Dense(512, kernel_initializer='he_uniform'))
    model.add(BatchNormalization())
    model.add(Activation('relu'))
    model.add(Dropout(0.2))
    model.add(Dense(512, kernel_initializer='he_uniform'))
    model.add(BatchNormalization())
    model.add(Activation('relu'))
    model.add(Dropout(0.2))
    model.add(Dense(1, activation='sigmoid'))
    model.load_weights(MODEL_PATH)
    MODEL_LOADED = True
    print("Model loaded successfully!")
except Exception as e:
    model = None
    MODEL_LOADED = False
    print(f"Warning: Could not load model '{MODEL_PATH}'. Please run train_model.py first. Error: {e}")

def preprocess_image(image_bytes):
    """Preprocess image for ResNet50 input"""
    image = Image.open(io.BytesIO(image_bytes)).convert('RGB')
    image = image.resize((224, 224))
    
    # Convert to array and normalize
    img_array = np.array(image) / 255.0
    
    # Expand dimensions to match model input shape: (1, 224, 224, 3)
    img_array = np.expand_dims(img_array, axis=0)
    return img_array

@app.get("/", response_class=HTMLResponse)
async def serve_ui(request: Request):
    """Serve the main UI"""
    return templates.TemplateResponse(request=request, name="index.html", context={"model_loaded": MODEL_LOADED})

@app.post("/predict")
async def predict_waste(file: UploadFile = File(...)):
    if not MODEL_LOADED:
        return JSONResponse(status_code=503, content={"error": "Model not loaded. Please run train_model.py first."})

    try:
        # Read the file contents
        image_bytes = await file.read()
        
        # Preprocess the image
        processed_image = preprocess_image(image_bytes)
        
        # Make prediction
        prediction = model.predict(processed_image)
        output_float = float(prediction[0][0])
        
        # Interpret
        if output_float > 0.5:
            category = "Recycle waste"
            confidence = (output_float) * 100
        else:
            category = "Organic waste"
            confidence = (1 - output_float) * 100
            
        return {
            "prediction": category,
            "confidence": round(confidence, 2),
            "filename": file.filename
        }
        
    except Exception as e:
        return JSONResponse(status_code=500, content={"error": str(e)})

# Start block if run directly
if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="127.0.0.1", port=8000, reload=True)
