"""GPU picture path for RAJA PRO: the TV app's pixel cleaner and «رفع دقة الصورة», as OpenGL shaders.

Frames come from a QVideoSink; each one is uploaded as a texture and drawn through:
  1. pixel cleaner (when on): the TV's shader, at the stream's own size (edge-preserving smoothing with
     coring, and H.264-style softening of 8x8 block edges);
  2. upscale (when on): Catmull-Rom bicubic straight to the window's real pixel size, then contrast-adaptive
     sharpening on brightness only (colours kept);
  otherwise a plain linear stretch, like the normal video widget.
The smart colours run on the CPU (numpy) before upload, only while that option is on.
If OpenGL cannot be used, frames are drawn with QPainter and the numpy cleaner instead.
"""
import struct
import sys

import numpy as np
from PySide6.QtCore import QRectF, QSize, Qt, QTimer
from PySide6.QtGui import QColor, QFont, QImage, QPainter, QVector2D
from PySide6.QtOpenGL import (QOpenGLBuffer, QOpenGLFramebufferObject, QOpenGLShader, QOpenGLShaderProgram,
    QOpenGLTexture, QOpenGLVertexArrayObject)
from PySide6.QtOpenGLWidgets import QOpenGLWidget

import anime4k
import filters

GL_TEXTURE_2D, GL_TRIANGLE_STRIP, GL_FLOAT, GL_COLOR_BUFFER_BIT = 0x0DE1, 0x0005, 0x1406, 0x4000
GL_SCISSOR_TEST, GL_LINEAR, GL_CLAMP_TO_EDGE, GL_TEXTURE0 = 0x0C11, 0x2601, 0x812F, 0x84C0
GL_MIN, GL_MAG, GL_WRAP_S, GL_WRAP_T = 0x2801, 0x2800, 0x2802, 0x2803

# Same values as CleanLevel in the TV app: radius, sigma, core, deblock.
CLEAN = {1: (1, 0.050, 0.015, 0.40), 2: (2, 0.080, 0.030, 0.70), 3: (2, 0.100, 0.045, 1.00)}

HEAD = '#ifdef GL_ES\nprecision highp float;\n#endif\n'
VERTEX = HEAD + '''attribute vec2 aPos;
varying vec2 vUv;
void main() { vUv = aPos * 0.5 + 0.5; gl_Position = vec4(aPos, 0.0, 1.0); }
'''
UV = '''uniform float uFlip;
varying vec2 vUv;
vec2 uv0() { return vec2(vUv.x, mix(vUv.y, 1.0 - vUv.y, uFlip)); }
'''
PLAIN = HEAD + 'uniform sampler2D uTex;\n' + UV + 'void main() { gl_FragColor = vec4(texture2D(uTex, uv0()).rgb, 1.0); }\n'

