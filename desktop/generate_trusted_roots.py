"""Embed Mozilla's CA roots in the desktop executable during build.

The generated file is kept out of version control. Source and build environments
install the pinned certifi package first; the executable remains replaceable on
older preview installs without requiring additional data files.
"""
from pathlib import Path
import certifi

pem = Path(certifi.where()).read_text(encoding='ascii')
if '-----BEGIN CERTIFICATE-----' not in pem:
    raise RuntimeError('The trusted root bundle is missing')
Path(__file__).with_name('trusted_roots.py').write_text(
    '# Generated from the certifi Mozilla CA bundle; do not edit.\nCA_CERTIFICATES = ' + repr(pem) + '\n',
    encoding='utf-8',
)
