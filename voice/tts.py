import soundfile as sf
from kokoro_onnx import Kokoro

k = Kokoro("kokoro-v1.0.onnx", "voices-v1.0.bin")
lines = [
    ("It was a quiet day in town.", "am_michael", 1.0),
    ("Then the sky started spinning.", "am_michael", 1.0),
    ("Bobo had a plan. A very bad plan.", "am_michael", 1.0),
    ("But something was inside the storm.", "am_michael", 0.95),
    ("And it was awake.", "am_michael", 0.9),
    ("It's following us!", "am_puck", 1.15),
]
for i, (text, voice, speed) in enumerate(lines):
    audio, rate = k.create(text, voice=voice, speed=speed, lang="en-us")
    sf.write(f"voice/line{i}.wav", audio, rate)