CLEANER = HEAD + '''uniform sampler2D uTex;
uniform float uWidth; uniform float uHeight; uniform float uRadius; uniform float uSigma; uniform float uCore; uniform float uDeblock;
''' + UV + '''
const vec3 LUMA = vec3(0.299, 0.587, 0.114);
float luma(vec3 c) { return dot(c, LUMA); }
vec3 at(vec2 uv, float dx, float dy) { return texture2D(uTex, uv + vec2(dx / uWidth, dy / uHeight)).rgb; }
vec3 edgeFix(vec3 m0, vec3 n0, vec3 m1, vec3 n1) {
  float alpha = 0.04 + 0.10 * uDeblock; float beta = 0.02 + 0.05 * uDeblock; float tc = 0.01 + 0.03 * uDeblock;
  float jump = abs(luma(n0) - luma(m0));
  if (jump < alpha && abs(luma(m1) - luma(m0)) < beta && abs(luma(n1) - luma(n0)) < beta)
    return clamp(((n0 - m0) * 4.0 + (m1 - n1)) / 8.0, -tc, tc);
  return vec3(0.0);
}
void main() {
  vec2 uv = uv0();
  vec3 c = texture2D(uTex, uv).rgb;
  float l0 = luma(c); float inv2s2 = 1.0 / (2.0 * uSigma * uSigma);
  vec3 acc = vec3(0.0); float wsum = 0.0;
  for (int j = -2; j <= 2; j++) { for (int i = -2; i <= 2; i++) {
    float fi = float(i); float fj = float(j);
    if (abs(fi) > uRadius || abs(fj) > uRadius) continue;
    vec3 t = at(uv, fi, fj); float dl = luma(t) - l0;
    float w = exp(-(fi * fi + fj * fj) * 0.32) * exp(-dl * dl * inv2s2);
    acc += t * w; wsum += w;
  } }
  vec3 f = acc / wsum; vec3 r = c - f;
  vec3 outc = f + r * smoothstep(vec3(uCore), vec3(uCore * 2.0), abs(r));
  vec2 p = floor(vec2(uv.x * uWidth, uv.y * uHeight));
  float bx = mod(p.x, 8.0); float by = mod(p.y, 8.0);
  if (bx < 0.5 || bx > 6.5) { float s = bx < 0.5 ? -1.0 : 1.0; outc += edgeFix(c, at(uv, s, 0.0), at(uv, -s, 0.0), at(uv, 2.0 * s, 0.0)); }
  if (by < 0.5 || by > 6.5) { float s = by < 0.5 ? -1.0 : 1.0; outc += edgeFix(c, at(uv, 0.0, s), at(uv, 0.0, -s), at(uv, 0.0, 2.0 * s)); }
  gl_FragColor = vec4(clamp(outc, 0.0, 1.0), 1.0);
}
'''

BICUBIC = HEAD + 'uniform sampler2D uTex;\nuniform float uWidth; uniform float uHeight;\n' + UV + '''
void main() {
  vec2 size = vec2(uWidth, uHeight); vec2 pos = uv0() * size;
  vec2 c = floor(pos - 0.5) + 0.5; vec2 f = pos - c;
  vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f)); vec2 w1 = 1.0 + f * f * (-2.5 + 1.5 * f);
  vec2 w2 = f * (0.5 + f * (2.0 - 1.5 * f)); vec2 w3 = f * f * (-0.5 + 0.5 * f);
  vec2 w12 = w1 + w2; vec2 o12 = w2 / w12;
  vec2 t0 = (c - 1.0) / size; vec2 t3 = (c + 2.0) / size; vec2 t12 = (c + o12) / size;
  vec3 r = texture2D(uTex, vec2(t0.x, t0.y)).rgb * w0.x * w0.y + texture2D(uTex, vec2(t12.x, t0.y)).rgb * w12.x * w0.y
         + texture2D(uTex, vec2(t3.x, t0.y)).rgb * w3.x * w0.y + texture2D(uTex, vec2(t0.x, t12.y)).rgb * w0.x * w12.y
         + texture2D(uTex, vec2(t12.x, t12.y)).rgb * w12.x * w12.y + texture2D(uTex, vec2(t3.x, t12.y)).rgb * w3.x * w12.y
         + texture2D(uTex, vec2(t0.x, t3.y)).rgb * w0.x * w3.y + texture2D(uTex, vec2(t12.x, t3.y)).rgb * w12.x * w3.y
         + texture2D(uTex, vec2(t3.x, t3.y)).rgb * w3.x * w3.y;
  gl_FragColor = vec4(clamp(r, 0.0, 1.0), 1.0);
}
'''

SHARPEN = HEAD + 'uniform sampler2D uTex;\nuniform float uWidth; uniform float uHeight; uniform float uAmount;\n' + UV + '''
const vec3 LUMA = vec3(0.299, 0.587, 0.114);
void main() {
  vec2 px = vec2(1.0 / uWidth, 1.0 / uHeight); vec2 uv = uv0();
  vec3 c = texture2D(uTex, uv).rgb; float e = dot(c, LUMA);
  float n = dot(texture2D(uTex, uv - vec2(0.0, px.y)).rgb, LUMA); float s = dot(texture2D(uTex, uv + vec2(0.0, px.y)).rgb, LUMA);
  float w = dot(texture2D(uTex, uv - vec2(px.x, 0.0)).rgb, LUMA); float r = dot(texture2D(uTex, uv + vec2(px.x, 0.0)).rgb, LUMA);
  float mn = min(e, min(min(n, s), min(w, r))); float mx = max(e, max(max(n, s), max(w, r)));
  float amp = sqrt(clamp(min(mn, 1.0 - mx) / max(mx, 0.0001), 0.0, 1.0));
  float k = -amp * mix(0.125, 0.2, uAmount);
  float lifted = clamp((e + k * (n + s + w + r)) / (1.0 + 4.0 * k), mn, mx);
  gl_FragColor = vec4(clamp(c + (lifted - e), 0.0, 1.0), 1.0);
}
'''


