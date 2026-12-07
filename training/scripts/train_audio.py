import os
import sys
import glob
import json
import shutil
import subprocess
import warnings
import numpy as np
import pandas as pd
import librosa
import soundfile as sf

from sklearn.model_selection import StratifiedGroupKFold
from sklearn.utils.class_weight import compute_class_weight
from sklearn.metrics import classification_report, roc_auc_score, precision_recall_curve, f1_score

import tensorflow as tf
from tensorflow.keras import layers, models, callbacks
import kagglehub

warnings.filterwarnings("ignore")

# ==============================================================================
# 1. VERSIONING AUTOMATIQUE & CONFIGURATION (Zéro modification manuelle)
# ==============================================================================
MODEL_VERSION = os.getenv("MODEL_VERSION", "v4.0.0-local")
ARTIFACTS_DIR = os.getenv("ARTIFACTS_DIR", "artifacts")
os.makedirs(ARTIFACTS_DIR, exist_ok=True)

# Fichiers archivés avec numéro de version + fichier fixe pour Android
KERAS_VERSIONED_PATH  = os.path.join(ARTIFACTS_DIR, f"best_model_{MODEL_VERSION}.keras")
TFLITE_VERSIONED_PATH = os.path.join(ARTIFACTS_DIR, f"audio_classifier_{MODEL_VERSION}.tflite")
TFLITE_LATEST_PATH    = os.path.join(ARTIFACTS_DIR, "audio_classifier.tflite")
META_LATEST_PATH      = os.path.join(ARTIFACTS_DIR, "audio_model_meta.json")

# Seuils minimums pour autoriser le déploiement dans Android (Quality Gate)
MIN_ROC_AUC   = float(os.getenv("MIN_ROC_AUC", "0.88"))
MIN_F1_DANGER = float(os.getenv("MIN_F1_DANGER", "0.75"))

# Paramètres Audio & Entraînement
SEED = 42
np.random.seed(SEED)
tf.random.set_seed(SEED)

SR = 22050
DURATION = 3.0
TARGET_LEN = int(SR * DURATION)
N_MELS = 64
N_FFT = 2048
HOP_LENGTH = 512
BATCH_SIZE = 32
EPOCHS = int(os.getenv("EPOCHS", "35"))
LEARNING_RATE = 1e-3

print(f"🚀 Démarrage entraînement automatique | Version : {MODEL_VERSION}")

# ==============================================================================
# 2. TÉLÉCHARGEMENT DES DATASETS (Kaggle + ESC-50)
# ==============================================================================
ESC50_ROOT = os.path.join(ARTIFACTS_DIR, "ESC-50")
if not os.path.exists(ESC50_ROOT):
    subprocess.run(
        ["git", "clone", "--depth", "1", "https://github.com/karolpiczak/ESC-50.git", ESC50_ROOT],
        check=True
    )

sesa_dir = kagglehub.dataset_download("whats2000/human-screaming-detection-dataset")
viol_dir = kagglehub.dataset_download("fangfangz/audio-based-violence-detection-dataset")

def find_subfolder(base_dir, target_names):
    targets = {name.lower() for name in target_names}
    for root, dirs, _ in os.walk(base_dir):
        for d in dirs:
            if d.lower() in targets:
                return os.path.join(root, d)
    return None

screaming_path    = find_subfolder(sesa_dir, ["Screaming", "Scream"])
notscreaming_path = find_subfolder(sesa_dir, ["NotScreaming", "Not_Screaming"])
esc50_audio_path  = os.path.join(ESC50_ROOT, "audio")
esc50_meta_path   = os.path.join(ESC50_ROOT, "meta", "esc50.csv")

# ==============================================================================
# 3. PRÉPARATION DES EXTRAITS (Timestamps VSD + Sons pièges ESC-50)
# ==============================================================================
AUDIO_EXTS = ("*.wav", "*.mp3", "*.flac", "*.ogg", "*.m4a")

def list_audio_files(folder):
    files = []
    if folder and os.path.exists(folder):
        for ext in AUDIO_EXTS:
            files.extend(glob.glob(os.path.join(folder, "**", ext), recursive=True))
    return sorted(files)

records = []

