# Sharpens the RAJA OS design backgrounds: each one is shrunk back to the size it was drawn at, enlarged x4 with
# Real-ESRGAN (x4plus), then fitted to 1920x1080. Usage: python upscale.py <drawable dir> <out dir> <part> <parts>
import sys, os, glob, math
import numpy as np, torch, torch.nn as nn, torch.nn.functional as F
from PIL import Image

class RDB(nn.Module):
    def __init__(s, nf=64, gc=32):
        super().__init__()
        s.conv1 = nn.Conv2d(nf, gc, 3, 1, 1); s.conv2 = nn.Conv2d(nf + gc, gc, 3, 1, 1)
        s.conv3 = nn.Conv2d(nf + 2 * gc, gc, 3, 1, 1); s.conv4 = nn.Conv2d(nf + 3 * gc, gc, 3, 1, 1)
        s.conv5 = nn.Conv2d(nf + 4 * gc, nf, 3, 1, 1); s.lrelu = nn.LeakyReLU(0.2, True)
    def forward(s, x):
        x1 = s.lrelu(s.conv1(x)); x2 = s.lrelu(s.conv2(torch.cat((x, x1), 1)))
        x3 = s.lrelu(s.conv3(torch.cat((x, x1, x2), 1))); x4 = s.lrelu(s.conv4(torch.cat((x, x1, x2, x3), 1)))
        return s.conv5(torch.cat((x, x1, x2, x3, x4), 1)) * 0.2 + x

class RRDB(nn.Module):
    def __init__(s, nf=64, gc=32):
        super().__init__(); s.rdb1 = RDB(nf, gc); s.rdb2 = RDB(nf, gc); s.rdb3 = RDB(nf, gc)
    def forward(s, x): return s.rdb3(s.rdb2(s.rdb1(x))) * 0.2 + x

class RRDBNet(nn.Module):
    def __init__(s, nb=23, nf=64, gc=32):
        super().__init__()
        s.conv_first = nn.Conv2d(3, nf, 3, 1, 1); s.body = nn.Sequential(*[RRDB(nf, gc) for _ in range(nb)])
        s.conv_body = nn.Conv2d(nf, nf, 3, 1, 1); s.conv_up1 = nn.Conv2d(nf, nf, 3, 1, 1); s.conv_up2 = nn.Conv2d(nf, nf, 3, 1, 1)
        s.conv_hr = nn.Conv2d(nf, nf, 3, 1, 1); s.conv_last = nn.Conv2d(nf, 3, 3, 1, 1); s.lrelu = nn.LeakyReLU(0.2, True)
    def forward(s, x):
        f = s.conv_first(x); f = f + s.conv_body(s.body(f))
        f = s.lrelu(s.conv_up1(F.interpolate(f, scale_factor=2, mode="nearest")))
        f = s.lrelu(s.conv_up2(F.interpolate(f, scale_factor=2, mode="nearest")))
        return s.conv_last(s.lrelu(s.conv_hr(f)))

# the width each design was drawn at (its source picture), so nothing is enlarged twice
NATIVE = {}
for k in "scarf newspaper evening archive morning film tactics tickets trophy scoreboard tunnel locker parade hada sukoon".split(): NATIVE[k] = 1672
for k in "t10 t11 t12 t13 t14 t15 t16 t17 t18".split(): NATIVE[k] = 1024
REGIONAL = 768

def run(net, img, tile=256, pad=12):
    x = torch.from_numpy(np.asarray(img, dtype=np.float32) / 255.).permute(2, 0, 1)[None]
    _, _, h, w = x.shape; out = torch.zeros(1, 3, h * 4, w * 4)
    for ty in range(0, h, tile):
        for tx in range(0, w, tile):
            y0, x0 = max(ty - pad, 0), max(tx - pad, 0); y1, x1 = min(ty + tile + pad, h), min(tx + tile + pad, w)
            with torch.no_grad(): o = net(x[:, :, y0:y1, x0:x1])
            oy, ox = (ty - y0) * 4, (tx - x0) * 4; th, tw = (min(ty + tile, h) - ty) * 4, (min(tx + tile, w) - tx) * 4
            out[:, :, ty * 4:ty * 4 + th, tx * 4:tx * 4 + tw] = o[:, :, oy:oy + th, ox:ox + tw]
    return Image.fromarray((out[0].permute(1, 2, 0).clamp(0, 1).numpy() * 255).round().astype(np.uint8))

def main():
    src, dst, part, parts = sys.argv[1], sys.argv[2], int(sys.argv[3]), int(sys.argv[4])
    os.makedirs(dst, exist_ok=True)
    torch.set_num_threads(os.cpu_count() or 4)
    net = RRDBNet(); sd = torch.load("RealESRGAN_x4plus.pth", map_location="cpu")
    net.load_state_dict(sd.get("params_ema", sd.get("params", sd)), strict=True); net.eval()
    files = sorted(glob.glob(os.path.join(src, "scene_*.webp")))
    for i, f in enumerate(files):
        if i % parts != part: continue
        k = os.path.basename(f)[6:-5]
        nw = NATIVE.get(k, REGIONAL)
        if nw >= 1600: continue   # drawn near full size already
        im = Image.open(f).convert("RGB")
        small = im.resize((nw, round(nw * 1080 / 1920)), Image.LANCZOS)
        big = run(net, small).resize((1920, 1080), Image.LANCZOS)
        big.save(os.path.join(dst, os.path.basename(f)), "WEBP", quality=94, method=6)
        print("done", k, nw, flush=True)

main()
