"""Check chart ordering and the lower report period controls without editing records."""
import re
from today_ui import adb, tree, click, tap, OUT
from reports_ui import seek


def period():
    return next(n.get('text') for n in tree().iter('node') if re.match(r'\d{4}-\d{2}-\d{2} — ', n.get('text', '')))


def run():
    adb('shell', 'am start -W -n com.zuozuo.diary/.MainActivity -f 0x04000000')
    click('报告')
    tree()
    first = [n.get('text', '') for n in tree().iter('node')]
    assert '体重变化' in first and ('每周报告' not in first or first.index('体重变化') < first.index('每周报告'))
    OUT.joinpath('report-weight-first.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    order = []
    for step in range(12):
        texts = first if step == 0 else [n.get('text', '') for n in tree().iter('node')]
        for text in texts:
            key = next((s for s in ('体重变化', '选择年份：', '每周报告', '饮食汇总', '照护与健康', '医疗费用', '健康事件时间线') if text.startswith(s)), None)
            if key and key not in order:
                order.append(key)
        if '健康事件时间线' in texts:
            break
        adb('shell', 'input swipe 415 780 415 340 200')
    assert order == ['体重变化', '选择年份：', '每周报告', '饮食汇总', '照护与健康', '医疗费用', '健康事件时间线'], order
    tap(seek('每月报告'))
    current = period()
    click('上一期')
    assert period() != current
    texts = [n.get('text', '') for n in tree().iter('node')]
    assert '每月报告' in texts and any(re.match(r'\d{4}-\d{2}-\d{2} — ', t) for t in texts), 'Period query stays in view'
    click('下一期')
    assert period() == current
    click('选择日期')
    assert any(n.get('resource-id') == 'android:id/datePicker' for n in tree().iter('node'))
    tap(next(n for n in tree().iter('node') if n.get('resource-id') == 'android:id/button2'))
    click('每周报告')
    assert period() != current
    click('每月报告')
    assert period() == current
    OUT.joinpath('report-period-query.png').write_bytes(adb('exec-out', 'screencap', '-p'))
    click('报告')
    assert '体重变化' in [n.get('text') for n in tree().iter('node')]
    print('PASS: weights first; shared food/care query below; week/month, previous/next and date picker preserved; no jump to charts')


if __name__ == '__main__':
    run()