# SESA (peak_rms=True sur Screaming pour cibler exactement le moment du cri)
for f in list_audio_files(screaming_path):
    records.append({"path": f, "label": 1, "source": "SESA_Screaming", "start": None, "duration": None, "peak_rms": True})
for f in list_audio_files(notscreaming_path):
    records.append({"path": f, "label": 0, "source": "SESA_NotScreaming", "start": None, "duration": None, "peak_rms": False})

# VSD (découpage précis via VSD.xlsx)
vsd_audio_dir = os.path.join(viol_dir, "audios_VSD", "audios_VSD")
vsd_xlsx = os.path.join(viol_dir, "VSD.xlsx")
vsd_files = {
    os.path.splitext(os.path.basename(f))[0].lower(): f
    for f in list_audio_files(vsd_audio_dir)
}

if os.path.exists(vsd_xlsx):
    vsd_df = pd.read_excel(vsd_xlsx)
    vsd_df["File_segment_name"] = vsd_df["File_segment_name"].ffill()
    for _, r in vsd_df.iterrows():
        seg_name = str(r["File_segment_name"]).strip().lower().replace(".wav", "")
        v_start = pd.to_numeric(r["Violence_start"], errors="coerce")
        v_end = pd.to_numeric(r["Violence_end"], errors="coerce")
        if seg_name not in vsd_files or pd.isna(v_start) or pd.isna(v_end):
            continue
        seg_len = float(v_end - v_start)
        if seg_len < 1.5:
            continue
        fpath = vsd_files[seg_name]
        if seg_len < DURATION:
            records.append({"path": fpath, "label": 1, "source": "VSD_Violence", "start": float(v_start), "duration": seg_len, "peak_rms": False})
        else:
            t = float(v_start)
            while t + DURATION <= v_end:
                records.append({"path": fpath, "label": 1, "source": "VSD_Violence", "start": t, "duration": DURATION, "peak_rms": False})
                t += DURATION

