import sys
from PySide6.QtCore import QObject, QRunnable, QThreadPool, QTimer, QUrl, Qt, Signal
from PySide6.QtGui import QFont, QKeySequence, QShortcut
from PySide6.QtWidgets import (QApplication, QComboBox, QFrame, QHBoxLayout, QLabel, QLineEdit,
    QListWidget, QListWidgetItem, QMainWindow, QPushButton, QSlider, QStackedWidget,
    QVBoxLayout, QWidget)
from PySide6.QtMultimedia import QAudioOutput, QMediaPlayer
from PySide6.QtMultimediaWidgets import QVideoWidget
import api

STYLE = '''
QWidget {background:#0c1017;color:#f2f2ee;font-family:Segoe UI;font-size:14px;}
QFrame#card {background:#151c26;border:1px solid #2d3340;border-radius:16px;}
QLabel#brand {color:#f0c95a;font-size:30px;font-weight:800;}
QLabel#title {font-size:22px;font-weight:700;}
QLabel#muted {color:#aeb6bf;}
QLineEdit,QListWidget,QComboBox {background:#171f2b;border:1px solid #343d4a;border-radius:9px;padding:9px;}
QListWidget::item {padding:11px;border-bottom:1px solid #29303a;}
QListWidget::item:selected {background:#806516;color:white;border-radius:5px;}
QPushButton {background:#232d3a;border:1px solid #394452;border-radius:9px;padding:10px 18px;font-weight:600;}
QPushButton:hover {background:#344252;} QPushButton:disabled {color:#6c737c;}
QPushButton#gold {background:#d7b03f;color:#101010;border:0;}
QPushButton#gold:hover {background:#f1ce65;}
QSlider::groove:horizontal {height:5px;background:#505864;border-radius:2px;}
QSlider::handle:horizontal {width:14px;margin:-5px 0;background:#edc752;border-radius:7px;}
'''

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

