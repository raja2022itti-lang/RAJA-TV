"""Picture filters for the player, on 32-bit BGRX frames held in numpy arrays (h, w, 4).

- clean(): the pixel cleaner. Blends the frame with a softened copy so blocky compression edges melt away;
  the softened copy is made by the caller with Qt's fast smooth scaling (see main.VideoView).
- enhance(): smart colour enhancement. Reads each frame (brightness, contrast, how colourful it is) and
  corrects it adaptively: stretches dull contrast, lifts dark scenes and adds colour only where it is lacking.
  It is an adaptive image-analysis algorithm, not a trained neural network.
"""
import numpy as np

LEVELS = {1: 0.45, 2: 0.65, 3: 0.85}  # how much of the softened copy is blended in


def clean(frame, soft, level):
    a = LEVELS.get(level, 0)
    if not a: return frame
    out = frame.astype(np.uint16) * int(256 * (1 - a)) + soft.astype(np.uint16) * int(256 * a)
    return (out >> 8).astype(np.uint8)


class Enhancer:
    """Keeps its corrections smooth from frame to frame, so the picture never flickers."""

    def __init__(self):
        self.lo = self.hi = self.gamma = self.sat = None; self.count = 0

    def plan(self, frame):
        s = frame[::8, ::8, :3].astype(np.int32)
        luma = (s[..., 2] * 77 + s[..., 1] * 150 + s[..., 0] * 29) >> 8
        lo, hi = np.percentile(luma, (1, 99))
        lo, hi = min(lo, 40.0), max(hi, 200.0)  # never crush shadows or highlights hard
        mean = float(luma.mean())
        gamma = 0.82 if mean < 70 else 0.92 if mean < 100 else 1.0
        chroma = float(np.abs(s - luma[..., None]).mean())
        sat = 1.30 if chroma < 18 else 1.18 if chroma < 30 else 1.06
        def ease(old, new): return new if old is None else old + (new - old) * 0.15
        self.lo, self.hi = ease(self.lo, lo), ease(self.hi, hi)
        self.gamma, self.sat = ease(self.gamma, gamma), ease(self.sat, sat)

    def apply(self, frame):
        if self.count % 6 == 0: self.plan(frame)  # the picture's mood changes slowly; read it every 6th frame
        self.count += 1
        x = np.arange(256, dtype=np.float32)
        y = np.clip((x - self.lo) / max(1.0, self.hi - self.lo), 0, 1) ** self.gamma * 255
        lut = (x * 0.35 + y * 0.65).astype(np.uint8)  # keep part of the original: natural, not cartoonish
        rgb = lut[frame[..., :3]].astype(np.int16)
        gray = (rgb[..., 2] * 77 + rgb[..., 1] * 150 + rgb[..., 0] * 29) >> 8
        k = int(self.sat * 256)
        rgb = gray[..., None] + (((rgb - gray[..., None]) * k) >> 8)
        out = frame.copy()
        out[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)
        return out