for stem, fpath in vsd_files.items():
    if stem.startswith("noviolence"):
        total_dur = sf.info(fpath).duration
        if total_dur <= DURATION:
            records.append({"path": fpath, "label": 0, "source": "VSD_NonViolence", "start": 0.0, "duration": DURATION, "peak_rms": False})
        else:
            n_slices = min(5, int(total_dur // DURATION))
            for s in np.linspace(0, total_dur - DURATION, n_slices):
                records.append({"path": fpath, "label": 0, "source": "VSD_NonViolence", "start": float(s), "duration": DURATION, "peak_rms": False})

# ESC-50 : sons calmes + sons forts/aigus "pièges" (sirènes, klaxons, verre brisé...)
categories_esc50 = [
    "laughing", "clapping", "crying_baby", "sneezing", "breathing",
    "coughing", "footsteps", "door_wood_knock", "keyboard_typing", "clock_alarm",
    "chirping_birds", "rain", "wind", "crackling_fire", "water_drops",
    "siren", "car_horn", "glass_breaking", "dog", "fireworks",
    "thunderstorm", "chainsaw", "engine"
]
esc_df = pd.read_csv(esc50_meta_path)
esc_df = esc_df[esc_df["category"].isin(categories_esc50)]
for fname in esc_df["filename"]:
    full_path = os.path.join(esc50_audio_path, fname)
    if os.path.exists(full_path):
        records.append({"path": full_path, "label": 0, "source": "ESC50", "start": None, "duration": None, "peak_rms": False})

df = pd.DataFrame(records).drop_duplicates(subset=["path", "start"]).reset_index(drop=True)
print(f"📊 Extraits indexés : {len(df)} (NORMAL={(df['label']==0).sum()}, DANGER={(df['label']==1).sum()})")

# ==============================================================================
# 4. EXTRACTION MEL-SPECTROGRAMMES (Pic RMS sur Screaming)
# ==============================================================================
def extract_mel(file_path, start=None, duration=None, peak_rms=False):
    try:
        if start is not None and not pd.isna(start):
            dur = float(duration) if (duration is not None and not pd.isna(duration)) else DURATION
            y, _ = librosa.load(file_path, sr=SR, mono=True, offset=float(start), duration=dur)
        else:
            y, _ = librosa.load(file_path, sr=SR, mono=True)
        if len(y) == 0:
            return None

        if len(y) < TARGET_LEN:
            y = np.pad(y, (0, TARGET_LEN - len(y)), mode="constant")
        elif peak_rms and len(y) > TARGET_LEN:
            cumsum = np.cumsum(np.insert(y ** 2, 0, 0.0))
            energies = cumsum[TARGET_LEN:] - cumsum[:-TARGET_LEN]
            start_idx = int(np.argmax(energies))
            y = y[start_idx : start_idx + TARGET_LEN]
        else:
            start_idx = (len(y) - TARGET_LEN) // 2
            y = y[start_idx : start_idx + TARGET_LEN]

        mel = librosa.feature.melspectrogram(y=y, sr=SR, n_mels=N_MELS, n_fft=N_FFT, hop_length=HOP_LENGTH)
        mel_db = librosa.power_to_db(mel, ref=np.max, top_db=80.0)
        return np.clip((mel_db + 80.0) / 80.0, 0.0, 1.0).astype(np.float32)
    except Exception:
        return None

X_list, y_list, groups_list = [], [], []
for _, row in df.iterrows():
    spec = extract_mel(row["path"], row["start"], row["duration"], row["peak_rms"])
    if spec is not None:
        X_list.append(spec)
        y_list.append(row["label"])
        groups_list.append(row["path"])

X = np.array(X_list, dtype=np.float32)[..., np.newaxis]
y = np.array(y_list, dtype=np.int32)
groups = np.array(groups_list)

# ==============================================================================
# 5. SPLIT SANS FUITE DE DONNÉES (StratifiedGroupKFold par fichier source)
# ==============================================================================
sgkf = StratifiedGroupKFold(n_splits=5, shuffle=True, random_state=SEED)
folds = list(sgkf.split(X, y, groups))
train_idx = np.concatenate([folds[0][0], folds[1][0]])
train_idx = np.setdiff1d(np.arange(len(X)), np.concatenate([folds[0][1], folds[1][1]]))
val_idx   = folds[0][1]
test_idx  = folds[1][1]

X_train, y_train = X[train_idx], y[train_idx]
X_val, y_val     = X[val_idx], y[val_idx]
X_test, y_test   = X[test_idx], y[test_idx]

weights = compute_class_weight("balanced", classes=np.unique(y_train), y=y_train)
class_weights = {0: float(weights[0]), 1: float(weights[1])}

# Data Augmentation (bruit léger + SpecAugment uniquement sur Train)
def augment_spec(spec, label):
    # Bruit gaussien léger
    noise = tf.random.normal(shape=tf.shape(spec), mean=0.0, stddev=0.015)
    spec = tf.clip_by_value(spec + noise, 0.0, 1.0)
    # Masquage fréquentiel (SpecAugment)
    if tf.random.uniform(()) < 0.5:
        f_mask = tf.random.uniform((), 2, 8, dtype=tf.int32)
        f0 = tf.random.uniform((), 0, N_MELS - f_mask, dtype=tf.int32)
        mask = tf.concat([
            tf.ones((f0, tf.shape(spec)[1], 1)),
            tf.zeros((f_mask, tf.shape(spec)[1], 1)),
            tf.ones((N_MELS - f0 - f_mask, tf.shape(spec)[1], 1))
        ], axis=0)
        spec = spec * mask
    return spec, label

train_ds = (
    tf.data.Dataset.from_tensor_slices((X_train, y_train))
    .shuffle(len(X_train), seed=SEED)
    .map(augment_spec, num_parallel_calls=tf.data.AUTOTUNE)
    .batch(BATCH_SIZE)
    .prefetch(tf.data.AUTOTUNE)
)

# ==============================================================================
# 6. MODÈLE CNN & ENTRAÎNEMENT
# ==============================================================================
def build_cnn(input_shape):
    inputs = layers.Input(shape=input_shape)
    x = inputs
    for filters, drop in [(32, 0.2), (64, 0.25), (128, 0.3)]:
        x = layers.Conv2D(filters, (3, 3), padding="same", use_bias=False)(x)
        x = layers.BatchNormalization()(x)
        x = layers.ReLU()(x)
        x = layers.MaxPooling2D((2, 2))(x)
        x = layers.Dropout(drop)(x)

    x = layers.Conv2D(256, (3, 3), padding="same", use_bias=False)(x)
    x = layers.BatchNormalization()(x)
    x = layers.ReLU()(x)
    x = layers.GlobalAveragePooling2D()(x)
    x = layers.Dense(64, activation="relu")(x)
    x = layers.Dropout(0.4)(x)
    outputs = layers.Dense(1, activation="sigmoid")(x)

    model = models.Model(inputs, outputs, name=f"Audio_Danger_CNN_{MODEL_VERSION}")
    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=LEARNING_RATE),
        loss="binary_crossentropy",
        metrics=["accuracy", tf.keras.metrics.AUC(name="auc")]
    )
    return model