class Window(QMainWindow):
    def __init__(self):
        super().__init__()
        self.setWindowTitle('RAJA PRO | Windows')
        self.resize(1280, 800); self.setMinimumSize(760, 560)
        self.pool = QThreadPool.globalInstance(); self.tasks = set(); self.account = None
        self.mode = 'live'; self.catalog = []; self.episodes = []; self.limit = 500; self.generation = 0
        self.stack = QStackedWidget(); self.setCentralWidget(self.stack)
        self.stack.addWidget(self.make_login()); self.stack.addWidget(self.make_library())
        self.audio = QAudioOutput(self); self.audio.setVolume(.8)
        self.player = QMediaPlayer(self); self.player.setAudioOutput(self.audio); self.player.setVideoOutput(self.video)
        self.player.positionChanged.connect(self.on_position); self.player.durationChanged.connect(self.on_duration)
        self.player.errorOccurred.connect(lambda *_: self.set_status('تعذر تشغيل هذا البث على الجهاز'))

    def task(self, fn, done, failed=None):
        job = Task(fn); self.tasks.add(job)
        def success(value):
            self.tasks.discard(job); done(value)
        def failure(message):
            self.tasks.discard(job)
            (failed or self.set_status)(message)
        job.signals.done.connect(success); job.signals.failed.connect(failure); self.pool.start(job)

    def make_login(self):
        outer = QWidget(); root = QVBoxLayout(outer); root.setContentsMargins(40,40,40,40)
        root.addStretch(1)
        row = QHBoxLayout(); row.addStretch(1)
        card = QFrame(); card.setObjectName('card'); card.setMaximumWidth(520)
        v = QVBoxLayout(card); v.setContentsMargins(38,32,38,32); v.setSpacing(15)
        brand = QLabel('RAJA PRO'); brand.setObjectName('brand'); brand.setAlignment(Qt.AlignmentFlag.AlignCenter); v.addWidget(brand)
        title = QLabel('مشاهدتك تبدأ من هنا'); title.setObjectName('title'); title.setAlignment(Qt.AlignmentFlag.AlignCenter); v.addWidget(title)
        hint = QLabel('سجّل دخولك بحساب اشتراكك'); hint.setObjectName('muted'); hint.setAlignment(Qt.AlignmentFlag.AlignCenter); v.addWidget(hint)
        self.username = QLineEdit(); self.username.setPlaceholderText('اسم المستخدم'); self.username.setLayoutDirection(Qt.LayoutDirection.LeftToRight)
        self.password = QLineEdit(); self.password.setPlaceholderText('كلمة المرور'); self.password.setEchoMode(QLineEdit.EchoMode.Password); self.password.setLayoutDirection(Qt.LayoutDirection.LeftToRight)
        self.password.returnPressed.connect(self.sign_in)
        v.addWidget(self.username); v.addWidget(self.password)
        self.login_btn = QPushButton('تسجيل الدخول'); self.login_btn.setObjectName('gold'); self.login_btn.clicked.connect(self.sign_in); v.addWidget(self.login_btn)
        self.login_message = QLabel(''); self.login_message.setWordWrap(True); self.login_message.setAlignment(Qt.AlignmentFlag.AlignCenter); v.addWidget(self.login_message)
        row.addWidget(card); row.addStretch(1); root.addLayout(row); root.addStretch(1)
        return outer

    def make_library(self):
        page = QWidget(); root = QVBoxLayout(page); root.setContentsMargins(22,18,22,18); root.setSpacing(12)
        header = QHBoxLayout(); brand = QLabel('RAJA PRO'); brand.setObjectName('brand'); header.addWidget(brand); header.addStretch()
        for text, mode in [('القنوات','live'),('الأفلام','movie'),('المسلسلات','series')]:
            btn = QPushButton(text); btn.clicked.connect(lambda checked=False, m=mode: self.open_mode(m)); header.addWidget(btn)
        out = QPushButton('خروج'); out.clicked.connect(self.sign_out); header.addWidget(out); root.addLayout(header)
        content = QHBoxLayout(); root.addLayout(content, 1)
        left = QVBoxLayout(); content.addLayout(left, 3)
        self.video = QVideoWidget(); self.video.setMinimumHeight(270); left.addWidget(self.video, 1)
        self.escape_video = QShortcut(QKeySequence('Esc'), self.video); self.escape_video.activated.connect(lambda: self.video.setFullScreen(False))
        self.now = QLabel('اختر قناة أو فيلماً لبدء المشاهدة'); self.now.setObjectName('title'); self.now.setWordWrap(True); left.addWidget(self.now)
        controls = QHBoxLayout(); self.play_btn = QPushButton('إيقاف مؤقت'); self.play_btn.clicked.connect(self.toggle_play); controls.addWidget(self.play_btn)
        self.seek = QSlider(Qt.Orientation.Horizontal); self.seek.sliderMoved.connect(lambda v: self.player.setPosition(v)); controls.addWidget(self.seek, 1)
        self.full = QPushButton('ملء الشاشة'); self.full.clicked.connect(lambda: self.video.setFullScreen(not self.video.isFullScreen())); controls.addWidget(self.full)
        left.addLayout(controls)
        right = QVBoxLayout(); content.addLayout(right, 2)
        self.heading = QLabel('القنوات'); self.heading.setObjectName('title'); right.addWidget(self.heading)
        self.categories = QComboBox(); self.categories.currentIndexChanged.connect(self.apply_filters); right.addWidget(self.categories)
        self.search = QLineEdit(); self.search.setPlaceholderText('ابحث بالاسم'); self.search.textChanged.connect(self.apply_filters); right.addWidget(self.search)
        self.items = QListWidget(); self.items.itemDoubleClicked.connect(self.select_item); right.addWidget(self.items,1)
        self.open_btn = QPushButton('فتح المحدد'); self.open_btn.setObjectName('gold'); self.open_btn.clicked.connect(lambda: self.select_item(self.items.currentItem())); right.addWidget(self.open_btn)
        self.more = QPushButton('عرض المزيد'); self.more.clicked.connect(self.show_more); right.addWidget(self.more)
        self.status = QLabel(''); self.status.setObjectName('muted'); self.status.setWordWrap(True); root.addWidget(self.status)
        return page

    def set_status(self, text): self.status.setText(text)

    def sign_in(self):
        user, password = self.username.text(), self.password.text()
        self.login_btn.setEnabled(False); self.login_message.setText('جاري تسجيل الدخول...')
        def done(account):
            self.login_btn.setEnabled(True); self.password.clear(); self.account = account; self.stack.setCurrentIndex(1); self.open_mode('live')
        def fail(message): self.login_btn.setEnabled(True); self.login_message.setText(message)
        self.task(lambda: api.login(user, password), done, fail)

    def sign_out(self):
        self.generation += 1; self.player.stop(); self.account = None; self.catalog = []; self.episodes = []
        self.items.clear(); self.password.clear(); self.login_message.clear(); self.stack.setCurrentIndex(0)

    def open_mode(self, mode):
        if not self.account: return
        self.generation += 1; generation = self.generation; self.mode = mode; self.episodes = []; self.limit = 500
        title, cat_action, list_action = {
            'live': ('القنوات','get_live_categories','get_live_streams'),
            'movie': ('الأفلام','get_vod_categories','get_vod_streams'),
            'series': ('المسلسلات','get_series_categories','get_series')
        }[mode]
        self.heading.setText(title); self.set_status('جاري تحميل المحتوى...'); self.items.clear(); self.categories.clear(); self.search.clear()
        account = self.account
        def get(): return api.get_list(account, cat_action), api.get_list(account, list_action)
        def done(result):
            if generation != self.generation: return
            categories, items = result
            # Keep the TV app's default of hiding adult categories.
            blocked = ('adult','xxx','18+','+18','porn','للكبار','كبار فقط')
            hidden = {str(c.get('category_id','')) for c in categories if any(w in str(c.get('category_name','')).lower() for w in blocked)}
            categories = [c for c in categories if str(c.get('category_id','')) not in hidden]
            self.catalog = [i for i in items if str(i.get('category_id','')) not in hidden]
            self.categories.blockSignals(True); self.categories.clear(); self.categories.addItem('كل الأقسام', '')
            for c in categories: self.categories.addItem(str(c.get('category_name','')), str(c.get('category_id','')))
            self.categories.blockSignals(False); self.apply_filters()
        def fail(msg):
            if generation == self.generation: self.set_status(msg)
        self.task(get, done, fail)

    def apply_filters(self, *_):
        self.limit = 500; self.render_list()
    def show_more(self): self.limit += 500; self.render_list()
    def render_list(self):
        self.items.clear(); query = self.search.text().strip().casefold(); cat = self.categories.currentData()
        if self.episodes:
            data = self.episodes
        else:
            data = [x for x in self.catalog if not cat or str(x.get('category_id','')) == cat]
        matches = [x for x in data if query in str(x.get('name', x.get('title',''))).casefold()]
        for x in matches[:self.limit]:
            title = str(x.get('name', x.get('title', 'بدون عنوان')))
            if self.episodes: title = 'الموسم ' + str(x.get('season_label', x.get('season',''))) + ' · ' + title
            item = QListWidgetItem(title); item.setData(Qt.ItemDataRole.UserRole, x); self.items.addItem(item)
        self.more.setVisible(len(matches) > self.limit)
        self.set_status('المعروض: %s من %s — اضغط مرتين على العنصر أو اختر «فتح المحدد»' % (min(len(matches), self.limit), len(matches)))

    def select_item(self, selected):
        if not selected or not self.account: return
        item = selected.data(Qt.ItemDataRole.UserRole); name = selected.text()
        if self.mode == 'series' and not self.episodes:
            sid = str(item.get('series_id','')); generation = self.generation; account = self.account
            if not sid.isdigit(): self.set_status('تعذر فتح المسلسل'); return
            self.set_status('جاري تحميل الحلقات...')
            def done(episodes):
                if generation != self.generation: return
                self.episodes = episodes
                if not episodes: self.set_status('لا توجد حلقات متاحة'); return
                self.categories.blockSignals(True); self.categories.clear(); self.categories.addItem('الحلقات — للعودة اضغط المسلسلات', ''); self.categories.blockSignals(False)
                self.search.clear(); self.render_list()
            self.task(lambda: api.get_episodes(account, sid), done); return
        try:
            kind = 'series' if self.episodes else self.mode
            sid = item.get('id') if kind == 'series' else item.get('stream_id')
            url = api.stream_url(self.account, kind, sid, item.get('container_extension','mp4'))
        except api.ServiceError as exc: self.set_status(str(exc)); return
        self.player.stop(); self.player.setSource(QUrl(url)); self.player.play(); self.play_btn.setText('إيقاف مؤقت'); self.now.setText(name); self.set_status('جاري التشغيل...')

    def toggle_play(self):
        if self.player.playbackState() == QMediaPlayer.PlaybackState.PlayingState:
            self.player.pause(); self.play_btn.setText('تشغيل')
        else:
            self.player.play(); self.play_btn.setText('إيقاف مؤقت')
    def on_position(self, pos):
        if not self.seek.isSliderDown(): self.seek.setValue(pos)
    def on_duration(self, duration): self.seek.setRange(0, duration); self.seek.setEnabled(duration > 0)
    def closeEvent(self, event): self.player.stop(); super().closeEvent(event)

if __name__ == '__main__':
    if '--panel-check' in sys.argv:
        from pathlib import Path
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
    window = Window(); window.show()
    if '--smoke-test' in sys.argv: QTimer.singleShot(1200, app.quit)
    sys.exit(app.exec())