def sharpness(in_w, out_w):
    factor = out_w / in_w if in_w else 1.0
    return max(0.25, min(0.6, 0.25 + 0.25 * (factor - 1)))


def fit(iw, ih, w, h):
    """The rectangle (x, y, w, h) an iw x ih picture fills inside w x h, aspect kept."""
    if iw <= 0 or ih <= 0 or w <= 0 or h <= 0: return 0, 0, max(1, w), max(1, h)
    s = min(w / iw, h / ih); tw, th = max(1, round(iw * s)), max(1, round(ih * s))
    return (w - tw) // 2, (h - th) // 2, tw, th


class GLVideo(QOpenGLWidget):
    def __init__(self):
        super().__init__()
        self.image = None; self.before = None; self.frame = None; self.pending = False; self.subtitle = ''
        self.level = 0; self.colors = False; self.upscale = False; self.compare = False; self.cartoon = 0
        self.a4k = None; self.a4k_programs = {}; self.cartoon_failed = ''; self.on_cartoon_failed = None
        self.enhancer = filters.Enhancer(); self.ok = False; self.tex = None; self.tex_before = None; self.fbos = {}

    # ----- frames -----
    def on_frame(self, frame):
        self.frame = frame
        if not self.pending: self.pending = True; QTimer.singleShot(0, self.process)  # keep only the newest frame

    def process(self):
        self.pending = False; frame, self.frame = self.frame, None
        if frame is None or not frame.isValid(): return
        img = frame.toImage()
        if img.isNull(): return
        if self.colors and img.width() > 1280: img = img.scaledToWidth(1280, Qt.TransformationMode.SmoothTransformation)
        img = img.convertToFormat(QImage.Format.Format_RGB32)
        self.before = img if self.compare else None
        if self.colors or (self.level and not self.ok):
            w, h = img.width(), img.height()
            arr = np.frombuffer(img.constBits(), np.uint8).reshape(h, img.bytesPerLine())[:, :w * 4].reshape(h, w, 4)
            if self.level and not self.ok:  # no OpenGL: the simple CPU cleaner
                f = {1: .6, 2: .45, 3: .33}[self.level]
                soft = img.scaled(max(1, int(w * f)), max(1, int(h * f)), Qt.AspectRatioMode.IgnoreAspectRatio, Qt.TransformationMode.SmoothTransformation)
                soft = soft.scaled(w, h, Qt.AspectRatioMode.IgnoreAspectRatio, Qt.TransformationMode.SmoothTransformation).convertToFormat(QImage.Format.Format_RGB32)
                sarr = np.frombuffer(soft.constBits(), np.uint8).reshape(h, soft.bytesPerLine())[:, :w * 4].reshape(h, w, 4)
                arr = filters.clean(arr, sarr, self.level)
            if self.colors: arr = self.enhancer.apply(arr)
            arr = np.ascontiguousarray(arr)
            img = QImage(arr.data, w, h, w * 4, QImage.Format.Format_RGB32).copy()
        self.image = img; self.update()

    def clear(self):
        self.image = None; self.before = None; self.subtitle = ''; self.update()

    # ----- OpenGL -----
    def initializeGL(self):
        try:
            self.f = self.context().functions()
            self.programs = {}
            for name, src in (('plain', PLAIN), ('clean', CLEANER), ('bicubic', BICUBIC), ('sharpen', SHARPEN)):
                p = QOpenGLShaderProgram(self)
                if not (p.addShaderFromSourceCode(QOpenGLShader.ShaderTypeBit.Vertex, VERTEX)
                        and p.addShaderFromSourceCode(QOpenGLShader.ShaderTypeBit.Fragment, src)):
                    raise RuntimeError(p.log())
                p.bindAttributeLocation('aPos', 0)
                if not p.link(): raise RuntimeError(p.log())
                self.programs[name] = p
            self.vao = QOpenGLVertexArrayObject(self); self.vao.create(); self.vao.bind()
            self.vbo = QOpenGLBuffer(QOpenGLBuffer.Type.VertexBuffer); self.vbo.create(); self.vbo.bind()
            quad = struct.pack('8f', -1, -1, 1, -1, -1, 1, 1, 1)
            self.vbo.allocate(quad, len(quad))
            self.vbo.release(); self.vao.release()
            self.ok = True
        except Exception as exc:  # no usable OpenGL: QPainter fallback
            print('OpenGL picture path off:', exc); self.ok = False

    def upload(self, img, old):
        if old is not None and old.width() == img.width() and old.height() == img.height():
            tex = old
        else:
            if old is not None: old.destroy()
            tex = QOpenGLTexture(QOpenGLTexture.Target.Target2D)
            tex.setSize(img.width(), img.height()); tex.setFormat(QOpenGLTexture.TextureFormat.RGBA8_UNorm)
            tex.allocateStorage(QOpenGLTexture.PixelFormat.BGRA, QOpenGLTexture.PixelType.UInt8)
            tex.setMinMagFilters(QOpenGLTexture.Filter.Linear, QOpenGLTexture.Filter.Linear)
            tex.setWrapMode(QOpenGLTexture.WrapMode.ClampToEdge)
        try: tex.setData(QOpenGLTexture.PixelFormat.BGRA, QOpenGLTexture.PixelType.UInt8, img.constBits())
        except TypeError: tex.setData(QOpenGLTexture.PixelFormat.BGRA, QOpenGLTexture.PixelType.UInt8, bytes(img.constBits()))
        return tex

    def fbo(self, key, w, h, float16=False):
        cur = self.fbos.get(key)
        if cur is None or cur.width() != w or cur.height() != h:
            if cur is not None: del self.fbos[key]
            cur = (QOpenGLFramebufferObject(QSize(w, h), QOpenGLFramebufferObject.Attachment.NoAttachment, GL_TEXTURE_2D, 0x881A)
                   if float16 else QOpenGLFramebufferObject(QSize(w, h)))
            self.f.glActiveTexture(GL_TEXTURE0); self.f.glBindTexture(GL_TEXTURE_2D, cur.texture())
            for k, v in ((GL_MIN, GL_LINEAR), (GL_MAG, GL_LINEAR), (GL_WRAP_S, GL_CLAMP_TO_EDGE), (GL_WRAP_T, GL_CLAMP_TO_EDGE)):
                self.f.glTexParameteri(GL_TEXTURE_2D, k, v)
            self.f.glBindTexture(GL_TEXTURE_2D, 0)
            self.fbos[key] = cur
        return cur

    def run(self, name, tex_id, flip, viewport, **uniforms):
        p = self.programs[name]; p.bind()
        self.f.glViewport(*viewport)
        self.f.glActiveTexture(GL_TEXTURE0); self.f.glBindTexture(GL_TEXTURE_2D, tex_id)
        p.setUniformValue1i(p.uniformLocation('uTex'), 0)
        p.setUniformValue1f(p.uniformLocation('uFlip'), float(flip))
        for k, v in uniforms.items(): p.setUniformValue1f(p.uniformLocation(k), float(v))
        self.vao.bind(); self.vbo.bind(); p.enableAttributeArray(0); p.setAttributeBuffer(0, GL_FLOAT, 0, 2, 8)
        self.f.glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); p.disableAttributeArray(0); self.vbo.release(); self.vao.release(); p.release()
        self.f.glBindTexture(GL_TEXTURE_2D, 0)

    def self_test(self):
        """Checks the two things the cartoon networks need: float textures keep negative values, and vec2
        uniforms arrive. Returns a short text (for the build log)."""
        self.makeCurrent()
        out = []
        neg = self.a4k_program(('t', 'neg', 0), {'binds': [], 'code': 'uniform vec2 uV;\nvec4 hook() { return vec4(-0.5, uV.x, uV.y, 1.0); }'})
        add = self.a4k_program(('t', 'add', 0), {'binds': ['A'], 'code': 'vec4 hook() { return A_tex(A_pos) + vec4(1.0, 0.0, 0.0, 0.0); }'})
        f = self.fbo('t_float', 4, 4, float16=True); f.bind(); neg.bind(); self.f.glViewport(0, 0, 4, 4)
        neg.setUniformValue(neg.uniformLocation('uV'), QVector2D(0.25, 0.75))
        self.vao.bind(); self.vbo.bind(); neg.enableAttributeArray(0); neg.setAttributeBuffer(0, GL_FLOAT, 0, 2, 8)
        self.f.glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); neg.release(); f.release()
        g = self.fbo('t_byte', 4, 4); g.bind(); add.bind(); self.f.glViewport(0, 0, 4, 4)
        self.f.glActiveTexture(GL_TEXTURE0); self.f.glBindTexture(GL_TEXTURE_2D, f.texture())
        add.setUniformValue1i(add.uniformLocation('A_raw'), 0)
        add.enableAttributeArray(0); add.setAttributeBuffer(0, GL_FLOAT, 0, 2, 8)
        self.f.glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); self.vbo.release(); self.vao.release(); add.release(); g.release()
        c = g.toImage().pixelColor(1, 1)
        out.append(f'float textures: {"ok" if 100 < c.red() < 160 else "NOT float (red=%d, want 128)" % c.red()}')
        out.append(f'vec2 uniforms: {"ok" if abs(c.green() - 64) < 6 and abs(c.blue() - 191) < 6 else "wrong (g=%d b=%d, want 64 191)" % (c.green(), c.blue())}')
        out.append(f'GL: {self.context().format().majorVersion()}.{self.context().format().minorVersion()}')
        self.doneCurrent()
        return ', '.join(out)

    def cartoon_test(self, img):
        """Runs the cartoon chain on [img] off-screen: restore only, then restore + x2. Returns the results."""
        self.makeCurrent(); out = []
        tex = self.upload(img.convertToFormat(QImage.Format.Format_RGB32), None)
        iw, ih = img.width(), img.height()
        for target in (ih, ih * 2):
            self.run_cartoon(tex.textureId(), 1, iw, ih, target, (iw, ih))
            out.append(self.fbos['a4k_out'].toImage())
        radius, sigma, core, deblock = CLEAN[2]; c = self.fbo('clean', iw, ih); c.bind()
        self.run('clean', tex.textureId(), 1, (0, 0, iw, ih), uWidth=iw, uHeight=ih, uRadius=radius, uSigma=sigma, uCore=core, uDeblock=deblock); c.release()
        out.append(c.toImage())
        self.run_cartoon(c.texture(), 0, iw, ih, ih * 2, (iw, ih)); out.append(self.fbos['a4k_out'].toImage())
        tex.destroy(); self.doneCurrent()
        return out

    # ----- cartoon mode (Anime4K) -----
    def a4k_program(self, key, p):
        prog = self.a4k_programs.get(key)
        if prog is None:
            prog = QOpenGLShaderProgram(self)
            if not (prog.addShaderFromSourceCode(QOpenGLShader.ShaderTypeBit.Vertex, VERTEX)
                    and prog.addShaderFromSourceCode(QOpenGLShader.ShaderTypeBit.Fragment, anime4k.fragment(p))):
                raise RuntimeError(prog.log())
            prog.bindAttributeLocation('aPos', 0)
            if not prog.link(): raise RuntimeError(prog.log())
            self.a4k_programs[key] = prog
        return prog

    def run_cartoon(self, src, flip, iw, ih, target_h, screen):
        """The networks work at the chosen quality (1080p / 2K); the result is then resized once, bicubic, to the
        picture's place on screen, so a smaller window never shows a jagged, skipped-pixel version of it."""
        if self.a4k is None: self.a4k = anime4k.load('L')
        restore, upscale = self.a4k
        steps, (ow, oh) = anime4k.plan(iw, ih, target_h)
        base = self.fbo('a4k_in', iw, ih, float16=True); base.bind()
        self.run('plain', src, flip, (0, 0, iw, ih)); base.release()
        tex = {'MAIN': (base.texture(), iw, ih)}
        chain = [('r', i, p) for i, p in enumerate(restore)]
        for step in range(steps): chain += [(f'u{step}', i, p) for i, p in enumerate(upscale)]
        for tag, i, p in chain:
            sizes = {k: (w, h) for k, (_, w, h) in tex.items()}; sizes['OUTPUT'] = (ow, oh)
            if p['when'] and not anime4k.rpn(p['when'], sizes) and not tag.startswith('u'): continue
            w = int(anime4k.rpn(p['width'], sizes)) if p['width'] else sizes['MAIN'][0]
            h = int(anime4k.rpn(p['height'], sizes)) if p['height'] else sizes['MAIN'][1]
            out = self.fbo(f'a4k_{tag}_{i}', w, h, float16=True)
            prog = self.a4k_program(('L', tag[0], i), p)
            out.bind(); prog.bind(); self.f.glViewport(0, 0, w, h)
            for unit, name in enumerate(p['binds']):
                t, bw, bh = tex[name]
                self.f.glActiveTexture(GL_TEXTURE0 + unit); self.f.glBindTexture(GL_TEXTURE_2D, t)
                prog.setUniformValue1i(prog.uniformLocation(f'{name}_raw'), unit)
                prog.setUniformValue(prog.uniformLocation(f'{name}_size'), QVector2D(bw, bh))
                prog.setUniformValue(prog.uniformLocation(f'{name}_pt'), QVector2D(1.0 / bw, 1.0 / bh))
            self.vao.bind(); self.vbo.bind(); prog.enableAttributeArray(0); prog.setAttributeBuffer(0, GL_FLOAT, 0, 2, 8)
            self.f.glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); prog.disableAttributeArray(0); self.vbo.release(); self.vao.release()
            for unit in range(len(p['binds'])):  # never leave a texture bound that a later pass writes to
                self.f.glActiveTexture(GL_TEXTURE0 + unit); self.f.glBindTexture(GL_TEXTURE_2D, 0)
            prog.release(); out.release(); self.f.glActiveTexture(GL_TEXTURE0)
            tex[p['save']] = (out.texture(), w, h)
        main, mw, mh = tex['MAIN']
        ow, oh = max(2, screen[0]), max(2, screen[1])
        final = self.fbo('a4k_out', ow, oh); final.bind()
        self.run('bicubic', main, 0, (0, 0, ow, oh), uWidth=mw, uHeight=mh); final.release()
        return final.texture(), ow, oh

    def screen_size(self):
        """The real size of the surface Qt gave us, read from OpenGL itself (Qt sets the viewport to it before
        paintGL). Windows display scaling (125%, 150%...) can make width x scale differ from it, which drew the
        picture too large and shifted."""
        dpr = self.devicePixelRatioF(); W, H = int(round(self.width() * dpr)), int(round(self.height() * dpr))
        if sys.platform == 'win32':
            try:
                import ctypes
                vp = (ctypes.c_int * 4)(); ctypes.windll.opengl32.glGetIntegerv(0x0BA2, vp)
                if vp[2] > 0 and vp[3] > 0: return vp[2], vp[3]
            except Exception:
                pass
        return W, H

    def paintGL(self):
        W, H = self.screen_size()
        if not self.ok:
            return self.paint_overlay(software=True)
        try:
            self.draw(W, H)
        except Exception as exc:  # a GPU that refuses something: carry on with the CPU path
            print('OpenGL picture path off:', exc); self.ok = False
            return self.paint_overlay(software=True)
        self.paint_overlay(software=False)

    def draw(self, W, H):
        # QPainter (the overlay labels and subtitles) can leave blending and other state on; the network passes
        # write raw values (alpha included), so blending would mix each frame into the next.
        for cap in (0x0BE2, GL_SCISSOR_TEST, 0x0B71, 0x0B90, 0x0B44):  # blend, scissor, depth, stencil, cull
            self.f.glDisable(cap)
        self.f.glColorMask(True, True, True, True)
        self.f.glClearColor(0, 0, 0, 1); self.f.glClear(GL_COLOR_BUFFER_BIT)
        img = self.image
        if img is not None:
            iw, ih = img.width(), img.height()
            self.tex = self.upload(img, self.tex)
            src, flip = self.tex.textureId(), 1
            if self.level:
                radius, sigma, core, deblock = CLEAN[self.level]; out = self.fbo('clean', iw, ih); out.bind()
                self.run('clean', src, flip, (0, 0, iw, ih), uWidth=iw, uHeight=ih, uRadius=radius, uSigma=sigma, uCore=core, uDeblock=deblock)
                out.release(); src, flip = out.texture(), 0
            screen = self.defaultFramebufferObject()
            if self.cartoon and not self.cartoon_failed:
                try:
                    vx, vy, vw, vh = fit(iw, ih, W, H)
                    src, iw, ih = self.run_cartoon(src, flip, iw, ih, self.cartoon, (vw, vh)); flip = 0
                except Exception as exc:
                    self.cartoon_failed = str(exc)[:300]; print('cartoon mode off:', exc)
                    if self.on_cartoon_failed: QTimer.singleShot(0, self.on_cartoon_failed)
                self.f.glBindFramebuffer(0x8D40, screen)
            x, y, tw, th = fit(iw, ih, W, H); vp = (x, H - y - th, tw, th)
            if self.cartoon and not self.cartoon_failed:
                self.run('plain', src, flip, vp)
            elif self.upscale:
                big = self.fbo('big', tw, th); big.bind()
                self.run('bicubic', src, flip, (0, 0, tw, th), uWidth=iw, uHeight=ih)
                big.release(); self.f.glBindFramebuffer(0x8D40, screen)
                self.run('sharpen', big.texture(), 0, vp, uWidth=tw, uHeight=th, uAmount=sharpness(iw, tw))
            else:
                self.f.glBindFramebuffer(0x8D40, screen)
                self.run('plain', src, flip, vp)
            if self.before is not None and self.before.size() == img.size():
                self.tex_before = self.upload(self.before, self.tex_before)
                self.f.glEnable(GL_SCISSOR_TEST); self.f.glScissor(x + tw // 2, H - y - th, tw - tw // 2, th)
                self.run('plain', self.tex_before.textureId(), 1, vp)
                self.f.glDisable(GL_SCISSOR_TEST)

    def paint_overlay(self, software):
        p = QPainter(self)
        if software:
            p.fillRect(self.rect(), Qt.GlobalColor.black)
            if self.image is not None:
                p.setRenderHint(QPainter.RenderHint.SmoothPixmapTransform)
                x, y, w, h = fit(self.image.width(), self.image.height(), self.width(), self.height())
                p.drawImage(QRectF(x, y, w, h), self.image)
        if self.image is not None and self.before is not None:
            x, y, w, h = fit(self.image.width(), self.image.height(), self.width(), self.height())
            p.setPen(QColor('#d9a93a')); p.drawLine(int(x + w / 2), int(y), int(x + w / 2), int(y + h))
            f = QFont('Segoe UI', 16); f.setBold(True); p.setFont(f)
            for rect, text in ((QRectF(x + w - 110, y + 14, 90, 36), 'قبل'), (QRectF(x + 20, y + 14, 90, 36), 'بعد ✨')):
                p.fillRect(rect, QColor(0, 0, 0, 170)); p.drawText(rect, Qt.AlignmentFlag.AlignCenter, text)
        if self.subtitle:
            f = QFont('Segoe UI', max(14, self.height() // 26)); f.setBold(True); p.setFont(f)
            box = QRectF(40, self.height() * .70, self.width() - 80, self.height() * .26)
            flags = Qt.AlignmentFlag.AlignHCenter | Qt.AlignmentFlag.AlignBottom | Qt.TextFlag.TextWordWrap
            p.setPen(QColor(0, 0, 0))
            for dx, dy in ((2, 2), (-2, 2), (2, -2), (-2, -2)): p.drawText(box.translated(dx, dy), flags, self.subtitle)
            p.setPen(QColor('white')); p.drawText(box, flags, self.subtitle)
        p.end()