model = build_cnn(X_train.shape[1:])
cb_list = [
    callbacks.ModelCheckpoint(KERAS_VERSIONED_PATH, monitor="val_auc", mode="max", save_best_only=True, verbose=1),
    callbacks.ReduceLROnPlateau(monitor="val_loss", factor=0.5, patience=4, min_lr=1e-6, verbose=1),
    callbacks.EarlyStopping(monitor="val_loss", patience=8, restore_best_weights=True, verbose=1),
]

model.fit(
    train_ds,
    validation_data=(X_val, y_val),
    epochs=EPOCHS,
    class_weight=class_weights,
    callbacks=cb_list,
    verbose=2
)

# ==============================================================================
# 7. CALIBRATION DU SEUIL, ÉVALUATION & QUALITY GATE
# ==============================================================================
best_model = tf.keras.models.load_model(KERAS_VERSIONED_PATH)

val_probs = best_model.predict(X_val, verbose=0).ravel()
prec, rec, thresh = precision_recall_curve(y_val, val_probs)
f1s = 2 * (prec[:-1] * rec[:-1]) / (prec[:-1] + rec[:-1] + 1e-8)
best_threshold = float(thresh[np.argmax(f1s)])

test_probs = best_model.predict(X_test, verbose=0).ravel()
test_preds = (test_probs >= best_threshold).astype(int)

roc_auc = float(roc_auc_score(y_test, test_probs))
f1_danger = float(f1_score(y_test, test_preds, pos_label=1))

print("\n=== RÉSULTATS FINAUX (TEST SANS FUITE DE DONNÉES) ===")
print(classification_report(y_test, test_preds, target_names=["NORMAL (0)", "DANGER (1)"]))
print(f"ROC-AUC Test : {roc_auc:.4f} (min requis : {MIN_ROC_AUC})")
print(f"F1 Danger    : {f1_danger:.4f} (min requis : {MIN_F1_DANGER})")
print(f"Seuil optimal: {best_threshold:.3f}")

if roc_auc < MIN_ROC_AUC or f1_danger < MIN_F1_DANGER:
    print("❌ QUALITY GATE ÉCHOUÉ : Le modèle n'atteint pas les performances minimales. Déploiement bloqué.")
    sys.exit(1)

# ==============================================================================
# 8. EXPORT TFLITE & MÉTADONNÉES POUR ANDROID KOTLIN
# ==============================================================================
converter = tf.lite.TFLiteConverter.from_keras_model(best_model)
converter.optimizations = [tf.lite.Optimize.DEFAULT]
tflite_bytes = converter.convert()

with open(TFLITE_VERSIONED_PATH, "wb") as f:
    f.write(tflite_bytes)
shutil.copyfile(TFLITE_VERSIONED_PATH, TFLITE_LATEST_PATH)

metadata = {
    "version": MODEL_VERSION,
    "threshold": round(best_threshold, 4),
    "sample_rate": SR,
    "duration_sec": DURATION,
    "n_mels": N_MELS,
    "n_fft": N_FFT,
    "hop_length": HOP_LENGTH,
    "metrics": {
        "roc_auc": round(roc_auc, 4),
        "f1_danger": round(f1_danger, 4)
    }
}
with open(META_LATEST_PATH, "w", encoding="utf-8") as f:
    json.dump(metadata, f, indent=2)

# Nettoyer le dossier ESC-50 cloné pour ne pas alourdir les artefacts GitLab
shutil.rmtree(ESC50_ROOT, ignore_errors=True)
print(f"✅ Succès ! Modèle {MODEL_VERSION} prêt pour Android ({len(tflite_bytes)/1024:.1f} KB).")