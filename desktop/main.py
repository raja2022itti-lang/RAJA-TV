"""RAJA PRO for Windows: the TV app's look, arranged for mouse and keyboard."""
import os
import sys
import tempfile
import time
from datetime import datetime, timedelta, timezone
from collections import Counter
from pathlib import Path

from PySide6.QtCore import (QByteArray, QEvent, QFile, QIODevice, QLocale, QObject, QPoint, QRectF, QRunnable, QSize, Qt, QThreadPool,
    QTimer, QUrl, Signal)
from PySide6.QtGui import (QBrush, QColor, QCursor, QFont, QIcon, QKeySequence, QLinearGradient, QPainter,
    QPainterPath, QPixmap, QShortcut, QDesktopServices)
from PySide6.QtWidgets import (QAbstractItemView, QApplication, QButtonGroup, QCheckBox, QFrame, QMenu, QHBoxLayout,
    QComboBox, QLabel, QLineEdit, QListView, QListWidget, QListWidgetItem, QMainWindow, QMessageBox, QPushButton, QScrollArea,
    QSizePolicy, QSlider, QStackedWidget, QStyle, QVBoxLayout, QWidget)
from PySide6.QtMultimedia import QAudioOutput, QMediaMetaData, QMediaPlayer, QVideoSink
from PySide6.QtGui import QImage
import numpy as np
import filters
from glvideo import GLVideo
from PySide6.QtMultimediaWidgets import QVideoWidget
from PySide6.QtNetwork import QNetworkAccessManager, QNetworkReply, QNetworkRequest
from PySide6.QtSvg import QSvgRenderer
import api
import store
import updater

# RAJA PRO identity: charcoal background, warm gold for actions and the selected item, soft white text.
BG, SURFACE, SURFACE2, LINE = '#1b1c20', '#24262c', '#2e3037', '#3a3d45'
GOLD, GOLD_HI, TEXT, MUTED = '#d9a93a', '#f0c35a', '#f3efe6', '#a9abb2'

STYLE = f'''
QWidget {{background:{BG};color:{TEXT};font-family:"Segoe UI";font-size:14px;}}
QToolTip {{background:{SURFACE2};color:{TEXT};border:1px solid {LINE};padding:6px;}}
QWidget#loginPage {{background:qlineargradient(x1:0,y1:0,x2:1,y2:1,stop:0 #26272c,stop:1 #141518);}}
QFrame#card {{background:{SURFACE};border:1px solid {LINE};border-radius:20px;}}
QFrame#topbar {{background:#16171a;border-bottom:1px solid #2a2c32;}}
QFrame#pbar {{background:#111214;}}
QLabel {{background:transparent;}}
QLabel#brand {{color:{GOLD};font-size:22px;font-weight:800;letter-spacing:1px;}}
QLabel#bigBrand {{color:{GOLD};font-size:30px;font-weight:800;letter-spacing:2px;}}
QLabel#title {{font-size:22px;font-weight:700;}}
QLabel#heroTitle {{font-size:34px;font-weight:800;}}
QLabel#section {{font-size:19px;font-weight:700;}}
QLabel#muted {{color:{MUTED};}}
QLabel#chip {{background:{GOLD};color:#16171a;border-radius:10px;padding:3px 10px;font-weight:700;font-size:12px;}}
QLabel#live {{background:#c0392b;color:white;border-radius:10px;padding:3px 10px;font-weight:700;font-size:12px;}}
QLineEdit {{background:{SURFACE2};border:1px solid {LINE};border-radius:10px;padding:10px 12px;selection-background-color:{GOLD};}}
QLineEdit:focus {{border:1px solid {GOLD};}}
QPushButton {{background:{SURFACE2};border:1px solid {LINE};border-radius:10px;padding:9px 18px;font-weight:600;}}
QPushButton:hover {{background:#3a3d46;border-color:#4a4e58;}}
QPushButton:focus {{border:1px solid {GOLD};}}
QPushButton:disabled {{color:#6c6f77;}}
QPushButton#gold {{background:{GOLD};color:#141414;border:0;font-weight:700;}}
QPushButton#gold:hover {{background:{GOLD_HI};}}
QPushButton#tab {{background:transparent;border:0;border-radius:0;padding:10px 14px;color:{MUTED};font-size:15px;border-bottom:3px solid transparent;}}
QPushButton#tab:hover {{color:{TEXT};}}
QPushButton#tab:checked {{color:{GOLD};border-bottom:3px solid {GOLD};}}
QPushButton#season {{border-radius:16px;padding:6px 16px;}}
QPushButton#season:checked {{background:{GOLD};color:#141414;border:0;}}
QPushButton#icon {{background:transparent;border:0;border-radius:8px;padding:6px 10px;font-family:"Segoe Fluent Icons","Segoe MDL2 Assets","Segoe UI Symbol";font-size:18px;}}
QPushButton#icon:hover {{background:#2c2e35;}}
QPushButton#link {{background:transparent;border:0;color:{GOLD};padding:4px 8px;}}
QPushButton#link:hover {{color:{GOLD_HI};}}
QListWidget {{background:transparent;border:0;outline:0;}}
QListWidget#posters::item {{color:{TEXT};border-radius:12px;padding:6px;}}
QListWidget#posters::item:hover {{background:#2a2c33;}}
QListWidget#posters::item:selected {{background:#3b3220;color:{GOLD_HI};border:2px solid {GOLD};}}
QListWidget#cats, QListWidget#episodes, QListWidget#side {{background:{SURFACE};border:1px solid {LINE};border-radius:14px;padding:6px;}}
QListWidget#cats::item, QListWidget#episodes::item, QListWidget#side::item {{padding:10px 12px;border-radius:8px;}}
QListWidget#cats::item:hover, QListWidget#episodes::item:hover, QListWidget#side::item:hover {{background:#30333a;}}
QListWidget#cats::item:selected, QListWidget#episodes::item:selected, QListWidget#side::item:selected {{background:{GOLD};color:#141414;}}
QScrollArea {{border:0;background:transparent;}}
QScrollBar:vertical {{background:transparent;width:10px;margin:2px;}}
QScrollBar::handle:vertical {{background:#3d4048;border-radius:4px;min-height:40px;}}
QScrollBar:horizontal {{background:transparent;height:10px;margin:2px;}}
QScrollBar::handle:horizontal {{background:#3d4048;border-radius:4px;min-width:40px;}}
QScrollBar::add-line, QScrollBar::sub-line {{width:0;height:0;}}
QScrollBar::add-page, QScrollBar::sub-page {{background:transparent;}}
QSlider::groove:horizontal {{height:5px;background:#4a4d55;border-radius:2px;}}
QSlider::sub-page:horizontal {{background:{GOLD};border-radius:2px;}}
QSlider::handle:horizontal {{width:14px;margin:-5px 0;background:{GOLD_HI};border-radius:7px;}}
QCheckBox {{spacing:10px;padding:4px 0;}}
QCheckBox::indicator {{width:20px;height:20px;border-radius:5px;border:1px solid {LINE};background:{SURFACE2};}}
QCheckBox::indicator:checked {{background:{GOLD};border-color:{GOLD};}}
QMenu {{background:{SURFACE};border:1px solid {LINE};padding:6px;}}
QMenu::item {{padding:8px 26px;border-radius:6px;}}
QMenu::item:selected {{background:{GOLD};color:#141414;}}
QMenu::item:checked {{color:{GOLD_HI};font-weight:700;}}
QMenu::separator {{height:1px;background:{LINE};margin:4px 8px;}}
QFrame#panel {{background:{SURFACE};border:1px solid {LINE};border-radius:16px;}}
QPushButton#saved {{text-align:right;padding:10px 14px;}}
'''

# Original stand-in for the falcon mark. Put the official logo at assets/logo.png to use it instead.
LOGO_SVG = '''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#f7da7f"/><stop offset="1" stop-color="#b9862a"/></linearGradient></defs>
<rect width="120" height="120" rx="26" fill="#0e0e10"/>
<path fill="url(#g)" d="M26 92C26 60 44 32 74 28c14-2 26 4 30 15l-14 2c6 4 8 10 6 17l-12-4c-4 13-13 24-26 31-10 6-22 7-32 3z"/>
<path fill="#0e0e10" d="M46 74c8-9 18-14 30-16-8 9-18 15-30 19z"/>
<circle cx="80" cy="41" r="4.5" fill="#0e0e10"/>
</svg>'''

ROLE, ROLE_IMG, ROLE_KIND = Qt.ItemDataRole.UserRole, Qt.ItemDataRole.UserRole + 1, Qt.ItemDataRole.UserRole + 2
MODES = {
    'live': ('القنوات', 'get_live_categories', 'get_live_streams'),
    'movie': ('الأفلام', 'get_vod_categories', 'get_vod_streams'),
    'series': ('المسلسلات', 'get_series_categories', 'get_series'),
}
TILES = {'live': (168, 100), 'movie': (150, 222), 'series': (150, 222)}
PAGE = 120
ADULT = ('adult', 'xxx', '18+', '+18', 'porn', 'للكبار', 'كبار فقط')


def resource(name):
    return Path(getattr(sys, '_MEIPASS', Path(__file__).resolve().parent)) / name


def logo_pixmap(size):
    custom = resource('assets/logo.png')
    if custom.exists():
        pix = QPixmap(str(custom))
        if not pix.isNull():
            return pix.scaled(size, size, Qt.AspectRatioMode.KeepAspectRatio, Qt.TransformationMode.SmoothTransformation)
    pix = QPixmap(size, size); pix.fill(Qt.GlobalColor.transparent)
    painter = QPainter(pix); QSvgRenderer(QByteArray(LOGO_SVG.encode())).render(painter); painter.end()
    return pix


def title_of(x):
    return str(x.get('name') or x.get('title') or 'بدون عنوان')


def image_of(x, kind):
    url = x.get('cover') if kind == 'series' else x.get('stream_icon') or x.get('cover')
    url = str(url or '').strip()
    return url if url.startswith(('http://', 'https://')) else ''


def year_of(x):
    for key in ('year', 'releaseDate', 'release_date'):
        value = str(x.get(key) or '').strip()
        if len(value) >= 4 and value[:4].isdigit():
            return value[:4]
    return ''


def rating_of(x):
    try:
        value = float(x.get('rating') or 0)
    except (TypeError, ValueError):
        return ''
    return f'★ {value:.1f}' if value > 0 else ''


def newest(items):
    def stamp(x):
        try: return int(x.get('added') or x.get('last_modified') or 0)
        except (TypeError, ValueError): return 0
    return sorted(items, key=stamp, reverse=True)


def item_id(x, kind):
    return str(x.get('series_id' if kind == 'series' else 'stream_id', ''))


RIYADH = timezone(timedelta(hours=3))


def hhmm(ms):
    return datetime.fromtimestamp(ms / 1000, RIYADH).strftime('%H:%M')


def now_ms():
    return int(time.time() * 1000)


