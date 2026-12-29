"""Capture the four bundled albums on a clean emulator without Ktor."""
from pathlib import Path
import subprocess
import time
import xml.etree.ElementTree as ET


def adb(*args):
    return subprocess.check_output(['adb', *args])


def wait_for_page(expected, *, grid=False):
    for _ in range(20):
        adb('shell', 'uiautomator', 'dump', '/sdcard/window.xml')
        xml = adb('shell', 'cat', '/sdcard/window.xml').decode()
        root = ET.fromstring(xml)
        texts = [node.get('text') for node in root.iter('node')]
        # On the grid "Albums" appears in both the heading and the navigation bar.
        if expected.issubset(texts) and (not grid or texts.count('Albums') == 2):
            return root, xml
        time.sleep(1)
    raise RuntimeError(f'Missing album screen or metadata: {expected}')


output = Path('preview-output')
output.mkdir(exist_ok=True)
adb('install', '-r', 'app/build/outputs/apk/debug/app-debug.apk')
adb('shell', 'am', 'start', '-W', '-n', 'com.keino.minispotify/.MainActivity')
albums = {'Hexagonal', 'Still Fantasy', 'Dangerous', 'Kite'}
root, xml = wait_for_page({'MelodyNest', 'Featured albums', 'Favorites', 'Albums'} | albums)
(output / 'feed.png').write_bytes(adb('exec-out', 'screencap', '-p'))
(output / 'feed.xml').write_text(xml, encoding='utf-8')
tab = root.find(".//node[@text='Albums']")
left, top, right, bottom = map(int, tab.get('bounds').strip('[]').replace('][', ',').split(','))
adb('shell', 'input', 'tap', str((left + right) // 2), str((top + bottom) // 2))
artists = {'Jay Chou', 'Leessang', 'Stefanie Sun', 'Michael Jackson'}
_, xml = wait_for_page(artists | albums, grid=True)
(output / 'albums.png').write_bytes(adb('exec-out', 'screencap', '-p'))
(output / 'ui.xml').write_text(xml, encoding='utf-8')
print('Captured the offline Feed and Albums screens.')
