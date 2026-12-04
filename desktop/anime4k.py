"""«وضع الكرتون»: Anime4K (MIT, bloc97) on the GPU, read from its mpv shader files (folder anime4k/).

A tiny runner for the parts of mpv's user-shader format these files use: //!HOOK MAIN, //!BIND, //!SAVE,
//!WIDTH/HEIGHT/WHEN (reverse-Polish expressions over NAME.w / NAME.h), //!COMPONENTS, and the NAME_tex /
NAME_texOff / NAME_pos / NAME_pt / NAME_size helpers. Intermediate results are float textures because the
network's feature maps hold negative values.

Chain for a target height: Restore-CNN once at the stream's size (removes compression blur and blocks from
line art), Upscale-CNN-x2 as many times as needed (at most twice: 480p -> 960p -> 1920p), then a bicubic
resize to exactly the chosen height.
"""
import re
import sys
from pathlib import Path

SIZES = {'M': ('Anime4K_Restore_CNN_M.glsl', 'Anime4K_Upscale_CNN_x2_M.glsl'),
         'L': ('Anime4K_Restore_CNN_L.glsl', 'Anime4K_Upscale_CNN_x2_L.glsl')}


def folder():
    base = Path(getattr(sys, '_MEIPASS', Path(__file__).resolve().parent))
    return base / 'anime4k'


def parse(text):
    passes, cur = [], None
    for line in text.splitlines():
        if line.startswith('//!'):
            key, _, value = line[3:].partition(' '); key = key.upper(); value = value.strip()
            if key == 'DESC':  # every pass starts with its description
                cur = {'desc': value, 'binds': [], 'save': 'MAIN', 'width': None, 'height': None, 'when': None, 'code': []}
                passes.append(cur)
            elif cur is None: continue
            elif key == 'BIND': cur['binds'].append(value)
            elif key == 'SAVE': cur['save'] = value
            elif key in ('WIDTH', 'HEIGHT', 'WHEN'): cur[key.lower()] = value.split()
        elif cur is not None:
            cur['code'].append(line)
    for p in passes: p['code'] = '\n'.join(p['code']).strip()
    return passes


def rpn(tokens, sizes):
    """mpv's reverse-Polish size expression: numbers, NAME.w, NAME.h, + - * / > < !"""
    stack = []
    for t in tokens:
        if t in ('+', '-', '*', '/', '>', '<'):
            b, a = stack.pop(), stack.pop()
            stack.append({'+': a + b, '-': a - b, '*': a * b, '/': a / b if b else 0.0,
                          '>': float(a > b), '<': float(a < b)}[t])
        elif t == '!':
            stack.append(float(not stack.pop()))
        elif re.fullmatch(r'[A-Za-z_][A-Za-z0-9_]*\.[wh]', t):
            name, axis = t.split('.'); w, h = sizes[name]; stack.append(float(w if axis == 'w' else h))
        else:
            stack.append(float(t))
    return stack[-1] if stack else 0.0


def fragment(p):
    """GLSL for one pass: mpv's helpers for each bound texture, then the pass's own code."""
    head = ['#version 130', 'varying vec2 vUv;']
    for name in p['binds']:
        head += [f'uniform sampler2D {name}_raw;', f'uniform vec2 {name}_size;', f'uniform vec2 {name}_pt;',
                 f'#define {name}_pos vUv', f'#define {name}_tex(pos) texture2D({name}_raw, pos)',
                 f'#define {name}_texOff(off) {name}_tex(vUv + {name}_pt * (off))']
    if 'MAIN' in p['binds']:
        head += ['#define HOOKED_pos MAIN_pos', '#define HOOKED_tex MAIN_tex', '#define HOOKED_texOff MAIN_texOff',
                 '#define HOOKED_pt MAIN_pt', '#define HOOKED_size MAIN_size']
    return '\n'.join(head) + '\n' + p['code'] + '\nvoid main() { gl_FragColor = hook(); }\n'


def plan(src_w, src_h, target_h):
    """How many x2 steps reach the target, and the final size (aspect kept). Mirrors the shaders' WHEN rule."""
    out_w = max(2, round(src_w * target_h / max(1, src_h)) // 2 * 2)
    steps, h = 0, src_h
    while steps < 2 and target_h / h > 1.2:
        steps += 1; h *= 2
    return steps, (out_w, target_h)


def load(size='M'):
    restore, upscale = SIZES[size]
    d = folder()
    return parse((d / restore).read_text(encoding='utf-8')), parse((d / upscale).read_text(encoding='utf-8'))
