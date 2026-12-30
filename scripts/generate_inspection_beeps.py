import math
import struct
import wave
from pathlib import Path

SAMPLE_RATE = 44_100
AMPLITUDE = 0.35
FADE_SAMPLES = round(SAMPLE_RATE * 0.010)
OUTPUT = Path(__file__).resolve().parents[1] / "app/src/main/res/raw"


def tone(frequency, milliseconds):
    count = round(SAMPLE_RATE * milliseconds / 1000)
    return [round(32767 * AMPLITUDE * math.sin(2 * math.pi * frequency * index / SAMPLE_RATE)
                  * min(1, index / FADE_SAMPLES, (count - 1 - index) / FADE_SAMPLES))
            for index in range(count)]


def save(name, samples):
    OUTPUT.mkdir(parents=True, exist_ok=True)
    with wave.open(str(OUTPUT / name), "wb") as output:
        output.setnchannels(1)
        output.setsampwidth(2)
        output.setframerate(SAMPLE_RATE)
        output.writeframes(struct.pack("<" + "h" * len(samples), *samples))


if __name__ == "__main__":
    save("inspection_eight.wav", tone(880, 120))
    pulse = tone(1320, 100)
    save("inspection_twelve.wav", pulse + [0] * round(SAMPLE_RATE * 0.090) + pulse)
