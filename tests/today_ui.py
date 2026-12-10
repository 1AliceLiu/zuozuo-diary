"""Check the current Today UI on the local emulator without changing diary data."""
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET

ADB = Path('C:/Users/admin/AppData/Local/Android/Sdk/platform-tools/adb.exe')
OUT = Path(__file__).resolve().parents[1] / 'build'


def adb(*args):
    return subprocess.check_output([str(ADB), '-s', 'emulator-5580', *args])


def tree():
    adb('shell', 'uiautomator dump /data/local/tmp/today-preview.xml')
    return ET.fromstring(adb('shell', 'cat /data/local/tmp/today-preview.xml'))


def tap(node):
    x, y, right, bottom = map(int, re.findall(r'\d+', node.get('bounds')))
    adb('shell', f'input tap {(x+right)//2} {(y+bottom)//2}')


def click(text):
    tap(next(n for n in tree().iter('node') if n.get('text') == text or n.get('content-desc') == text))


def run():
    adb('shell', 'am start -W -n com.zuozuo.diary/.MainActivity')
    click('今天')
    root = tree()
    text = ET.tostring(root, encoding='unicode')
    assert '已记录投喂：' in text, 'Select a pet before running this check'
    for removed in ('每日目标：', '已记录摄入：', '热量差额', '计算依据 / 如何设置目标', '照护提醒', '每周称重提醒', '＋ 添加提醒'):
        assert removed not in text, removed
    OUT.joinpath('today-preview.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    rows = []
    for _ in range(12):
        root = tree()
        current = [n for n in root.iter('node') if '，查看详情' in n.get('content-desc', '')]
        rows.extend(n.get('content-desc') for n in current if n.get('content-desc') not in rows)
        if current:
            tap(current[0])
            assert any(n.get('text') == '编辑' for n in tree().iter('node')), 'Timeline opens detail'
            click('关闭')
            break
        adb('shell', 'input swipe 210 740 210 320 250')
    assert rows, 'Add a record today before running this check'
    assert rows == sorted(rows, reverse=True), 'Newest records first'
    click('记录')
    for _ in range(12):
        if any('，查看详情' in n.get('content-desc', '') for n in tree().iter('node')):
            break
        adb('shell', 'input swipe 210 740 210 320 250')
    else:
        raise AssertionError('Records page must show the timeline too')
    click('今天')
    print('PASS: compact summary, hidden reminders, timeline detail and records timeline; diary data untouched')


if __name__ == '__main__':
    run()
