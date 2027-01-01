import soundfile as sf
from kokoro_onnx import Kokoro

k = Kokoro("kokoro-v1.0.onnx", "voices-v1.0.bin")
N, E, B, W = "bm_george", "bm_lewis", "am_puck", "af_nicole"
lines = [
    (N, .92, "There is a town where nobody opens their door after midnight."),
    (N, .9, "Not because of thieves... but because of what knocks."),
    (E, .95, "Noah, listen carefully. When midnight comes, lock every door."),
    (B, 1.0, "Why? What's going to happen?"),
    (E, .9, "If you hear three knocks... don't answer."),
    (B, 1.0, "What if it's someone I know?"),
    (E, .85, "Especially then."),
    (N, .92, "Noah thought the old man was just crazy. Until that night."),
    (B, .95, "Who's there?"),
    (W, .85, "Noah... sweetheart... it's Mommy."),
    (B, .85, "Mom?"),
    (N, .9, "But his mother had been dead for three years."),
    (W, .85, "Baby... open the door."),
    (B, .95, "You're not my mother..."),
    (W, .9, "Then why did you call me Mom?"),
    (B, 1.15, "Help! Somebody help me!"),
    (N, .9, "But nobody in Blackwood was brave enough to answer."),
    (B, .9, "Mister Elias... it didn't take me."),
    (E, .9, "Noah? How?"),
    (B, .75, "Because... I was the one knocking."),
]
for i, (voice, speed, text) in enumerate(lines):
    lang = "en-gb" if voice.startswith("b") else "en-us"
    audio, rate = k.create(text, voice=voice, speed=speed, lang=lang)
    sf.write(f"voice/line{i:02d}.wav", audio, rate)
