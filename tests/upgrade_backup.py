"""Compare real emulator backups before and after an in-place APK update."""
import io
import json
import subprocess
import sys
import time
import zipfile
from today_ui import adb, tree, click, tap, OUT, ADB
from reports_ui import seek


def export_snapshot(phase):
    adb('shell', 'am start -W -n com.zuozuo.diary/.MainActivity')
    click('宠物')
    tap(seek('导出完整备份（含照片）'))
    for _ in range(10):
        root = tree()
        if any('documentsui' in n.get('package', '') for n in root.iter('node')):
            break
    else:
        raise AssertionError('System save picker did not open')
    field = next(n for n in root.iter('node') if n.get('class') == 'android.widget.EditText')
    tap(field)
    name = f'zuozuo-upgrade-{phase}-{int(time.time())}.zip'
    adb('shell', 'input keycombination 113 29; input text ' + name + '; input keyevent 4')
    click('SAVE')
    for _ in range(12):
        result = subprocess.run([str(ADB), '-s', 'emulator-5580', 'exec-out', 'cat', '/sdcard/Download/' + name], capture_output=True)
        if result.returncode == 0 and zipfile.is_zipfile(io.BytesIO(result.stdout)):
            OUT.joinpath(f'upgrade-{phase}.zip').write_bytes(result.stdout)
            return
        time.sleep(.5)
    raise AssertionError('Exported backup is missing or incomplete')


def contents(phase):
    with zipfile.ZipFile(OUT / f'upgrade-{phase}.zip') as backup:
        data = json.loads(backup.read('diary.json'))
        photos = {name: backup.read(name) for name in backup.namelist() if name != 'diary.json'}
    return data, photos


if __name__ == '__main__':
    phase = sys.argv[1]
    assert phase in ('before', 'after')
    export_snapshot(phase)
    data, photos = contents(phase)
    if phase == 'after':
        assert contents('before') == (data, photos), 'Update changed saved records or photo contents'
        print('PASS in-place update preserves the full diary JSON and every photo byte')
    print('Backup:', phase, {key: len(data.get(key, [])) for key in ('pets', 'entries', 'reminders', 'presets')}, 'photos:', len(photos))