def clock(ms):
    s = max(0, int(ms // 1000)); h, s = divmod(s, 3600); m, s = divmod(s, 60)
    return f'{h}:{m:02d}:{s:02d}' if h else f'{m}:{s:02d}'


def without_adult(categories, items):
    hidden = {str(c.get('category_id', '')) for c in categories if any(w in str(c.get('category_name', '')).lower() for w in ADULT)}
    return ([c for c in categories if str(c.get('category_id', '')) not in hidden],
            [i for i in items if str(i.get('category_id', '')) not in hidden])


class Signals(QObject):
    done = Signal(object)
    failed = Signal(str)


class Task(QRunnable):
    def __init__(self, function):
        super().__init__(); self.function = function; self.signals = Signals()
    def run(self):
        try: self.signals.done.emit(self.function())
        except api.ServiceError as exc: self.signals.failed.emit(str(exc))
        except Exception: self.signals.failed.emit('صار خطأ غير متوقع، حاول مرة ثانية')


class Images(QObject):
    """Loads posters and logos a few at a time; newest requests first so visible items fill quickly."""
    loaded = Signal(str)

    def __init__(self, parent):
        super().__init__(parent)
        self.net = QNetworkAccessManager(self); self.cache = {}; self.queue = []; self.pending = set(); self.active = 0

    def get(self, url):
        pix = self.cache.get(url)
        return pix if pix else None

    def request(self, url):
        if not url or url in self.cache or url in self.pending: return
        self.pending.add(url); self.queue.append(url); self.pump()

    def reset_queue(self):
        for url in self.queue: self.pending.discard(url)
        self.queue = []

    def pump(self):
        while self.active < 6 and self.queue:
            url = self.queue.pop(); self.active += 1
            request = QNetworkRequest(QUrl(url))
            request.setHeader(QNetworkRequest.KnownHeaders.UserAgentHeader, api.PLAYER_USER_AGENT)
            request.setTransferTimeout(15000)
            reply = self.net.get(request)
            reply.finished.connect(lambda r=reply, u=url: self.finish(r, u))

    def finish(self, reply, url):
        self.active -= 1; self.pending.discard(url)
        pix = QPixmap()
        if reply.error() == QNetworkReply.NetworkError.NoError:
            pix.loadFromData(reply.readAll())
        reply.deleteLater()
        if not pix.isNull() and pix.height() > 420:
            pix = pix.scaledToHeight(420, Qt.TransformationMode.SmoothTransformation)
        self.cache[url] = pix if not pix.isNull() else False
        if not pix.isNull(): self.loaded.emit(url)
        self.pump()


class PosterList(QListWidget):
    """Poster grid, or a single horizontal row on the home page. Click or Enter opens an item."""
    opened = Signal(object)

    def __init__(self, kind, row=False):
        super().__init__()
        self.kind, self.row, self.payload = kind, row, []
        self.setObjectName('posters')
        self.setViewMode(QListView.ViewMode.IconMode); self.setMovement(QListView.Movement.Static)
        self.setResizeMode(QListView.ResizeMode.Adjust); self.setWordWrap(True); self.setUniformItemSizes(True)
        self.setSelectionMode(QAbstractItemView.SelectionMode.SingleSelection)
        self.setEditTriggers(QAbstractItemView.EditTrigger.NoEditTriggers)
        self.setVerticalScrollMode(QAbstractItemView.ScrollMode.ScrollPerPixel)
        self.setHorizontalScrollMode(QAbstractItemView.ScrollMode.ScrollPerPixel)
        self.viewport().setCursor(Qt.CursorShape.PointingHandCursor)
        w, h = TILES[kind]; self.tile = (w, h)
        self.setIconSize(QSize(w, h)); self.setGridSize(QSize(w + 22, h + 60)); self.setSpacing(4)
        if row:
            self.setFlow(QListView.Flow.LeftToRight); self.setWrapping(False)
            self.setVerticalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
            self.setFixedHeight(h + 60 + 26)
        self.itemClicked.connect(self.opened.emit)

    def wheelEvent(self, event):
        if not self.row:
            return super().wheelEvent(event)
        delta = event.angleDelta()
        if delta.x() or event.modifiers() & Qt.KeyboardModifier.ShiftModifier:
            bar = self.horizontalScrollBar(); bar.setValue(bar.value() - (delta.x() or delta.y())); event.accept()
        else:
            event.ignore()  # let the home page scroll vertically

    def keyPressEvent(self, event):
        if event.key() in (Qt.Key.Key_Return, Qt.Key.Key_Enter) and self.currentItem():
            self.opened.emit(self.currentItem()); return
        super().keyPressEvent(event)

    def page(self, step):
        bar = self.horizontalScrollBar(); bar.setValue(bar.value() + step * max(200, self.viewport().width() - 120))


class Hero(QFrame):
    """Large banner like the TV home: dimmed artwork, a crisp poster and the featured title."""
    def __init__(self):
        super().__init__(); self.pix = None; self.setMinimumHeight(360)

    def set_pixmap(self, pix):
        self.pix = pix; self.update()

    def paintEvent(self, event):
        p = QPainter(self)
        p.setRenderHints(QPainter.RenderHint.Antialiasing | QPainter.RenderHint.SmoothPixmapTransform)
        r = self.rect(); path = QPainterPath(); path.addRoundedRect(QRectF(r), 22, 22); p.setClipPath(path)
        p.fillRect(r, QColor(SURFACE))
        if self.pix:
            back = self.pix.scaled(r.size(), Qt.AspectRatioMode.KeepAspectRatioByExpanding, Qt.TransformationMode.SmoothTransformation)
            p.setOpacity(.35); p.drawPixmap(0, 0, back, (back.width() - r.width()) // 2, (back.height() - r.height()) // 3, r.width(), r.height()); p.setOpacity(1)
        fade = QLinearGradient(r.width(), 0, 0, 0) if self.layoutDirection() == Qt.LayoutDirection.RightToLeft else QLinearGradient(0, 0, r.width(), 0)
        fade.setColorAt(0, QColor(20, 21, 25, 250)); fade.setColorAt(.6, QColor(20, 21, 25, 190)); fade.setColorAt(1, QColor(20, 21, 25, 70))
        p.fillRect(r, QBrush(fade))
        if self.pix:
            h = r.height() - 56; poster = self.pix.scaledToHeight(h, Qt.TransformationMode.SmoothTransformation)
            w = min(poster.width(), int(h * .72)); rtl = self.layoutDirection() == Qt.LayoutDirection.RightToLeft
            target = QRectF(40 if rtl else r.width() - 40 - w, 28, w, h)
            clip = QPainterPath(); clip.addRoundedRect(target, 14, 14); p.setClipPath(clip)
            p.drawPixmap(target.toRect(), poster, poster.rect())
        p.end()


class Window(QMainWindow):
    def __init__(self, demo=False):
        super().__init__()
        self.demo = demo
        self.setWindowTitle('RAJA PRO'); self.setWindowIcon(QIcon(str(resource('assets/icon.png'))) if resource('assets/icon.png').exists() else QIcon(logo_pixmap(256)))
        self.resize(1360, 840); self.setMinimumSize(980, 640)
        self.pool = QThreadPool.globalInstance(); self.tasks = set(); self.account = None; self.session = 0
        self.data = {}; self.loading = set(); self.failed = set(); self.icons = {}
        self.mode = 'live'; self.limit = PAGE; self.filtered = []; self.series = None; self.episodes = []
        self.queue = []; self.index = -1; self.play_kind = None; self.return_to = None
        self.featured = []; self.featured_at = 0; self.was_maximized = False; self.last_cursor = QPoint(); self.last_move = time.monotonic()
        self.images = Images(self); self.images.loaded.connect(self.on_image)
        self.views = []
        self.store = store.Store(tempfile.mkdtemp(prefix='raja-pro-demo-') if demo else None)
        self.raw = {}; self.guide = None; self.guide_at = 0; self.matches = []; self.info = None
        self.detail = None; self.detail_kind = None; self.then_play = None; self.resume_at = 0; self.retries = 0; self.current = None
        self.started = False; self.trailer = ''; self.epg_cache = {}

        self.stack = QStackedWidget(); self.setCentralWidget(self.stack)
        self.stack.addWidget(self.make_login()); self.stack.addWidget(self.make_shell()); self.stack.addWidget(self.make_player())

        self.audio = QAudioOutput(self); self.audio.setVolume(.8)
        self.player = QMediaPlayer(self); self.player.setAudioOutput(self.audio); self.player.setVideoOutput(self.video)
        self.apply_picture()
        self.player.positionChanged.connect(self.on_position); self.player.durationChanged.connect(self.on_duration)
        self.player.playbackStateChanged.connect(self.on_state); self.player.mediaStatusChanged.connect(self.on_media)
        self.player.errorOccurred.connect(lambda *_: self.on_error())
        self.player.tracksChanged.connect(self.update_tracks_button)
        self.reconnect = QTimer(self); self.reconnect.setSingleShot(True); self.reconnect.timeout.connect(self.reconnect_now)
        self.stall = QTimer(self); self.stall.setSingleShot(True); self.stall.setInterval(12000); self.stall.timeout.connect(lambda: self.on_error(stalled=True))
        self.save_timer = QTimer(self); self.save_timer.setInterval(15000); self.save_timer.timeout.connect(self.save_progress); self.save_timer.start()
        self.epg_timer = QTimer(self); self.epg_timer.setInterval(30000); self.epg_timer.timeout.connect(self.update_epg); self.epg_timer.start()
        self.rotate = QTimer(self); self.rotate.setInterval(9000); self.rotate.timeout.connect(lambda: self.show_featured(self.featured_at + 1))
        self.idle = QTimer(self); self.idle.setInterval(400); self.idle.timeout.connect(self.check_idle); self.idle.start()
        self.toast_timer = QTimer(self); self.toast_timer.setSingleShot(True); self.toast_timer.timeout.connect(lambda: self.toast_label.clear())
        self.make_shortcuts()
        if not demo: QTimer.singleShot(0, self.auto_sign_in)

    # ---------- helpers ----------
    def task(self, fn, done, failed=None):
        job = Task(fn); self.tasks.add(job)
        def success(value): self.tasks.discard(job); done(value)
        def failure(message): self.tasks.discard(job); (failed or self.toast)(message)
        job.signals.done.connect(success); job.signals.failed.connect(failure); self.pool.start(job)

    def toast(self, text, seconds=7):
        self.toast_label.setText(text); self.toast_timer.start(seconds * 1000)

    def tile_icon(self, url, name, w, h, kind):
        key = (url, name[:1] if not url or not self.images.get(url) else '', w, h)
        if key in self.icons: return self.icons[key]
        canvas = QPixmap(w, h); canvas.fill(Qt.GlobalColor.transparent)
        p = QPainter(canvas); p.setRenderHints(QPainter.RenderHint.Antialiasing | QPainter.RenderHint.SmoothPixmapTransform)
        clip = QPainterPath(); clip.addRoundedRect(QRectF(0, 0, w, h), 12, 12); p.setClipPath(clip)
        grad = QLinearGradient(0, 0, w, h); grad.setColorAt(0, QColor('#33353d')); grad.setColorAt(1, QColor('#202227'))
        p.fillRect(0, 0, w, h, QBrush(grad))
        pix = self.images.get(url) if url else None
        if pix and kind == 'live':
            fit = pix.scaled(w - 28, h - 24, Qt.AspectRatioMode.KeepAspectRatio, Qt.TransformationMode.SmoothTransformation)
            p.drawPixmap((w - fit.width()) // 2, (h - fit.height()) // 2, fit)
        elif pix:
            fill = pix.scaled(w, h, Qt.AspectRatioMode.KeepAspectRatioByExpanding, Qt.TransformationMode.SmoothTransformation)
            p.drawPixmap(0, 0, fill, (fill.width() - w) // 2, (fill.height() - h) // 2, w, h)
        else:
            p.setPen(QColor(GOLD)); f = QFont('Segoe UI', 30 if kind != 'live' else 24); f.setBold(True); p.setFont(f)
            p.drawText(QRectF(0, 0, w, h), Qt.AlignmentFlag.AlignCenter, name[:1] or '•')
        p.end()
        icon = QIcon(); icon.addPixmap(canvas, QIcon.Mode.Normal); icon.addPixmap(canvas, QIcon.Mode.Selected); icon.addPixmap(canvas, QIcon.Mode.Active)
        if len(self.icons) > 4000: self.icons.clear()
        self.icons[key] = icon
        return icon

    def fill(self, view, items, kind):
        view.clear(); w, h = view.tile; view.payload = list(items)
        for i, x in enumerate(view.payload):
            k = x.get('_kind', kind); name = x.get('_label') or title_of(x); url = image_of(x, k)
            fav = '★ ' if not x.get('_label') and self.store.is_favorite(k, item_id(x, k)) else ''
            item = QListWidgetItem(fav + name); item.setData(ROLE, i); item.setData(ROLE_IMG, url); item.setData(ROLE_KIND, k)
            item.setToolTip(name); item.setTextAlignment(Qt.AlignmentFlag.AlignHCenter | Qt.AlignmentFlag.AlignTop)
            item.setIcon(self.tile_icon(url, name, w, h, k)); view.addItem(item)
            if url: self.images.request(url)

    def on_image(self, url):
        for view in self.views:
            w, h = view.tile
            for i in range(view.count()):
                item = view.item(i)
                if item.data(ROLE_IMG) == url:
                    item.setIcon(self.tile_icon(url, item.text().removeprefix('★ '), w, h, item.data(ROLE_KIND)))
        if self.featured:
            kind, x = self.featured[self.featured_at]
            if image_of(x, kind) == url: self.hero.set_pixmap(self.images.get(url))
        if self.detail and image_of(self.detail, self.detail_kind) == url:
            self.set_details_poster()

    # ---------- login ----------
    def make_login(self):
        outer = QWidget(); outer.setObjectName('loginPage'); outer.setAttribute(Qt.WidgetAttribute.WA_StyledBackground, True)
        root = QVBoxLayout(outer); root.setContentsMargins(40, 40, 40, 40); root.addStretch(1)
        row = QHBoxLayout(); row.addStretch(1)
        card = QFrame(); card.setObjectName('card'); card.setFixedWidth(460)
        v = QVBoxLayout(card); v.setContentsMargins(42, 36, 42, 32); v.setSpacing(14)
        logo = QLabel(); logo.setPixmap(logo_pixmap(104)); logo.setAlignment(Qt.AlignmentFlag.AlignCenter); v.addWidget(logo)
        brand = QLabel('RAJA PRO'); brand.setObjectName('bigBrand'); brand.setAlignment(Qt.AlignmentFlag.AlignCenter); v.addWidget(brand)
        hint = QLabel('سجّل دخولك بحساب اشتراكك'); hint.setObjectName('muted'); hint.setAlignment(Qt.AlignmentFlag.AlignCenter); v.addWidget(hint)
        v.addSpacing(6)
        self.username = QLineEdit(); self.username.setPlaceholderText('اسم المستخدم'); self.username.setLayoutDirection(Qt.LayoutDirection.LeftToRight)
        self.password = QLineEdit(); self.password.setPlaceholderText('كلمة المرور'); self.password.setEchoMode(QLineEdit.EchoMode.Password); self.password.setLayoutDirection(Qt.LayoutDirection.LeftToRight)
        self.username.returnPressed.connect(self.password.setFocus); self.password.returnPressed.connect(self.sign_in)
        v.addWidget(self.username); v.addWidget(self.password)
        self.remember = QCheckBox('تذكرني على هذا الجهاز'); self.remember.setChecked(store.can_save_passwords()); self.remember.setVisible(store.can_save_passwords())
        v.addWidget(self.remember)
        self.login_btn = QPushButton('تسجيل الدخول'); self.login_btn.setObjectName('gold'); self.login_btn.setMinimumHeight(46)
        self.login_btn.setCursor(Qt.CursorShape.PointingHandCursor); self.login_btn.clicked.connect(self.sign_in); v.addWidget(self.login_btn)
        self.login_message = QLabel(''); self.login_message.setWordWrap(True); self.login_message.setAlignment(Qt.AlignmentFlag.AlignCenter); v.addWidget(self.login_message)
        self.saved_title = QLabel('الحسابات المحفوظة'); self.saved_title.setObjectName('muted'); v.addWidget(self.saved_title)
        self.saved_box = QVBoxLayout(); self.saved_box.setSpacing(6); v.addLayout(self.saved_box)
        self.refresh_saved()
        row.addWidget(card); row.addStretch(1); root.addLayout(row); root.addStretch(1)
        return outer

    def refresh_saved(self):
        while self.saved_box.count():
            w = self.saved_box.takeAt(0).widget()
            if w: w.deleteLater()
        accounts = self.store.accounts()
        self.saved_title.setVisible(bool(accounts))
        for a in accounts:
            b = QPushButton('👤  ' + a['username']); b.setObjectName('saved'); b.setCursor(Qt.CursorShape.PointingHandCursor)
            b.clicked.connect(lambda checked=False, u=a['username']: self.sign_in_saved(u)); self.saved_box.addWidget(b)

    def auto_sign_in(self):
        user = self.store.get('last_user')
        if user and self.store.password_of(user): self.sign_in_saved(user)

    def sign_in_saved(self, user):
        password = self.store.password_of(user)
        if not password:
            self.username.setText(user); self.password.setFocus(); self.login_message.setText('اكتب كلمة المرور مرة ثانية'); return
        self.username.setText(user); self.sign_in(password)

    def sign_in(self, saved_password=None):
        user = self.username.text()
        password = saved_password if isinstance(saved_password, str) else self.password.text()
        remember = self.remember.isChecked() or isinstance(saved_password, str)
        self.login_btn.setEnabled(False); self.login_message.setText('جاري تسجيل الدخول...')
        def done(account):
            self.login_btn.setEnabled(True); self.password.clear(); self.login_message.clear()
            if remember: self.store.remember(user.strip(), password.strip())
            self.enter(account, user.strip())
        def fail(message): self.login_btn.setEnabled(True); self.login_message.setText(message)
        self.task(lambda: api.login(user, password), done, fail)

    def enter(self, account, user=None):
        self.account = account; self.session += 1; self.data = {}; self.raw = {}; self.loading = set(); self.failed = set()
        self.store.user = user or account.username; self.started = False
        if not self.demo: self.store.data['last_user'] = self.store.user if self.store.password_of(self.store.user) else ''; self.store.save()
        self.hello.setText('' if self.demo else self.store.user)
        self.stack.setCurrentIndex(1); self.go_home()
        cached = None if self.demo else self.store.read_catalog(account.server)
        if cached:
            for mode in MODES:
                pair = cached.get(mode)
                if isinstance(pair, list) and len(pair) == 2: self.raw[mode] = pair; self.apply_adult(mode); self.mode_loaded(mode)
            self.refresh_content(quiet=True)
        else:
            for mode in MODES: self.load_mode(mode)
        self.dl_stop = False; self.load_guide(); self.load_info(); QTimer.singleShot(2000, self.pump_downloads)
        if not self.demo and not getattr(self, 'update_checked', False): self.update_checked = True; QTimer.singleShot(3000, self.check_update)

    def sign_out(self):
        self.save_progress()
        self.session += 1; self.player.stop(); self.set_fullscreen(False); self.rotate.stop(); self.images.reset_queue()
        self.dl_stop = True
        if self.dl_reply: self.dl_reply.abort()
        self.store.data['last_user'] = ''; self.store.save()
        self.account = None; self.data = {}; self.raw = {}; self.series = None; self.detail = None; self.episodes = []; self.queue = []; self.featured = []; self.info = None
        for view in self.views: view.clear()
        self.refresh_saved(); self.password.clear(); self.login_message.clear(); self.stack.setCurrentIndex(0); self.username.setFocus()

    # ---------- shell: top bar + home / browse / details ----------
    def make_shell(self):
        shell = QWidget(); root = QVBoxLayout(shell); root.setContentsMargins(0, 0, 0, 0); root.setSpacing(0)
        bar = QFrame(); bar.setObjectName('topbar'); bar.setFixedHeight(68)
        h = QHBoxLayout(bar); h.setContentsMargins(24, 0, 24, 0); h.setSpacing(6)
        logo = QLabel(); logo.setPixmap(logo_pixmap(40)); h.addWidget(logo)
        brand = QLabel('RAJA PRO'); brand.setObjectName('brand'); h.addWidget(brand); h.addSpacing(28)
        self.tabs = QButtonGroup(self); self.tabs.setExclusive(True); self.tab_buttons = {}
        tabs = [('home', 'الرئيسية', 'Ctrl+1'), ('live', 'القنوات', 'Ctrl+2'), ('movie', 'الأفلام', 'Ctrl+3'), ('series', 'المسلسلات', 'Ctrl+4'),
                ('matches', 'المباريات', 'Ctrl+5'), ('downloads', 'التنزيلات', 'Ctrl+7'), ('account', 'حسابي', 'Ctrl+6')]
        actions = {'home': lambda: self.go_home(), 'matches': lambda: self.open_matches(), 'account': lambda: self.open_account(),
                   'downloads': lambda: self.open_downloads()}
        for key, text, shortcut in tabs:
            b = QPushButton(text); b.setObjectName('tab'); b.setCheckable(True); b.setCursor(Qt.CursorShape.PointingHandCursor); b.setToolTip(shortcut)
            b.clicked.connect(lambda checked=False, k=key: actions[k]() if k in actions else self.open_mode(k))
            self.tabs.addButton(b); self.tab_buttons[key] = b; h.addWidget(b)
        h.addStretch(1)
        self.global_search = QLineEdit(); self.global_search.setPlaceholderText('ابحث في الكل  (Ctrl+K)'); self.global_search.setFixedWidth(260); self.global_search.setClearButtonEnabled(True)
        self.global_timer = QTimer(self); self.global_timer.setSingleShot(True); self.global_timer.setInterval(300); self.global_timer.timeout.connect(self.run_global_search)
        self.global_search.textEdited.connect(lambda *_: self.global_timer.start()); self.global_search.returnPressed.connect(self.run_global_search); h.addWidget(self.global_search)
        self.update_btn = QPushButton(''); self.update_btn.setObjectName('gold'); self.update_btn.hide(); self.update_btn.clicked.connect(self.start_update); h.addWidget(self.update_btn)
        self.hello = QLabel(''); self.hello.setObjectName('muted'); h.addWidget(self.hello)
        out = QPushButton('خروج'); out.setCursor(Qt.CursorShape.PointingHandCursor); out.clicked.connect(self.sign_out); h.addWidget(out)
        root.addWidget(bar)
        self.pages = QStackedWidget(); root.addWidget(self.pages, 1)
        self.pages.addWidget(self.make_home()); self.pages.addWidget(self.make_browse()); self.pages.addWidget(self.make_details())
        self.pages.addWidget(self.make_search()); self.pages.addWidget(self.make_matches()); self.pages.addWidget(self.make_account())
        self.pages.addWidget(self.make_requests()); self.pages.addWidget(self.make_downloads())
        foot = QHBoxLayout(); foot.setContentsMargins(24, 4, 24, 8)
        self.toast_label = QLabel(''); self.toast_label.setObjectName('muted'); self.toast_label.setWordWrap(True); foot.addWidget(self.toast_label, 1)
        self.retry_btn = QPushButton('إعادة المحاولة'); self.retry_btn.setObjectName('link'); self.retry_btn.hide(); self.retry_btn.clicked.connect(self.retry)
        foot.addWidget(self.retry_btn); root.addLayout(foot)
        return shell

    def make_home(self):
        scroll = QScrollArea(); scroll.setWidgetResizable(True); scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        page = QWidget(); v = QVBoxLayout(page); v.setContentsMargins(28, 22, 28, 22); v.setSpacing(10)
        self.hero = Hero(); outer = QHBoxLayout(self.hero); outer.setContentsMargins(44, 36, 44, 36)
        hv = QVBoxLayout(); hv.setSpacing(10); outer.addLayout(hv, 1); outer.addSpacing(280)
        self.hero_chip = QLabel('مميز'); self.hero_chip.setObjectName('chip'); hv.addWidget(self.hero_chip, 0, Qt.AlignmentFlag.AlignLeading)
        self.hero_title = QLabel('أهلاً بك في RAJA PRO'); self.hero_title.setObjectName('heroTitle'); self.hero_title.setWordWrap(True); hv.addWidget(self.hero_title)
        self.hero_meta = QLabel('القنوات والأفلام والمسلسلات في مكان واحد'); self.hero_meta.setObjectName('muted'); self.hero_meta.setWordWrap(True); hv.addWidget(self.hero_meta)
        hv.addStretch(1)
        hb = QHBoxLayout(); hb.setSpacing(10)
        self.hero_play = QPushButton('▶  شاهد الآن'); self.hero_play.setObjectName('gold'); self.hero_play.setMinimumHeight(44); self.hero_play.setCursor(Qt.CursorShape.PointingHandCursor)
        self.hero_play.clicked.connect(self.open_featured); hb.addWidget(self.hero_play)
        prev = QPushButton('‹'); prev.setToolTip('السابق'); prev.clicked.connect(lambda: self.show_featured(self.featured_at + 1))
        nxt = QPushButton('›'); nxt.setToolTip('التالي'); nxt.clicked.connect(lambda: self.show_featured(self.featured_at - 1))
        for b in (prev, nxt): b.setFixedWidth(44); b.setMinimumHeight(44); b.setCursor(Qt.CursorShape.PointingHandCursor); hb.addWidget(b)
        hb.addStretch(1); hv.addLayout(hb)
        v.addWidget(self.hero); v.addSpacing(12)
        self.rows = {}
        for kind, text in [('continue', 'تابع المشاهدة'), ('favorites', 'المفضلة'), ('live', 'قنوات مباشرة'), ('movie', 'أحدث الأفلام'), ('series', 'أحدث المسلسلات')]:
            head = QHBoxLayout(); label = QLabel(text); label.setObjectName('section'); head.addWidget(label)
            state = QLabel('جاري التحميل...'); state.setObjectName('muted'); head.addWidget(state); head.addStretch(1)
            row = PosterList('movie' if kind in ('continue', 'favorites') else kind, row=True); row.opened.connect(lambda item, r=row: self.open_item(item, r))
            for glyph, step, tip in [('›', -1, 'السابق'), ('‹', 1, 'التالي')]:
                b = QPushButton(glyph); b.setFixedSize(36, 32); b.setToolTip(tip); b.clicked.connect(lambda checked=False, r=row, s=step: r.page(s)); head.addWidget(b)
            if kind in MODES:
                all_btn = QPushButton('عرض الكل'); all_btn.setObjectName('link'); all_btn.clicked.connect(lambda checked=False, k=kind: self.open_mode(k)); head.addWidget(all_btn)
            box = QWidget(); bv = QVBoxLayout(box); bv.setContentsMargins(0, 0, 0, 0); bv.setSpacing(4); bv.addLayout(head); bv.addWidget(row)
            v.addWidget(box); v.addSpacing(8)
            self.rows[kind] = (row, state, box); self.views.append(row)
            if kind in ('continue', 'favorites'): state.setText(''); box.hide()
        v.addStretch(1); scroll.setWidget(page)
        return scroll

    def make_browse(self):
        page = QWidget(); root = QVBoxLayout(page); root.setContentsMargins(28, 18, 28, 8); root.setSpacing(12)
        head = QHBoxLayout()
        self.heading = QLabel('القنوات'); self.heading.setObjectName('title'); head.addWidget(self.heading)
        self.count = QLabel(''); self.count.setObjectName('muted'); head.addWidget(self.count); head.addStretch(1)
        self.search = QLineEdit(); self.search.setPlaceholderText('ابحث بالاسم  (Ctrl+F)'); self.search.setFixedWidth(340); self.search.setClearButtonEnabled(True)
        self.search_timer = QTimer(self); self.search_timer.setSingleShot(True); self.search_timer.setInterval(250); self.search_timer.timeout.connect(self.apply_filters)
        self.search.textChanged.connect(lambda *_: self.search_timer.start()); head.addWidget(self.search)
        root.addLayout(head)
        body = QHBoxLayout(); body.setSpacing(18)
        self.cats = QListWidget(); self.cats.setObjectName('cats'); self.cats.setFixedWidth(270)
        self.cats.currentRowChanged.connect(lambda *_: self.apply_filters()); body.addWidget(self.cats)
        right = QVBoxLayout(); right.setSpacing(8)
        self.grids = QStackedWidget(); self.grid = {}
        for kind in MODES:
            grid = PosterList(kind); grid.opened.connect(lambda item, g=grid: self.open_item(item, g))
            self.grids.addWidget(grid); self.grid[kind] = grid; self.views.append(grid)
        right.addWidget(self.grids, 1)
        self.empty = QLabel(''); self.empty.setObjectName('muted'); self.empty.setAlignment(Qt.AlignmentFlag.AlignCenter); right.addWidget(self.empty)
        self.more = QPushButton('عرض المزيد'); self.more.clicked.connect(self.show_more); right.addWidget(self.more, 0, Qt.AlignmentFlag.AlignHCenter)
        body.addLayout(right, 1); root.addLayout(body, 1)
        return page

    def make_details(self):
        page = QWidget(); root = QVBoxLayout(page); root.setContentsMargins(28, 18, 28, 8); root.setSpacing(12)
        top = QHBoxLayout(); back = QPushButton('→  رجوع'); back.setToolTip('Esc'); back.clicked.connect(self.details_back); top.addWidget(back); top.addStretch(1); root.addLayout(top)
        body = QHBoxLayout(); body.setSpacing(28)
        self.d_poster = QLabel(); self.d_poster.setFixedSize(240, 356); self.d_poster.setAlignment(Qt.AlignmentFlag.AlignTop); body.addWidget(self.d_poster, 0, Qt.AlignmentFlag.AlignTop)
        info = QVBoxLayout(); info.setSpacing(10)
        self.d_title = QLabel(''); self.d_title.setObjectName('heroTitle'); self.d_title.setWordWrap(True); info.addWidget(self.d_title)
        self.d_meta = QLabel(''); self.d_meta.setObjectName('muted'); info.addWidget(self.d_meta)
        self.d_plot = QLabel(''); self.d_plot.setWordWrap(True); self.d_plot.setMaximumHeight(110); self.d_plot.setSizePolicy(QSizePolicy.Policy.Preferred, QSizePolicy.Policy.Maximum); info.addWidget(self.d_plot)
        self.d_cast = QLabel(''); self.d_cast.setObjectName('muted'); self.d_cast.setWordWrap(True); info.addWidget(self.d_cast)
        acts = QHBoxLayout(); acts.setSpacing(10)
        self.d_play = QPushButton('▶  تشغيل'); self.d_play.setObjectName('gold'); self.d_play.setMinimumHeight(42); self.d_play.clicked.connect(lambda: self.play_detail(resume=True))
        self.d_restart = QPushButton('↺  من البداية'); self.d_restart.clicked.connect(lambda: self.play_detail(resume=False))
        self.d_fav = QPushButton('☆  مفضلة'); self.d_fav.clicked.connect(self.toggle_detail_favorite)
        self.d_trailer = QPushButton('🎬  المقطع الدعائي'); self.d_trailer.clicked.connect(self.open_trailer)
        self.d_download = QPushButton('⬇  تنزيل'); self.d_download.setToolTip('للمشاهدة بدون إنترنت'); self.d_download.clicked.connect(self.download_detail)
        for b in (self.d_play, self.d_restart, self.d_fav, self.d_trailer, self.d_download): b.setCursor(Qt.CursorShape.PointingHandCursor); acts.addWidget(b)
        acts.addStretch(1); info.addLayout(acts)
        self.d_similar_title = QLabel('أفلام مشابهة'); self.d_similar_title.setObjectName('section'); info.addWidget(self.d_similar_title)
        self.d_similar = PosterList('movie', row=True); self.d_similar.opened.connect(lambda item: self.open_item(item, self.d_similar)); info.addWidget(self.d_similar)
        self.views.append(self.d_similar)
        self.seasons_wrap = seasons_wrap = QScrollArea(); seasons_wrap.setWidgetResizable(True); seasons_wrap.setFixedHeight(54); seasons_wrap.setVerticalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        holder = QWidget(); self.seasons_box = QHBoxLayout(holder); self.seasons_box.setContentsMargins(0, 4, 0, 4); self.seasons_box.setSpacing(8); self.seasons_box.addStretch(1)
        seasons_wrap.setWidget(holder); info.addWidget(seasons_wrap)
        self.season_group = QButtonGroup(self); self.season_group.setExclusive(True)
        self.d_episodes = PickList(); self.d_episodes.setObjectName('episodes'); self.d_episodes.opened.connect(self.play_episode_item)
        info.addWidget(self.d_episodes, 1)
        body.addLayout(info, 1); root.addLayout(body, 1)
        return page

    def make_search(self):
        scroll = QScrollArea(); scroll.setWidgetResizable(True); scroll.setHorizontalScrollBarPolicy(Qt.ScrollBarPolicy.ScrollBarAlwaysOff)
        page = QWidget(); v = QVBoxLayout(page); v.setContentsMargins(28, 18, 28, 18); v.setSpacing(8)
        self.s_heading = QLabel('البحث'); self.s_heading.setObjectName('title'); v.addWidget(self.s_heading)
        self.s_rows = {}
        for kind, text in [('live', 'القنوات'), ('movie', 'الأفلام'), ('series', 'المسلسلات')]:
            label = QLabel(text); label.setObjectName('section'); row = PosterList(kind, row=True)
            row.opened.connect(lambda item, r=row: self.open_item(item, r)); self.views.append(row)
            v.addWidget(label); v.addWidget(row); self.s_rows[kind] = (label, row)
        self.s_empty = QLabel(''); self.s_empty.setObjectName('muted'); v.addWidget(self.s_empty)
        self.s_ask = QPushButton('ما لقيت اللي تبي؟  اطلبه من المزوّد'); self.s_ask.setObjectName('link'); self.s_ask.clicked.connect(lambda: self.open_requests(self.global_search.text()))
        v.addWidget(self.s_ask, 0, Qt.AlignmentFlag.AlignLeading); v.addStretch(1)
        scroll.setWidget(page)
        return scroll

    def run_global_search(self):
        query = self.global_search.text().strip().casefold()
        if not self.account or self.stack.currentIndex() != 1: return
        if not query:
            if self.pages.currentIndex() == 3: self.go_home()
            return
        self.rotate.stop(); self.tabs.setExclusive(False)
        for b in self.tab_buttons.values(): b.setChecked(False)
        self.tabs.setExclusive(True); self.pages.setCurrentIndex(3); self.images.reset_queue()
        total = 0
        for kind, (label, row) in self.s_rows.items():
            found = [x for x in self.data.get(kind, ([], []))[1] if query in title_of(x).casefold()][:60]
            total += len(found); label.setText(f"{MODES[kind][0]}  ({len(found)})"); self.fill(row, found, kind)
            label.setVisible(bool(found)); row.setVisible(bool(found))
        self.s_heading.setText(f'نتائج البحث عن «{self.global_search.text().strip()}»')
        loading = any(m not in self.data for m in MODES)
        self.s_empty.setText('' if total else ('جاري تحميل المحتوى...' if loading else 'لا توجد نتائج'))

    def make_matches(self):
        page = QWidget(); v = QVBoxLayout(page); v.setContentsMargins(28, 18, 28, 8); v.setSpacing(10)
        head = QHBoxLayout(); t = QLabel('مباريات اليوم'); t.setObjectName('title'); head.addWidget(t)
        self.m_state = QLabel(''); self.m_state.setObjectName('muted'); head.addWidget(self.m_state); head.addStretch(1)
        again = QPushButton('تحديث'); again.clicked.connect(lambda: self.load_matches(True)); head.addWidget(again); v.addLayout(head)
        hint = QLabel('بتوقيت الرياض. اضغط على المباراة لعرض القنوات الناقلة في اشتراكك.'); hint.setObjectName('muted'); v.addWidget(hint)
        self.m_list = PickList(); self.m_list.setObjectName('episodes'); self.m_list.opened.connect(self.open_match); v.addWidget(self.m_list, 1)
        return page

    def open_matches(self):
        self.rotate.stop(); self.select_tab('matches'); self.pages.setCurrentIndex(4); self.load_matches()

    def load_matches(self, force=False):
        if self.matches and not force: return self.show_matches()
        self.m_state.setText('جاري التحميل...')
        def done(items): self.matches = items; self.show_matches()
        def fail(message): self.m_state.setText(message)
        if self.demo: QTimer.singleShot(50, lambda: done(demo_matches())); return
        self.task(lambda: api.schedule(now_ms()), done, fail)

    def show_matches(self):
        self.m_list.clear(); self.m_list.payload = list(self.matches)
        self.m_state.setText(f'{len(self.matches)} مباراة' if self.matches else 'لا توجد مباريات اليوم')
        for i, m in enumerate(self.matches):
            score = f"  {m['hs']} - {m['as']}  " if m['hs'] or m['as'] else '  ×  '
            status = {'in': '🔴 مباشر', 'post': 'انتهت'}.get(m['state'], hhmm(m['ko']))
            channels = '، '.join(m['channels'][:3])
            text = f"{status}     {m['home']}{score}{m['away']}     {m['comp']}" + (f"\n        📺 {channels}" if channels else '')
            it = QListWidgetItem(text); it.setData(ROLE, i); self.m_list.addItem(it)

    def open_match(self, item):
        i = item.data(ROLE) if item else None
        if not isinstance(i, int) or not 0 <= i < len(self.matches): return
        m = self.matches[i]
        channels = [c for c in self.data.get('live', ([], []))[1]
                    if any(set(api.guide_candidates(c.get('name', ''))) & set(api.guide_candidates(n)) for n in m['channels'])]
        if not channels: return self.toast('لم نجد القناة الناقلة في اشتراكك')
        if len(channels) == 1: return self.play('live', channels[0], channels, 0)
        self.global_search.clear(); self.pages.setCurrentIndex(3)
        for kind, (label, row) in self.s_rows.items():
            found = channels if kind == 'live' else []
            label.setText(f'القنوات الناقلة  ({len(found)})' if kind == 'live' else ''); self.fill(row, found, kind)
            label.setVisible(bool(found)); row.setVisible(bool(found))
        self.s_heading.setText(f"{m['home']} × {m['away']}"); self.s_empty.setText('')

    def make_account(self):
        scroll = QScrollArea(); scroll.setWidgetResizable(True)
        page = QWidget(); v = QVBoxLayout(page); v.setContentsMargins(28, 18, 28, 18); v.setSpacing(14)
        t = QLabel('حسابي'); t.setObjectName('title'); v.addWidget(t)
        box = QFrame(); box.setObjectName('panel'); b = QVBoxLayout(box); b.setContentsMargins(22, 18, 22, 18); b.setSpacing(8)
        self.a_user = QLabel(''); self.a_user.setObjectName('section'); b.addWidget(self.a_user)
        self.a_info = QLabel('جاري التحميل...'); self.a_info.setObjectName('muted'); self.a_info.setWordWrap(True); b.addWidget(self.a_info)
        row = QHBoxLayout()
        refresh = QPushButton('تحديث المحتوى والدليل'); refresh.setObjectName('gold'); refresh.clicked.connect(lambda: (self.refresh_content(), self.load_info())); row.addWidget(refresh)
        last = QPushButton('فتح آخر قناة'); last.clicked.connect(lambda: self.open_last_channel(force=True)); row.addWidget(last)
        req = QPushButton('طلب فيلم أو مسلسل'); req.clicked.connect(lambda: self.open_requests()); row.addWidget(req)
        row.addStretch(1); b.addLayout(row); v.addWidget(box)
        box2 = QFrame(); box2.setObjectName('panel'); c = QVBoxLayout(box2); c.setContentsMargins(22, 18, 22, 18); c.setSpacing(6)
        st = QLabel('الإعدادات'); st.setObjectName('section'); c.addWidget(st)
        self.o_adult = QCheckBox('إخفاء محتوى الكبار'); self.o_adult.toggled.connect(self.set_hide_adult); c.addWidget(self.o_adult)
        self.o_last = QCheckBox('فتح آخر قناة عند تشغيل البرنامج'); self.o_last.toggled.connect(lambda on: self.store.set('open_last_channel', on)); c.addWidget(self.o_last)
        v.addWidget(box2)
        box3 = QFrame(); box3.setObjectName('panel'); d = QVBoxLayout(box3); d.setContentsMargins(22, 18, 22, 18); d.setSpacing(6)
        sa = QLabel('الحسابات المحفوظة'); sa.setObjectName('section'); d.addWidget(sa)
        self.a_saved = QVBoxLayout(); self.a_saved.setSpacing(6); d.addLayout(self.a_saved)
        add = QPushButton('➕  إضافة حساب'); add.clicked.connect(self.add_account); d.addWidget(add, 0, Qt.AlignmentFlag.AlignLeading)
        v.addWidget(box3)
        vr = QHBoxLayout(); ver = QLabel(f'RAJA PRO للكمبيوتر — الإصدار {api.APP_VERSION}'); ver.setObjectName('muted'); vr.addWidget(ver)
        chk = QPushButton('التحقق من التحديثات'); chk.clicked.connect(lambda: self.check_update(manual=True)); vr.addWidget(chk); vr.addStretch(1); v.addLayout(vr)
        v.addStretch(1); scroll.setWidget(page)
        return scroll

    def open_account(self):
        self.rotate.stop(); self.select_tab('account'); self.pages.setCurrentIndex(5)
        for box, key in ((self.o_adult, 'hide_adult'), (self.o_last, 'open_last_channel')):
            box.blockSignals(True); box.setChecked(bool(self.store.get(key))); box.blockSignals(False)
        self.show_info(); self.show_saved_accounts(); self.load_info()

    def show_info(self):
        self.a_user.setText('' if self.demo else (self.store.user or ''))
        i = self.info
        if not i: self.a_info.setText('جاري التحميل...'); return
        status = {'active': 'فعّال', 'expired': 'منتهي', 'disabled': 'موقوف', 'banned': 'موقوف'}.get(i['status'].lower(), i['status'] or '—')
        if i['expires']:
            days = (i['expires'] - time.time()) / 86400
            exp = datetime.fromtimestamp(i['expires'], RIYADH).strftime('%Y-%m-%d') + (f'  (باقي {int(days)} يوم)' if days >= 0 else '')
        else:
            exp = 'غير محدد'
        conns = f"{i['active_connections']} من {i['max_connections']}" if i['max_connections'] else '—'
        self.a_info.setText(f'حالة الاشتراك: {status}\nينتهي في: {exp}\nالاتصالات: {conns}')

    def show_saved_accounts(self):
        while self.a_saved.count():
            w = self.a_saved.takeAt(0).widget()
            if w: w.deleteLater()
        accounts = self.store.accounts()
        if not accounts:
            n = QLabel('لا توجد حسابات محفوظة. فعّل «تذكرني» عند تسجيل الدخول.' if store.can_save_passwords() else 'حفظ الحسابات متاح على ويندوز فقط.')
            n.setObjectName('muted'); self.a_saved.addWidget(n)
        for a in accounts:
            row = QWidget(); h = QHBoxLayout(row); h.setContentsMargins(0, 0, 0, 0)
            current = a['username'] == self.store.user
            lab = QLabel(('✓  ' if current else '') + a['username']); h.addWidget(lab, 1)
            if not current:
                sw = QPushButton('تبديل'); sw.clicked.connect(lambda checked=False, u=a['username']: self.switch_account(u)); h.addWidget(sw)
            rm = QPushButton('حذف'); rm.clicked.connect(lambda checked=False, u=a['username']: self.forget_account(u)); h.addWidget(rm)
            self.a_saved.addWidget(row)

    def switch_account(self, user):
        self.sign_out(); self.sign_in_saved(user)

    def forget_account(self, user):
        self.store.forget(user); self.show_saved_accounts(); self.refresh_saved(); self.toast('حُذف الحساب من هذا الجهاز', 3)

    def add_account(self):
        self.sign_out(); self.username.clear(); self.username.setFocus()

    def set_hide_adult(self, on):
        self.store.set('hide_adult', on)
        for mode in list(self.raw): self.apply_adult(mode); self.mode_loaded(mode)

    def open_last_channel(self, force=False):
        if not force and (not self.store.get('open_last_channel') or self.stack.currentIndex() != 1): return
        iid = self.store.last_channel(); channels = self.data.get('live', ([], []))[1]
        i = next((i for i, c in enumerate(channels) if item_id(c, 'live') == str(iid)), -1) if iid else -1
        if i >= 0: self.play('live', channels[i], channels, i)
        elif force: self.toast('لا توجد قناة سابقة بعد' if not iid else 'جاري تحميل القنوات...')

    # ---------- title requests ----------
    def make_requests(self):
        scroll = QScrollArea(); scroll.setWidgetResizable(True)
        page = QWidget(); v = QVBoxLayout(page); v.setContentsMargins(28, 18, 28, 18); v.setSpacing(12)
        t = QLabel('اطلب فيلم أو مسلسل'); t.setObjectName('title'); v.addWidget(t)
        hint = QLabel('يوصل طلبك للمزوّد، وتشوف حالته هنا.'); hint.setObjectName('muted'); v.addWidget(hint)
        box = QFrame(); box.setObjectName('panel'); f = QVBoxLayout(box); f.setContentsMargins(22, 18, 22, 18); f.setSpacing(10)
        self.r_title = QLineEdit(); self.r_title.setPlaceholderText('اسم الفيلم أو المسلسل'); f.addWidget(self.r_title)
        self.r_suggest = PickList(); self.r_suggest.setObjectName('episodes'); self.r_suggest.setMaximumHeight(170); self.r_suggest.hide()
        self.r_suggest.opened.connect(self.pick_suggestion); f.addWidget(self.r_suggest)
        self.r_timer = QTimer(self); self.r_timer.setSingleShot(True); self.r_timer.setInterval(450); self.r_timer.timeout.connect(self.suggest_titles)
        self.r_title.textEdited.connect(lambda *_: (self.r_timer.start(), setattr(self, 'r_poster', '')))
        row = QHBoxLayout(); row.setSpacing(10)
        self.r_kind = QComboBox(); self.r_kind.addItem('فيلم', 'movie'); self.r_kind.addItem('مسلسل', 'series'); row.addWidget(self.r_kind)
        self.r_year = QLineEdit(); self.r_year.setPlaceholderText('السنة'); self.r_year.setFixedWidth(110); row.addWidget(self.r_year)
        self.r_seasons = QLineEdit(); self.r_seasons.setPlaceholderText('المواسم (مثلاً 1-3)'); self.r_seasons.setFixedWidth(180); row.addWidget(self.r_seasons)
        self.r_lang = QComboBox(); self.r_lang.addItem('مترجم', 'subtitled'); self.r_lang.addItem('مدبلج', 'dubbed'); row.addWidget(self.r_lang)
        row.addStretch(1); f.addLayout(row)
        self.r_kind.currentIndexChanged.connect(lambda *_: self.r_seasons.setVisible(self.r_kind.currentData() == 'series')); self.r_seasons.hide()
        send = QPushButton('إرسال الطلب'); send.setObjectName('gold'); send.setMinimumHeight(42); send.clicked.connect(self.send_request); f.addWidget(send, 0, Qt.AlignmentFlag.AlignLeading)
        self.r_state = QLabel(''); self.r_state.setObjectName('muted'); self.r_state.setWordWrap(True); f.addWidget(self.r_state)
        v.addWidget(box)
        mine = QLabel('طلباتي'); mine.setObjectName('section'); v.addWidget(mine)
        self.r_list = QListWidget(); self.r_list.setObjectName('episodes'); self.r_list.setMinimumHeight(240); v.addWidget(self.r_list, 1)
        scroll.setWidget(page); self.r_poster = ''; self.r_found = []
        return scroll

    def open_requests(self, title=''):
        self.rotate.stop(); self.tabs.setExclusive(False)
        for b in self.tab_buttons.values(): b.setChecked(False)
        self.tabs.setExclusive(True); self.pages.setCurrentIndex(6)
        if title: self.r_title.setText(title.strip()); self.r_poster = ''
        self.r_title.setFocus(); self.load_requests()

    def suggest_titles(self):
        q = self.r_title.text().strip()
        if len(q) < 2 or self.demo: self.r_suggest.hide(); return
        def done(found):
            if self.r_title.text().strip() != q: return
            self.r_found = found; self.r_suggest.clear(); self.r_suggest.payload = found
            for i, r in enumerate(found):
                kind = 'مسلسل' if 'series' in str(r.get('kind', '')).lower() or 'tv' in str(r.get('kind', '')).lower() else 'فيلم'
                it = QListWidgetItem(f"{r.get('title', '')}  ({r.get('year', '')})  ·  {kind}"); it.setData(ROLE, i); self.r_suggest.addItem(it)
            self.r_suggest.setVisible(bool(found))
        self.task(lambda: api.lookup(q), done, lambda message: self.r_suggest.hide())

    def pick_suggestion(self, item):
        i = item.data(ROLE) if item else None
        if not isinstance(i, int) or not 0 <= i < len(self.r_found): return
        r = self.r_found[i]; self.r_title.setText(str(r.get('title', ''))); self.r_year.setText(str(r.get('year', ''))[:4])
        series = 'series' in str(r.get('kind', '')).lower() or 'tv' in str(r.get('kind', '')).lower()
        self.r_kind.setCurrentIndex(1 if series else 0); self.r_poster = str(r.get('poster') or ''); self.r_suggest.hide()

    def send_request(self):
        if not self.account: return
        args = (self.r_title.text(), self.r_kind.currentData(), self.r_year.text(), self.r_seasons.text(), self.r_lang.currentData(), self.r_poster)
        self.r_state.setText('جاري الإرسال...'); account = self.account
        def done(result):
            _, again = result
            self.r_state.setText('طلبته من قبل، وهو عند المزوّد.' if again else 'تم إرسال طلبك ✓')
            self.r_title.clear(); self.r_year.clear(); self.r_seasons.clear(); self.r_poster = ''; self.load_requests()
        if self.demo: return done(({}, False))
        self.task(lambda: api.request_title(account, *args), done, lambda message: self.r_state.setText(message))

    def load_requests(self):
        if not self.account: return
        self.r_list.clear(); self.r_list.addItem('جاري التحميل...'); account = self.account
        def done(items):
            self.r_list.clear()
            if not items: self.r_list.addItem('ما عندك طلبات للحين')
            for r in items:
                text = ('📺  ' if r.get('kind') == 'series' else '🎬  ') + str(r.get('title', '')) + '     —  ' + api.REQUEST_STATUS.get(str(r.get('status')), 'جديد')
                if r.get('status') == 'rejected' and r.get('reason'): text += f"\n        {r['reason']}"
                self.r_list.addItem(text)
        if self.demo: return done([{'title': 'رحلة الصحراء', 'kind': 'movie', 'status': 'available'}, {'title': 'بيت العائلة', 'kind': 'series', 'status': 'sent'}])
        self.task(lambda: api.my_requests(account), done, lambda message: (self.r_list.clear(), self.r_list.addItem(message)))

    # ---------- offline downloads ----------
    def make_downloads(self):
        page = QWidget(); v = QVBoxLayout(page); v.setContentsMargins(28, 18, 28, 8); v.setSpacing(10)
        head = QHBoxLayout(); t = QLabel('التنزيلات'); t.setObjectName('title'); head.addWidget(t)
        self.dl_state = QLabel(''); self.dl_state.setObjectName('muted'); head.addWidget(self.dl_state); head.addStretch(1)
        folder = QPushButton('فتح المجلد'); folder.clicked.connect(lambda: QDesktopServices.openUrl(QUrl.fromLocalFile(str(self.download_dir())))); head.addWidget(folder)
        v.addLayout(head)
        hint = QLabel('الأفلام والحلقات المنزّلة تشتغل بدون إنترنت. اضغط على العنصر للتشغيل.'); hint.setObjectName('muted'); v.addWidget(hint)
        self.dl_list = PickList(); self.dl_list.setObjectName('episodes'); self.dl_list.opened.connect(self.play_download); v.addWidget(self.dl_list, 1)
        row = QHBoxLayout(); row.addStretch(1)
        stop = QPushButton('إيقاف / حذف المحدد'); stop.clicked.connect(self.remove_download); row.addWidget(stop); v.addLayout(row)
        self.dl_reply = None; self.dl_file = None; self.dl_current = None; self.dl_stop = False
        return page

    def download_dir(self):
        base = Path(tempfile.gettempdir()) / 'raja-pro-demo-videos' if self.demo else Path.home() / 'Videos' / 'RAJA PRO'
        base.mkdir(parents=True, exist_ok=True)
        return base

    def downloads(self):
        section = self.store._section('downloads'); items = section.get('items')
        return items if isinstance(items, list) else []

    def save_downloads(self, items):
        self.store._section('downloads')['items'] = items; self.store.save()

    def download_detail(self):
        if not self.account or not self.detail: return
        if self.detail_kind == 'movie':
            x = self.detail; key = self.progress_key('movie', x); title = title_of(x); ext = x.get('container_extension') or 'mp4'
            entry = {'kind': 'movie', 'stream_id': str(x.get('stream_id', '')), 'image': image_of(x, 'movie')}
            sid = x.get('stream_id')
        else:
            item = self.d_episodes.currentItem(); i = item.data(ROLE) if item else None
            if not isinstance(i, int) or not 0 <= i < len(self.d_episodes.payload): return self.toast('اختر الحلقة أولاً')
            e = self.d_episodes.payload[i]; key = self.progress_key('series', e); ext = e.get('container_extension') or 'mp4'
            title = f"{title_of(self.series)} · الموسم {e.get('season_label', '')} · الحلقة {e.get('episode_num', '')}"
            entry = {'kind': 'series', 'id': str(e.get('id', '')), 'series_id': str(self.series.get('series_id', '')), 'image': image_of(self.series, 'series')}
            sid = e.get('id')
        if any(d['key'] == key for d in self.downloads()): return self.toast('موجود في التنزيلات')
        try: url = api.stream_url(self.account, self.detail_kind, sid, ext)
        except api.ServiceError as exc: return self.toast(str(exc))
        safe = ''.join(c for c in title if c not in '\\/:*?"<>|').strip()[:120] or key.replace(':', '-')
        path = str(self.download_dir() / f'{safe}.{"".join(c for c in str(ext) if c.isalnum()) or "mp4"}')
        items = self.downloads() + [{'key': key, 'title': title, 'path': path, 'url': url, 'state': 'waiting', 'pct': 0, **entry}]
        self.save_downloads(items); self.toast('أُضيف إلى التنزيلات', 4); self.pump_downloads()

    def pump_downloads(self):
        if self.dl_reply or self.demo or self.dl_stop or not self.account: return self.show_downloads()
        nxt = next((d for d in self.downloads() if d.get('state') in ('waiting', 'running')), None)
        if not nxt: return self.show_downloads()
        part = nxt['path'] + '.part'; self.dl_file = QFile(part)
        if not self.dl_file.open(QIODevice.OpenModeFlag.WriteOnly): return self.finish_download(nxt['key'], 'failed')
        req = QNetworkRequest(QUrl(nxt['url'])); req.setHeader(QNetworkRequest.KnownHeaders.UserAgentHeader, api.PLAYER_USER_AGENT)
        req.setAttribute(QNetworkRequest.Attribute.RedirectPolicyAttribute, QNetworkRequest.RedirectPolicy.NoLessSafeRedirectPolicy)
        self.dl_current = nxt['key']; self.set_download(nxt['key'], state='running')
        reply = self.dl_reply = self.images.net.get(req)
        reply.readyRead.connect(lambda r=reply: self.dl_file.write(r.readAll()) if self.dl_file and r is self.dl_reply else None)
        reply.downloadProgress.connect(self.on_download_progress)
        reply.finished.connect(self.on_download_done)
        self.show_downloads()

    def on_download_progress(self, got, total):
        if total > 0 and self.dl_current:
            pct = int(got * 100 / total)
            d = next((d for d in self.downloads() if d['key'] == self.dl_current), None)
            if d and pct != d.get('pct'):
                d['pct'] = pct; d['size'] = total
                if pct % 5 == 0: self.save_downloads(self.downloads())
                self.show_downloads()

    def on_download_done(self):
        reply, key = self.dl_reply, self.dl_current
        if not reply: return
        ok = reply.error() == QNetworkReply.NetworkError.NoError
        if ok: self.dl_file.write(reply.readAll())
        self.dl_file.close(); part = self.dl_file.fileName(); self.dl_file = None; self.dl_reply = None; self.dl_current = None; reply.deleteLater()
        d = next((d for d in self.downloads() if d['key'] == key), None)
        if d and ok:
            try: Path(part).replace(d['path'])
            except OSError: ok = False
        elif not d:
            Path(part).unlink(missing_ok=True)
        if d and self.dl_stop: self.set_download(key, state='waiting', pct=0); Path(part).unlink(missing_ok=True)
        elif d: self.finish_download(key, 'done' if ok else 'failed')
        else: self.pump_downloads()

    def finish_download(self, key, state):
        self.set_download(key, state=state, pct=100 if state == 'done' else 0)
        if state == 'done': self.toast('اكتمل التنزيل ✓', 4)
        self.pump_downloads()

    def set_download(self, key, **values):
        items = self.downloads()
        for d in items:
            if d['key'] == key: d.update(values)
        self.save_downloads(items)

    def show_downloads(self):
        if not hasattr(self, 'dl_list'): return
        items = self.downloads(); current = self.dl_list.currentRow()
        self.dl_list.clear(); self.dl_list.payload = items
        labels = {'waiting': 'بالانتظار', 'running': 'جاري التنزيل', 'done': 'جاهز ✓', 'failed': 'فشل — اضغط للمحاولة'}
        for i, d in enumerate(items):
            size = f"   {d['size'] / 1_048_576:.0f} م.ب" if d.get('size') else ''
            pct = f" {d.get('pct', 0)}%" if d.get('state') == 'running' else ''
            it = QListWidgetItem(f"{'📺' if d.get('kind') == 'series' else '🎬'}  {d['title']}     —  {labels.get(d.get('state'), '')}{pct}{size}")
            it.setData(ROLE, i); self.dl_list.addItem(it)
        if not items: self.dl_list.addItem('ما فيه تنزيلات. افتح أي فيلم أو حلقة واضغط ⬇ تنزيل')
        if 0 <= current < self.dl_list.count(): self.dl_list.setCurrentRow(current)
        running = sum(1 for d in items if d.get('state') in ('waiting', 'running'))
        self.dl_state.setText(f'{running} قيد التنزيل' if running else '')

    def open_downloads(self):
        if not self.account: return
        self.rotate.stop(); self.select_tab('downloads'); self.pages.setCurrentIndex(7); self.pump_downloads()

    def play_download(self, item):
        i = item.data(ROLE) if item else None; items = self.downloads()
        if not isinstance(i, int) or not 0 <= i < len(items): return
        d = items[i]
        if d.get('state') == 'failed': self.set_download(d['key'], state='waiting'); return self.pump_downloads()
        if d.get('state') != 'done': return self.toast('ما خلص التنزيل للحين')
        x = {'_local': d['path'], 'name': d['title'], '_title': d['title'], 'stream_id': d.get('stream_id'), 'id': d.get('id'), 'stream_icon': d.get('image', '')}
        self.series = {'series_id': d.get('series_id'), 'name': d['title'], 'cover': d.get('image', '')} if d.get('kind') == 'series' else None
        self.play(d.get('kind', 'movie'), x, [x], 0)

    def remove_download(self):
        item = self.dl_list.currentItem(); i = item.data(ROLE) if item else None; items = self.downloads()
        if not isinstance(i, int) or not 0 <= i < len(items): return
        d = items.pop(i); self.save_downloads(items)
        if self.dl_current == d['key'] and self.dl_reply: self.dl_reply.abort()
        for p in (d['path'], d['path'] + '.part'): Path(p).unlink(missing_ok=True)
        self.toast('حُذف من التنزيلات', 3); self.pump_downloads()

    # ---------- in-app update ----------
    def check_update(self, manual=False):
        if self.demo: return
        def done(manifest):
            self.update_info = manifest
            if manifest:
                self.update_btn.setText(f"⬆  تحديث {manifest['version']}"); self.update_btn.show()
                if manual: self.start_update()
            elif manual: self.toast('عندك أحدث إصدار', 4)
        def fail(message):
            if manual: self.toast(message)
        self.task(updater.check, done, fail)

    def start_update(self):
        m = getattr(self, 'update_info', None)
        if not m: return
        notes = str(m.get('notes') or '').strip()
        ask = QMessageBox(QMessageBox.Icon.Question, 'تحديث RAJA PRO', f"الإصدار {m['version']} متوفر." + (f"\n\nالجديد:\n{notes}" if notes else '') + '\n\nيتم التنزيل ثم يعيد البرنامج تشغيل نفسه.', parent=self)
        yes = ask.addButton('تحديث الآن', QMessageBox.ButtonRole.AcceptRole); ask.addButton('لاحقاً', QMessageBox.ButtonRole.RejectRole); ask.exec()
        if ask.clickedButton() is not yes: return
        if not updater.can_install():
            QDesktopServices.openUrl(QUrl(m['url'])); return
        self.update_btn.setEnabled(False); self.update_btn.setText('جاري التنزيل...')
        bridge = Signals(); bridge.done.connect(lambda pct: self.update_btn.setText(f'جاري التنزيل {pct}%'))
        self.update_bridge = bridge
        def done(folder):
            self.save_progress(); self.player.stop()
            self.update_btn.setText('جاري التثبيت… البرنامج يقفل ويرجع يفتح خلال ثواني')
            try: updater.apply_and_restart(folder)
            except Exception as exc:
                self.update_btn.setEnabled(True); self.update_btn.setText('تعذر التثبيت، حاول مرة ثانية'); self.toast(f'تعذر التثبيت: {exc}'); return
            # Let the message show, then close completely so no file stays locked.
            QTimer.singleShot(1500, lambda: (QApplication.instance().quit(), QTimer.singleShot(500, lambda: os._exit(0))))
        def fail(message):
            self.update_btn.setEnabled(True); self.update_btn.setText(f"⬆  تحديث {m['version']}"); self.toast(message)
        self.task(lambda: updater.download(m, bridge.done.emit), done, fail)

    def select_tab(self, key):
        b = self.tab_buttons.get(key)
        if b: b.setChecked(True)

    def go_home(self):
        self.select_tab('home'); self.pages.setCurrentIndex(0)
        self.refresh_personal_rows()
        for row, _, _ in self.rows.values():
            for i in range(row.count()): self.images.request(row.item(i).data(ROLE_IMG))
        if self.featured: self.rotate.start()

    # ---------- data ----------
    def load_mode(self, mode, force=False):
        if (mode in self.data and not force) or mode in self.loading or not self.account: return
        self.loading.add(mode); self.failed.discard(mode); session = self.session; account = self.account
        _, cat_action, list_action = MODES[mode]
        def done(result):
            if session != self.session: return
            self.loading.discard(mode); self.raw[mode] = [list(result[0]), list(result[1])]; self.apply_adult(mode); self.mode_loaded(mode)
            if not self.demo and all(m in self.raw for m in MODES) and not self.loading:
                self.store.write_catalog(account.server, self.raw)
        def fail(message):
            if session != self.session: return
            self.loading.discard(mode); self.failed.add(mode)
            self.rows[mode][1].setText('تعذر التحميل') if mode not in self.data else None; self.toast(message, 12); self.retry_btn.show()
            if self.pages.currentIndex() == 1 and self.mode == mode: self.empty.setText(message); self.empty.show()
        if self.demo:
            QTimer.singleShot(50, lambda: done(demo_catalog(mode))); return
        self.task(lambda: (api.get_list(account, cat_action), api.get_list(account, list_action)), done, fail)

    def apply_adult(self, mode):
        cats, items = self.raw[mode]
        self.data[mode] = without_adult(cats, items) if self.store.get('hide_adult') else (list(cats), list(items))

    def refresh_content(self, quiet=False):
        if not self.account: return
        if not quiet: self.toast('جاري تحديث المحتوى...')
        for mode in MODES: self.load_mode(mode, force=True)
        self.load_guide(force=True)

    def load_guide(self, force=False):
        if not self.account or (self.guide and not force and time.time() - self.guide_at < 6 * 3600): return
        session = self.session
        def done(guide):
            if session != self.session: return
            self.guide, self.guide_at = guide, time.time(); self.epg_cache = {}; self.update_epg()
        if self.demo: QTimer.singleShot(50, lambda: done(demo_guide())); return
        self.task(api.panel_guide, done, lambda message: None)

    def epg_of(self, channel):
        if not self.guide: return None, None
        cache = getattr(self, 'epg_cache', None)
        if cache is None: cache = self.epg_cache = {}
        key = item_id(channel, 'live')
        if key not in cache: cache[key] = api.programmes_for(self.guide, channel, now_ms() - 6 * 3600_000)
        return api.now_and_next(cache[key], now_ms())

    def epg_text(self, channel):
        current, upcoming = self.epg_of(channel)
        parts = []
        if current: parts.append(f'الآن: {current[2]}  (باقي {max(1, (current[1] - now_ms()) // 60000)} د)')
        if upcoming: parts.append(f'التالي {hhmm(upcoming[0])}: {upcoming[2]}')
        return '   ·   '.join(parts)

    def load_info(self):
        if not self.account: return
        session, account = self.session, self.account
        def done(info):
            if session == self.session: self.info = info; self.show_info()
        if self.demo: QTimer.singleShot(50, lambda: done({'status': 'Active', 'expires': int(time.time()) + 90 * 86400, 'max_connections': 1, 'active_connections': 0})); return
        self.task(lambda: api.account_info(account), done, lambda message: None)

    def retry(self):
        self.retry_btn.hide(); self.toast_label.clear()
        for mode in list(self.failed): self.rows[mode][1].setText('جاري التحميل...'); self.load_mode(mode)
        if not self.guide: self.load_guide()

    def mode_loaded(self, mode):
        cats, items = self.data[mode]
        row, state, _ = self.rows[mode]
        picks = items[:24] if mode == 'live' else newest(items)[:24]
        self.fill(row, picks, mode); state.setText('' if picks else 'لا يوجد محتوى')
        if mode in ('movie', 'series'): self.build_featured()
        self.refresh_personal_rows()
        if self.pages.currentIndex() == 1 and self.mode == mode: self.show_browse(mode)
        if self.pages.currentIndex() == 3: self.run_global_search()
        if mode == 'live' and not self.started:
            self.started = True; QTimer.singleShot(400, self.open_last_channel)

    def build_featured(self):
        def pick(kind):
            items = newest(self.data.get(kind, ([], []))[1])
            return [(kind, x) for x in ([x for x in items if image_of(x, kind)] or items)][:4]  # prefer titles with artwork
        pools = [pick('movie'), pick('series')]
        mixed = [x for pair in zip(*pools) for x in pair] + pools[0][len(pools[1]):] + pools[1][len(pools[0]):]
        if not mixed: return
        self.featured = mixed[:8]; self.show_featured(0)
        for kind, x in self.featured: self.images.request(image_of(x, kind))
        if self.pages.currentIndex() == 0: self.rotate.start()

    def show_featured(self, index):
        if not self.featured: return
        self.featured_at = index % len(self.featured); kind, x = self.featured[self.featured_at]
        self.hero_chip.setText('فيلم' if kind == 'movie' else 'مسلسل'); self.hero_title.setText(title_of(x))
        self.hero_meta.setText('   ·   '.join(t for t in (year_of(x), rating_of(x), str(x.get('genre') or '')) if t) or ' ')
        self.hero_play.setText('▶  شاهد الآن' if kind == 'movie' else '☰  الحلقات')
        self.hero.set_pixmap(self.images.get(image_of(x, kind)))
        if self.rotate.isActive(): self.rotate.start()

    def open_featured(self):
        if not self.featured: return self.open_mode('movie')
        kind, x = self.featured[self.featured_at]
        if kind == 'series': self.open_series(x)
        else: self.play(kind, x, [x], 0)

    # ---------- browse ----------
    def open_mode(self, mode):
        if not self.account: return
        self.rotate.stop(); self.select_tab(mode); self.pages.setCurrentIndex(1); self.mode = mode
        self.heading.setText(MODES[mode][0]); self.grids.setCurrentWidget(self.grid[mode])
        if mode in self.data: self.show_browse(mode)
        else:
            self.cats.blockSignals(True); self.cats.clear(); self.cats.blockSignals(False); self.grid[mode].clear(); self.more.hide(); self.count.clear()
            self.empty.setText('جاري تحميل المحتوى...'); self.empty.show(); self.load_mode(mode)

    def show_browse(self, mode):
        cats, items = self.data[mode]; counts = Counter(str(i.get('category_id', '')) for i in items)
        self.cats.blockSignals(True); self.cats.clear()
        first = QListWidgetItem(f'كل الأقسام  ({len(items)})'); first.setData(ROLE, ''); self.cats.addItem(first)
        fav = QListWidgetItem(f'★ المفضلة  ({len(self.store.favorites(mode))})'); fav.setData(ROLE, '__fav__'); self.cats.addItem(fav)
        for c in cats:
            cid = str(c.get('category_id', ''))
            it = QListWidgetItem(f"{c.get('category_name', '')}  ({counts.get(cid, 0)})"); it.setData(ROLE, cid); self.cats.addItem(it)
        self.cats.setCurrentRow(getattr(self, 'start_row', 0)); self.start_row = 0; self.cats.blockSignals(False)
        self.search.blockSignals(True); self.search.clear(); self.search.blockSignals(False)
        self.apply_filters()

    def apply_filters(self):
        if self.mode not in self.data: return
        items = self.data[self.mode][1]; current = self.cats.currentItem(); cat = current.data(ROLE) if current else ''
        query = self.search.text().strip().casefold()
        if cat == '__fav__':
            order = {f: i for i, f in enumerate(self.store.favorites(self.mode))}
            pool = sorted([x for x in items if item_id(x, self.mode) in order], key=lambda x: order[item_id(x, self.mode)])
        else:
            pool = [x for x in items if not cat or str(x.get('category_id', '')) == cat]
        self.filtered = [x for x in pool if not query or query in title_of(x).casefold()]
        self.limit = PAGE; self.images.reset_queue(); self.render_grid()

    def show_more(self):
        self.limit += PAGE; self.render_grid()

    def render_grid(self):
        grid = self.grid[self.mode]; self.fill(grid, self.filtered[:self.limit], self.mode)
        self.count.setText(f'{len(self.filtered)} عنصر')
        self.more.setVisible(len(self.filtered) > self.limit)
        fav = (self.cats.currentItem().data(ROLE) if self.cats.currentItem() else '') == '__fav__'
        self.empty.setText('' if self.filtered else ('لا يوجد شيء في المفضلة بعد. افتح أي عنصر واضغط ☆ مفضلة' if fav else 'لا توجد نتائج')); self.empty.setVisible(not self.filtered)

    def open_item(self, item, view):
        if not item or not self.account: return
        index, kind = item.data(ROLE), item.data(ROLE_KIND)
        if not isinstance(index, int) or not 0 <= index < len(view.payload): return
        x = view.payload[index]
        if x.get('_progress'): return self.open_progress(x)
        if kind == 'series': return self.open_series(x)
        if kind == 'movie': return self.open_movie(x)
        queue = self.filtered if view in self.grid.values() else view.payload
        if view not in self.grid.values() and 'live' in self.data:
            queue = self.data['live'][1]; index = next((i for i, q in enumerate(queue) if item_id(q, 'live') == item_id(x, 'live')), -1)
            if index < 0: queue, index = [x], 0
        self.play(kind, x, queue, index)

    # ---------- personal rows: continue watching and favourites ----------
    def find(self, kind, iid):
        return next((x for x in self.data.get(kind, ([], []))[1] if item_id(x, kind) == str(iid)), None)

    def refresh_personal_rows(self):
        if not self.account: return
        cont = []
        for p in self.store.recent_progress()[:20]:
            entry = {'_progress': True, '_kind': p.get('kind', 'movie'), 'key': p['key'], 'name': p.get('title', ''),
                     'stream_icon': p.get('image', ''), 'cover': p.get('image', ''), 'series_id': p.get('series_id', ''),
                     '_label': f"{p.get('title', '')}  ·  {int(100 * p['pos'] / max(1, p['dur']))}%"}
            cont.append(entry)
        favs = []
        for kind in ('live', 'movie', 'series'):
            for iid in self.store.favorites(kind):
                x = self.find(kind, iid)
                if x: favs.append({**x, '_kind': kind})
        for key, items in (('continue', cont), ('favorites', favs)):
            row, state, box = self.rows[key]; box.setVisible(bool(items)); self.fill(row, items, 'movie')

    def open_progress(self, entry):
        p = self.store.progress(entry['key'])
        if not p: return self.refresh_personal_rows()
        if p.get('kind') == 'series':
            show = self.find('series', p.get('series_id')) or {'series_id': p.get('series_id'), 'name': p.get('series_title', ''), 'cover': p.get('image', '')}
            return self.open_series(show, then_play=p.get('episode_id'))
        x = self.find('movie', p.get('stream_id')) or {'stream_id': p.get('stream_id'), 'name': p.get('title', ''), 'stream_icon': p.get('image', ''), 'container_extension': p.get('ext', 'mp4')}
        self.play('movie', x, [x], 0)

    # ---------- series details ----------
    def show_detail(self, x, kind):
        if self.pages.currentIndex() != 2: self.return_to = self.pages.currentIndex()
        self.rotate.stop(); self.detail, self.detail_kind, self.trailer = x, kind, api.trailer_url(x.get('youtube_trailer'))
        self.d_title.setText(title_of(x)); self.d_meta.setText('   ·   '.join(t for t in (year_of(x), rating_of(x), str(x.get('genre') or '')) if t))
        self.d_plot.setText(str(x.get('plot') or x.get('description') or '')); self.set_details_poster()
        cast = [f"الإخراج: {x['director']}" if x.get('director') else '', f"التمثيل: {x['cast']}" if x.get('cast') else '']
        self.d_cast.setText('\n'.join(c for c in cast if c)); self.d_cast.setVisible(bool(self.d_cast.text()))
        self.d_trailer.setVisible(bool(self.trailer)); self.update_fav_button()
        movie = kind == 'movie'
        for w in (self.d_play, self.d_restart, self.d_similar, self.d_similar_title): w.setVisible(movie)
        self.d_download.setText('⬇  تنزيل' if movie else '⬇  تنزيل الحلقة المحددة')
        for w in (self.seasons_wrap, self.d_episodes): w.setVisible(not movie)
        url = image_of(x, kind)
        if url: self.images.request(url)
        self.pages.setCurrentIndex(2)

    def open_movie(self, x):
        self.series = None; self.show_detail(x, 'movie'); self.update_resume_button()
        same = [m for m in self.data.get('movie', ([], []))[1] if m.get('category_id') == x.get('category_id') and m is not x]
        self.fill(self.d_similar, same[:20], 'movie'); self.d_similar_title.setVisible(bool(same)); self.d_similar.setVisible(bool(same))
        session, account = self.session, self.account
        def done(info):
            if session != self.session or self.detail is not x or not info: return
            merged = {**x, **{k: v for k, v in info.items() if v and k in ('plot', 'description', 'director', 'cast', 'genre', 'rating', 'releasedate', 'youtube_trailer')}}
            if not merged.get('year') and info.get('releasedate'): merged['year'] = str(info['releasedate'])[:4]
            self.show_detail(merged, 'movie'); self.detail = x
        if not self.demo and str(x.get('stream_id', '')).isdigit():
            self.task(lambda: api.vod_info(account, x['stream_id']), done, lambda message: None)

    def progress_key(self, kind, x):
        return f"{kind}:{x.get('id') if kind == 'series' else x.get('stream_id')}"

    def update_resume_button(self):
        p = self.store.progress(self.progress_key('movie', self.detail)) if self.detail_kind == 'movie' else None
        self.d_play.setText(f"▶  تابع من {clock(p['pos'])}" if p else '▶  تشغيل'); self.d_restart.setVisible(bool(p))

    def play_detail(self, resume=True):
        if self.detail_kind != 'movie' or not self.detail: return
        if not resume: self.store.remove_progress(self.progress_key('movie', self.detail))
        self.play('movie', self.detail, [self.detail], 0)

    def update_fav_button(self):
        on = bool(self.detail) and self.store.is_favorite(self.detail_kind, item_id(self.detail, self.detail_kind))
        self.d_fav.setText('★  في المفضلة' if on else '☆  مفضلة')

    def toggle_detail_favorite(self):
        if not self.detail: return
        added = self.store.toggle_favorite(self.detail_kind, item_id(self.detail, self.detail_kind))
        self.update_fav_button(); self.toast('أُضيف إلى المفضلة' if added else 'حُذف من المفضلة', 3); self.refresh_personal_rows()

    def open_trailer(self):
        if self.trailer: QDesktopServices.openUrl(QUrl(self.trailer))

    def open_series(self, x, then_play=None):
        sid = str(x.get('series_id', ''))
        if not sid.isdigit(): return self.toast('تعذر فتح المسلسل')
        self.series = x; self.episodes = []; self.then_play = str(then_play) if then_play else None
        self.show_detail(x, 'series'); self.clear_seasons()
        self.d_episodes.clear(); self.d_episodes.addItem('جاري تحميل الحلقات...')
        session, account = self.session, self.account
        def done(episodes):
            if session != self.session or self.series is not x: return
            self.episodes = episodes; self.show_seasons()
            if self.then_play:
                target, self.then_play = self.then_play, None
                ep = next((e for e in episodes if str(e.get('id')) == target), None)
                if ep:
                    season = str(ep.get('season_label', ep.get('season', '')))
                    for b in self.season_group.buttons():
                        if b.property('season') == season: b.setChecked(True)
                    self.show_episodes(season); queue = self.d_episodes.payload
                    i = next((i for i, e in enumerate(queue) if e is ep), 0); self.play('series', ep, queue, i)
        def fail(message):
            if session == self.session and self.series is x: self.d_episodes.clear(); self.d_episodes.addItem(message)
        if self.demo: QTimer.singleShot(50, lambda: done(demo_episodes())); return
        self.task(lambda: api.get_episodes(account, sid), done, fail)

    def set_details_poster(self):
        x = self.detail; kind = self.detail_kind or 'series'; url = image_of(x, kind) if x else ''
        self.d_poster.setPixmap(self.tile_icon(url, title_of(x) if x else '', 240, 356, 'series').pixmap(240, 356))

    def clear_seasons(self):
        for b in self.season_group.buttons():
            self.season_group.removeButton(b); b.deleteLater()

    def show_seasons(self):
        self.clear_seasons()
        def order(s): return (0, int(s)) if s.isdigit() else (1, s)
        seasons = sorted({str(e.get('season_label', e.get('season', ''))) for e in self.episodes}, key=order)
        if not seasons:
            self.d_episodes.clear(); self.d_episodes.addItem('لا توجد حلقات متاحة'); return
        for s in seasons:
            b = QPushButton(f'الموسم {s}'); b.setObjectName('season'); b.setCheckable(True); b.setProperty('season', s); b.setCursor(Qt.CursorShape.PointingHandCursor)
            b.clicked.connect(lambda checked=False, season=s: self.show_episodes(season))
            self.season_group.addButton(b); self.seasons_box.insertWidget(self.seasons_box.count() - 1, b)
        self.season_group.buttons()[0].setChecked(True); self.show_episodes(seasons[0])

    def season_episodes(self, season):
        def num(e):
            try: return int(e.get('episode_num') or 0)
            except (TypeError, ValueError): return 0
        return sorted([e for e in self.episodes if str(e.get('season_label', e.get('season', ''))) == season], key=num)

    def show_episodes(self, season):
        self.d_episodes.clear(); self.d_episodes.payload = self.season_episodes(season)
        for i, e in enumerate(self.d_episodes.payload):
            info = e.get('info') if isinstance(e.get('info'), dict) else {}
            duration = str(info.get('duration') or '').strip()
            text = f"الحلقة {e.get('episode_num', '')}  ·  {title_of(e)}" + (f'    {duration}' if duration else '')
            p = self.store.progress(self.progress_key('series', e))
            if p: text += f"    ⏵ {int(100 * p['pos'] / max(1, p['dur']))}%"
            it = QListWidgetItem(text); it.setData(ROLE, i); self.d_episodes.addItem(it)
        self.d_episodes.setCurrentRow(0); self.d_episodes.setFocus()

    def play_episode_item(self, item):
        index = item.data(ROLE) if item else None
        queue = self.d_episodes.payload
        if isinstance(index, int) and 0 <= index < len(queue): self.play('series', queue[index], queue, index)

    def details_back(self):
        self.series = None; self.detail = None; back = self.return_to if self.return_to in (0, 1, 3, 4) else 0
        if back == 0: self.go_home()
        elif back == 1: self.select_tab(self.mode); self.pages.setCurrentIndex(1); self.render_grid() if self.mode in self.data else None
        else: self.pages.setCurrentIndex(back)

    # ---------- player ----------
    def make_player(self):
        page = QWidget(); self.player_page = page; page.setFocusPolicy(Qt.FocusPolicy.StrongFocus)
        v = QVBoxLayout(page); v.setContentsMargins(0, 0, 0, 0); v.setSpacing(0)
        self.p_top = QFrame(); self.p_top.setObjectName('pbar'); self.p_top.setFixedHeight(58)
        t = QHBoxLayout(self.p_top); t.setContentsMargins(18, 0, 18, 0); t.setSpacing(12)
        back = QPushButton('→  رجوع'); back.setToolTip('Esc'); back.clicked.connect(self.close_player); t.addWidget(back)
        self.p_live = QLabel('مباشر'); self.p_live.setObjectName('live'); t.addWidget(self.p_live)
        tv = QVBoxLayout(); tv.setSpacing(0)
        self.p_title = QLabel(''); self.p_title.setObjectName('section'); tv.addWidget(self.p_title)
        self.p_epg = QLabel(''); self.p_epg.setObjectName('muted'); tv.addWidget(self.p_epg); t.addLayout(tv, 1)
        self.p_note = QLabel(''); self.p_note.setObjectName('muted'); t.addWidget(self.p_note)
        self.p_fav = QPushButton('☆'); self.p_fav.setToolTip('المفضلة  (S)'); self.p_fav.clicked.connect(self.toggle_play_favorite); t.addWidget(self.p_fav)
        self.p_picture = QPushButton('الصورة ✨'); self.p_picture.setToolTip('منظّف البكسلة وتحسين الألوان الذكي  (P)'); self.p_picture.clicked.connect(self.show_picture_menu); t.addWidget(self.p_picture)
        self.p_tracks = QPushButton('الصوت والترجمة'); self.p_tracks.setToolTip('اختيار لغة الصوت والترجمة  (A)'); self.p_tracks.clicked.connect(self.show_tracks_menu); t.addWidget(self.p_tracks)
        self.p_list_btn = QPushButton('قائمة القنوات'); self.p_list_btn.setCheckable(True); self.p_list_btn.setChecked(True)
        self.p_list_btn.toggled.connect(lambda on: self.side.setVisible(on)); t.addWidget(self.p_list_btn)
        v.addWidget(self.p_top)
        mid = QHBoxLayout(); mid.setContentsMargins(0, 0, 0, 0); mid.setSpacing(0)
        self.side = PickList(); self.side.setObjectName('side'); self.side.setFixedWidth(300); self.side.opened.connect(self.play_side)
        mid.addWidget(self.side)
        self.video = QVideoWidget(); self.video.setStyleSheet('background:black;'); self.video.setSizePolicy(QSizePolicy.Policy.Expanding, QSizePolicy.Policy.Expanding)
        self.view = GLVideo(); self.sink = QVideoSink(self)
        self.sink.videoFrameChanged.connect(self.view.on_frame)
        self.sink.subtitleTextChanged.connect(lambda text: (setattr(self.view, 'subtitle', text), self.view.update()))
        self.screens = QStackedWidget(); self.screens.addWidget(self.video); self.screens.addWidget(self.view)
        mid.addWidget(self.screens, 1); v.addLayout(mid, 1)
        self.p_controls = QFrame(); self.p_controls.setObjectName('pbar'); self.p_controls.setFixedHeight(64)
        self.p_controls.setLayoutDirection(Qt.LayoutDirection.LeftToRight)
        c = QHBoxLayout(self.p_controls); c.setContentsMargins(16, 0, 16, 0); c.setSpacing(6)
        def icon_button(glyph, tip, slot):
            b = QPushButton(glyph); b.setObjectName('icon'); b.setToolTip(tip); b.setCursor(Qt.CursorShape.PointingHandCursor)
            b.setFocusPolicy(Qt.FocusPolicy.NoFocus); b.clicked.connect(slot); c.addWidget(b); return b
        self.b_prev = icon_button('', 'السابق  (PageUp)', lambda: self.step(-1))
        self.b_back = icon_button('', 'رجوع 10 ثواني  (←)', lambda: self.skip(-10000))
        self.b_play = icon_button('', 'تشغيل / إيقاف  (Space)', self.toggle_play)
        self.b_fwd = icon_button('', 'تقديم 10 ثواني  (→)', lambda: self.skip(10000))
        self.b_next = icon_button('', 'التالي  (PageDown)', lambda: self.step(1))
        self.t_pos = QLabel('0:00'); self.t_pos.setObjectName('muted'); c.addWidget(self.t_pos)
        self.seek = SeekSlider(); self.seek.moved_to.connect(self.player_seek); c.addWidget(self.seek, 1)
        self.t_dur = QLabel('0:00'); self.t_dur.setObjectName('muted'); c.addWidget(self.t_dur)
        self.b_mute = icon_button('', 'كتم الصوت  (M)', self.toggle_mute)
        self.volume = QSlider(Qt.Orientation.Horizontal); self.volume.setRange(0, 100); self.volume.setValue(80); self.volume.setFixedWidth(110)
        self.volume.setFocusPolicy(Qt.FocusPolicy.NoFocus); self.volume.valueChanged.connect(self.set_volume); c.addWidget(self.volume)
        self.b_full = icon_button('', 'ملء الشاشة  (F)', self.toggle_fullscreen)
        v.addWidget(self.p_controls)
        self.video.installEventFilter(self); self.view.installEventFilter(self)
        return page

    def play(self, kind, x, queue, index):
        if not self.account: return
        if x.get('_local'):
            if not Path(x['_local']).exists(): return self.toast('الملف غير موجود على الجهاز')
            source = QUrl.fromLocalFile(x['_local'])
        elif not self.demo:
            try:
                sid = x.get('id') if kind == 'series' else x.get('stream_id')
                source = QUrl(api.stream_url(self.account, kind, sid, x.get('container_extension', 'mp4')))
            except api.ServiceError as exc:
                return self.toast(str(exc))
        self.save_progress(); self.reconnect.stop(); self.stall.stop()
        self.rotate.stop(); self.queue, self.index, self.play_kind = list(queue), index, kind
        self.current, self.retries = x, 0
        p = self.store.progress(self.progress_key(kind, x)) if kind != 'live' else None
        self.resume_at = p['pos'] if p else 0
        if kind == 'live': self.store.set_last_channel(item_id(x, 'live'))
        self.update_play_fav(); self.p_tracks.hide()
        live = kind == 'live'
        self.p_live.setVisible(live); self.p_list_btn.setVisible(live); self.side.setVisible(live and self.p_list_btn.isChecked())
        for b in (self.b_back, self.b_fwd): b.setVisible(not live)
        self.seek.setEnabled(not live); self.t_pos.setVisible(not live); self.t_dur.setVisible(not live)
        many = len(self.queue) > 1
        self.b_prev.setVisible(many); self.b_next.setVisible(many)
        self.b_prev.setToolTip(('القناة السابقة' if live else 'الحلقة السابقة') + '  (PageUp)')
        self.b_next.setToolTip(('القناة التالية' if live else 'الحلقة التالية') + '  (PageDown)')
        if live: self.fill_side()
        name = title_of(x)
        if kind == 'series' and x.get('_title'): name = x['_title']
        elif kind == 'series' and self.series: name = f"{title_of(self.series)}  ·  الموسم {x.get('season_label', '')}  ·  الحلقة {x.get('episode_num', '')}"
        self.p_title.setText(name); self.player_note('جاري التشغيل...')
        self.update_epg()
        self.seek.setRange(0, 0); self.t_pos.setText('0:00'); self.t_dur.setText('0:00')
        self.player.stop()
        if x.get('_local') or not self.demo:
            self.player.setSource(source); self.player.play()
        if self.stack.currentIndex() != 2:
            self.stack.setCurrentIndex(2)
        self.player_page.setFocus(); self.show_bars()

    def fill_side(self):
        self.side.blockSignals(True); self.side.clear()
        for i, ch in enumerate(self.queue[:3000]):
            num = ch.get('num'); star = '★ ' if self.store.is_favorite('live', item_id(ch, 'live')) else ''
            it = QListWidgetItem(star + (f'{num}   {title_of(ch)}' if num else title_of(ch))); it.setData(ROLE, i); self.side.addItem(it)
        if 0 <= self.index < self.side.count():
            self.side.setCurrentRow(self.index); self.side.scrollToItem(self.side.currentItem(), QAbstractItemView.ScrollHint.PositionAtCenter)
        self.side.blockSignals(False)

    def play_side(self, item):
        i = item.data(ROLE)
        if isinstance(i, int) and 0 <= i < len(self.queue): self.play(self.play_kind, self.queue[i], self.queue, i)

    def step(self, delta):
        i = self.index + delta
        if self.queue and 0 <= i < len(self.queue): self.play(self.play_kind, self.queue[i], self.queue, i)

    def close_player(self):
        self.save_progress(); self.reconnect.stop(); self.stall.stop()
        self.player.stop(); self.set_fullscreen(False); self.stack.setCurrentIndex(1); self.current = None
        if self.pages.currentIndex() == 0: self.go_home()
        elif self.pages.currentIndex() == 2:
            if self.detail_kind == 'movie': self.update_resume_button()
            elif self.series and self.season_group.checkedButton(): self.show_episodes(self.season_group.checkedButton().property('season'))
            self.d_episodes.setFocus()

    # ---------- picture: pixel cleaner and smart colours (off by default, like the TV) ----------
    def apply_picture(self):
        level = int(self.store.get('pixel_cleaner') or 0); colors = bool(self.store.get('smart_colors')); upscale = bool(self.store.get('upscale'))
        cartoon = int(self.store.get('cartoon') or 0)
        self.view.level, self.view.colors, self.view.upscale, self.view.cartoon = level, colors, upscale, cartoon
        if cartoon: self.view.cartoon_failed = ''
        self.view.on_cartoon_failed = lambda: (self.store.set('cartoon', 0), self.apply_picture(), self.player_note('وضع الكرتون غير مدعوم على كرت الشاشة هذا'))
        on = bool(level or colors or upscale or cartoon)
        self.view.compare = bool(getattr(self, 'compare_on', False)) and on
        want = self.sink if on else self.video
        if self.player.videoOutput() is not want:
            self.player.setVideoOutput(want); self.view.clear(); self.view.enhancer = filters.Enhancer()
        self.screens.setCurrentWidget(self.view if on else self.video)
        self.p_picture.setText('الصورة ✨' + (' •' if on else ''))

    def show_picture_menu(self):
        menu = QMenu(self); level = int(self.store.get('pixel_cleaner') or 0)
        menu.addSection('منظّف البكسلة')
        for value, text in ((0, 'إيقاف'), (1, 'خفيف'), (2, 'متوسط'), (3, 'قوي')):
            a = menu.addAction(text); a.setCheckable(True); a.setChecked(level == value)
            a.triggered.connect(lambda checked=False, v=value: (self.store.set('pixel_cleaner', v), self.apply_picture(), self.player_note('منظّف البكسلة: ' + ('إيقاف', 'خفيف', 'متوسط', 'قوي')[v])))
        menu.addSeparator()
        menu.addSection('وضع الكرتون (Anime4K)'); cartoon = int(self.store.get('cartoon') or 0)
        for value, text in ((0, 'إيقاف'), (1080, 'رفع إلى 1080p'), (1440, 'رفع إلى 2K (1440p)')):
            a = menu.addAction(text); a.setCheckable(True); a.setChecked(cartoon == value)
            a.triggered.connect(lambda checked=False, v=value, t=text: (self.store.set('cartoon', v), self.apply_picture(), self.player_note('وضع الكرتون: ' + t)))
        menu.addSeparator()
        u = menu.addAction('رفع دقة الصورة' + ('  (وضع الكرتون يغني عنه)' if cartoon else '')); u.setCheckable(True); u.setChecked(bool(self.store.get('upscale')))
        u.triggered.connect(lambda on: (self.store.set('upscale', on), self.apply_picture(), self.player_note('رفع دقة الصورة: ' + ('يعمل' if on else 'متوقف'))))
        menu.addSeparator()
        c = menu.addAction('تحسين الألوان الذكي'); c.setCheckable(True); c.setChecked(bool(self.store.get('smart_colors')))
        c.triggered.connect(lambda on: (self.store.set('smart_colors', on), self.apply_picture(), self.player_note('تحسين الألوان: ' + ('يعمل' if on else 'متوقف'))))
        menu.addSeparator()
        k = menu.addAction('مقارنة قبل / بعد (نص الشاشة)'); k.setCheckable(True); k.setChecked(bool(getattr(self, 'compare_on', False)))
        k.triggered.connect(lambda on: (setattr(self, 'compare_on', on), self.apply_picture(), self.player_note('' if not on or self.view.compare else 'فعّل أحد خيارات الصورة أولاً')))
        menu.exec(self.p_picture.mapToGlobal(QPoint(0, self.p_picture.height())))

    # ---------- progress, guide, tracks, reconnect ----------
    def save_progress(self):
        x, kind = self.current, self.play_kind
        if not x or kind not in ('movie', 'series') or self.demo: return
        duration, position = self.player.duration(), self.player.position()
        if duration <= 0: return
        if kind == 'movie':
            entry = {'kind': 'movie', 'title': title_of(x), 'image': image_of(x, 'movie'), 'stream_id': str(x.get('stream_id', '')), 'ext': str(x.get('container_extension') or 'mp4')}
        else:
            show = self.series or {}
            entry = {'kind': 'series', 'title': f"{title_of(show)} · م{x.get('season_label', '')} ح{x.get('episode_num', '')}", 'series_title': title_of(show),
                     'image': image_of(show, 'series'), 'series_id': str(show.get('series_id', '')), 'episode_id': str(x.get('id', ''))}
        self.store.set_progress(self.progress_key(kind, x), position, duration, entry)

    def update_epg(self):
        if self.stack.currentIndex() == 2 and self.play_kind == 'live' and self.current:
            self.p_epg.setText(self.epg_text(self.current))
        else:
            self.p_epg.setText('')

    def update_play_fav(self):
        x, kind = self.current, self.play_kind
        on = bool(x) and self.store.is_favorite(kind, item_id(x, kind))
        self.p_fav.setText('★' if on else '☆'); self.p_fav.setVisible(kind in ('live', 'movie'))

    def toggle_play_favorite(self):
        if not self.current or self.play_kind not in ('live', 'movie'): return
        added = self.store.toggle_favorite(self.play_kind, item_id(self.current, self.play_kind))
        self.update_play_fav(); self.player_note('أُضيفت إلى المفضلة' if added else 'حُذفت من المفضلة')
        if self.play_kind == 'live': self.fill_side()

    def update_tracks_button(self):
        self.p_tracks.setVisible(len(self.player.audioTracks()) > 1 or len(self.player.subtitleTracks()) > 0)

    def track_name(self, meta, i, prefix):
        lang = meta.value(QMediaMetaData.Key.Language) if meta else None
        title = meta.stringValue(QMediaMetaData.Key.Title) if meta else ''
        try: lang_name = QLocale.languageToString(lang) if lang is not None and lang != QLocale.Language.AnyLanguage else ''
        except Exception: lang_name = ''
        return ' — '.join(t for t in (lang_name, title) if t) or f'{prefix} {i + 1}'

    def show_tracks_menu(self):
        menu = QMenu(self)
        audio = self.player.audioTracks(); subs = self.player.subtitleTracks()
        if audio:
            menu.addSection('الصوت') if hasattr(menu, 'addSection') else None
            for i, meta in enumerate(audio):
                a = menu.addAction(self.track_name(meta, i, 'صوت')); a.setCheckable(True); a.setChecked(i == self.player.activeAudioTrack())
                a.triggered.connect(lambda checked=False, n=i: self.player.setActiveAudioTrack(n))
        menu.addSeparator()
        off = menu.addAction('بدون ترجمة'); off.setCheckable(True); off.setChecked(self.player.activeSubtitleTrack() < 0)
        off.triggered.connect(lambda: self.player.setActiveSubtitleTrack(-1))
        for i, meta in enumerate(subs):
            a = menu.addAction('ترجمة: ' + self.track_name(meta, i, 'ترجمة')); a.setCheckable(True); a.setChecked(i == self.player.activeSubtitleTrack())
            a.triggered.connect(lambda checked=False, n=i: self.player.setActiveSubtitleTrack(n))
        menu.exec(self.p_tracks.mapToGlobal(QPoint(0, self.p_tracks.height())))

    def on_error(self, stalled=False):
        if self.stack.currentIndex() != 2 or not self.current: return
        if self.play_kind == 'live' and self.retries < 6:
            self.retries += 1; self.player_note(f'انقطع البث، إعادة الاتصال ({self.retries})...')
            self.reconnect.start(min(2000 * self.retries, 8000)); return
        if self.play_kind != 'live' and stalled: return  # films keep waiting for the buffer
        self.player_note('تعذر تشغيل هذا البث على الجهاز')

    def reconnect_now(self):
        if self.stack.currentIndex() != 2 or not self.current or self.demo: return
        source = self.player.source(); self.player.stop(); self.player.setSource(QUrl()); self.player.setSource(source); self.player.play()

    def player_note(self, text): self.p_note.setText(text)

    def toggle_play(self):
        if self.player.playbackState() == QMediaPlayer.PlaybackState.PlayingState: self.player.pause()
        else: self.player.play()

    def skip(self, ms):
        if self.play_kind != 'live' and self.player.duration() > 0:
            self.player.setPosition(max(0, min(self.player.duration(), self.player.position() + ms))); self.show_bars()

    def player_seek(self, value):
        self.player.setPosition(value); self.t_pos.setText(clock(value))

    def set_volume(self, value):
        self.audio.setVolume(value / 100); self.audio.setMuted(False); self.update_mute()

    def nudge_volume(self, delta):
        self.volume.setValue(max(0, min(100, self.volume.value() + delta))); self.player_note(f'الصوت {self.volume.value()}%'); self.show_bars()

    def toggle_mute(self):
        self.audio.setMuted(not self.audio.isMuted()); self.update_mute()

    def update_mute(self):
        self.b_mute.setText('' if self.audio.isMuted() or self.volume.value() == 0 else '')

    def on_position(self, pos):
        if not self.seek.isSliderDown(): self.seek.setValue(pos)
        self.t_pos.setText(clock(pos))

    def on_duration(self, duration):
        self.seek.setRange(0, max(0, duration)); self.t_dur.setText(clock(duration))

    def on_state(self, state):
        playing = state == QMediaPlayer.PlaybackState.PlayingState
        self.b_play.setText('' if playing else '')

    def on_media(self, status):
        S = QMediaPlayer.MediaStatus
        if status in (S.LoadingMedia, S.BufferingMedia, S.StalledMedia):
            self.player_note('جاري التحميل...')
            if status == S.StalledMedia and self.play_kind == 'live': self.stall.start()
        elif status in (S.LoadedMedia, S.BufferedMedia):
            self.stall.stop(); self.player_note('')
            if self.play_kind == 'live' and status == S.BufferedMedia: self.retries = 0
            if self.resume_at and self.player.isSeekable():
                self.player.setPosition(self.resume_at); self.player_note(f'تابع من {clock(self.resume_at)}'); self.resume_at = 0
            self.update_tracks_button()
        elif status == S.InvalidMedia: self.on_error()
        elif status == S.EndOfMedia:
            if self.play_kind == 'live': return self.on_error()
            if self.current: self.store.remove_progress(self.progress_key(self.play_kind, self.current))
            if self.play_kind == 'series' and self.index + 1 < len(self.queue): self.current = None; self.step(1)
            else: self.player_note('انتهى العرض')

    def toggle_fullscreen(self):
        self.set_fullscreen(not self.isFullScreen())

    def set_fullscreen(self, on):
        if on and not self.isFullScreen():
            self.was_maximized = self.isMaximized(); self.showFullScreen()
        elif not on and self.isFullScreen():
            self.showMaximized() if self.was_maximized else self.showNormal()
        self.b_full.setText('' if on else ''); self.show_bars()

    def show_bars(self):
        self.last_move = time.monotonic(); self.p_top.show(); self.p_controls.show(); self.player_page.unsetCursor()
        if self.play_kind == 'live' and self.p_list_btn.isChecked(): self.side.show()

    def check_idle(self):
        if self.stack.currentIndex() != 2: return
        pos = QCursor.pos()
        if pos != self.last_cursor:
            self.last_cursor = pos
            if self.p_controls.isHidden(): self.show_bars()
            else: self.last_move = time.monotonic()
        elif self.isFullScreen() and self.player.playbackState() == QMediaPlayer.PlaybackState.PlayingState and time.monotonic() - self.last_move > 3:
            if self.p_controls.isVisible():
                self.p_top.hide(); self.p_controls.hide(); self.side.hide(); self.player_page.setCursor(Qt.CursorShape.BlankCursor)

    def eventFilter(self, obj, event):
        if obj in (self.video, getattr(self, 'view', None)) and event.type() == QEvent.Type.MouseButtonDblClick:
            self.toggle_fullscreen(); return True
        return super().eventFilter(obj, event)

    # ---------- keyboard ----------
    def make_shortcuts(self):
        def on_player(fn): return lambda: fn() if self.stack.currentIndex() == 2 else None
        def on_shell(fn): return lambda: fn() if self.stack.currentIndex() == 1 else None
        keys = [
            ('Ctrl+1', on_shell(self.go_home)), ('Ctrl+2', on_shell(lambda: self.open_mode('live'))),
            ('Ctrl+3', on_shell(lambda: self.open_mode('movie'))), ('Ctrl+4', on_shell(lambda: self.open_mode('series'))),
            ('Ctrl+F', on_shell(self.focus_search)), ('Ctrl+5', on_shell(self.open_matches)), ('Ctrl+6', on_shell(self.open_account)),
            ('Ctrl+7', on_shell(lambda: self.open_downloads())),
            ('Ctrl+K', on_shell(lambda: (self.global_search.setFocus(), self.global_search.selectAll()))),
            ('S', on_player(self.toggle_play_favorite)), ('P', on_player(self.show_picture_menu)), ('A', on_player(lambda: self.show_tracks_menu() if self.p_tracks.isVisible() else None)),
            ('Space', on_player(self.toggle_play)), ('K', on_player(self.toggle_play)),
            ('Left', on_player(lambda: self.skip(-10000))), ('Right', on_player(lambda: self.skip(10000))),
            ('Up', on_player(lambda: self.nudge_volume(5))), ('Down', on_player(lambda: self.nudge_volume(-5))),
            ('M', on_player(self.toggle_mute)), ('F', on_player(self.toggle_fullscreen)), ('F11', on_player(self.toggle_fullscreen)),
            ('PgUp', on_player(lambda: self.step(-1))), ('PgDown', on_player(lambda: self.step(1))),
            ('Esc', self.escape),
        ]
        self.shortcuts = []
        for key, fn in keys:
            ctrl = key.startswith('Ctrl') or key == 'Esc'
            s = QShortcut(QKeySequence(key), self if ctrl else self.player_page)
            if not ctrl: s.setContext(Qt.ShortcutContext.WidgetWithChildrenShortcut)
            s.activated.connect(fn); self.shortcuts.append(s)

    def focus_search(self):
        if self.pages.currentIndex() != 1: self.open_mode(self.mode if self.mode in MODES else 'movie')
        self.search.setFocus(); self.search.selectAll()

    def escape(self):
        if self.stack.currentIndex() == 2:
            if self.isFullScreen(): self.set_fullscreen(False)
            else: self.close_player()
        elif self.stack.currentIndex() == 1 and self.pages.currentIndex() == 2:
            self.details_back()
        elif self.stack.currentIndex() == 1 and self.pages.currentIndex() in (3, 4, 5, 6, 7):
            self.global_search.clear(); self.go_home()

    def closeEvent(self, event):
        self.save_progress(); self.player.stop(); super().closeEvent(event)


class PickList(QListWidget):
    """A plain list that opens an item on one click or Enter."""
    opened = Signal(object)

    def __init__(self):
        super().__init__(); self.payload = []; self.itemClicked.connect(self.opened.emit); self.viewport().setCursor(Qt.CursorShape.PointingHandCursor)

    def keyPressEvent(self, event):
        if event.key() in (Qt.Key.Key_Return, Qt.Key.Key_Enter) and self.currentItem():
            self.opened.emit(self.currentItem()); return
        super().keyPressEvent(event)


class SeekSlider(QSlider):
    """Jumps to the clicked spot and seeks when released, so dragging stays smooth."""
    moved_to = Signal(int)

    def __init__(self):
        super().__init__(Qt.Orientation.Horizontal); self.setFocusPolicy(Qt.FocusPolicy.NoFocus); self.setCursor(Qt.CursorShape.PointingHandCursor)
        self.sliderReleased.connect(lambda: self.moved_to.emit(self.value()))

    def mousePressEvent(self, event):
        if event.button() == Qt.MouseButton.LeftButton and self.maximum() > 0:
            value = QStyle.sliderValueFromPosition(self.minimum(), self.maximum(), int(event.position().x()), self.width())
            self.setValue(value); self.moved_to.emit(value)
        super().mousePressEvent(event)


# ---------- offline demo data (used by --demo for interface checks without an account) ----------
def demo_catalog(mode):
    names = {'live': ['قناة الرياضة', 'قناة الأخبار', 'قناة الأطفال', 'قناة الوثائقيات', 'قناة الدراما'],
             'movie': ['رحلة الصحراء', 'المدينة الهادئة', 'آخر الليل', 'سر البحر', 'الطريق الطويل'],
             'series': ['بيت العائلة', 'أيام الحارة', 'الرحلة الكبرى', 'زمن الصقور', 'وجوه']}[mode]
    cats = [{'category_id': str(i), 'category_name': n} for i, n in enumerate(['الرئيسية', 'عربي', 'أجنبي', 'للكبار'], 1)]
    items = []
    for i in range(1, 61):
        base = {'name': f'{names[i % 5]} {i}', 'category_id': str(i % 4 + 1), 'added': str(1700000000 + i), 'num': i,
                'rating': str(i % 9 + 1), 'year': str(2000 + i % 26), 'genre': 'دراما', 'plot': 'وصف قصير للعمل يظهر هنا.'}
        base['series_id' if mode == 'series' else 'stream_id'] = i
        items.append(base)
    return cats, items


def demo_episodes():
    return [{'id': str(s * 100 + e), 'episode_num': e, 'title': f'الحلقة {e}', 'season_label': str(s), 'info': {'duration': '00:45:00'}}
            for s in (1, 2) for e in range(1, 9)]


def demo_guide():
    now = now_ms(); names = ['قناة الرياضة', 'قناة الأخبار', 'قناة الأطفال', 'قناة الوثائقيات', 'قناة الدراما']
    keys, lists = {}, []
    for i in range(1, 61):
        keys[api.guide_key(f'{names[i % 5]} {i}')] = len(lists)
        lists.append([[now - 1800_000, now + 1800_000, f'برنامج مباشر {i}'], [now + 1800_000, now + 5400_000, f'البرنامج التالي {i}']])
    return {'keys': keys, 'p': lists}


def demo_matches():
    day = (now_ms() + api.RIYADH_MS) // 86_400_000 * 86_400_000 - api.RIYADH_MS
    raw = {'comps': [{'id': 'ksa.1', 'name': 'دوري روشن السعودي'}], 'm': [
        {'id': '1', 'c': 'ksa.1', 'ko': day + 20 * 3600_000, 'h': {'n': 'الهلال'}, 'a': {'n': 'النصر'}, 'ch': ['قناة الرياضة 5']},
        {'id': '2', 'c': 'ksa.1', 'ko': day + 18 * 3600_000, 'h': {'n': 'الاتحاد'}, 'a': {'n': 'الأهلي'}, 'hs': '1', 'as': '0', 'st': 'in', 'ch': ['قناة الرياضة 10', 'قناة الرياضة 15']},
        {'id': '3', 'c': 'isr.1', 'ko': day + 19 * 3600_000, 'h': {'n': 'Maccabi'}, 'a': {'n': 'Hapoel'}}]}
    return api.parse_schedule(raw, now_ms())


def demo_picture(window):
    """A test pattern through the picture path (no video in the demo)."""
    img = QImage(1280, 720, QImage.Format.Format_RGB32); img.fill(QColor('#3a5a7a'))
    p = QPainter(img); p.setPen(QColor('white')); f = QFont('Segoe UI', 28); f.setBold(True); p.setFont(f)
    for i in range(8): p.drawText(40, 70 + i * 80, f'RAJA PRO  رفع دقة الصورة  {i}')
    p.end(); window.view.before = img if window.view.compare else None; window.view.image = img; window.view.repaint()


def picture_match(window):
    """How closely what the picture path drew matches the test pattern (1.0 = same; catches black, flipped or garbled output)."""
    v = window.view; shot = v.grabFramebuffer().convertToFormat(QImage.Format.Format_RGB32); src = v.image
    if src is None or shot.isNull(): return 'no picture'
    from glvideo import fit
    x, y, w, h = fit(src.width(), src.height(), shot.width(), shot.height())
    def arr(img, cx, cy, cw, ch):
        img = img.copy(cx, cy, cw, ch).scaled(160, 90, Qt.AspectRatioMode.IgnoreAspectRatio, Qt.TransformationMode.SmoothTransformation).convertToFormat(QImage.Format.Format_RGB32)
        a = np.frombuffer(img.constBits(), np.uint8).reshape(90, img.bytesPerLine())[:, :640].reshape(90, 160, 4)[..., :3].astype(float)
        return a.mean(2)
    a, b = arr(shot, x, y, w // 2, h), arr(src, 0, 0, src.width() // 2, src.height())  # left half: the processed side
    def corr(a, b):
        a, b = a - a.mean(), b - b.mean(); return round(float((a * b).sum() / max(1e-6, np.sqrt((a * a).sum() * (b * b).sum()))), 3)
    sizes = {k: (f.width(), f.height()) for k, f in v.fbos.items() if k in ('a4k_in', 'a4k_out', 'clean')}
    return f'{corr(a, b)} (flipped {corr(a, b[::-1])}, mean {a.mean():.0f} vs {b.mean():.0f}, std {a.std():.0f} vs {b.std():.0f}) view {v.width()}x{v.height()} dpr {v.devicePixelRatioF()} grab {shot.width()}x{shot.height()} fbos {sizes}'


def cartoon_report(window):
    img = window.view.image
    def arr(i):
        i = i.convertToFormat(QImage.Format.Format_RGB32).scaled(320, 180, Qt.AspectRatioMode.IgnoreAspectRatio, Qt.TransformationMode.SmoothTransformation)
        return np.frombuffer(i.constBits(), np.uint8).reshape(180, i.bytesPerLine())[:, :1280].reshape(180, 320, 4)[..., :3].astype(float).mean(2)
    b = arr(img)
    for name, res in zip(('restore', 'restore+x2', 'cleaner', 'cleaner+cartoon'), window.view.cartoon_test(img)):
        a = arr(res); x, y = a - a.mean(), b - b.mean(); fl = b[::-1] - b.mean()
        c = (x * y).sum() / np.sqrt((x * x).sum() * (y * y).sum()); cf = (x * fl).sum() / np.sqrt((x * x).sum() * (fl * fl).sum())
        print(f'cartoon {name}: corr {c:.3f} flipped {cf:.3f} mean {a.mean():.0f}/{b.mean():.0f} std {a.std():.0f}/{b.std():.0f}')


def run_demo(window, app, shots):
    """Walks every screen once with offline data; exits non-zero if any step raises."""
    failures = []
    sys.excepthook = lambda *exc: (failures.append(exc[1]), sys.__excepthook__(*exc))
    out = Path(shots) if shots else None
    if out: out.mkdir(parents=True, exist_ok=True)
    def shot(name): return lambda: out and window.grab().save(str(out / f'{name}.png'))
    steps = [
        shot('login'), lambda: window.enter(api.Account('https://example.com', 'demo', 'demo')), None, shot('home'),
        lambda: window.open_mode('live'), shot('channels'), lambda: window.open_mode('movie'), shot('movies'),
        lambda: window.open_mode('series'), shot('series'),
        lambda: window.open_item(window.grid['series'].item(0), window.grid['series']), None, shot('details'),
        lambda: window.play_episode_item(window.d_episodes.item(0)), shot('player'),
        lambda: window.step(1), lambda: window.toggle_fullscreen(), shot('fullscreen'), lambda: window.escape(), lambda: window.close_player(),
        lambda: window.escape(), lambda: window.go_home(), lambda: window.open_featured(), lambda: window.escape(),
        lambda: window.open_mode('live'), lambda: window.open_item(window.grid['live'].item(0), window.grid['live']), shot('live-player'),
        lambda: window.toggle_play_favorite(), lambda: window.step(1),
        lambda: (window.store.set('pixel_cleaner', 2), window.store.set('smart_colors', True), window.store.set('upscale', True), setattr(window, 'compare_on', True), window.apply_picture()), shot('player-filters'),
        lambda: (window.store.set('pixel_cleaner', 0), window.store.set('smart_colors', False), window.store.set('upscale', False), setattr(window, 'compare_on', False),
                 window.store.set('cartoon', 1440), window.apply_picture()), lambda: demo_picture(window), None,
        lambda: print('cartoon alone:', picture_match(window)),
        lambda: print('cartoon alone again:', picture_match(window)), lambda: print('cartoon alone 3rd:', picture_match(window)),
        lambda: (demo_picture(window), print('cartoon alone after new image:', picture_match(window), '| gl error', window.view.f.glGetError() if window.view.ok else '-')),
        lambda: (setattr(window, 'compare_on', True), window.apply_picture(), demo_picture(window)), None, lambda: print('cartoon + compare:', picture_match(window)),
        lambda: (window.store.set('pixel_cleaner', 2), window.apply_picture(), demo_picture(window)), None, lambda: print('cartoon + compare + cleaner:', picture_match(window)), shot('player-cartoon'),
        lambda: print('cartoon mode:', 'failed: ' + window.view.cartoon_failed if window.view.cartoon_failed else 'ran', '| match with source:', picture_match(window)), lambda: print('gpu self-test:', window.view.self_test()), lambda: cartoon_report(window), lambda: (window.store.set('cartoon', 0), window.apply_picture()),
        lambda: demo_picture(window), None, shot('player-gpu-picture'), lambda: print('gpu picture path:', 'on' if window.view.ok else 'off (CPU fallback)', '| match with source:', picture_match(window)),
        lambda: setattr(window, 'compare_on', False),
        lambda: (window.store.set('pixel_cleaner', 0), window.store.set('smart_colors', False), window.store.set('upscale', False), window.apply_picture()), lambda: window.escape(),
        lambda: window.open_mode('movie'), lambda: window.open_item(window.grid['movie'].item(0), window.grid['movie']), None, shot('movie-details'),
        lambda: window.toggle_detail_favorite(), lambda: window.play_detail(), lambda: window.escape(), lambda: window.escape(),
        lambda: window.open_mode('movie'), lambda: window.cats.setCurrentRow(1), None, shot('favorites'),
        lambda: window.go_home(), None, shot('home-favorites'),
        lambda: (window.global_search.setText('1'), window.run_global_search()), None, shot('search'),
        lambda: window.open_item(window.s_rows['live'][1].item(0), window.s_rows['live'][1]), lambda: window.escape(), lambda: window.escape(),
        lambda: window.open_matches(), None, shot('matches'), lambda: window.open_match(window.m_list.item(0)), None, shot('match-channels'),
        lambda: window.escape(), lambda: window.escape(),
        lambda: window.open_account(), None, shot('account'), lambda: window.o_adult.setChecked(False), lambda: window.o_adult.setChecked(True),
        lambda: window.open_last_channel(force=True), lambda: window.escape(),
        lambda: window.open_requests('سر البحر'), None, shot('requests'), lambda: window.send_request(), None,
        lambda: window.open_mode('movie'), lambda: window.open_item(window.grid['movie'].item(2), window.grid['movie']), lambda: window.download_detail(),
        lambda: window.open_downloads(), None, shot('downloads'), lambda: window.dl_list.setCurrentRow(0), lambda: window.remove_download(),
        lambda: window.escape(), lambda: window.sign_out(),
    ]
    def run(i=0):
        if i < len(steps):
            if steps[i]:
                try: steps[i]()
                except Exception as exc: failures.append(exc); import traceback; traceback.print_exc()
            QTimer.singleShot(300, lambda: run(i + 1))
        else:
            print('demo ok' if not failures else f'demo failed: {len(failures)} error(s)'); app.exit(1 if failures else 0)
    QTimer.singleShot(300, run)


if __name__ == '__main__':
    if '--apply-test' in sys.argv:  # build check: the update helper swaps files and restarts the app
        updater.apply_and_restart(Path(sys.argv[sys.argv.index('--apply-test') + 1]).resolve()); sys.exit(0)
    if '--panel-check' in sys.argv:
        output = Path(sys.argv[sys.argv.index('--panel-check') + 1])
        try:
            status, body = api.request_json(api.PANEL + '/api/version', service='لوحة راجا')
            if not 200 <= status < 300 or not isinstance(body, dict):
                raise api.ServiceError('invalid response', 'response')
            output.write_text('ok', encoding='utf-8')
            sys.exit(0)
        except api.ServiceError as e:
            output.write_text('failure:' + e.code, encoding='utf-8')
            sys.exit(1)
    app = QApplication(sys.argv); app.setStyleSheet(STYLE); app.setFont(QFont('Segoe UI', 11)); app.setLayoutDirection(Qt.LayoutDirection.RightToLeft)
    demo = '--demo' in sys.argv
    window = Window(demo=demo); window.show()
    if demo:
        shots = sys.argv[sys.argv.index('--screenshots') + 1] if '--screenshots' in sys.argv else None
        run_demo(window, app, shots)
    elif '--smoke-test' in sys.argv:
        QTimer.singleShot(1200, app.quit)
    sys.exit(app.exec())
