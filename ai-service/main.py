
import json
import re
import numpy as np
from fastapi import FastAPI
from pydantic import BaseModel
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

app = FastAPI(title="PetShop AI Care Advisor")

with open("veri_seti.json", "r", encoding="utf-8") as file:
    data = json.load(file)

def metin_temizle(metin):
    metin = metin.lower().strip()
    # Noktalama işaretlerini kaldır
    metin = re.sub(r'[^\w\s]', '', metin)
    return metin

patterns = []
pattern_tags = []
intent_map = {}

for intent in data["intents"]:
    tag = intent["tag"]
    intent_map[tag] = {
        "responses": intent.get("responses", []),
        "urun_etiketi": intent.get("urun_etiketi", None)
    }
    for pattern in intent.get("patterns", []):
        patterns.append(metin_temizle(pattern))
        pattern_tags.append(tag)

# KRİTİK DEĞİŞİKLİK: analyzer='char_wb' ve ngram_range=(3, 5)
# Kelimeleri 3-5 harflik hecelere böler. Böylece "kedim", "kedimin", "kediler" kelimelerinin
# hepsindeki "kedi" kökünü yakalar ve Türkçe eklerden etkilenmez.
vectorizer = TfidfVectorizer(analyzer='char_wb', ngram_range=(3, 5))
X_train = vectorizer.fit_transform(patterns)

print(">>> PetShop Gelişmiş Türkçe NLP Motoru Yüklendi! <<<")

class ChatRequest(BaseModel):
    mesaj: str

@app.post("/predict")
def predict_intent(request: ChatRequest):
    user_text = metin_temizle(request.mesaj)

    user_vec = vectorizer.transform([user_text])
    similarities = cosine_similarity(user_vec, X_train)[0]

    max_idx = np.argmax(similarities)
    max_score = float(similarities[max_idx])

    # Eşik değeri 0.30'a çıkardık (Alakasız eşleşmeleri önler)
    if max_score < 0.30:
        predicted_tag = "bilinmeyen"
    else:
        predicted_tag = pattern_tags[max_idx]

    intent_info = intent_map.get(predicted_tag, intent_map.get("bilinmeyen"))
    responses = intent_info["responses"]

    selected_response = np.random.choice(responses) if responses else "Size nasıl yardımcı olabileceğimi anlayamadım."

    return {
        "tag": predicted_tag,
        "cevap": selected_response,
        "urun_etiketi": intent_info["urun_etiketi"],
        "confidence": round(max_score, 2)
    }